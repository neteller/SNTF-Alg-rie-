package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_routes")
data class FavoriteRouteEntity(
    @PrimaryKey val id: String,
    val fromStationId: String,
    val toStationId: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun makeId(fromId: String, toId: String): String = "${fromId}__${toId}"
    }
}

@Dao
interface FavoriteRouteDao {
    @Query("SELECT * FROM favorite_routes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteRouteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(route: FavoriteRouteEntity)

    @Query("DELETE FROM favorite_routes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_routes WHERE id = :id)")
    suspend fun exists(id: String): Boolean
}

@Database(
    entities = [FavoriteRouteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SntfDatabase : RoomDatabase() {
    abstract fun favoriteRouteDao(): FavoriteRouteDao

    companion object {
        @Volatile
        private var instance: SntfDatabase? = null

        fun getInstance(context: Context): SntfDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SntfDatabase::class.java,
                    "sntf_algerie.db"
                ).build().also { instance = it }
            }
    }
}
