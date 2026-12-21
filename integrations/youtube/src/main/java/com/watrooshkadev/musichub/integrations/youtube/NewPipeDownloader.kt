package com.watrooshkadev.musichub.integrations.youtube

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request as ExtractorRequest
import org.schabi.newpipe.extractor.downloader.Response as ExtractorResponse
import java.io.IOException
import java.util.concurrent.TimeUnit

internal class NewPipeDownloader : Downloader() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Throws(IOException::class)
    override fun execute(request: ExtractorRequest): ExtractorResponse {
        val builder = okhttp3.Request.Builder().url(request.url())

        request.headers()?.forEach { (name, values) ->
            values.forEach { value -> builder.addHeader(name, value) }
        }

        val method = request.httpMethod().uppercase()
        val payload = request.dataToSend()
        val body = when (method) {
            "GET", "HEAD" -> null
            else -> (payload ?: ByteArray(0)).toRequestBody(null)
        }

        val httpRequest = builder.method(method, body).build()

        client.newCall(httpRequest).execute().use { response ->
            val responseHeaders = response.headers.names().associateWith { name ->
                response.headers.values(name)
            }

            return ExtractorResponse(
                response.code,
                response.message,
                responseHeaders,
                response.body?.string().orEmpty(),
                response.request.url.toString()
            )
        }
    }
}
