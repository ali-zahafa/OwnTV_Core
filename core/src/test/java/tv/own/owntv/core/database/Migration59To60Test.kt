package tv.own.owntv.core.database

import androidx.room.Room
import androidx.room.useWriterConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Migration59To60Test {

    private val context get() = RuntimeEnvironment.getApplication()
    private val file: File get() = context.getDatabasePath(NAME)

    @Before
    fun create() {
        file.parentFile!!.mkdirs()
        BundledSQLiteDriver().open(file.absolutePath).use { db ->
            createExportedSchema(db, 59)
            db.execSQL("INSERT INTO sources (id, name, type, url, syncLive, syncMovies, syncSeries, hlsSupported, preferHls, livePrerollSecs, liveLatencyCustomSecs, maxConnections, maxConnectionsProbedAt, sortOrder, createdAt) VALUES (1, 'P1', 'M3U', 'http://h/1', 1, 1, 1, 0, 0, -1, -1, 0, 0, 0, 100)")
            db.execSQL("INSERT INTO channels (id, sourceId, name, streamUrl, sortOrder, catchup, catchupDays) VALUES (10, 1, 'News', 'http://h/1.ts', 0, 0, 0)")
            db.execSQL("INSERT INTO movies (id, sourceId, name, streamUrl, sortOrder) VALUES (20, 1, 'Film', 'http://h/1.mp4', 0)")
            db.execSQL("INSERT INTO series (id, sourceId, name, sortOrder) VALUES (30, 1, 'Show', 0)")
        }
    }

    @After
    fun delete() {
        context.deleteDatabase(NAME)
    }

    @Test
    fun `v59 migrates to v60 adding isAdult defaulting to false on all media tables`() {
        val db = Room.databaseBuilder(context, OwnTVDatabase::class.java, NAME)
            .addMigrations(*OwnTVDatabase.ALL_MIGRATIONS)
            .setDriver(BundledSQLiteDriver())
            .allowMainThreadQueries()
            .build()
        try {
            runBlocking {
                db.useWriterConnection { }
                val channel = db.channelDao().getById(10)
                val movie = db.movieDao().getById(20)
                val series = db.seriesDao().getSeriesById(30)
                assertEquals("News", channel?.name)
                assertFalse(channel!!.isAdult)
                assertEquals("Film", movie?.name)
                assertFalse(movie!!.isAdult)
                assertEquals("Show", series?.name)
                assertFalse(series!!.isAdult)
            }
        } finally {
            db.close()
        }
    }

    private companion object {
        const val NAME = "migration-60.db"
    }
}
