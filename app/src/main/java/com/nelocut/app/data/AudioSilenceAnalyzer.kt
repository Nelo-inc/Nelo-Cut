package com.nelocut.app.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.nelocut.app.model.TimeRangeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.log10
import kotlin.math.sqrt

data class AudioEnergyWindow(
    val startMs: Long,
    val endMs: Long,
    val rmsDb: Float
)

data class AudioAnalysisResult(
    val windows: List<AudioEnergyWindow>,
    val durationMs: Long,
    val hasAudioTrack: Boolean
)

data class SilenceDetectionResult(
    val silenceSegments: List<TimeRangeMs>,
    val keepSegments: List<TimeRangeMs>,
    val removedDurationMs: Long
)

/**
 * 100% offline audio silence analyzer using native Android MediaExtractor + MediaCodec.
 * Decodes audio track to 16-bit PCM and computes RMS energy (dBFS) over 50 ms windows.
 */
object AudioSilenceAnalyzer {

    const val WINDOW_MS = 50L
    private const val SILENCE_FLOOR_DB = -90f
    private const val CODEC_TIMEOUT_US = 10_000L
    private const val PCM_MAX_AMPLITUDE = 32768.0
    private const val EDGE_PADDING_MS = 60L

    suspend fun analyzeAudioEnergy(
        context: Context,
        uriString: String,
        onProgress: (Float) -> Unit = {}
    ): AudioAnalysisResult = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val windows = mutableListOf<AudioEnergyWindow>()

        try {
            extractor.setDataSource(context, Uri.parse(uriString), null)
            val audioTrackIndex = findAudioTrackIndex(extractor)
            if (audioTrackIndex < 0) {
                return@withContext AudioAnalysisResult(
                    windows = emptyList(),
                    durationMs = 0L,
                    hasAudioTrack = false
                )
            }

            extractor.selectTrack(audioTrackIndex)
            val format = extractor.getTrackFormat(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: return@withContext AudioAnalysisResult(emptyList(), 0L, false)

            var sampleRate = format.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44_100)
            var channelCount = format.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 1)
            val durationUs = format.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
            val durationMs = (durationUs / 1000L).coerceAtLeast(0L)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var isInputEos = false
            var isOutputEos = false

            var windowSampleCount = computeWindowSampleCount(sampleRate, channelCount)
            var sumSquares = 0.0
            var collectedSamples = 0
            var currentWindowIndex = 0L

            while (!isOutputEos) {
                coroutineContext.ensureActive()

                if (!isInputEos) {
                    val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        if (inputBuffer != null) {
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                isInputEos = true
                            } else {
                                val presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    sampleSize,
                                    presentationTimeUs,
                                    0
                                )
                                if (durationUs > 0L) {
                                    onProgress((presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 0.99f))
                                }
                                extractor.advance()
                            }
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = codec.outputFormat
                        sampleRate = outFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        channelCount = outFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                        windowSampleCount = computeWindowSampleCount(sampleRate, channelCount)
                    }

                    outputIndex >= 0 -> {
                        val outputBuffer = codec.getOutputBuffer(outputIndex)
                        if (outputBuffer != null && bufferInfo.size > 0) {
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuffer = outputBuffer.slice()
                                .order(ByteOrder.LITTLE_ENDIAN)
                                .asShortBuffer()

                            while (shortBuffer.hasRemaining()) {
                                val normalized = shortBuffer.get().toDouble() / PCM_MAX_AMPLITUDE
                                sumSquares += normalized * normalized
                                collectedSamples++

                                if (collectedSamples >= windowSampleCount) {
                                    val rmsDb = computeRmsDb(sumSquares, collectedSamples)
                                    val startMs = currentWindowIndex * WINDOW_MS
                                    windows.add(
                                        AudioEnergyWindow(
                                            startMs = startMs,
                                            endMs = startMs + WINDOW_MS,
                                            rmsDb = rmsDb
                                        )
                                    )
                                    currentWindowIndex++
                                    sumSquares = 0.0
                                    collectedSamples = 0
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            isOutputEos = true
                        }
                    }
                }
            }

            // Flush final partial window
            if (collectedSamples > 0) {
                val rmsDb = computeRmsDb(sumSquares, collectedSamples)
                val startMs = currentWindowIndex * WINDOW_MS
                val endMs = if (durationMs > startMs) durationMs else startMs + WINDOW_MS
                windows.add(AudioEnergyWindow(startMs, endMs, rmsDb))
            }

