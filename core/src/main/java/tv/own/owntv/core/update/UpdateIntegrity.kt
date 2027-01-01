package tv.own.owntv.core.update

import java.io.File
import java.security.MessageDigest

/**
 * Verifies release APK integrity against a release's `SHA256SUMS` file before installation (Batch 0.4).
 */
object UpdateIntegrity {

    /**
     * Parses a standard `sha256sum` output (`<hex>  <filename>`) and returns the lowercase hash
     * matching [assetFileName], or null if not listed.
     */
    fun findExpectedHash(sha256SumsBody: String, assetFileName: String): String? {
        val target = assetFileName.trim()
        for (rawLine in sha256SumsBody.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"), limit = 2)
            if (parts.size < 2) continue
            val hash = parts[0].lowercase()
            val name = parts[1].trimStart('*').trim()
            if (hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' } &&
                name.equals(target, ignoreCase = true)
            ) {
                return hash
            }
        }
        return null
    }

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verify(file: File, expectedHex: String): Boolean =
        sha256Hex(file).equals(expectedHex.trim(), ignoreCase = true)
}
