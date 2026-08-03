package com.genspark.androidbuilder.core.network

import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.Source
import okio.buffer

/**
 * Wraps request bodies to count emitted bytes and response bodies to count
 * received bytes. The ProgressBus exposes the latest event for the most
 * recently started transfer so the UI can render a single progress bar.
 */
class ProgressInterceptor(
    private val bus: ProgressBus,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val request = if (original.body is ProgressRequestBody) {
            original
        } else {
            original.newBuilder()
                .method(original.method, original.body?.let { ProgressRequestBody(it, bus) })
                .build()
        }
        val response = chain.proceed(request)
        return response.newBuilder()
            .body(response.body?.let { ProgressResponseBody(it, bus) })
            .build()
    }
}

class ProgressRequestBody(
    private val delegate: RequestBody,
    private val bus: ProgressBus,
) : RequestBody() {
    override fun contentType(): MediaType? = delegate.contentType()
    override fun contentLength(): Long = delegate.contentLength()
    override fun writeTo(sink: BufferedSink) {
        val countingSink = CountingSink(sink, delegate.contentLength(), bus, upload = true)
        val buffered = countingSink.buffer()
        delegate.writeTo(buffered)
        buffered.flush()
    }
}

class ProgressResponseBody(
    private val delegate: ResponseBody,
    private val bus: ProgressBus,
) : ResponseBody() {
    override fun contentType(): MediaType? = delegate.contentType()
    override fun contentLength(): Long = delegate.contentLength()
    override fun source(): BufferedSource {
        return object : ForwardingSource(delegate.source()) {
            override fun read(sink: Buffer, byteCount: Long): Long {
                val bytes = super.read(sink, byteCount)
                bus.update(transferred = sink.size, total = delegate.contentLength(), upload = false)
                return bytes
            }
        }.buffer()
    }
}

private class CountingSink(
    private val delegate: okio.Sink,
    private val total: Long,
    private val bus: ProgressBus,
    private val upload: Boolean,
) : okio.Sink by delegate {
    private var written: Long = 0
    override fun write(source: Buffer, byteCount: Long) {
        super.write(source, byteCount)
        written += byteCount
        bus.update(transferred = written, total = total, upload = upload)
    }
}
