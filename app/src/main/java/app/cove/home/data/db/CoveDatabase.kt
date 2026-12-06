package app.cove.home.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ItemEntity::class, PageEntity::class, AppOverride::class], version = 1, exportSchema = true)
abstract class CoveDatabase : RoomDatabase() {
    abstract fun dao(): LayoutDao

    companion object {
        const val NAME = "cove.db"
        fun open(context: Context): CoveDatabase =
            Room.databaseBuilder(context, CoveDatabase::class.java, NAME).build()
    }
}
