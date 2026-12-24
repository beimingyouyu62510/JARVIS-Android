package dev.jarvis.android

import java.io.IOException
import java.io.Reader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RootOutputCaptureTest {
    @Test fun ordinaryReaderFailurePreservesPartialOutputAndMarksItIncomplete() {
        val capture = RootOutputCapture(128)
        val reader = object : Reader() {
            private var delivered = false
            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                if (!delivered) {
                    delivered = true
                    "partial output".toCharArray().copyInto(buffer, offset)
                    return "partial output".length
                }
                throw IOException("simulated stream failure")
            }
            override fun close() = Unit
        }

        capture.read(reader)

        assertEquals("partial output", capture.output())
        assertTrue(capture.isIncomplete())
        assertTrue(capture.failure() is IOException)
    }

    @Test fun fatalReaderErrorIsRememberedAndRethrownToCommandThread() {
        val capture = RootOutputCapture(128)
        val fatal = AssertionError("simulated fatal reader error")
        val reader = object : Reader() {
            override fun read(buffer: CharArray, offset: Int, length: Int): Int = throw fatal
            override fun close() = Unit
        }

        assertThrows(AssertionError::class.java) { capture.read(reader) }
        assertTrue(capture.isIncomplete())
        assertThrows(AssertionError::class.java) { capture.throwIfFatalError() }
    }

    @Test fun outputLimitMarksCaptureIncomplete() {
        val capture = RootOutputCapture(4)
        capture.read("abcdef".reader())
        assertEquals("abcd", capture.output())
        assertTrue(capture.isIncomplete())
    }
}
