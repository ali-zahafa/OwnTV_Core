package tv.own.owntv.core.database

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Migration60To61Test {

    @Test
    fun `migration from upstream v60 adds isAdult defaulting to false`() = runTest {
        val ctx = RuntimeEnvironment.getApplication()
        val dbFile = ctx.getDatabasePath("test_mig_60_61_upstream.db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()

        val driver = BundledSQLiteDriver()
        driver.open(dbFile.absolutePath).use { conn ->
            conn.execSQL("CREATE TABLE `channels` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
            conn.execSQL("CREATE TABLE `movies` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
            conn.execSQL("CREATE TABLE `series` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
            conn.execSQL("CREATE TABLE `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sourceId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL)")
            conn.execSQL("CREATE TABLE `sources` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)")
            conn.execSQL("INSERT INTO `channels` (`name`) VALUES ('News')")

            MIGRATION_60_61.migrate(conn)

            listOf("channels", "movies", "series").forEach { table ->
                val cols = mutableSetOf<String>()
                conn.prepare("PRAGMA table_info(`$table`)").use { stmt ->
                    while (stmt.step()) cols.add(stmt.getText(1))
                }
                assertTrue("Expected isAdult on $table", "isAdult" in cols)
            }
            conn.prepare("SELECT `isAdult` FROM `channels` WHERE `name` = 'News'").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(0L, stmt.getLong(0))
            }
        }
        dbFile.delete()
    }

    @Test
    fun `migration from legacy fork v60 preserves isAdult and drops repeated indexes`() = runTest {
        val ctx = RuntimeEnvironment.getApplication()
        val dbFile = ctx.getDatabasePath("test_mig_60_61_fork.db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()

        val driver = BundledSQLiteDriver()
        driver.open(dbFile.absolutePath).use { conn ->
            conn.execSQL("CREATE TABLE `channels` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `isAdult` INTEGER NOT NULL DEFAULT 0)")
            conn.execSQL("CREATE TABLE `movies` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `isAdult` INTEGER NOT NULL DEFAULT 0)")
            conn.execSQL("CREATE TABLE `series` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `isAdult` INTEGER NOT NULL DEFAULT 0)")
            conn.execSQL("CREATE TABLE `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sourceId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL)")
            conn.execSQL("CREATE INDEX `index_categories_sourceId` ON `categories` (`sourceId`)")
            conn.execSQL("INSERT INTO `channels` (`name`, `isAdult`) VALUES ('AdultCh', 1)")

            MIGRATION_60_61.migrate(conn)

            conn.prepare("SELECT `isAdult` FROM `channels` WHERE `name` = 'AdultCh'").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
            }
            val indexes = mutableSetOf<String>()
            conn.prepare("SELECT name FROM sqlite_master WHERE type = 'index'").use { stmt ->
                while (stmt.step()) indexes.add(stmt.getText(0))
            }
            assertTrue("Expected legacy index dropped", "index_categories_sourceId" !in indexes)
        }
        dbFile.delete()
    }
}
