package com.podplay.app.player

import android.content.Context
import android.net.*
import androidx.media3.common.MediaItem
import com.podplay.app.PodPlayApp
import com.podplay.app.data.ytmusic.ResolvedStream
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.Response.Status
import kotlinx.coroutines.*
import okhttp3.Request
import java.io.InputStream
import java.net.Inet4Address
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal const val STREAM_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private fun wifi(context: Context): String {
    val manager = context.getSystemService(ConnectivityManager::class.java)!!
    val network = manager.activeNetwork ?: error("NO_WIFI")
    check(manager.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) { "NO_WIFI" }
    return manager.getLinkProperties(network)?.linkAddresses?.map { it.address }
        ?.filterIsInstance<Inet4Address>()?.firstOrNull()?.hostAddress ?: error("NO_IPV4")
}

/** Only URLs issued for this session can read an item. Never accept a caller-supplied upstream. */
internal class CastStreamProxy(private val app: PodPlayApp, private val ip: String = wifi(app)) : NanoHTTPD(ip, 0) {
    private val token = UUID.randomUUID().toString()
    private val sources = ConcurrentHashMap<String, ResolvedStream>()
    private val client = app.innerTubeClient.okHttpClient.newBuilder().build()
    private val calls = ConcurrentHashMap.newKeySet<okhttp3.Call>()

    suspend fun register(item: MediaItem): MediaItem {
        val id = item.mediaId
        val local = Uri.parse(id)
        val source = if (local.scheme == "content" && local.authority == "media") {
            val mime = app.contentResolver.getType(local)?.takeIf { it.startsWith("audio/") } ?: error("LOCAL_FORMAT")
            ResolvedStream(id, mime, 0, 0)
        } else requireNotNull(app.repository.resolveStreamUrl(id, preferAac = true)) { "NO_STREAM" }
        val type = source.mimeType.substringBefore(';').ifBlank { "audio/mp4" }
        sources[id] = source.copy(mimeType = type)
        return item.buildUpon().setUri("http://$ip:$listeningPort/s/${Uri.encode(id)}?key=$token")
            .setMimeType(type).build()
    }

    override fun serve(session: IHTTPSession): Response {
        val source = sources[session.uri.removePrefix("/s/")]
        if (session.parameters["key"]?.firstOrNull() != token || source == null || !session.uri.startsWith("/s/"))
            return newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "")
        val result = try {
            when (session.method) {
                Method.OPTIONS -> newFixedLengthResponse("")
                Method.GET, Method.HEAD -> stream(source, session.headers["range"])
                else -> newFixedLengthResponse(Status.METHOD_NOT_ALLOWED, "text/plain", "")
            }
        } catch (e: Exception) {
            android.util.Log.e("PodCast", "Proxy failure ${e.javaClass.simpleName}")
            newFixedLengthResponse(Status.INTERNAL_ERROR, "text/plain", "")
        }
        result.addHeader("Access-Control-Allow-Origin", "*")
        result.addHeader("Access-Control-Allow-Headers", "Range")
        result.addHeader("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
        result.addHeader("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges")
        result.addHeader("Accept-Ranges", "bytes")
        android.util.Log.d("PodCast", "Proxy HTTP ${result.status.requestStatus}")
        return result
    }

    private fun stream(source: ResolvedStream, range: String?): Response {
        if (source.streamUrl.startsWith("content:")) {
            val uri = Uri.parse(source.streamUrl)
            val file = requireNotNull(app.contentResolver.openAssetFileDescriptor(uri, "r"))
            val length = file.length
            return ranged(file.createInputStream(), length, range, source.mimeType)
        }
        require(source.streamUrl.startsWith("https://"))
        val request = Request.Builder().url(source.streamUrl).header("User-Agent", STREAM_AGENT)
            .header("Accept-Encoding", "identity")
        if (range != null) request.header("Range", range)
        val call = client.newCall(request.build())
        calls.add(call)
        val upstream = try { call.execute() } catch (e: Exception) { calls.remove(call); throw e }
        val body = requireNotNull(upstream.body)
        val input = object : java.io.FilterInputStream(body.byteStream()) {
            override fun close() { calls.remove(call); upstream.close() }
        }
        if (!upstream.isSuccessful) {
            input.close()
            return newFixedLengthResponse(Status.lookup(upstream.code) ?: Status.INTERNAL_ERROR, "text/plain", "")
        }
        if (upstream.code == 200) return ranged(input, body.contentLength(), range, source.mimeType)
        val response = if (body.contentLength() < 0) newChunkedResponse(Status.PARTIAL_CONTENT, source.mimeType, input)
            else newFixedLengthResponse(Status.PARTIAL_CONTENT, source.mimeType, input, body.contentLength())
        upstream.header("Content-Range")?.let { response.addHeader("Content-Range", it) }
        return response
    }

    private fun ranged(input: InputStream, size: Long, range: String?, mime: String): Response {
        if (size < 0) return newChunkedResponse(Status.OK, mime, input)
        if (range == null) return newFixedLengthResponse(Status.OK, mime, input, size)
        val bounds = parseRange(range, size)
        if (bounds == null) {
            input.close()
            return newFixedLengthResponse(Status.RANGE_NOT_SATISFIABLE, "text/plain", "").apply {
                addHeader("Content-Range", "bytes */$size")
            }
        }
        var remaining = bounds.first
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped <= 0) { input.close(); throw java.io.EOFException() }
            remaining -= skipped
        }
        return newFixedLengthResponse(Status.PARTIAL_CONTENT, mime, input, bounds.last - bounds.first + 1).apply {
            addHeader("Content-Range", "bytes ${bounds.first}-${bounds.last}/$size")
        }
    }

    fun shutdown() {
        calls.forEach { it.cancel() }
        sources.clear()
        stop()
    }
}

internal fun parseRange(range: String, size: Long): LongRange? {
    val match = Regex("bytes=([0-9]*)-([0-9]*)").matchEntire(range) ?: return null
    val (left, right) = match.destructured
    val start = if (left.isEmpty()) (size - (right.toLongOrNull() ?: return null)).coerceAtLeast(0)
        else left.toLongOrNull() ?: return null
    val end = if (left.isEmpty() || right.isEmpty()) size - 1 else minOf(right.toLongOrNull() ?: return null, size - 1)
    return (start..end).takeIf { start <= end }
}
