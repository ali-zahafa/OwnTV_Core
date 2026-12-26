package tv.own.owntv.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * v59 → v60: persist provider-supplied adult flags (`isAdult`) on `channels`, `movies`, and `series`.
 *
 * Added with `DEFAULT 0` so existing rows remain valid without rewriting the catalogue; the app's
 * one-shot adult-content purge cleans up pre-existing adult rows on first run after upgrade.
 *
 * Last hop in the migration chain, so it calls [OwnTVDatabase.healSchema].
 */
val MIGRATION_59_60 = object : Migration(59, 60) {
    override fun migrate(connection: SQLiteConnection) {
        if (!OwnTVDatabase.hasColumn(connection, "channels", "isAdult")) {
            connection.execSQL("ALTER TABLE `channels` ADD COLUMN `isAdult` INTEGER NOT NULL DEFAULT 0")
        }
        if (!OwnTVDatabase.hasColumn(connection, "movies", "isAdult")) {
            connection.execSQL("ALTER TABLE `movies` ADD COLUMN `isAdult` INTEGER NOT NULL DEFAULT 0")
        }
        if (!OwnTVDatabase.hasColumn(connection, "series", "isAdult")) {
            connection.execSQL("ALTER TABLE `series` ADD COLUMN `isAdult` INTEGER NOT NULL DEFAULT 0")
        }
        OwnTVDatabase.healSchema(connection)
    }
}