            onProgress(1f)
            val totalDurationMs = if (durationMs > 0L) durationMs else (windows.lastOrNull()?.endMs ?: 0L)
            AudioAnalysisResult(
                windows = windows,
                durationMs = totalDurationMs,
                hasAudioTrack = true
            )
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Instantly detects silence pauses and corresponding voice keep-segments
     * from previously decoded 50 ms RMS windows whenever user drags sliders.
     */
    fun detectSilences(
        windows: List<AudioEnergyWindow>,
        durationMs: Long,
        thresholdDb: Float,
        minPauseSec: Float,
        trimStartMs: Long = 0L,
        trimEndMs: Long = durationMs
    ): SilenceDetectionResult {
        val safeEnd = trimEndMs.coerceAtLeast(trimStartMs)
        if (windows.isEmpty() || safeEnd <= trimStartMs) {
            return SilenceDetectionResult(
                silenceSegments = emptyList(),
                keepSegments = if (safeEnd > trimStartMs) listOf(TimeRangeMs(trimStartMs, safeEnd)) else emptyList(),
                removedDurationMs = 0L
            )
        }

        val minPauseMs = (minPauseSec * 1000f).toLong().coerceAtLeast(150L)
        val rawSilences = mutableListOf<TimeRangeMs>()

        var silenceStart: Long? = null
        var lastWindowEnd = trimStartMs

        for (window in windows) {
            if (window.endMs <= trimStartMs || window.startMs >= safeEnd) continue
            val clampedStart = window.startMs.coerceAtLeast(trimStartMs)
            val clampedEnd = window.endMs.coerceAtMost(safeEnd)
            lastWindowEnd = clampedEnd

            val isSilent = window.rmsDb < thresholdDb
            if (isSilent) {
                if (silenceStart == null) silenceStart = clampedStart
            } else {
                val activeStart = silenceStart
                if (activeStart != null) {
                    if (clampedStart - activeStart >= minPauseMs) {
                        val paddedStart = (activeStart + EDGE_PADDING_MS).coerceAtMost(clampedStart)
                        val paddedEnd = (clampedStart - EDGE_PADDING_MS).coerceAtLeast(paddedStart)
                        if (paddedEnd - paddedStart >= minPauseMs - (EDGE_PADDING_MS * 2L)) {
                            rawSilences.add(TimeRangeMs(paddedStart, paddedEnd))
                        } else {
                            rawSilences.add(TimeRangeMs(activeStart, clampedStart))
                        }
                    }
                    silenceStart = null
                }
            }
        }

        val trailingStart = silenceStart
        if (trailingStart != null && lastWindowEnd - trailingStart >= minPauseMs) {
            rawSilences.add(TimeRangeMs(trailingStart, safeEnd))
        }

        // Merge any adjacent silence ranges cleanly
        val mergedSilences = mutableListOf<TimeRangeMs>()
        for (seg in rawSilences.sortedBy { it.startMs }) {
            val prev = mergedSilences.lastOrNull()
            if (prev != null && seg.startMs <= prev.endMs + 40L) {
                mergedSilences[mergedSilences.lastIndex] = TimeRangeMs(prev.startMs, maxOf(prev.endMs, seg.endMs))
            } else if (seg.durationMs >= 100L) {
                mergedSilences.add(seg)
            }
        }

        // Derive complementary speech keep-segments
        val keepSegments = mutableListOf<TimeRangeMs>()
        var cursor = trimStartMs
        for (silence in mergedSilences) {
            if (silence.startMs > cursor) {
                keepSegments.add(TimeRangeMs(cursor, silence.startMs))
            }
            cursor = silence.endMs.coerceAtLeast(cursor)
        }
        if (cursor < safeEnd) {
            keepSegments.add(TimeRangeMs(cursor, safeEnd))
        }

        val removedMs = mergedSilences.sumOf { it.durationMs }
        return SilenceDetectionResult(
            silenceSegments = mergedSilences,
            keepSegments = keepSegments.ifEmpty { listOf(TimeRangeMs(trimStartMs, safeEnd)) },
            removedDurationMs = removedMs
        )
    }

    private fun computeWindowSampleCount(sampleRate: Int, channelCount: Int): Int {
        val framesPerWindow = (sampleRate * WINDOW_MS / 1000L).toInt().coerceAtLeast(1)
        return (framesPerWindow * channelCount.coerceAtLeast(1)).coerceAtLeast(1)
    }

    private fun computeRmsDb(sumSquares: Double, count: Int): Float {
        if (count <= 0) return SILENCE_FLOOR_DB
        val rms = sqrt((sumSquares / count.toDouble()).coerceAtLeast(1e-12))
        val db = (20.0 * log10(rms)).toFloat()
        return db.coerceIn(SILENCE_FLOOR_DB, 0f)
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith("audio/")) {
                return i
            }
        }
        return -1
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, defaultValue: Int): Int {
        return if (containsKey(key)) getInteger(key) else defaultValue
    }

    private fun MediaFormat.getLongOrDefault(key: String, defaultValue: Long): Long {
        return if (containsKey(key)) getLong(key) else defaultValue
    }
}
