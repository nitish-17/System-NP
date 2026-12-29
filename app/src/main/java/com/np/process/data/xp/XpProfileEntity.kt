package com.np.process.data.xp

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "xp_profile")
data class XpProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val totalXp: Long,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
