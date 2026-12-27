package com.nelocut.app.data

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import java.io.File

/**
 * 100% offline Voiceover microphone recorder saving AAC/M4A files in app-private storage.
 */
class VoiceoverRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    var isRecording: Boolean = false
        private set

    fun start(): File? {
        stopAndRelease(deleteFile = true)
        return runCatching {
            val dir = File(context.filesDir, "voiceovers").apply { mkdirs() }
            val file = File(dir, "vo_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            isRecording = true
            file
        }.onFailure {
            stopAndRelease(deleteFile = true)
        }.getOrNull()
    }

    fun stop(): Uri? {
        val file = outputFile
        return if (isRecording && file != null) {
            val ok = runCatching {
                recorder?.stop()
                true
            }.getOrDefault(false)
            runCatching { recorder?.release() }
            recorder = null
            isRecording = false
            if (ok && file.exists() && file.length() > 0L) {
                Uri.fromFile(file)
            } else {
                runCatching { file.delete() }
                null
            }
        } else {
            stopAndRelease(deleteFile = true)
            null
        }
    }

    fun cancel() {
        stopAndRelease(deleteFile = true)
    }

    fun maxAmplitudeNormalized(): Float {
        if (!isRecording) return 0f
        return runCatching {
            ((recorder?.maxAmplitude ?: 0) / 32767f).coerceIn(0f, 1f)
        }.getOrDefault(0f)
    }

    private fun stopAndRelease(deleteFile: Boolean) {
        runCatching {
            if (isRecording) recorder?.stop()
        }
        runCatching { recorder?.release() }
        recorder = null
        isRecording = false
        if (deleteFile) {
            runCatching { outputFile?.delete() }
        }
        outputFile = null
    }
}
