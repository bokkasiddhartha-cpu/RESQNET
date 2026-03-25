package com.example.resqnet.mesh

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.UUID

class BleMeshManager(private val context: Context) {

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        manager.adapter
    }
    private val bluetoothManager: BluetoothManager by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    }

    private val scanner: BluetoothLeScanner?
        get() = bluetoothAdapter?.bluetoothLeScanner
    private val advertiser: BluetoothLeAdvertiser?
        get() = bluetoothAdapter?.bluetoothLeAdvertiser

    private val discoveredDevices = ConcurrentHashMap<String, Long>()
    private val connectedGatts = ConcurrentHashMap<String, BluetoothGatt>()
    private val writableCharacteristics = ConcurrentHashMap<String, BluetoothGattCharacteristic>()
    private val seenPacketIds = ConcurrentHashMap<String, Long>()
    private val localNodeId = UUID.randomUUID().toString().take(8)
    private var gattServer: BluetoothGattServer? = null
    private val _activeNodes = MutableStateFlow(0)
    val activeNodes: StateFlow<Int> = _activeNodes.asStateFlow()
    private val _activePeers = MutableStateFlow<List<MeshPeer>>(emptyList())
    val activePeers: StateFlow<List<MeshPeer>> = _activePeers.asStateFlow()
    private val _lastSosRecipients = MutableStateFlow<List<String>>(emptyList())
    val lastSosRecipients: StateFlow<List<String>> = _lastSosRecipients.asStateFlow()
    private val _sosEvents = MutableStateFlow<List<SosEvent>>(emptyList())
    val sosEvents: StateFlow<List<SosEvent>> = _sosEvents.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<MeshPacket>(extraBufferCapacity = 32)
    val incomingPackets: SharedFlow<MeshPacket> = _incomingPackets.asSharedFlow()

    private val advertiseCallback = object : AdvertiseCallback() {}

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothGatt.STATE_CONNECTED) {
                discoveredDevices[device.address] = System.currentTimeMillis()
                _activeNodes.value = discoveredDevices.size
                refreshPeers()
            }
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray
        ) {
            handleIncomingPacket(MeshPacket.fromBytes(value), device.address)
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, null)
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            val address = gatt.device.address ?: return
            if (newState == BluetoothGatt.STATE_CONNECTED) {
                connectedGatts[address] = gatt
                discoveredDevices[address] = System.currentTimeMillis()
                _activeNodes.value = discoveredDevices.size
                refreshPeers()
                if (hasRequiredPermissions()) {
                    gatt.discoverServices()
                }
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                writableCharacteristics.remove(address)
                connectedGatts.remove(address)
                gatt.close()
                cleanupOldEntries()
                _activeNodes.value = discoveredDevices.size
                refreshPeers()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val characteristic = gatt.getService(MESH_SERVICE_UUID)?.getCharacteristic(MESH_CHAR_UUID)
            val address = gatt.device.address ?: return
            if (characteristic != null) {
                writableCharacteristics[address] = characteristic
                enableNotifications(gatt, characteristic)
            } else {
                writableCharacteristics.remove(address)
                connectedGatts.remove(address)
                gatt.disconnect()
                gatt.close()
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            handleIncomingPacket(MeshPacket.fromBytes(characteristic.value), gatt.device.address)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleIncomingPacket(MeshPacket.fromBytes(value), gatt.device.address)
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val key = result.device.address ?: return
            discoveredDevices[key] = System.currentTimeMillis()
            connectToPeerIfNeeded(result.device)
            cleanupOldEntries()
            _activeNodes.value = discoveredDevices.size
            refreshPeers()
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            val now = System.currentTimeMillis()
            results.forEach { result ->
                val key = result.device.address ?: return@forEach
                discoveredDevices[key] = now
                connectToPeerIfNeeded(result.device)
            }
            cleanupOldEntries()
            _activeNodes.value = discoveredDevices.size
            refreshPeers()
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
        }
    }

    fun isBleSupported(): Boolean = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun hasRequiredPermissions(): Boolean {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return required.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun startScanning() {
        if (_isScanning.value || !isBleSupported() || !isBluetoothEnabled() || !hasRequiredPermissions()) return
        startGattServer()
        startAdvertising()
        // Use no filter to improve discovery across devices/OS versions
        val filters = emptyList<ScanFilter>()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner?.startScan(filters, settings, scanCallback)
        _isScanning.value = true
        connectToBondedDevices()
    }

    fun stopScanning() {
        if (!_isScanning.value) return
        scanner?.stopScan(scanCallback)
        stopAdvertising()
        stopGattServer()
        connectedGatts.values.forEach { it.close() }
        connectedGatts.clear()
        writableCharacteristics.clear()
        _isScanning.value = false
        refreshPeers()
    }

    fun broadcastSos(payload: String) {
        val packet = MeshPacket(type = "SOS", senderId = localNodeId, payload = payload)
        seenPacketIds[packet.id] = System.currentTimeMillis()
        _lastSosRecipients.value = discoveredDevices.keys.toList()
        sendPacketToPeers(packet)
    }

    fun broadcastMessage(payload: String) {
        val packet = MeshPacket(type = "CHAT", senderId = localNodeId, payload = payload)
        seenPacketIds[packet.id] = System.currentTimeMillis()
        sendPacketToPeers(packet)
    }

    private fun connectToPeerIfNeeded(device: BluetoothDevice) {
        val address = device.address ?: return
        if (connectedGatts.containsKey(address) || address == bluetoothAdapter?.address) return
        if (!hasRequiredPermissions()) return
        val gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        connectedGatts[address] = gatt
    }

    private fun connectToBondedDevices() {
        if (!hasRequiredPermissions()) return
        val bonded = bluetoothAdapter?.bondedDevices.orEmpty()
        bonded.forEach { device ->
            connectToPeerIfNeeded(device)
        }
    }

    private fun startAdvertising() {
        if (!hasRequiredPermissions()) return
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(true)
            .build()
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(MESH_SERVICE_UUID))
            .build()
        advertiser?.startAdvertising(settings, data, advertiseCallback)
    }

    private fun stopAdvertising() {
        advertiser?.stopAdvertising(advertiseCallback)
    }

    private fun startGattServer() {
        if (!hasRequiredPermissions() || gattServer != null) return
        gattServer = bluetoothManager.openGattServer(context, gattServerCallback)?.apply {
            val service = BluetoothGattService(MESH_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            val characteristic = BluetoothGattCharacteristic(
                MESH_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE or
                    BluetoothGattCharacteristic.PROPERTY_NOTIFY or
                    BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_WRITE or BluetoothGattCharacteristic.PERMISSION_READ
            )
            val cccd = BluetoothGattDescriptor(
                CLIENT_CONFIG_UUID,
                BluetoothGattDescriptor.PERMISSION_WRITE or BluetoothGattDescriptor.PERMISSION_READ
            )
            characteristic.addDescriptor(cccd)
            service.addCharacteristic(characteristic)
            addService(service)
        }
    }

    private fun stopGattServer() {
        gattServer?.close()
        gattServer = null
    }

    private fun sendPacketToPeers(packet: MeshPacket) {
        val payload = packet.toJsonBytes()
        writableCharacteristics.forEach { (address, characteristic) ->
            val gatt = connectedGatts[address] ?: return@forEach
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(
                    characteristic,
                    payload,
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                )
            } else {
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                characteristic.value = payload
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
        }
    }

    private fun enableNotifications(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        if (!hasRequiredPermissions()) return
        gatt.setCharacteristicNotification(characteristic, true)
        val descriptor = characteristic.getDescriptor(CLIENT_CONFIG_UUID) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(descriptor)
        }
    }

    private fun handleIncomingPacket(packet: MeshPacket?, sourceAddress: String?) {
        if (packet == null) return
        val now = System.currentTimeMillis()
        cleanupSeenPackets(now)
        if (seenPacketIds.containsKey(packet.id)) return
        seenPacketIds[packet.id] = now
        _incomingPackets.tryEmit(packet)
        if (packet.type.equals("SOS", true)) {
            val event = parseSosPayload(packet)
            if (event != null) {
                val updated = _sosEvents.value
                    .filterNot { it.senderId == event.senderId }
                    .toMutableList()
                updated.add(event)
                _sosEvents.value = updated.sortedByDescending { it.timestampMs }
            }
        }

        if (packet.ttl > 0) {
            val relayed = packet.copy(ttl = packet.ttl - 1, hops = packet.hops + 1)
            relayPacket(relayed, sourceAddress)
        }
    }

    private fun parseSosPayload(packet: MeshPacket): SosEvent? {
        return runCatching {
            val obj = JSONObject(packet.payload)
            SosEvent(
                senderId = packet.senderId,
                name = obj.optString("name", packet.senderId),
                message = obj.optString("msg", packet.payload),
                lat = if (obj.has("lat")) obj.optDouble("lat") else null,
                lon = if (obj.has("lon")) obj.optDouble("lon") else null,
                timestampMs = obj.optLong("ts", packet.timestampMs)
            )
        }.getOrElse {
            SosEvent(
                senderId = packet.senderId,
                name = packet.senderId,
                message = packet.payload,
                lat = null,
                lon = null,
                timestampMs = packet.timestampMs
            )
        }
    }

    private fun relayPacket(packet: MeshPacket, sourceAddress: String?) {
        val payload = packet.toJsonBytes()
        writableCharacteristics.forEach { (address, characteristic) ->
            if (address == sourceAddress) return@forEach
            val gatt = connectedGatts[address] ?: return@forEach
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(
                    characteristic,
                    payload,
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                )
            } else {
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                characteristic.value = payload
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
        }
    }

    private fun cleanupOldEntries() {
        val cutoff = System.currentTimeMillis() - STALE_NODE_TTL_MS
        discoveredDevices.entries.removeIf { it.value < cutoff }
    }

    private fun cleanupSeenPackets(now: Long) {
        val cutoff = now - SEEN_PACKET_TTL_MS
        seenPacketIds.entries.removeIf { it.value < cutoff }
    }

    private fun refreshPeers() {
        _activePeers.value = discoveredDevices.entries
            .sortedByDescending { it.value }
            .map { (address, lastSeen) -> MeshPeer(address = address, lastSeen = lastSeen) }
    }

    companion object {
        private const val STALE_NODE_TTL_MS = 30_000L
        private const val SEEN_PACKET_TTL_MS = 120_000L
        private val MESH_SERVICE_UUID: UUID = UUID.fromString("0000a101-0000-1000-8000-00805f9b34fb")
        private val MESH_CHAR_UUID: UUID = UUID.fromString("0000a102-0000-1000-8000-00805f9b34fb")
        private val CLIENT_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}

data class MeshPeer(
    val address: String,
    val lastSeen: Long
)

data class SosEvent(
    val senderId: String,
    val name: String,
    val message: String,
    val lat: Double?,
    val lon: Double?,
    val timestampMs: Long
)
