
package com.example.digitaldiary.utils

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorder {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var stoppedByLimit = false

    fun startRecording(
        context: Context,
        onMaxDurationReached: () -> Unit
    ) {
        val file = File(
            context.cacheDir,
            "diary_recording.m4a"
        )

        outputFile = file
        stoppedByLimit = false

        val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        newRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(48000)
            setAudioSamplingRate(22050)
            setOutputFile(file.absolutePath)

            setMaxDuration(30_000)

            setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    stoppedByLimit = true
                    onMaxDurationReached()
                }
            }

            prepare()
            start()
        }

        recorder = newRecorder
    }

    fun stopRecording(): ByteArray? {
        val currentRecorder = recorder ?: return null

        try {
            if (!stoppedByLimit) {
                currentRecorder.stop()
            }
        } catch (e: RuntimeException) {
            currentRecorder.release()
            recorder = null
            outputFile?.delete()
            return null
        }

        currentRecorder.release()
        recorder = null

        val bytes = outputFile?.takeIf { it.exists() }?.readBytes()

        outputFile?.delete()
        outputFile = null

        return bytes
    }

    fun isRecording(): Boolean {
        return recorder != null
    }

    fun release() {
        recorder?.let {
            try {
                it.stop()
            } catch (_: RuntimeException) {
            }

            it.release()
        }

        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}
