package com.aboadam.router

import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest

data class RouterOsSnapshot(val identity: Map<String,String>, val resources: Map<String,String>, val leases: List<Map<String,String>>, val arp: List<Map<String,String>>, val interfaces: List<Map<String,String>>)

class RouterOsApi(private val host: String, private val port: Int = 8728, private val timeoutMs: Int = 5000) {
    fun readSnapshot(username: String, password: CharArray): RouterOsSnapshot {
        require(port == 8728) { "Only local RouterOS API TCP port 8728 is supported in this build." }
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            socket.soTimeout = timeoutMs
            val input = socket.getInputStream()
            val output = socket.getOutputStream()
            send(output, listOf("/login", "=name=" + username, "=password=" + String(password)))
            val login = readReply(input)
            val challenge = login.sentences.flatten().firstOrNull { it.startsWith("=ret=") }?.substringAfter("=ret=")
            if (challenge != null) {
                val md = MessageDigest.getInstance("MD5")
                md.update(0.toByte())
                md.update(password.concatToString().toByteArray(Charsets.UTF_8))
                md.update(challenge.hexBytes())
                val response = "00" + md.digest().joinToString("") { "%02x".format(it) }
                send(output, listOf("/login", "=name=" + username, "=response=" + response))
                val legacy = readReply(input)
                if (legacy.trap != null) error(legacy.trap)
            } else if (login.trap != null) error(login.trap)
            val identity = query(input, output, "/system/identity/print", "name").firstOrNull().orEmpty()
            val resources = query(input, output, "/system/resource/print", "version,board-name,architecture-name,cpu-count,cpu-load,total-memory,free-memory,uptime").firstOrNull().orEmpty()
            val leases = query(input, output, "/ip/dhcp-server/lease/print", "address,mac-address,host-name,status,server")
            val arp = query(input, output, "/ip/arp/print", "address,mac-address,interface,complete")
            val interfaces = queryWithWord(input, output, "/interface/print", "name,type,running,rx-byte,tx-byte,rx-packet,tx-packet", "=stats=")
            return RouterOsSnapshot(identity, resources, leases, arp, interfaces)
        } finally {
            password.fill('\u0000')
            runCatching { socket.close() }
        }
    }

    private data class Reply(val sentences: List<List<String>>, val trap: String?)
    private fun query(input: java.io.InputStream, output: java.io.OutputStream, command: String, props: String): List<Map<String,String>> = queryWithWord(input, output, command, props, null)
    private fun queryWithWord(input: java.io.InputStream, output: java.io.OutputStream, command: String, props: String, extraWord: String?): List<Map<String,String>> {
        val words = mutableListOf(command, "=.proplist=" + props)
        if (extraWord != null) words += extraWord
        send(output, words)
        val reply = readReply(input)
        if (reply.trap != null) error(reply.trap)
        return reply.sentences.filter { it.firstOrNull() == "!re" }.map { sentence ->
            sentence.drop(1).mapNotNull { w ->
                if (!w.startsWith("=")) null else {
                    val p = w.indexOf('=', 1)
                    if (p < 0) null else w.substring(1,p) to w.substring(p+1)
                }
            }.toMap()
        }
    }
    private fun readReply(input: java.io.InputStream): Reply {
        val all = mutableListOf<List<String>>()
        while (true) {
            val s = readSentence(input)
            if (s.isEmpty()) continue
            all += s
            when (s[0]) {
                "!done" -> return Reply(all, null)
                "!fatal" -> error(s.joinToString(" "))
                "!trap" -> {
                    val message = s.firstOrNull { it.startsWith("=message=") }?.substringAfter("=message=") ?: "RouterOS rejected the command."
                    while (true) { val next = readSentence(input); if (next.isNotEmpty()) all += next; if (next.firstOrNull() == "!done") break }
                    return Reply(all, message)
                }
            }
        }
    }
    private fun readSentence(input: java.io.InputStream): List<String> {
        val words = mutableListOf<String>()
        while (true) {
            val n = readLength(input)
            if (n == 0) break
            val b = ByteArray(n); var offset = 0
            while (offset < n) { val got = input.read(b, offset, n-offset); if (got < 0) error("Router closed the connection."); offset += got }
            words += b.toString(Charsets.UTF_8)
        }
        return words
    }
    private fun send(out: java.io.OutputStream, words: List<String>) {
        words.forEach { val b = it.toByteArray(Charsets.UTF_8); writeLength(out,b.size); out.write(b) }
        out.write(0); out.flush()
    }
    private fun readLength(input: java.io.InputStream): Int {
        val a = input.read(); if (a < 0) error("Router closed the connection.")
        fun b(): Int { val v=input.read(); if(v<0) error("Unexpected end of API response."); return v }
        return when {
            a and 0x80 == 0 -> a
            a and 0xC0 == 0x80 -> ((a and 0x3f) shl 8) or b()
            a and 0xE0 == 0xC0 -> ((a and 0x1f) shl 16) or (b() shl 8) or b()
            a and 0xF0 == 0xE0 -> ((a and 0x0f) shl 24) or (b() shl 16) or (b() shl 8) or b()
            a == 0xF0 -> (b() shl 24) or (b() shl 16) or (b() shl 8) or b()
            else -> error("Unsupported RouterOS length encoding.")
        }
    }
    private fun writeLength(out: java.io.OutputStream, n: Int) {
        when {
            n < 0x80 -> out.write(n)
            n < 0x4000 -> { out.write((n shr 8) or 0x80); out.write(n and 255) }
            n < 0x200000 -> { out.write((n shr 16) or 0xC0); out.write((n shr 8) and 255); out.write(n and 255) }
            n < 0x10000000 -> { out.write((n shr 24) or 0xE0); out.write((n shr 16) and 255); out.write((n shr 8) and 255); out.write(n and 255) }
            else -> { out.write(0xF0); out.write((n shr 24) and 255); out.write((n shr 16) and 255); out.write((n shr 8) and 255); out.write(n and 255) }
        }
    }
    private fun String.hexBytes(): ByteArray {
        require(length % 2 == 0 && all { it in "0123456789abcdefABCDEF" })
        return chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}
