package com.podplay.app.data.ytmusic

import com.podplay.app.data.awaitResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.runInterruptible
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response

internal class YouTubeAudioExtractor(client: OkHttpClient) {
    init {
        NewPipe.init(object : Downloader() {
            override fun execute(request: Request): Response {
                val builder = okhttp3.Request.Builder().url(request.url())
                    .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
                request.headers().forEach { (name, values) ->
                    values.forEach { builder.addHeader(name, it) }
                }
                return runBlocking {
                    client.newCall(builder.build()).awaitResult { result ->
                        Response(result.code, result.message, result.headers.toMultimap(),
                            result.body?.string().orEmpty(), result.request.url.toString())
                    }
                }
            }
        })
    }

    suspend fun resolve(id: String, preferAac: Boolean): ResolvedStream? = runInterruptible(Dispatchers.IO) {
        if (!Regex("[A-Za-z0-9_-]{11}").matches(id)) return@runInterruptible null
        val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$id")
        extractor.fetchPage()
        val stream = extractor.audioStreams.filter { it.isUrl }
            .maxByOrNull { it.averageBitrate.toLong() + if (preferAac && it.format?.mimeType == "audio/mp4") 1000000000L else 0L } ?: return@runInterruptible null
        ResolvedStream(stream.content, stream.format?.mimeType.orEmpty(),
            stream.averageBitrate * 1000L, extractor.length * 1000L)
    }
}
