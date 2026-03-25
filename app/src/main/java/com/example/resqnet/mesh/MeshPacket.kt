package com.example.resqnet.mesh

import org.json.JSONObject
import java.util.UUID

data class MeshPacket(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val senderId: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val ttl: Int = 3,
    val hops: Int = 0,
    val payload: String
) {
    fun toJsonBytes(): ByteArray {
        val json = JSONObject()
            .put("id", id)
            .put("type", type)
            .put("senderId", senderId)
            .put("timestampMs", timestampMs)
            .put("ttl", ttl)
            .put("hops", hops)
            .put("payload", payload)
        return json.toString().toByteArray(Charsets.UTF_8)
    }

    companion object {
        fun fromBytes(bytes: ByteArray): MeshPacket? {
            return runCatching {
                val json = JSONObject(bytes.toString(Charsets.UTF_8))
                MeshPacket(
                    id = json.getString("id"),
                    type = json.getString("type"),
                    senderId = json.getString("senderId"),
                    timestampMs = json.getLong("timestampMs"),
                    ttl = json.getInt("ttl"),
                    hops = json.getInt("hops"),
                    payload = json.getString("payload")
                )
            }.getOrNull()
        }
    }
}

