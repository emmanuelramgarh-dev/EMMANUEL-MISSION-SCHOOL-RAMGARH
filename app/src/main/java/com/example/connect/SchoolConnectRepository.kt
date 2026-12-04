package com.example.connect

import android.content.Context
import kotlinx.coroutines.flow.Flow

class SchoolConnectRepository(
    private val dao: SchoolConnectDao,
    appContext: Context
) {
    private val context = appContext.applicationContext
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    constructor(context: Context) : this(
        dao = SchoolConnectDatabase.getInstance(context).schoolConnectDao(),
        appContext = context
    )

    fun loadActiveRole(): PortalRole {
        val raw = prefs.getString(KEY_ACTIVE_ROLE, PortalRole.TEACHER.wireValue)
        return PortalRole.fromWire(raw)
    }

    fun saveActiveRole(role: PortalRole) {
        prefs.edit().putString(KEY_ACTIVE_ROLE, role.wireValue).apply()
    }

    fun loadDisplayName(role: PortalRole): String {
        return prefs.getString("${KEY_DISPLAY_NAME_PREFIX}${role.wireValue}", role.defaultDisplayName)
            ?.takeIf { it.isNotBlank() } ?: role.defaultDisplayName
    }

    fun saveDisplayName(role: PortalRole, name: String) {
        val cleaned = SchoolValidation.cleanText(name, 80).ifBlank { role.defaultDisplayName }
        prefs.edit().putString("${KEY_DISPLAY_NAME_PREFIX}${role.wireValue}", cleaned).apply()
    }

    fun observeAllStudents(): Flow<List<StudentRecord>> = dao.observeAllStudents()

    fun observeComplaintsForRole(role: PortalRole): Flow<List<ComplaintQuery>> =
        dao.observeComplaintsForRole(role.wireValue)

    fun observeNotificationsForRole(role: PortalRole): Flow<List<AppNotification>> =
        dao.observeNotificationsForRole(role.wireValue)

    fun observeTotalUnreadCount(): Flow<Int> = dao.observeTotalUnreadCount()

    fun observeUnreadCountsByRole(): Flow<List<RoleUnreadCount>> = dao.observeUnreadCountsByRole()

    suspend fun addStudentAndNotifyParent(
        studentName: String,
        className: String,
        rollNo: String,
        parentName: String,
        parentContact: String,
        notes: String,
        teacherName: String
    ): Result<AppNotification> = runCatching {
        val cleanStudent = SchoolValidation.cleanText(studentName, 100)
        val cleanClass = SchoolValidation.cleanText(className, 40)
        val cleanRoll = SchoolValidation.cleanText(rollNo, 30)
        val cleanParentName = SchoolValidation.cleanText(parentName, 80)
        val cleanParentContact = SchoolValidation.cleanText(parentContact, 120)
        val cleanNotes = SchoolValidation.cleanText(notes, 400)
        val cleanTeacher = SchoolValidation.cleanText(teacherName, 80).ifBlank { PortalRole.TEACHER.defaultDisplayName }

        require(cleanStudent.isNotEmpty()) { "Student name is required." }
        require(cleanClass.isNotEmpty()) { "Class / section is required." }
        require(cleanRoll.isNotEmpty()) { "Roll number is required." }
        require(cleanParentName.isNotEmpty()) { "Parent / guardian name is required." }

        val now = System.currentTimeMillis()
        val student = StudentRecord(
            studentName = cleanStudent,
            className = cleanClass,
            rollNo = cleanRoll,
            teacherName = cleanTeacher,
            parentName = cleanParentName,
            parentContact = cleanParentContact,
            notes = cleanNotes,
            createdAtMillis = now
        )

        val contactSuffix = if (cleanParentContact.isNotEmpty()) " ($cleanParentContact)" else ""
        val notification = dao.insertStudentWithNotification(student) { studentId ->
            AppNotification(
                recipientRole = PortalRole.PARENT.wireValue,
                recipientLabel = cleanParentName,
                senderName = cleanTeacher,
                senderRole = PortalRole.TEACHER.wireValue,
                type = NotificationType.STUDENT_ADDED.wireValue,
                title = "New Student Added: $cleanStudent",
                body = "$cleanTeacher added $cleanStudent (Class $cleanClass, Roll $cleanRoll) for Parent $cleanParentName$contactSuffix.",
                relatedCollection = "students",
                relatedId = studentId,
                read = false,
                createdAtMillis = now
            )
        }
        SchoolNotificationHelper.postAppNotification(context, notification)
        notification
    }

    suspend fun deleteStudent(studentId: Long) {
        dao.deleteStudentById(studentId)
    }

    suspend fun sendComplaintAndNotify(
        direction: ComplaintDirection,
        receiverName: String,
        subject: String,
        message: String,
        studentName: String,
        senderName: String
    ): Result<AppNotification> = runCatching {
        val cleanSubject = SchoolValidation.cleanText(subject, 120)
        val cleanMessage = SchoolValidation.cleanText(message, 1200)
        val cleanStudent = SchoolValidation.cleanText(studentName, 100)
        val cleanSender = SchoolValidation.cleanText(senderName, 80)
            .ifBlank { direction.senderRole.defaultDisplayName }
        val cleanReceiver = SchoolValidation.cleanText(receiverName, 80)
            .ifBlank { direction.receiverRole.defaultDisplayName }

        require(cleanSubject.length >= 2) { "Subject must be at least 2 characters." }
        require(cleanMessage.length >= 2) { "Message must be at least 2 characters." }

        val now = System.currentTimeMillis()
        val complaint = ComplaintQuery(
            direction = direction.wireValue,
            subject = cleanSubject,
            message = cleanMessage,
            studentName = cleanStudent,
            senderName = cleanSender,
            senderRole = direction.senderRole.wireValue,
            receiverName = cleanReceiver,
            receiverRole = direction.receiverRole.wireValue,
            status = ComplaintStatus.OPEN.wireValue,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val studentPrefix = if (cleanStudent.isNotEmpty()) "[$cleanStudent] " else ""
        val notification = dao.insertComplaintWithNotification(complaint) { complaintId ->
            AppNotification(
                recipientRole = direction.receiverRole.wireValue,
                recipientLabel = cleanReceiver,
                senderName = cleanSender,
                senderRole = direction.senderRole.wireValue,
                type = NotificationType.COMPLAINT_SENT.wireValue,
                title = "${direction.senderRole.label} Query: $cleanSubject",
                body = "$studentPrefix$cleanMessage",
                relatedCollection = "complaints",
                relatedId = complaintId,
                read = false,
                createdAtMillis = now
            )
        }
        SchoolNotificationHelper.postAppNotification(context, notification)
        notification
    }

    suspend fun respondToComplaintAndNotify(
        complaint: ComplaintQuery,
        newStatus: ComplaintStatus,
        replyNote: String,
        responderName: String
    ): Result<AppNotification> = runCatching {
        check(complaint.statusEnum() != ComplaintStatus.RESOLVED) {
            "Resolved queries cannot be modified."
        }
        val cleanReply = SchoolValidation.cleanText(replyNote, 800)
        val cleanResponder = SchoolValidation.cleanText(responderName, 80)
            .ifBlank { complaint.receiverRoleEnum().defaultDisplayName }
        val now = System.currentTimeMillis()

        val notifBody = if (cleanReply.isNotEmpty()) {
            cleanReply
        } else {
            "$cleanResponder marked your query as ${newStatus.label}."
        }
        val replyNotification = AppNotification(
            recipientRole = complaint.senderRoleEnum().wireValue,
            recipientLabel = complaint.senderName,
            senderName = cleanResponder,
            senderRole = complaint.receiverRoleEnum().wireValue,
            type = NotificationType.COMPLAINT_REPLY.wireValue,
            title = "${complaint.receiverRoleEnum().label} ${newStatus.label}: ${complaint.subject}",
            body = notifBody,
            relatedCollection = "complaints",
            relatedId = complaint.id,
            read = false,
            createdAtMillis = now
        )

        val saved = dao.updateComplaintWithNotification(
            complaintId = complaint.id,
            status = newStatus.wireValue,
            replyNote = cleanReply,
            updatedAtMillis = now,
            notification = replyNotification
        )
        SchoolNotificationHelper.postAppNotification(context, saved)
        saved
    }

    suspend fun markNotificationRead(notificationId: Long) {
        dao.markNotificationRead(notificationId)
    }

    suspend fun markAllReadForRole(role: PortalRole) {
        dao.markAllReadForRole(role.wireValue)
    }

    private companion object {
        const val PREFS_NAME = "school_connect_local_prefs"
        const val KEY_ACTIVE_ROLE = "active_portal_role"
        const val KEY_DISPLAY_NAME_PREFIX = "display_name_"
    }
}
