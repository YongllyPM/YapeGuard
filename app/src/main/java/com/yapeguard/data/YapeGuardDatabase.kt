package com.yapeguard.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "yape_notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val amount: String,
    val verificationCode: String,
    val type: String,
    val timestamp: Long,
    val rawText: String
)

@Entity(tableName = "authorized_persons")
data class AuthorizedPersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val photoPath: String,
    val relationship: String,
    val category: String,
    val faceEmbeddingJson: String = ""
)

@Entity(tableName = "suspicious_events")
data class SuspiciousEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val photoPath: String,
    val timestamp: Long,
    val description: String,
    val reportedTo: String,
    val sentVia: String
)

@Dao
interface NotificationDao {
    @Insert
    suspend fun insert(notification: NotificationEntity): Long

    @Query("SELECT * FROM yape_notifications ORDER BY timestamp DESC LIMIT 100")
    fun getRecentNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM yape_notifications ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestNotification(): NotificationEntity?

    @Query("DELETE FROM yape_notifications WHERE timestamp < :timestamp")
    suspend fun deleteOlderThan(timestamp: Long)
}

@Dao
interface AuthorizedPersonDao {
    @Insert
    suspend fun insert(person: AuthorizedPersonEntity): Long

    @Delete
    suspend fun delete(person: AuthorizedPersonEntity)

    @Query("SELECT * FROM authorized_persons")
    fun getAll(): Flow<List<AuthorizedPersonEntity>>

    @Query("SELECT * FROM authorized_persons WHERE category = :category")
    fun getByCategory(category: String): Flow<List<AuthorizedPersonEntity>>
}

@Dao
interface SuspiciousEventDao {
    @Insert
    suspend fun insert(event: SuspiciousEventEntity): Long

    @Query("SELECT * FROM suspicious_events ORDER BY timestamp DESC")
    fun getAll(): Flow<List<SuspiciousEventEntity>>

    @Query("DELETE FROM suspicious_events WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        NotificationEntity::class,
        AuthorizedPersonEntity::class,
        SuspiciousEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class YapeGuardDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao
    abstract fun authorizedPersonDao(): AuthorizedPersonDao
    abstract fun suspiciousEventDao(): SuspiciousEventDao

    companion object {
        @Volatile
        private var INSTANCE: YapeGuardDatabase? = null

        fun getDatabase(context: Context): YapeGuardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    YapeGuardDatabase::class.java,
                    "yapeguard_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
