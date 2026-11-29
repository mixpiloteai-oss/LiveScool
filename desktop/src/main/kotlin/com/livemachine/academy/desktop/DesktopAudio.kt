package com.livemachine.academy.desktop

import com.livemachine.academy.data.audio.AudioClip
import com.livemachine.academy.data.audio.UnsupportedAudioException
import com.livemachine.academy.data.audio.WavCodec
import com.livemachine.academy.domain.audio.AudioClipRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.coroutines.coroutineContext

/**
 * Audio sur ordinateur (Java Sound, aucune dépendance) : lecture de fichiers WAV / AIFF / AU et enregistrement
 * au micro, convertis en mono 22 050 Hz 16 bits, limités à [AudioClipRules.MAX_SECONDS] secondes.
 * Rien n'est écrit sur le disque : l'extrait reste en mémoire jusqu'à l'envoi ou l'abandon.
 */
object DesktopAudio {
    private const val RATE = AudioClipRules.SAMPLE_RATE

    suspend fun decode(file: File): AudioClip = withContext(Dispatchers.IO) {
        val source = runCatching { AudioSystem.getAudioInputStream(file) }.getOrElse {
            throw UnsupportedAudioException("Format non lu sur ordinateur : utilise un fichier WAV ou AIFF (exporte-le depuis ta machine ou ton logiciel).")
        }
        val base = source.format
        val pcm = AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.sampleRate, 16, base.channels, base.channels * 2, base.sampleRate, false)
        val stream = if (base.matches(pcm)) source else runCatching { AudioSystem.getAudioInputStream(pcm, source) }.getOrElse {
            throw UnsupportedAudioException("Encodage audio non pris en charge : exporte en WAV PCM 16 bits.")
        }
        val channels = base.channels.coerceAtLeast(1)
        val rate = base.sampleRate.toInt()
        val maxBytes = AudioClipRules.MAX_SECONDS.toLong() * rate * channels * 2
        val out = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        var truncated = false
        stream.use { s ->
            while (true) {
                val n = s.read(buf)
                if (n <= 0) break
                val room = (maxBytes - out.size()).toInt()
                if (n >= room) { out.write(buf, 0, room.coerceAtLeast(0)); truncated = true; break }
                out.write(buf, 0, n)
            }
        }
        val bytes = out.toByteArray()
        val shorts = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val interleaved = FloatArray(shorts.remaining()) { shorts.get(it) / 32768f }
        val mono = WavCodec.downmix(interleaved, channels)
        val samples = WavCodec.toPcm16(WavCodec.resample(mono, rate, RATE))
        AudioClip(samples, RATE, file.name, truncated)
    }

    /** Enregistre au micro jusqu'à [shouldStop] ou [AudioClipRules.MAX_SECONDS] ; [onSecond] reçoit la durée écoulée. */
    suspend fun record(shouldStop: () -> Boolean, onSecond: (Int) -> Unit): AudioClip = withContext(Dispatchers.IO) {
        val format = AudioFormat(RATE.toFloat(), 16, 1, true, false)
        val info = DataLine.Info(TargetDataLine::class.java, format)
        if (!AudioSystem.isLineSupported(info)) throw UnsupportedAudioException("Aucun micro disponible sur cet ordinateur.")
        val line = AudioSystem.getLine(info) as TargetDataLine
        val out = ByteArrayOutputStream()
        val maxBytes = AudioClipRules.MAX_SECONDS * RATE * 2
        try {
            line.open(format)
            line.start()
            val buf = ByteArray(RATE / 5 * 2)
            var lastSecond = -1
            while (coroutineContext.isActive && !shouldStop() && out.size() < maxBytes) {
                val n = line.read(buf, 0, buf.size)
                if (n > 0) out.write(buf, 0, minOf(n, maxBytes - out.size()))
                val sec = out.size() / (RATE * 2)
                if (sec != lastSecond) { lastSecond = sec; onSecond(sec) }
            }
        } finally {
            line.stop()
            line.close()
        }
        val shorts = ByteBuffer.wrap(out.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        AudioClip(ShortArray(shorts.remaining()) { shorts.get(it) }, RATE, "Enregistrement micro", out.size() >= maxBytes)
    }
}
