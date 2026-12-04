package com.example.connect

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.ScholarlyGold
import com.example.ui.theme.WarmIvory
import java.text.DateFormat
import java.util.Date

@Composable
fun AlertsTabContent(
    activeRole: PortalRole,
    notifications: List<AppNotification>,
    onMarkRead: (AppNotification) -> Unit,
    onMarkAllRead: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    Column(modifier = modifier.fillMaxWidth()) {
        if (unreadCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier.testTag("mark_all_alerts_read_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkEmailRead,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark all read ($unreadCount)")
                }
            }
        }

        if (notifications.isEmpty()) {
            ConnectEmptyCard(
                icon = Icons.Rounded.NotificationsNone,
                title = stringResource(R.string.empty_alerts_title, activeRole.label),
                description = stringResource(R.string.empty_alerts_description)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    NotificationItemCard(
                        notification = notif,
                        onClick = { onMarkRead(notif) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notification: AppNotification,
    onClick: () -> Unit
) {
    val dateText = remember(notification.createdAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(notification.createdAtMillis))
    }
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = if (!notification.read) BorderStroke(1.5.dp, ScholarlyGold) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (!notification.read) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        modifier = Modifier.fillMaxWidth().testTag("notification_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AcademicNavy
                ) {
                    Text(
                        text = if (notification.typeEnum() == NotificationType.STUDENT_ADDED) {
                            "Student Added"
                        } else {
                            "${notification.senderRoleEnum().label} -> ${notification.recipientRoleEnum().label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = if (notification.read) dateText else "NEW · $dateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (notification.read) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    fontWeight = if (notification.read) FontWeight.Normal else FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = notification.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = notification.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "From: ${notification.senderName} (${notification.senderRoleEnum().label})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudentsTabContent(
    activeRole: PortalRole,
    students: List<StudentRecord>,
    onOpenAddStudent: () -> Unit,
    onDeleteStudent: (StudentRecord) -> Unit,
    onMessageFromStudent: (direction: ComplaintDirection, receiverName: String, studentName: String) -> Unit,
    onOpenQueriesTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (activeRole == PortalRole.TEACHER) {
            Button(
                onClick = onOpenAddStudent,
                colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_add_student_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_add_student))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (activeRole == PortalRole.PRINCIPAL) {
            ConnectEmptyCard(
                icon = Icons.Rounded.School,
                title = "Principal Linking Overview (${students.size} students)",
                description = "Teachers add students with automatic Parent alerts, and send Teacher -> Principal complaints or queries straight to your Principal Inbox.",
                actionLabel = "Open Principal Queries Inbox",
                onAction = onOpenQueriesTab
            )
        } else if (students.isEmpty()) {
            ConnectEmptyCard(
                icon = if (activeRole == PortalRole.TEACHER) Icons.Rounded.School else Icons.Rounded.PersonOutline,
                title = if (activeRole == PortalRole.TEACHER) "No Students Added Yet" else "No Linked Students Yet",
                description = stringResource(
                    if (activeRole == PortalRole.TEACHER) R.string.empty_students_teacher else R.string.empty_students_parent
                )
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(students, key = { it.id }) { student ->
                    StudentRecordCard(
                        student = student,
                        isTeacherView = activeRole == PortalRole.TEACHER,
                        onDelete = { onDeleteStudent(student) },
                        onAction = {
                            if (activeRole == PortalRole.TEACHER) {
                                onMessageFromStudent(
                                    ComplaintDirection.TEACHER_TO_PARENT,
                                    student.parentName,
                                    student.studentName
                                )
                            } else {
                                onMessageFromStudent(
                                    ComplaintDirection.PARENT_TO_TEACHER,
                                    student.teacherName,
                                    student.studentName
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentRecordCard(
    student: StudentRecord,
    isTeacherView: Boolean,
    onDelete: () -> Unit,
    onAction: () -> Unit
) {
    val contactPart = if (student.parentContact.isNotBlank()) " · ${student.parentContact}" else ""
    val subtitle = if (isTeacherView) {
        "Parent: ${student.parentName}$contactPart"
    } else {
        "Added by ${student.teacherName} · Parent: ${student.parentName}"
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth().testTag("student_record_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = student.studentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(shape = RoundedCornerShape(6.dp), color = AcademicNavy) {
                    Text(
                        text = "${student.className} · Roll ${student.rollNo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (student.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Remarks: ${student.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTeacherView) "Message Parent" else "Query Teacher")
                }
                if (isTeacherView) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove ${student.studentName}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QueriesTabContent(
    activeRole: PortalRole,
    complaints: List<ComplaintQuery>,
    onOpenSendQuery: (ComplaintDirection) -> Unit,
    onReplyComplaint: (ComplaintQuery) -> Unit,
    modifier: Modifier = Modifier
) {
    var showInbox by remember(activeRole) { mutableStateOf(true) }
    val filtered = remember(complaints, activeRole, showInbox) {
        complaints.filter { item ->
            if (showInbox) item.receiverRoleEnum() == activeRole
            else item.senderRoleEnum() == activeRole
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (activeRole) {
                PortalRole.TEACHER -> {
                    Button(
                        onClick = { onOpenSendQuery(ComplaintDirection.TEACHER_TO_PARENT) },
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_query_parent")
                    ) {
                        Text("To Parent", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onOpenSendQuery(ComplaintDirection.TEACHER_TO_PRINCIPAL) },
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_query_principal")
                    ) {
                        Text("To Principal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                PortalRole.PARENT -> {
                    Button(
                        onClick = { onOpenSendQuery(ComplaintDirection.PARENT_TO_TEACHER) },
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_query_teacher")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Complaint / Query to Teacher")
                    }
                }
                PortalRole.PRINCIPAL -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Principal Inbox receives complaints and queries sent by Teachers.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = showInbox,
                onClick = { showInbox = true },
                label = { Text("Inbox (Received)") }
            )
            FilterChip(
                selected = !showInbox,
                onClick = { showInbox = false },
                label = { Text("Sent") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            ConnectEmptyCard(
                icon = Icons.AutoMirrored.Rounded.Send,
                title = stringResource(R.string.empty_queries_title),
                description = stringResource(R.string.empty_queries_description)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    ComplaintQueryCard(
                        item = item,
                        isInbox = showInbox,
                        onReply = { onReplyComplaint(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ComplaintQueryCard(
    item: ComplaintQuery,
    isInbox: Boolean,
    onReply: () -> Unit
) {
    val status = item.statusEnum()
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth().testTag("complaint_query_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = AcademicNavy) {
                    Text(
                        text = item.directionEnum().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (status) {
                        ComplaintStatus.RESOLVED -> MaterialTheme.colorScheme.primaryContainer
                        ComplaintStatus.ACKNOWLEDGED -> MaterialTheme.colorScheme.secondaryContainer
                        ComplaintStatus.OPEN -> MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.subject,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (item.studentName.isNotBlank()) {
                Text(
                    text = "Student: ${item.studentName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isInbox) {
                    "From: ${item.senderName} (${item.senderRoleEnum().label})"
                } else {
                    "To: ${item.receiverName} (${item.receiverRoleEnum().label})"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.replyNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Response: ${item.replyNote}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            if (isInbox && status != ComplaintStatus.RESOLVED) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onReply,
                    modifier = Modifier.height(40.dp).testTag("reply_query_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Respond / Resolve")
                }
            }
        }
    }
}

@Composable
private fun ConnectEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = AcademicNavy, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
