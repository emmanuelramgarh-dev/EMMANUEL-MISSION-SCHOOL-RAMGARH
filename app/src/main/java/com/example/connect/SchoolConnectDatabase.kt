package com.example.connect

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolConnectDao {

    @Query("SELECT * FROM students ORDER BY createdAtMillis DESC")
    fun observeAllStudents(): Flow<List<StudentRecord>>

    @Query(
        "SELECT * FROM complaints " +
            "WHERE receiverRole = :role OR senderRole = :role " +
            "ORDER BY updatedAtMillis DESC"
    )
    fun observeComplaintsForRole(role: String): Flow<List<ComplaintQuery>>

    @Query(
        "SELECT * FROM notifications " +
            "WHERE recipientRole = :role " +
            "ORDER BY createdAtMillis DESC"
    )
    fun observeNotificationsForRole(role: String): Flow<List<AppNotification>>

    @Query("SELECT COUNT(*) FROM notifications WHERE read = 0")
    fun observeTotalUnreadCount(): Flow<Int>

    @Query(
        "SELECT recipientRole, COUNT(*) AS unreadCount " +
            "FROM notifications WHERE read = 0 GROUP BY recipientRole"
    )
    fun observeUnreadCountsByRole(): Flow<List<RoleUnreadCount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: ComplaintQuery): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotification): Long

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudentById(studentId: Long)

    @Query(
        "UPDATE complaints " +
            "SET status = :status, replyNote = :replyNote, updatedAtMillis = :updatedAtMillis " +
            "WHERE id = :complaintId"
    )
    suspend fun updateComplaintStatus(
        complaintId: Long,
        status: String,
        replyNote: String,
        updatedAtMillis: Long
    )

    @Query("UPDATE notifications SET read = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: Long)

    @Query("UPDATE notifications SET read = 1 WHERE recipientRole = :role AND read = 0")
    suspend fun markAllReadForRole(role: String)

    @Transaction
    suspend fun insertStudentWithNotification(
        student: StudentRecord,
        notificationBuilder: (studentId: Long) -> AppNotification
    ): AppNotification {
        val studentId = insertStudent(student)
        val notification = notificationBuilder(studentId)
        val notifId = insertNotification(notification)
        return notification.copy(id = notifId)
    }

    @Transaction
    suspend fun insertComplaintWithNotification(
        complaint: ComplaintQuery,
        notificationBuilder: (complaintId: Long) -> AppNotification
    ): AppNotification {
        val complaintId = insertComplaint(complaint)
        val notification = notificationBuilder(complaintId)
        val notifId = insertNotification(notification)
        return notification.copy(id = notifId)
    }

    @Transaction
    suspend fun updateComplaintWithNotification(
        complaintId: Long,
        status: String,
        replyNote: String,
        updatedAtMillis: Long,
        notification: AppNotification
    ): AppNotification {
        updateComplaintStatus(
            complaintId = complaintId,
            status = status,
            replyNote = replyNote,
            updatedAtMillis = updatedAtMillis
        )
        val notifId = insertNotification(notification)
        return notification.copy(id = notifId)
    }
}

@Database(
    entities = [StudentRecord::class, ComplaintQuery::class, AppNotification::class],
    version = 1,
    exportSchema = false
)
abstract class SchoolConnectDatabase : RoomDatabase() {
    abstract fun schoolConnectDao(): SchoolConnectDao

    companion object {
        @Volatile
        private var INSTANCE: SchoolConnectDatabase? = null

        fun getInstance(context: Context): SchoolConnectDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SchoolConnectDatabase::class.java,
                    "emmanuel_school_connect.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
