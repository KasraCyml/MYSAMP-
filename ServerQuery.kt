package com.example.samplauncher

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset

data class ServerInfo(
    val hostname: String, val mode: String,
    val players: Int, val maxPlayers: Int, val locked: Boolean
)

/** SA-MP query protocol, opcode 'i'. Call from a background thread. */
fun queryServer(host: String, port: Int): ServerInfo {
    val address = InetAddress.getAllByName(host).first { it is Inet4Address }
    val request = "SAMP".toByteArray() + address.address +
        byteArrayOf(port.toByte(), (port shr 8).toByte(), 'i'.code.toByte())

    DatagramSocket().use { socket ->
        socket.soTimeout = 3000
        socket.connect(address, port)
        socket.send(DatagramPacket(request, request.size))
        val reply = DatagramPacket(ByteArray(2048), 2048)
        socket.receive(reply)

        val buf = ByteBuffer.wrap(reply.data, 0, reply.length).order(ByteOrder.LITTLE_ENDIAN)
        buf.position(11) // echoed header
        val locked = buf.get().toInt() != 0
        val players = buf.short.toInt() and 0xFFFF
        val max = buf.short.toInt() and 0xFFFF
        fun text(): String {
            val length = buf.int
            require(length in 0..buf.remaining())
            val bytes = ByteArray(length).also { buf.get(it) }
            return String(bytes, Charset.forName("windows-1256")) // Persian server names
        }
        return ServerInfo(text(), text(), players, max, locked)
    }
}
