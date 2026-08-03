package com.genspark.androidbuilder.core.network

import com.genspark.androidbuilder.domain.model.ProgressEvent
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralizes the latest progress event for any transfer in-flight.
 *
 * Backed by a SharedFlow with a replay buffer of one so the latest event is
 * always observable to the UI right after it subscribes.
 */
@Singleton
class ProgressBus @Inject constructor() {

    private val _events = MutableSharedFlow<ProgressEvent>(
        replay = 1,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<ProgressEvent> = _events.asSharedFlow()

    private var lastIsUpload: Boolean = false

    fun update(transferred: Long, total: Long, upload: Boolean) {
        if (upload != lastIsUpload) {
            lastIsUpload = upload
            // Reset baseline so download progress doesn't blend into upload.
            val reset = ProgressEvent(0, total.coerceAtLeast(1L))
            _events.tryEmit(reset)
        }
        _events.tryEmit(ProgressEvent(transferred, total))
    }
}
