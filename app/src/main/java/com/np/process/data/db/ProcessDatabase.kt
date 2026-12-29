package com.np.process.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.np.process.data.backup.BackupDao
import com.np.process.data.focusscreens.FocusScreenEntity
import com.np.process.data.focusscreens.FocusScreensDao
import com.np.process.data.focusscreens.FocusSectionEntity
import com.np.process.data.focusscreens.FocusSubTabEntity
import com.np.process.data.nextactions.NextActionEntity
import com.np.process.data.nextactions.NextActionTimeLogEntity
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.data.xp.XpDao
import com.np.process.data.xp.XpProfileEntity

// Temporary pre-production DB policy (AGENTS.md): bump version and use destructive fallback until migrations are enabled.
@Database(
    entities = [
        XpProfileEntity::class,
        FocusScreenEntity::class,
        FocusSectionEntity::class,
        FocusSubTabEntity::class,
        NextActionEntity::class,
        NextActionTimeLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ProcessDatabase : RoomDatabase() {
    abstract fun xpDao(): XpDao

    abstract fun focusScreensDao(): FocusScreensDao

    abstract fun nextActionsDao(): NextActionsDao

    abstract fun backupDao(): BackupDao
}
