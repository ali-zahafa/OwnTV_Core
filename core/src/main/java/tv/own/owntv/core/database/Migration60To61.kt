package tv.own.owntv.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * v60 → v61: persist the provider's adult flag (`isAdult`) on `channels`, `movies`, and `series`.
 *
 * Idempotent by design so BOTH upgrade paths converge on the exact same schema:
 * - Upstream v60 (already dropped the 17 repeated indexes, lacks `isAdult`) -> adds `isAdult`.
 * - Pre-sync fork v60 (already has `isAdult`, still had the 17 repeated indexes) -> drops the indexes.
 *
 * No transaction is opened here: Room already runs the migration chain inside one.
 * Last hop, so it carries [OwnTVDatabase.healSchema].
 */
val MIGRATION_60_61 = object : Migration(60, 61) {
    override fun migrate(connection: SQLiteConnection) {
        addIsAdultIfMissing(connection, "channels")
        addIsAdultIfMissing(connection, "movies")
        addIsAdultIfMissing(connection, "series")
        FORK_LEGACY_REPEATED_INDEXES.forEach { connection.execSQL("DROP INDEX IF EXISTS `$it`") }
        OwnTVDatabase.healSchema(connection)
    }
}

private fun addIsAdultIfMissing(connection: SQLiteConnection, table: String) {
    val hasColumn = connection.prepare("PRAGMA table_info(`$table`)").use { stmt ->
        var found = false
        while (stmt.step()) {
            if (stmt.getText(1) == "isAdult") {
                found = true
                break
            }
        }
        found
    }
    if (!hasColumn) {
        connection.execSQL("ALTER TABLE `$table` ADD COLUMN `isAdult` INTEGER NOT NULL DEFAULT 0")
    }
}

private val FORK_LEGACY_REPEATED_INDEXES = listOf(
    "index_categories_sourceId",
    "index_categories_sourceId_mediaType",
    "index_episodes_seriesId",
    "index_content_order_profileId_mediaType_contextKey",
    "index_custom_category_members_profileId",
    "index_custom_category_members_profileId_mediaType_contextKey",
    "index_series_sort_order_profileId",
    "index_user_data_tombstones_profileId",
    "index_downloads_profileId",
    "index_recordings_profileId",
    "index_recording_rules_profileId",
    "index_catalog_backfill_sourceId",
    "index_programme_reminders_profileId",
    "index_tv_provider_programs_profileId",
    "index_subtitle_selection_profileId",
    "index_subtitle_timing_profileId",
    "index_subtitle_link_profileId",
)
