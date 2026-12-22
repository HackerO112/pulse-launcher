package org.pulse.launcher.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    // --- Favorites ---
    @Query("SELECT * FROM favorite_apps ORDER BY pinnedOrder ASC")
    fun getAllFavorites(): Flow<List<FavoriteAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteAppEntity)

    @Query("DELETE FROM favorite_apps WHERE packageName = :packageName")
    suspend fun deleteFavorite(packageName: String)

    // --- Hidden Apps ---
    @Query("SELECT * FROM hidden_apps")
    fun getAllHidden(): Flow<List<HiddenAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHidden(hidden: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE packageName = :packageName")
    suspend fun deleteHidden(packageName: String)

    // --- Recent Apps ---
    @Query("SELECT * FROM recent_apps ORDER BY lastLaunchedTime DESC LIMIT :limit")
    fun getRecentApps(limit: Int = 10): Flow<List<RecentAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRecent(recent: RecentAppEntity)

    @Query("SELECT * FROM recent_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getRecent(packageName: String): RecentAppEntity?

    @Query("DELETE FROM recent_apps WHERE packageName = :packageName")
    suspend fun deleteRecent(packageName: String)

    @Query("DELETE FROM recent_apps")
    suspend fun clearRecents()

    // --- Dock Shortcuts ---
    @Query("SELECT * FROM custom_shortcuts WHERE isDock = 1 ORDER BY slotIndex ASC")
    fun getDockShortcuts(): Flow<List<CustomShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: CustomShortcutEntity)

    @Query("DELETE FROM custom_shortcuts WHERE slotIndex = :slotIndex AND isDock = 1")
    suspend fun deleteDockShortcut(slotIndex: Int)

    @Query("DELETE FROM custom_shortcuts WHERE packageName = :packageName")
    suspend fun deleteShortcutsForPackage(packageName: String)

    // --- App Customizations ---
    @Query("SELECT * FROM app_customizations")
    fun getAllCustomizations(): Flow<List<AppCustomizationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomization(customization: AppCustomizationEntity)

    @Query("DELETE FROM app_customizations WHERE packageName = :packageName")
    suspend fun deleteCustomization(packageName: String)

    @Transaction
    suspend fun cleanupUninstalledPackage(packageName: String) {
        deleteFavorite(packageName)
        deleteHidden(packageName)
        deleteRecent(packageName)
        deleteShortcutsForPackage(packageName)
        deleteCustomization(packageName)
    }
}
