package com.loyltworks.cricketgame.feedback

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Saves samples as a WAV file, because SoundPool can only load files. */
object WavWriter {
    private const val HEADER_SIZE = 44
    private const val BYTES_PER_SAMPLE = 2

    fun write(samples: ShortArray, sampleRate: Int, file: File) {
        val dataSize = samples.size * BYTES_PER_SAMPLE
        val buffer = ByteBuffer.allocate(HEADER_SIZE + dataSize)
        buffer.order(ByteOrder.LITTLE_ENDIAN)

        // File header.
        buffer.put("RIFF".toByteArray())
        buffer.putInt(HEADER_SIZE - 8 + dataSize)
        buffer.put("WAVE".toByteArray())

        // Audio format.
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)                              // size of this block
        buffer.putShort(1)                             // 1 = uncompressed
        buffer.putShort(1)                             // 1 = mono
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * BYTES_PER_SAMPLE)   // bytes per second
        buffer.putShort(BYTES_PER_SAMPLE.toShort())
        buffer.putShort(16)                            // bits per sample

        // The sound itself.
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        for (sample in samples) {
            buffer.putShort(sample)
        }

        file.writeBytes(buffer.array())
    }
}
