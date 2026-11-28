package com.vimalchaudhary07.neurogenai.llm

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ModelIntegrityTest {
    @Test fun knownSha256AndTampering() {
        val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(expected, ModelIntegrity.sha256("abc".byteInputStream()))
        val file = File.createTempFile("model-test", ".task")
        try {
            file.writeText("abc")
            assertTrue(ModelIntegrity.matches(file, expected))
            file.writeText("abd")
            assertFalse(ModelIntegrity.matches(file, expected))
            assertFalse(ModelIntegrity.matches(file, "invalid"))
        } finally { file.delete() }
    }
}
