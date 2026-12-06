package app.cove.home.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LayoutDao {
    @Query("SELECT * FROM items")
    fun observeItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items")
    suspend fun items(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun item(id: Long): ItemEntity?

    @Query("SELECT * FROM pages ORDER BY rank")
    fun observePages(): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages ORDER BY rank")
    suspend fun pages(): List<PageEntity>

    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Update
    suspend fun update(items: List<ItemEntity>)

    @Query("DELETE FROM items WHERE id IN (:ids)")
    suspend fun deleteItems(ids: List<Long>)

    @Insert
    suspend fun insertPage(page: PageEntity): Long

    @Update
    suspend fun updatePages(pages: List<PageEntity>)

    @Query("DELETE FROM pages WHERE id = :id")
    suspend fun deletePage(id: Long)

    @Query("SELECT * FROM app_overrides")
    fun observeOverrides(): Flow<List<AppOverride>>

    @Query("SELECT * FROM app_overrides")
    suspend fun overrides(): List<AppOverride>

    @Upsert
    suspend fun upsertOverride(o: AppOverride)

    @Query("DELETE FROM app_overrides WHERE `key` = :key")
    suspend fun deleteOverride(key: String)

    @Query("DELETE FROM items")
    suspend fun clearItems()

    @Query("DELETE FROM pages")
    suspend fun clearPages()
}
