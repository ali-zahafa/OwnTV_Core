package tv.own.owntv.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateIntegrityTest {

    @Test
    fun `parses SHA256SUMS and verifies matching and mismatched files`() {
        val tmp = File.createTempFile("alitv-upd-", ".apk")
        try {
            tmp.writeText("hello-ali-tv")
            val realHash = UpdateIntegrity.sha256Hex(tmp)
            val sums = """
                0000000000000000000000000000000000000000000000000000000000000000  AliTV-armeabi-v7a-release.apk
                $realHash  AliTV-arm64-v8a-release.apk
            """.trimIndent()

            assertEquals(realHash, UpdateIntegrity.findExpectedHash(sums, "AliTV-arm64-v8a-release.apk"))
            assertNull(UpdateIntegrity.findExpectedHash(sums, "missing.apk"))
            assertTrue(UpdateIntegrity.verify(tmp, realHash))
            assertFalse(UpdateIntegrity.verify(tmp, "f".repeat(64)))
        } finally {
            tmp.delete()
        }
    }
}
