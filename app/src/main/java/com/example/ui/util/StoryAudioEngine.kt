package com.example.ui.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class StoryTrackOption(
    val id: String,
    val titleRes: Int? = null,
    val customTitle: String? = null,
    val uriString: String,
    val isDeviceImport: Boolean = false
)

object StoryAudioEngine {

    private const val SAMPLE_RATE = 22050

    suspend fun ensureBuiltInTracks(context: Context): List<File> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "story_audio").apply { mkdirs() }
        val specs = listOf(
            "flute_serene.wav" to doubleArrayOf(523.25, 587.33, 659.25, 783.99, 659.25, 587.33, 523.25, 440.0),
            "golden_acoustic.wav" to doubleArrayOf(329.63, 440.0, 493.88, 523.25, 659.25, 523.25, 493.88, 440.0),
            "chill_lofi.wav" to doubleArrayOf(261.63, 329.63, 392.0, 493.88, 440.0, 392.0, 329.63, 293.66),
            "festive_joy.wav" to doubleArrayOf(392.0, 493.88, 587.33, 783.99, 659.25, 587.33, 493.88, 587.33)
        )

        specs.mapIndexed { idx, (fileName, notes) ->
            val file = File(dir, fileName)
            if (!file.exists() || file.length() < 1024L) {
                writeSynthesizedWav(file, notes, warmHarmonic = idx % 2 == 0)
            }
            file
        }
    }

    suspend fun importDeviceAudio(context: Context, uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "story_audio").apply { mkdirs() }
            val name = resolveAudioName(context, uri) ?: "My Song"
            val cleanTitle = name.substringBeforeLast('.').ifBlank { "My Song" }
            val ext = name.substringAfterLast('.', "mp3").take(6).ifBlank { "mp3" }
            val destFile = File(dir, "song_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { out ->
                    input.copyTo(out)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) {
                cleanTitle to Uri.fromFile(destFile).toString()
            } else {
                destFile.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveAudioName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun writeSynthesizedWav(file: File, notes: DoubleArray, warmHarmonic: Boolean) {
        val noteDurationSec = 0.65
        val samplesPerNote = (SAMPLE_RATE * noteDurationSec).toInt()
        val totalSamples = samplesPerNote * notes.size
        val pcmData = ByteArrayOutputStream(totalSamples * 2)

        for (nIdx in notes.indices) {
            val freq = notes[nIdx]
            val bassFreq = freq * 0.5
            for (i in 0 until samplesPerNote) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.04).coerceAtMost(1.0)
                val decay = exp(-2.4 * t)
                val env = attack * decay

                val fundamental = sin(2.0 * PI * freq * t)
                val harmonic = if (warmHarmonic) {
                    0.28 * sin(2.0 * PI * (freq * 2.0) * t) + 0.22 * sin(2.0 * PI * bassFreq * t)
                } else {
                    0.35 * sin(2.0 * PI * bassFreq * t) + 0.14 * sin(2.0 * PI * (freq * 1.5) * t)
                }

                val sampleFloat = (0.34 * env * (fundamental + harmonic)).coerceIn(-0.95, 0.95)
                val sampleShort = (sampleFloat * Short.MAX_VALUE).toInt().toShort()
                pcmData.write(sampleShort.toInt() and 0xFF)
                pcmData.write((sampleShort.toInt() shr 8) and 0xFF)
            }
        }

        val rawAudio = pcmData.toByteArray()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + rawAudio.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray())
            putInt(rawAudio.size)
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(rawAudio)
        }
    }
}
