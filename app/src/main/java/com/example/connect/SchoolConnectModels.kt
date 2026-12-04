package com.example.connect

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PortalRole(val wireValue: String, val label: String, val defaultDisplayName: String) {
    TEACHER("TEACHER", "Teacher", "Class Teacher"),
    PARENT("PARENT", "Parent", "Parent / Guardian"),
    PRINCIPAL("PRINCIPAL", "Principal", "Principal Office");

    companion object {
        fun fromWire(raw: String?): PortalRole =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: TEACHER
    }
}

enum class ComplaintDirection(
    val wireValue: String,
    val label: String,
    val senderRole: PortalRole,
    val receiverRole: PortalRole
) {
    TEACHER_TO_PARENT(
        wireValue = "TEACHER_TO_PARENT",
        label = "Teacher -> Parent",
        senderRole = PortalRole.TEACHER,
        receiverRole = PortalRole.PARENT
    ),
    PARENT_TO_TEACHER(
        wireValue = "PARENT_TO_TEACHER",
        label = "Parent -> Teacher",
        senderRole = PortalRole.PARENT,
        receiverRole = PortalRole.TEACHER
    ),
    TEACHER_TO_PRINCIPAL(
        wireValue = "TEACHER_TO_PRINCIPAL",
        label = "Teacher -> Principal",
        senderRole = PortalRole.TEACHER,
        receiverRole = PortalRole.PRINCIPAL
    );

    companion object {
        fun fromWire(raw: String?): ComplaintDirection =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: PARENT_TO_TEACHER
    }
}

enum class ComplaintStatus(val wireValue: String, val label: String) {
    OPEN("OPEN", "Open"),
    ACKNOWLEDGED("ACKNOWLEDGED", "Acknowledged"),
    RESOLVED("RESOLVED", "Resolved");

    companion object {
        fun fromWire(raw: String?): ComplaintStatus =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class NotificationType(val wireValue: String) {
    STUDENT_ADDED("STUDENT_ADDED"),
    COMPLAINT_SENT("COMPLAINT_SENT"),
    COMPLAINT_REPLY("COMPLAINT_REPLY");

    companion object {
        fun fromWire(raw: String?): NotificationType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: COMPLAINT_SENT
    }
}

@Entity(tableName = "students")
data class StudentRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val studentName: String,
    val className: String,
    val rollNo: String,
    val teacherName: String,
    val parentName: String,
    val parentContact: String = "",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "complaints")
data class ComplaintQuery(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val direction: String,
    val subject: String,
    val message: String,
    val studentName: String = "",
    val senderName: String,
    val senderRole: String,
    val receiverName: String,
    val receiverRole: String,
    val status: String = ComplaintStatus.OPEN.wireValue,
    val replyNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun directionEnum(): ComplaintDirection = ComplaintDirection.fromWire(direction)
    fun statusEnum(): ComplaintStatus = ComplaintStatus.fromWire(status)
    fun senderRoleEnum(): PortalRole = PortalRole.fromWire(senderRole)
    fun receiverRoleEnum(): PortalRole = PortalRole.fromWire(receiverRole)
}

@Entity(tableName = "notifications")
data class AppNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recipientRole: String,
    val recipientLabel: String,
    val senderName: String,
    val senderRole: String,
    val type: String,
    val title: String,
    val body: String,
    val relatedCollection: String,
    val relatedId: Long,
    val read: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun typeEnum(): NotificationType = NotificationType.fromWire(type)
    fun recipientRoleEnum(): PortalRole = PortalRole.fromWire(recipientRole)
    fun senderRoleEnum(): PortalRole = PortalRole.fromWire(senderRole)
}

data class RoleUnreadCount(
    val recipientRole: String,
    val unreadCount: Int
)

object SchoolValidation {
    fun cleanText(raw: String, maxLength: Int = 120): String =
        raw.trim().replace(Regex("\\s+"), " ").take(maxLength)

    fun isValidContact(raw: String): Boolean {
        val cleaned = raw.trim()
        return cleaned.isEmpty() || cleaned.length in 3..120
    }
}
