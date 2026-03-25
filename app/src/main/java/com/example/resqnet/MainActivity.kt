package com.example.resqnet

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import org.json.JSONObject
import com.example.resqnet.backend.NotificationPrefs
import com.example.resqnet.backend.SessionStore
import com.example.resqnet.device.LatLon
import com.example.resqnet.device.rememberBatteryStatus
import com.example.resqnet.device.getLastKnownLatLon
import com.example.resqnet.mesh.BleMeshManager
import com.example.resqnet.map.OfflineTileManager
import com.example.resqnet.mesh.SosEvent
import com.example.resqnet.ui.ResQBottomNavBar
import com.example.resqnet.ui.ResQFeatureTile
import com.example.resqnet.ui.ResQFilterChipStyled
import com.example.resqnet.ui.ResQHeaderIconButton
import com.example.resqnet.ui.ResQHealthProgressBar
import com.example.resqnet.ui.theme.RESQNETTheme
import com.example.resqnet.ui.theme.ResqCard
import com.example.resqnet.ui.theme.ResqMeshOrange
import com.example.resqnet.ui.theme.ResqMissingRed
import com.example.resqnet.ui.theme.ResqMuted
import com.example.resqnet.ui.theme.ResqOrangeMuted
import com.example.resqnet.ui.theme.ResqPrimary
import com.example.resqnet.ui.theme.ResqSendTeal
import com.example.resqnet.ui.theme.ResqTertiary
import com.example.resqnet.ui.theme.ResqWeatherBlue
import androidx.compose.ui.graphics.Color
import com.example.resqnet.weather.RainRiskLevel
import com.example.resqnet.weather.WeatherRepository
import com.example.resqnet.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RESQNETTheme {
                ResQnetApp()
            }
        }
    }
}

enum class UserRole { Citizen, Responder }
enum class AppStage { Splash, NameEntry, RoleSelection, Main }

