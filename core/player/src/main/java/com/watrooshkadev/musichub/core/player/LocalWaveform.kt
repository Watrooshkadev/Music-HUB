package com.watrooshkadev.musichub.core.player

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.seconds

/** Decode local MediaStore audio ahead of the playhead, only while the full player is open. */
suspend fun TrackWaveform.analyzeLocal(context: Context) {
    if (scanned || durationMs <= 0 || !id.startsWith("local:content://media/")) return
    val uri = Uri.parse(id.removePrefix("local:"))
    if (uri.authority != MediaStore.AUTHORITY) return
    withContext(Dispatchers.IO) {
        try {
            // Bound CPU use for long recordings or a stalled decoder.
            withTimeoutOrNull(20.seconds) {
                val source = MediaExtractor()
                try {
                    source.setDataSource(context, uri, null)
                    val index = (0 until source.trackCount).firstOrNull {
                        source.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                    } ?: return@withTimeoutOrNull
                    source.selectTrack(index)
                    val format = source.getTrackFormat(index)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withTimeoutOrNull
                    format.setInteger(MediaFormat.KEY_PRIORITY, 1)
                    val codec = MediaCodec.createDecoderByType(mime)
                    try {
                        codec.configure(format, null, null, 0)
                        codec.start()
                        decodeLevels(source, codec)
                    } finally {
                        codec.release()
                    }
                } finally {
                    source.release()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // Playback can still provide samples if the local decoder is unavailable.
            Log.d("MusicHubWaveform", "Local waveform unavailable", error)
        }
    }
}

private suspend fun TrackWaveform.decodeLevels(source: MediaExtractor, codec: MediaCodec) {
    val info = MediaCodec.BufferInfo()
    var inputDone = false
    while (true) {
        coroutineContext.ensureActive()
        if (!inputDone) {
            val input = codec.dequeueInputBuffer(5_000)
            if (input >= 0) {
                val data = codec.getInputBuffer(input) ?: return
                val size = source.readSampleData(data, 0)
                if (size < 0) {
                    codec.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    inputDone = true
                } else {
                    codec.queueInputBuffer(input, 0, size, source.sampleTime, 0)
                    source.advance()
                }
            }
        }
        val output = codec.dequeueOutputBuffer(info, 5_000)
        if (output == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            val format = codec.outputFormat
            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                format.getInteger(MediaFormat.KEY_PCM_ENCODING) != AudioFormat.ENCODING_PCM_16BIT) return
        } else if (output >= 0) {
            try {
                if (info.size > 0) {
                    val pcm = codec.getOutputBuffer(output) ?: return
                    record(info.presentationTimeUs / 1000L, pcm.order(ByteOrder.LITTLE_ENDIAN))
                }
            } finally {
                codec.releaseOutputBuffer(output, false)
            }
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                scanned = true
                return
            }
        }
    }
}