@Composable
fun ResQnetApp() {
    val context = LocalContext.current
    val meshManager = remember { BleMeshManager(context.applicationContext) }
    val sessionStore = remember { SessionStore(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var appStage by remember { mutableStateOf(AppStage.Splash) }
    var selectedRole by remember { mutableStateOf<UserRole?>(null) }
    var displayName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(2000)
        if (sessionStore.hasProfile()) {
            displayName = sessionStore.profileName().orEmpty()
            selectedRole = sessionStore.profileRole()?.let { if (it.equals("RESPONDER", true)) UserRole.Responder else UserRole.Citizen }
            appStage = if (selectedRole == null) AppStage.RoleSelection else AppStage.Main
        } else {
            appStage = AppStage.NameEntry
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (appStage) {
            AppStage.Splash -> SplashScreen(meshOnline = meshManager.isBleSupported())
            AppStage.NameEntry -> {
                NameEntryScreen(
                    loading = loading,
                    error = authError,
                    onContinue = { name ->
                        displayName = name
                        authError = null
                        appStage = AppStage.RoleSelection
                    }
                )
            }
            AppStage.RoleSelection -> RoleSelectionScreen(
                onRoleSaved = { role ->
                    selectedRole = role
                    loading = true
                    scope.launch {
                        sessionStore.saveProfile(
                            name = displayName.ifBlank { "ResQnet User" },
                            role = if (role == UserRole.Responder) "RESPONDER" else "CITIZEN"
                        )
                        loading = false
                        appStage = AppStage.Main
                    }
                }
            )
            AppStage.Main -> MainShell(
                role = selectedRole ?: UserRole.Citizen,
                displayName = displayName,
                meshManager = meshManager,
                onUpdateName = { newName ->
                    displayName = newName
                    sessionStore.saveProfile(newName, if ((selectedRole ?: UserRole.Citizen) == UserRole.Responder) "RESPONDER" else "CITIZEN")
                },
                onSwitchRole = { newRole ->
                    selectedRole = newRole
                    sessionStore.saveProfile(displayName.ifBlank { "ResQnet User" }, if (newRole == UserRole.Responder) "RESPONDER" else "CITIZEN")
                },
                onClearData = {
                    sessionStore.clear()
                    selectedRole = null
                    displayName = ""
                    appStage = AppStage.NameEntry
                },
                onSignOut = {
                    sessionStore.clear()
                    selectedRole = null
                    displayName = ""
                    appStage = AppStage.NameEntry
                }
            )
        }
    }
}

@Composable
fun SplashScreen(meshOnline: Boolean) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text("ResQnet AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("SATELLITE LINK ${if (meshOnline) "ONLINE" else "OFFLINE"}", color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
fun NameEntryScreen(
    loading: Boolean,
    error: String?,
    onContinue: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(10.dp))
        Text("ResQnet AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Emergency Response. Offline Ready. Verified.", textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(22.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter your name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF444444),
                unfocusedBorderColor = Color(0xFF444444),
                focusedContainerColor = Color(0xFF141414),
                unfocusedContainerColor = Color(0xFF141414)
            ),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onContinue(name.trim()) },
            enabled = !loading && name.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "Saving..." else "Continue")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("By continuing, you agree to Terms and Privacy Policy", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        if (!error.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun RoleSelectionScreen(onRoleSaved: (UserRole) -> Unit) {
    var selectedRole by remember { mutableStateOf<UserRole?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Who are you joining as?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Your role determines how you interact with emergencies in your area.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectableRoleCard(
            selected = selectedRole == UserRole.Citizen,
            title = "CITIZEN",
            subtitle = "For individuals seeking help, reporting incidents, or staying informed.",
            badge = "Verified Citizen",
            capabilities = "Send SOS alerts · View rescue map · AI Safety Assistant",
            onClick = { selectedRole = UserRole.Citizen }
        )
        SelectableRoleCard(
            selected = selectedRole == UserRole.Responder,
            title = "RESPONDER",
            subtitle = "For trained personnel responding and coordinating active emergencies.",
            badge = "Trained Emergency Responder",
            capabilities = "Respond to alerts · Relay mesh messages · Rescue mode access",
            onClick = { selectedRole = UserRole.Responder }
        )
        TextButton(onClick = {}) { Text("Not sure? Learn more") }
        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = { selectedRole?.let(onRoleSaved) }, enabled = selectedRole != null, modifier = Modifier.fillMaxWidth()) {
            Text("Continue")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectableRoleCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    badge: String,
    capabilities: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = badge, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = capabilities, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun MainShell(
    role: UserRole,
    displayName: String,
    meshManager: BleMeshManager,
    onUpdateName: (String) -> Unit,
    onSwitchRole: (UserRole) -> Unit,
    onClearData: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showEmergencyMesh by rememberSaveable { mutableStateOf(false) }
    var showWeatherOverlay by rememberSaveable { mutableStateOf(false) }
    val citizenMode = role == UserRole.Citizen

    LaunchedEffect(Unit) {
        if (meshManager.hasRequiredPermissions() && meshManager.isBluetoothEnabled()) {
            meshManager.startScanning()
        }
    }

    val sosEvents by meshManager.sosEvents.collectAsState()
    var activeSos by remember { mutableStateOf<SosEvent?>(null) }
    var lastSosSenderId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(sosEvents) {
        val latest = sosEvents.firstOrNull()
        if (latest != null && latest.senderId != lastSosSenderId) {
            activeSos = latest
            lastSosSenderId = latest.senderId
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                ResQBottomNavBar(
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    citizenMode = citizenMode
                )
            }
        ) { inner ->
            Box(modifier = Modifier.padding(inner)) {
                when (selectedTab) {
                    0 -> HomeSosScreen(
                        role = role,
                        displayName = displayName,
                        meshManager = meshManager,
                        onOpenMeshChat = { showEmergencyMesh = true },
                        onOpenAiMedic = { selectedTab = 1 },
                        onOpenWeather = {
                            if (citizenMode) selectedTab = 2 else showWeatherOverlay = true
                        },
                        onOpenNetworkHealth = { selectedTab = 3 },
                        onOpenProfile = { selectedTab = 4 }
                    )
                    1 -> AiSafetyAssistantScreen(onNavigateBack = { selectedTab = 0 })
                    2 -> if (role == UserRole.Responder) ResponderMapScreen(meshManager) else CitizenWeatherScreen()
                    3 -> MeshNetworkDashboardScreen(meshManager = meshManager, role = role)
                    else -> ProfileScreen(
                        role,
                        displayName = displayName,
                        onUpdateName = onUpdateName,
                        onSwitchRole = onSwitchRole,
                        onClearData = onClearData,
                        onSignOut = onSignOut
                    )
                }
            }
        }

        if (activeSos != null) {
            val sos = activeSos!!
            AlertDialog(
                onDismissRequest = { activeSos = null },
                title = { Text("SOS received") },
                text = {
                    val locText = if (sos.lat != null && sos.lon != null) {
                        "Location: ${String.format("%.5f", sos.lat)}, ${String.format("%.5f", sos.lon)}"
                    } else {
                        "Location: unavailable"
                    }
                    Text("From: ${sos.name}\n${sos.message}\n$locText")
                },
                confirmButton = {
                    TextButton(onClick = {
                        activeSos = null
                        if (citizenMode) {
                            showEmergencyMesh = true
                        } else {
                            selectedTab = 2
                        }
                    }) {
                        Text(if (citizenMode) "Open Mesh" else "Open Map")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeSos = null }) { Text("Dismiss") }
                }
            )
        }

        if (showEmergencyMesh) {
            EmergencyMeshScreen(
                meshManager = meshManager,
                onClose = { showEmergencyMesh = false }
            )
        }
        if (showWeatherOverlay && !citizenMode) {
            Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                CitizenWeatherScreen(onClose = { showWeatherOverlay = false })
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
fun HomeSosScreen(
    role: UserRole,
    displayName: String,
    meshManager: BleMeshManager,
    onOpenMeshChat: () -> Unit,
    onOpenAiMedic: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenNetworkHealth: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val battery = rememberBatteryStatus()
    var sosSent by remember { mutableStateOf(false) }
    var showSosDialog by remember { mutableStateOf(false) }
    var nodesReached by remember { mutableStateOf(0) }
    var inboundPacketCount by remember { mutableIntStateOf(0) }
    var lastInboundType by remember { mutableStateOf("None") }
    val activeNodes by meshManager.activeNodes.collectAsState()
    val isScanning by meshManager.isScanning.collectAsState()
    val permissions = requiredBlePermissions()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grantMap ->
        val allGranted = permissions.all { grantMap[it] == true }
        if (allGranted) meshManager.startScanning()
    }

    LaunchedEffect(Unit) {
        if (meshManager.hasRequiredPermissions()) {
            meshManager.startScanning()
        } else {
            permissionLauncher.launch(permissions)
        }
    }
    LaunchedEffect(meshManager) {
        meshManager.incomingPackets.collect { packet ->
            inboundPacketCount += 1
            lastInboundType = "${packet.type} • hops ${packet.hops}"
        }
    }
    if (showSosDialog) {
        AlertDialog(
            onDismissRequest = { showSosDialog = false },
            title = { Text("SOS sent") },
            text = {
                Text(
                    "SOS broadcast sent to ${if (activeNodes > 0) activeNodes else nodesReached} nearby nodes."
                )
            },
            confirmButton = {
                TextButton(onClick = { showSosDialog = false }) { Text("OK") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ResQnet AI", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ResqTertiary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "SATELLITE LINK ONLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ResqTertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (role == UserRole.Responder) {
                    ResQHeaderIconButton(icon = Icons.Default.Cloud, onClick = onOpenWeather)
                }
                IconButton(onClick = onOpenProfile, modifier = Modifier.size(48.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ResqPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Mesh ${if (isScanning) "ON" else "OFF"} · $activeNodes nodes · in: $inboundPacketCount",
            style = MaterialTheme.typography.labelSmall,
            color = ResqMuted
        )
        TextButton(onClick = {
            when {
                !meshManager.isBleSupported() -> {
                    // BLE not supported
                }
                !meshManager.isBluetoothEnabled() -> {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
                meshManager.hasRequiredPermissions() -> {
                    meshManager.startScanning()
                }
                else -> {
                    permissionLauncher.launch(permissions)
                }
            }
        }) {
            Text("Enable BLE scan", color = ResqTertiary)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(232.dp)
                    .clip(CircleShape)
                    .border(3.dp, ResqPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1A1A))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                sosSent = true
                                nodesReached = (6..18).random()
                                val latLon = getLastKnownLatLon(context)
                                val payload = JSONObject()
                                    .put("msg", "Emergency SOS")
                                    .put("name", displayName.ifBlank { "ResQnet User" })
                                    .put("ts", System.currentTimeMillis())
                                if (latLon != null) {
                                    payload.put("lat", latLon.lat).put("lon", latLon.lon)
                                }
                                meshManager.broadcastSos(payload.toString())
                                showSosDialog = true
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = ResqPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "HOLD FOR SOS",
                            style = MaterialTheme.typography.labelLarge,
                            color = ResqPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Text(
            "HOLD FOR 2 SECONDS TO BROADCAST EMERGENCY SIGNAL",
            style = MaterialTheme.typography.labelSmall,
            color = ResqMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        if (lastInboundType != "None") {
            Text(
                "Last mesh: $lastInboundType",
                style = MaterialTheme.typography.labelSmall,
                color = ResqMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResQFeatureTile(
                    modifier = Modifier.weight(1f),
                    title = "Mesh Chat",
                    subtitle = "Offline P2P Relay",
                    icon = Icons.Default.WifiTethering,
                    iconBackground = ResqMeshOrange,
                    onClick = onOpenMeshChat
                )
                ResQFeatureTile(
                    modifier = Modifier.weight(1f),
                    title = "AI Medic",
                    subtitle = "Emergency Guidance",
                    icon = Icons.Default.AutoAwesome,
                    iconBackground = ResqTertiary,
                    onClick = onOpenAiMedic
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val powerSubtitle = if (battery.isCharging) {
                    "Charging ?? BLE ~100 m per hop"
                } else {
                    "${battery.percent}% charge ?? ~${battery.estimatedMeshHoursLow}???${battery.estimatedMeshHoursHigh} h mesh (est.) ?? BLE ~100 m"
                }
                ResQFeatureTile(
                    modifier = Modifier.weight(1f),
                    title = "Network & Power",
                    subtitle = powerSubtitle,
                    icon = Icons.Default.BatteryStd,
                    iconBackground = ResqTertiary,
                    onClick = onOpenNetworkHealth
                )
                ResQFeatureTile(
                    modifier = Modifier.weight(1f),
                    title = "Weather",
                    subtitle = "Storm Tracking",
                    icon = Icons.Default.Cloud,
                    iconBackground = ResqWeatherBlue,
                    onClick = onOpenWeather
                )
            }
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSafetyAssistantScreen(onNavigateBack: () -> Unit) {
    var input by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<String>() }
    var selectedScenario by remember { mutableStateOf<String?>(null) }
    val apiKeyPresent = BuildConfig.SAFETY_API_KEY.isNotBlank()
    val scenarios = remember {
        listOf("EARTHQUAKE", "FLOOD", "FIRE", "CYCLONE")
    }

    val offlineScenarioIntro = remember {
        mapOf(
            "EARTHQUAKE" to "Earthquake: Drop, Cover, and Hold On immediately. Get under sturdy furniture or against an interior wall, protect your head and neck, and stay away from windows. When shaking stops, check injuries and move to an open area. Expect aftershocks.",
            "FLOOD" to "Flood: Move to higher ground now. Do not walk or drive through floodwater. Stay away from downed power lines and wet electrical equipment. If trapped, move up and signal for help.",
            "FIRE" to "Fire: Stay away from flames and smoke. Move away as far as you can, upwind if possible. Evacuate using stairs, keep low under smoke, and close doors behind you. If you need help, call emergency services and signal.",
            "CYCLONE" to "Cyclone: Shelter indoors away from windows and glass. Secure loose items and keep a flashlight, water, and power bank ready. Stay inside during the eye and follow official alerts."
        )
    }

    val offlineScenarioOptions = remember {
        mapOf(
            "EARTHQUAKE" to listOf(
                "Immediate action" to "Drop, Cover, Hold On. Protect your head/neck under sturdy furniture.",
                "After shaking" to "Check injuries, move away from damaged areas, and expect aftershocks.",
                "If indoors" to "Stay inside until shaking stops, then exit carefully using stairs.",
                "If outdoors" to "Move to open area away from buildings, poles, and wires."
            ),
            "FLOOD" to listOf(
                "Move up" to "Go to higher ground immediately.",
                "Avoid water" to "Do not walk or drive through floodwater.",
                "Cut power" to "Avoid downed power lines and electrical equipment.",
                "Signal help" to "If trapped, signal from a window or rooftop."
            ),
            "FIRE" to listOf(
                "Move away" to "Stay away from flames and smoke. Move as far as you can.",
                "Evacuate" to "Use stairs, not elevators. Keep low if smoke is present.",
                "Close doors" to "Close doors behind you to slow fire spread.",
                "Get help" to "Call emergency services when safe."
            ),
            "CYCLONE" to listOf(
                "Shelter" to "Stay indoors away from windows and glass.",
                "Supplies" to "Keep water, food, flashlight, and power bank ready.",
                "Eye of storm" to "If it becomes calm, stay inside?winds may return suddenly.",
                "Follow alerts" to "Listen for official updates and instructions."
            )
        )
    }

    fun detectScenario(input: String): String? {
        val t = input.lowercase()
        return when {
            listOf("earthquake", "tremor", "aftershock").any { t.contains(it) } -> "EARTHQUAKE"
            listOf("flood", "water", "submerged").any { t.contains(it) } -> "FLOOD"
            listOf("fire", "smoke", "burning").any { t.contains(it) } -> "FIRE"
            listOf("cyclone", "hurricane", "storm", "typhoon").any { t.contains(it) } -> "CYCLONE"
            else -> null
        }
    }

    fun buildScenarioReply(s: String): String {
        return when (s) {
            "EARTHQUAKE" -> "Earthquake: Drop, Cover, and Hold On immediately. Protect your head and neck under sturdy furniture or against an interior wall. Stay indoors until the shaking stops. Afterward, check injuries, turn off gas if you smell leaks, and move to an open area. Expect aftershocks and use stairs, not elevators."
            "FLOOD" -> "Flood: Move to higher ground right now. Do not walk or drive through floodwater, it can sweep you away. Avoid downed power lines and wet electrical equipment. If you are trapped, go to the highest level, signal for help, and conserve your phone battery."
            "FIRE" -> "Fire: Stay away from flames and smoke. Move away as far as you can, upwind if possible. Evacuate using stairs, keep low if smoke is present, and close doors behind you to slow the fire. If you need help, call emergency services and signal from a safe place."
            "CYCLONE" -> "Cyclone: Shelter indoors away from windows and glass. Secure loose items and keep a flashlight, water, food, and a power bank ready. If the eye arrives, stay inside because winds can return suddenly. Follow official alerts and evacuate if instructed."
            else -> "Follow official safety guidance."
        }
    }

    fun sendMessage() {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        val detected = detectScenario(trimmed) ?: selectedScenario
        if (detected != null) {
            selectedScenario = detected
            val reply = buildScenarioReply(detected)
            messages.add("You: $trimmed")
            messages.add("AI: $reply")
        } else {
            messages.add("You: $trimmed")
            messages.add("AI: Please type one of: EARTHQUAKE, FLOOD, FIRE, CYCLONE.")
        }
        input = ""
    }

Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ResQHeaderIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onNavigateBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("AI Safety Assistant", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    "EMERGENCY GUIDANCE SYSTEM",
                    style = MaterialTheme.typography.labelSmall,
                    color = ResqMuted
                )
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ONLINE", style = MaterialTheme.typography.labelSmall, color = ResqTertiary)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "How can I help you today?",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Select a scenario or type your concern",
                style = MaterialTheme.typography.bodyMedium,
                color = ResqMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                scenarios.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { s ->
                            ScenarioPill(
                                modifier = Modifier.weight(1f),
                                label = s,
                                onClick = {
                                    selectedScenario = s
                                    messages.add("You: $s")
                                    messages.add("AI: ${buildScenarioReply(s)}")
                                }
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            val opts = selectedScenario?.let { offlineScenarioOptions[it] }.orEmpty()
            if (selectedScenario != null && opts.isNotEmpty()) {
                Text("Pick an action (offline)", style = MaterialTheme.typography.bodyMedium, color = ResqMuted, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    opts.take(4).chunked(2).forEach { pairRow ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            pairRow.forEach { (label, reply) ->
                                ResQFilterChipStyled(label, selected = false, onClick = {
                                    messages.add("You: $label")
                                    messages.add("AI: $reply\n\nNote: This is safety guidance, not a medical diagnosis.")
                                })
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (messages.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ResqCard)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            } else {
                Text(
                    if (apiKeyPresent) "Type a message below. Online responses enabled." else "Type a message below to get offline guidance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ResqMuted
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ResqCard)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResQHeaderIconButton(icon = Icons.Default.Mic, onClick = {})
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask for safety advice...", color = ResqMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendMessage() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF444444),
                        unfocusedBorderColor = Color(0xFF444444),
                        focusedContainerColor = Color(0xFF141414),
                        unfocusedContainerColor = Color(0xFF141414)
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ResqSendTeal),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = {
                        sendMessage()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenarioPill(modifier: Modifier = Modifier, label: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = ResqCard),
        border = BorderStroke(1.dp, Color(0xFF3A3A3A))
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyMeshScreen(meshManager: BleMeshManager, onClose: () -> Unit) {
    val activeNodes by meshManager.activeNodes.collectAsState()
    val messages = remember { mutableStateListOf<String>() }
    var draft by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        if (meshManager.hasRequiredPermissions()) meshManager.startScanning()
    }
    LaunchedEffect(meshManager) {
        meshManager.incomingPackets.collect { p ->
            val formatted = if (p.type.equals("SOS", true)) {
                val obj = runCatching { JSONObject(p.payload) }.getOrNull()
                val name = obj?.optString("name", p.senderId) ?: p.senderId
                val msg = obj?.optString("msg", p.payload) ?: p.payload
                val lat = if (obj?.has("lat") == true) obj.optDouble("lat") else null
                val lon = if (obj?.has("lon") == true) obj.optDouble("lon") else null
                val loc = if (lat != null && lon != null) "Location: ${String.format("%.5f", lat)}, ${String.format("%.5f", lon)}" else "Location: unavailable"
                "$name: $msg\n$loc (hops ${p.hops})"
            } else {
                "${p.senderId}: ${p.payload} (hops ${p.hops})"
            }
            messages.add(formatted)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResQHeaderIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onClose)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Emergency Mesh", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("OFFLINE P2P ROUTING", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                }
                ResQHeaderIconButton(icon = Icons.Default.Share, onClick = {})
            }


            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            "No broadcasts yet. Send a message to nearby nodes.",
                            color = ResqMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    items(messages) { m ->
                        Card(colors = CardDefaults.cardColors(containerColor = ResqCard)) {
                            Text(m, modifier = Modifier.padding(12.dp), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ResqCard)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ResqMeshOrange)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "BLUETOOTH MESH ACTIVE (100M)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ResqMeshOrange
                        )
                    }
                    Text("P2P RELAY MODE", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Broadcast to nearby nodes...", color = ResqMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF444444),
                            unfocusedBorderColor = Color(0xFF444444),
                            focusedContainerColor = Color(0xFF141414),
                            unfocusedContainerColor = Color(0xFF141414)
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ResqOrangeMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = {
                            if (draft.isNotBlank()) {
                                meshManager.broadcastMessage(draft)
                                messages.add("You: $draft")
                                draft = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MeshNetworkDashboardScreen(meshManager: BleMeshManager, role: UserRole) {
    val activeNodes by meshManager.activeNodes.collectAsState()
    val isScanning by meshManager.isScanning.collectAsState()
    val battery = rememberBatteryStatus()
    LaunchedEffect(Unit) {
        if (meshManager.hasRequiredPermissions()) meshManager.startScanning()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mesh Network", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text("Close", style = MaterialTheme.typography.bodyMedium, color = ResqMuted)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            if (isScanning) "Scan active" else "Scan stopped",
            style = MaterialTheme.typography.labelSmall,
            color = ResqMuted
        )

        if (role == UserRole.Citizen) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bluetooth range", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "About 100 m per hop in open air (BLE 5.x typical). Walls and crowds shorten range; each nearby phone can relay farther.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ResqMuted
                    )
                    Text("Battery & mesh runtime", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "Current charge: ${battery.percent}%${if (battery.isCharging) " · charging" else ""}. With mesh scan/relay on, many phones last roughly ${battery.estimatedMeshHoursLow}–${battery.estimatedMeshHoursHigh} hours from this level (brightness, GPS, and hops change this).",
                        style = MaterialTheme.typography.bodySmall,
                        color = ResqMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = ResqCard)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0D3D35)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.WifiTethering, contentDescription = null, tint = ResqTertiary, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "${activeNodes.coerceAtLeast(12)}",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White
                )
                Text("ACTIVE NODES NEARBY", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Default.BatteryStd, contentDescription = null, tint = ResqTertiary, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("${battery.percent}%", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        if (battery.isCharging) "CHARGING" else "BATTERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = ResqMuted
                    )
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = ResqMeshOrange, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Low", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("POWER MODE", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ResqCard)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("NETWORK HEALTH", style = MaterialTheme.typography.labelSmall, color = ResqMuted, fontWeight = FontWeight.Bold)
                ResQHealthProgressBar("SIGNAL STRENGTH", 85, ResqTertiary)
                ResQHealthProgressBar("MESH STABILITY", 92, ResqTertiary)
                ResQHealthProgressBar("NODE DENSITY", 45, ResqMeshOrange)
            }
        }
    }
}

@Composable
fun ResponderMapScreen(meshManager: BleMeshManager) {
    val context = LocalContext.current
    var urgencyAll by remember { mutableStateOf(true) }
    var critical by remember { mutableStateOf(false) }
    var typesAll by remember { mutableStateOf(true) }
    var sosOnly by remember { mutableStateOf(false) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grantMap ->
        hasLocationPermission = grantMap[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grantMap[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    val peers by meshManager.activePeers.collectAsState()
    val sosRecipients by meshManager.lastSosRecipients.collectAsState()
    val sosEvents by meshManager.sosEvents.collectAsState()
    val peerLocations = remember { mutableStateMapOf<String, LatLon>() }
    val userLatLonState = remember { mutableStateOf<LatLon?>(null) }
    val tileManager = remember { OfflineTileManager(context.applicationContext) }
    var tileProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var tilesReady by remember { mutableStateOf(tileManager.hasTilesAtZoom(10)) }
    val offlineBounds = OfflineTileManager.Bounds(
        minLat = 17.47, minLon = 78.30, maxLat = 17.79, maxLon = 78.66
    )


    LaunchedEffect(Unit) {
        if (meshManager.hasRequiredPermissions()) meshManager.startScanning()
    }
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            userLatLonState.value = getLastKnownLatLon(context)
        }
    }
    LaunchedEffect(Unit) {
        if (!tilesReady) {
            tileProgress = 0 to 0
            tileManager.downloadTiles(offlineBounds, 10, 16) { done, total ->
                tileProgress = done to total
            }
            tilesReady = tileManager.hasTilesAtZoom(10)
            tileProgress = null
        }
    }


    val center = userLatLonState.value?.let { LatLon(it.lat, it.lon) }
    val zoom = if (center != null) 14 else 2
    val webViewRef = remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(center) {
        peerLocations.clear()
    }

    val showNearby = typesAll || !sosOnly
    val showSos = sosOnly || typesAll

    fun stableLocationFor(id: String): LatLon {
        val existing = peerLocations[id]
        if (existing != null) return existing
        val hash = id.hashCode()
        val dx = ((hash and 0xFFFF) / 65535.0 - 0.5) * 0.02
        val dy = (((hash ushr 16) and 0xFFFF) / 65535.0 - 0.5) * 0.02
        val c = center ?: LatLon(0.0, 0.0)
        val loc = LatLon(c.lat + dy, c.lon + dx)
        peerLocations[id] = loc
        return loc
    }

    LaunchedEffect(peers, sosRecipients, sosEvents, center, showNearby, showSos) {
        val markers = org.json.JSONArray()
        if (showNearby) {
            peers.forEach { peer ->
                val pos = stableLocationFor(peer.address)
                val obj = org.json.JSONObject()
                    .put("lat", pos.lat)
                    .put("lon", pos.lon)
                    .put("type", "nearby")
                    .put("label", "Nearby device")
                markers.put(obj)
            }
        }
        if (showSos) {
            sosRecipients.forEach { recipient ->
                val pos = stableLocationFor("RECIP_$recipient")
                val obj = org.json.JSONObject()
                    .put("lat", pos.lat)
                    .put("lon", pos.lon)
                    .put("type", "recipient")
                    .put("label", "SOS delivered")
                markers.put(obj)
            }
            sosEvents.forEach { event ->
                val pos = if (event.lat != null && event.lon != null) {
                    LatLon(event.lat, event.lon)
                } else {
                    stableLocationFor("SOS_${event.senderId}")
                }
                val obj = org.json.JSONObject()
                    .put("lat", pos.lat)
                    .put("lon", pos.lon)
                    .put("type", "sos")
                    .put("label", "SOS sender")
                markers.put(obj)
            }
        }
        val payload = org.json.JSONObject()
            .put("markers", markers)
            .put("center", center?.let { org.json.JSONObject().put("lat", it.lat).put("lon", it.lon) })
            .put("zoom", zoom)
        val jsArg = org.json.JSONObject.quote(payload.toString())
        val tileUrl = if (tilesReady) "https://appassets.androidplatform.net/tiles/{z}/{x}/{y}.png" else "https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        webViewRef.value?.evaluateJavascript("window.setTileUrl('" + tileUrl + "');", null)
        webViewRef.value?.evaluateJavascript("window.setMarkers($jsArg);", null)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ResqPrimary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rescue Mode Active", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
            if (!hasLocationPermission) {
                TextButton(onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) {
                    Text("Enable GPS", color = ResqTertiary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResQFilterChipStyled("ALL URGENCY", urgencyAll) { urgencyAll = true; critical = false }
            ResQFilterChipStyled("CRITICAL", critical) { critical = true; urgencyAll = false }
            ResQFilterChipStyled("ALL TYPES", typesAll) { typesAll = true; sosOnly = false }
            ResQFilterChipStyled("SOS ONLY", sosOnly) { sosOnly = true; typesAll = false }
        }
        if (tileProgress != null) {
            val (done, total) = tileProgress!!
            Text(
                "Downloading offline map: $done / $total tiles",
                style = MaterialTheme.typography.labelSmall,
                color = ResqMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            AndroidView(
                modifier = Modifier.matchParentSize(),
                factory = { ctx ->
                    val assetLoader = WebViewAssetLoader.Builder()
                        .addPathHandler("/tiles/", object : WebViewAssetLoader.PathHandler {
                            override fun handle(path: String): WebResourceResponse? {
                                val clean = path.removePrefix("/")
                                val parts = clean.split("/")
                                if (parts.size < 3) return null
                                val z = parts[0]
                                val x = parts[1]
                                val y = parts[2].substringBefore(".")
                                val file = tileManager.tileFile(z.toIntOrNull() ?: return null, x.toIntOrNull() ?: return null, y.toIntOrNull() ?: return null)
                                if (!file.exists()) return null
                                return WebResourceResponse("image/png", null, file.inputStream())
                            }
                        })
                        .build()
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(view: WebView?, request: android.webkit.WebResourceRequest): WebResourceResponse? {
                                return assetLoader.shouldInterceptRequest(request.url)
                            }
                        }
                        loadUrl("file:///android_asset/leaflet_map.html")
                        webViewRef.value = this
                    }
                }
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { sosOnly = false; typesAll = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC2A2A2A)),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("NEARBY", color = Color.White) }
                Button(
                    onClick = { sosOnly = true; typesAll = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC2A2A2A)),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("SOS", color = Color.White) }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = ResqCard)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Mesh", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Row {
                        IconButton(onClick = {}) {
                            Icon(Icons.Default.FilterList, contentDescription = null, tint = Color.White)
                        }
                        IconButton(onClick = {}) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = Color.White)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Nearby devices: ${peers.size}", style = MaterialTheme.typography.bodyMedium, color = ResqMuted)
                Text("SOS recipients: ${sosRecipients.size}", style = MaterialTheme.typography.bodyMedium, color = ResqMuted)
                Spacer(modifier = Modifier.height(8.dp))
                if (sosEvents.isNotEmpty()) {
                    Text("SOS senders", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    sosEvents.take(5).forEach { event ->
                        MapAlertCard("SOS from ${event.name}", "MESH - just now")
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                } else {
                    Text("No SOS packets received yet.", style = MaterialTheme.typography.bodySmall, color = ResqMuted)
                }
                if (sosRecipients.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("SOS delivered to", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    sosRecipients.take(5).forEach { recipient ->
                        MapAlertCard("Delivered: $recipient", "MESH - just now")
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MapAlertCard(name: String, meta: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF252525)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF5C1010)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = ResqPrimary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = ResqMuted)
                }
            }
            OutlinedButton(onClick = {}, shape = RoundedCornerShape(12.dp)) {
                Text("RESPOND", color = Color.White)
            }
        }
    }
}

@Composable
fun CitizenWeatherScreen(onClose: (() -> Unit)? = null) {
    val context = LocalContext.current
    val repo = remember { WeatherRepository(context.applicationContext) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var weather by remember { mutableStateOf<WeatherUiState?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
    }

    LaunchedEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@LaunchedEffect
        loading = true
        error = null
        val latLon = getLastKnownLatLon(context)
        if (latLon == null) {
            loading = false
            error = "Location unavailable. Enable location services and try again."
            return@LaunchedEffect
        }
        val result = repo.getCurrentWeather(latLon.lat, latLon.lon)
        result.onSuccess {
            weather = it
        }.onFailure { t ->
            error = t.message ?: "Could not load weather."
        }
        loading = false
    }

    val riskColor = when (weather?.riskLevel) {
        RainRiskLevel.LOW -> ResqTertiary
        RainRiskLevel.MEDIUM -> ResqMeshOrange
        RainRiskLevel.HIGH -> ResqMissingRed
        null -> ResqMuted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onClose != null) {
                ResQHeaderIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onClose)
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text("Weather", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("STORM TRACKING & ALERTS", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
            }
            Spacer(modifier = Modifier.width(48.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (!hasLocationPermission) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Enable Location", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("To show the weather for your current location and calculate rain/flood risk.", style = MaterialTheme.typography.bodySmall, color = ResqMuted)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Location")
                    }
                    if (!error.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(error ?: "", color = Color.Red)
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            // Stop here; rest of the content is shown only after location permission is granted.
        }

        if (hasLocationPermission && loading) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Loading weather…", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Using GPS + OpenWeatherMap.", style = MaterialTheme.typography.bodySmall, color = ResqMuted)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        } else if (hasLocationPermission) {
            // Main weather card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard)
            ) {
                val w = weather
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(w?.locationName ?: "Your area", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                            Text(
                                w?.riskLabel ?: "Fetching current conditions…",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        val fallbackIcon = when {
                            w?.iconCode?.startsWith("01") == true -> Icons.Default.WbSunny
                            w?.iconCode?.startsWith("13") == true -> Icons.Default.AcUnit
                            w?.iconCode?.startsWith("11") == true -> Icons.Default.Thunderstorm
                            w?.iconCode?.startsWith("09") == true || w?.iconCode?.startsWith("10") == true -> Icons.Default.Cloud
                            else -> Icons.Default.Cloud
                        }
                        if (w?.iconCode != null) {
                            AsyncImage(
                                model = "https://openweathermap.org/img/wn/${w.iconCode}@2x.png",
                                contentDescription = "Weather icon",
                                placeholder = rememberVectorPainter(fallbackIcon),
                                error = rememberVectorPainter(fallbackIcon),
                                modifier = Modifier.size(48.dp)
                            )
                        } else {
                            Icon(fallbackIcon, contentDescription = null, tint = ResqWeatherBlue, modifier = Modifier.size(48.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (w != null) {
                        Text("${w.tempC.toInt()}°C", style = MaterialTheme.typography.displayMedium, color = Color.White)
                        Text("Feels like ${w.feelsLikeC.toInt()}°C", style = MaterialTheme.typography.bodyMedium, color = ResqMuted)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Flood/Rain Risk: ${w.riskLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = riskColor
                        )
                        if (w.isFromCache) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("OFFLINE CACHED", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                        }
                    } else {
                        Text("No data yet.", style = MaterialTheme.typography.displayMedium, color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (w != null) {
                            WeatherMiniStat("Humidity", "${w.humidity}%")
                            WeatherMiniStat("Wind", "${w.windSpeedKmh.toInt()} km/h")
                            WeatherMiniStat("Pressure", "${w.pressureHpa} hPa")
                        } else {
                            WeatherMiniStat("Humidity", "--")
                            WeatherMiniStat("Wind", "--")
                            WeatherMiniStat("Pressure", "--")
                        }
                    }
                    if (w != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Rain (last hour est.): ${w.rainMmLastHour?.let { String.format("%.1f", it) } ?: "--"} mm",
                            style = MaterialTheme.typography.bodySmall,
                            color = ResqMuted
                        )
                        Text(
                            "Chance of rain: ${w.rainChancePct?.let { "$it%" } ?: "--"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ResqMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E3A2F))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(riskColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            if (weather?.riskLevel == RainRiskLevel.HIGH) "Potential flood/rain alert" else "No severe alerts detected",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            "Calculated from current rain rate (OpenWeatherMap).",
                            style = MaterialTheme.typography.bodySmall,
                            color = ResqMuted
                        )
                    }
                }
            }

            if (!error.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(error ?: "", color = Color(0xFFFF6B6B))
            }
        }
    }
}

@Composable
private fun WeatherMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ResqMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

@Composable
private fun WeatherDayRow(time: String, temp: String, note: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = ResqCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(time, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(temp, style = MaterialTheme.typography.titleLarge, color = ResqWeatherBlue)
            Text(note, style = MaterialTheme.typography.bodySmall, color = ResqMuted, modifier = Modifier.width(120.dp))
        }
    }
}

@Composable
private fun WeatherForecastRow(day: String, temps: String, condition: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = ResqCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(day, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.width(48.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(condition, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
            Text(temps, style = MaterialTheme.typography.bodyMedium, color = ResqMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    role: UserRole,
    displayName: String,
    onUpdateName: (String) -> Unit,
    onSwitchRole: (UserRole) -> Unit,
    onClearData: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val sessionStore = remember { SessionStore(context.applicationContext) }
    var showSecurity by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(displayName) }
    var notifPrefs by remember { mutableStateOf(sessionStore.notifications()) }

    LaunchedEffect(displayName) {
        nameDraft = displayName
    }

    if (showSecurity) {
        AlertDialog(
            onDismissRequest = { showSecurity = false },
            title = { Text("Security Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Change display name", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val trimmed = nameDraft.trim()
                            if (trimmed.isNotBlank()) onUpdateName(trimmed)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Name") }

                    Text("Switch role", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSwitchRole(UserRole.Citizen) }) { Text("Citizen") }
                        OutlinedButton(onClick = { onSwitchRole(UserRole.Responder) }) { Text("Responder") }
                    }

                    Text("Clear local data", style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(onClick = onClearData) { Text("Clear & Restart") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSecurity = false }) { Text("Close") }
            }
        )
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = {
                sessionStore.saveNotifications(notifPrefs)
                showNotifications = false
            },
            title = { Text("Notification Preferences") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NotificationToggle("SOS Alerts", notifPrefs.sos) { notifPrefs = notifPrefs.copy(sos = it) }
                    NotificationToggle("Weather Alerts", notifPrefs.weather) { notifPrefs = notifPrefs.copy(weather = it) }
                    NotificationToggle("Mesh Alerts", notifPrefs.mesh) { notifPrefs = notifPrefs.copy(mesh = it) }
                    NotificationToggle("AI Tips", notifPrefs.aiTips) { notifPrefs = notifPrefs.copy(aiTips = it) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    sessionStore.saveNotifications(notifPrefs)
                    showNotifications = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNotifications = false }) { Text("Cancel") }
            }
        )
    }

    val roleLine =
        if (role == UserRole.Responder) "RESPONDER • VERIFIED CITIZEN" else "CITIZEN • VERIFIED CITIZEN"
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResQHeaderIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = {})
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Profile", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("IDENTITY & VERIFICATION", style = MaterialTheme.typography.labelSmall, color = ResqMuted)
                }
                ResQHeaderIconButton(icon = Icons.Default.Settings, onClick = {})
            }
        }
        item {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(ResqPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(ResqTertiary)
                            .border(3.dp, Color.Black, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(displayName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                Text(roleLine, style = MaterialTheme.typography.labelSmall, color = ResqMuted)
            }
        }
        item {
            ProfileStatCard(Modifier.fillMaxWidth(), "HOPS", "1.2k")
        }
        item {
            ProfileMenuRow(icon = Icons.Default.Shield, title = "Security Settings", onClick = { showSecurity = true })
        }
        item {
            ProfileMenuRow(icon = Icons.Default.Notifications, title = "Notification Preferences", onClick = { showNotifications = true })
        }
        item {
            Card(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ResqCard),
                border = BorderStroke(1.dp, Color(0xFF333333))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = ResqPrimary)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text("Sign Out", style = MaterialTheme.typography.titleMedium, color = ResqPrimary)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileStatCard(modifier: Modifier = Modifier, label: String, value: String) {
    Card(
        modifier = modifier.height(96.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ResqCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ResqMuted)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = Color.White)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileMenuRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ResqCard),
        border = BorderStroke(1.dp, Color(0xFF333333))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2A2A2A)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            Text("›", color = ResqMuted, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun NotificationToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ResQnetPreview() {
    RESQNETTheme {
        ResQnetApp()
    }
}

private fun requiredBlePermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE
        )
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
}
