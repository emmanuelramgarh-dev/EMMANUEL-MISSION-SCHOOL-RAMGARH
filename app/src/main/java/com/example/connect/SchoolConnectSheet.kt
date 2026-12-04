package com.example.connect

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.AcademicNavyDeep
import com.example.ui.theme.ScholarlyGold
import com.example.ui.theme.ScholarlyGoldBright
import com.example.ui.theme.WarmIvory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolConnectSheetContent(
    viewModel: SchoolConnectViewModel,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onNotifyFeedback: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showCloseButton: Boolean = false
) {
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val displayName by viewModel.displayName.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val complaints by viewModel.complaints.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadByRole by viewModel.unreadByRole.collectAsStateWithLifecycle()
    val mutationState by viewModel.mutationState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var queryDraft by remember { mutableStateOf<Triple<ComplaintDirection, String, String>?>(null) }
    var replyTarget by remember { mutableStateOf<ComplaintQuery?>(null) }

    LaunchedEffect(mutationState.feedbackMessage, mutationState.errorMessage) {
        val msg = mutationState.feedbackMessage ?: mutationState.errorMessage
        if (msg != null) {
            onNotifyFeedback(msg)
            if (mutationState.feedbackMessage != null) {
                showAddStudentDialog = false
                queryDraft = null
                replyTarget = null
            }
            viewModel.clearMutationMessages()
        }
    }

    val activeUnreadCount = unreadByRole[activeRole] ?: 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (showCloseButton) Modifier.fillMaxHeight(0.88f) else Modifier.fillMaxSize())
            .padding(horizontal = 18.dp)
            .padding(top = if (showCloseButton) 0.dp else 16.dp, bottom = 12.dp)
            .testTag("school_connect_workspace")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = AcademicNavy,
                modifier = Modifier.size(42.dp).border(1.5.dp, ScholarlyGold, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.school_logo),
                    contentDescription = stringResource(R.string.cd_school_emblem),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.clip(CircleShape)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.connect_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { showEditNameDialog = true },
                modifier = Modifier.testTag("edit_role_name_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit display name")
            }
            if (showCloseButton) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close School Connect")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PortalRole.entries.forEach { role ->
                val roleUnread = unreadByRole[role] ?: 0
                FilterChip(
                    selected = activeRole == role,
                    onClick = { viewModel.selectRole(role) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(role.label)
                            if (roleUnread > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Badge(
                                    containerColor = ScholarlyGoldBright,
                                    contentColor = AcademicNavyDeep
                                ) {
                                    Text(roleUnread.toString())
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("role_chip_${role.wireValue.lowercase()}")
                )
            }
        }

        if (!hasNotificationPermission) {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = AcademicNavy
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.notifications_permission_banner),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRequestNotificationPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory),
                        modifier = Modifier.testTag("enable_notifications_button")
                    ) {
                        Text(stringResource(R.string.action_enable_notifications))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.tab_alerts), maxLines = 1)
                        if (activeUnreadCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Badge(
                                containerColor = ScholarlyGoldBright,
                                contentColor = AcademicNavyDeep
                            ) {
                                Text(activeUnreadCount.toString())
                            }
                        }
                    }
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(stringResource(R.string.tab_students), maxLines = 1) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Queries", maxLines = 1) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> AlertsTabContent(
                activeRole = activeRole,
                notifications = notifications,
                onMarkRead = { notif ->
                    if (!notif.read) {
                        viewModel.markNotificationRead(notif.id)
                    }
                    selectedTab = if (notif.relatedCollection == "students") 1 else 2
                },
                onMarkAllRead = { viewModel.markAllReadForActiveRole() },
                modifier = Modifier.weight(1f)
            )
            1 -> StudentsTabContent(
                activeRole = activeRole,
                students = students,
                onOpenAddStudent = { showAddStudentDialog = true },
                onDeleteStudent = { viewModel.deleteStudent(it.id) },
                onMessageFromStudent = { direction, receiverName, studentName ->
                    queryDraft = Triple(direction, receiverName, studentName)
                },
                onOpenQueriesTab = { selectedTab = 2 },
                modifier = Modifier.weight(1f)
            )
            2 -> QueriesTabContent(
                activeRole = activeRole,
                complaints = complaints,
                onOpenSendQuery = { direction ->
                    queryDraft = Triple(direction, direction.receiverRole.defaultDisplayName, "")
                },
                onReplyComplaint = { item -> replyTarget = item },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showEditNameDialog) {
        var editedName by remember(displayName) { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Set ${activeRole.label} Name") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("${activeRole.label} Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = WarmIvory),
                    onClick = {
                        viewModel.updateDisplayName(editedName)
                        showEditNameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddStudentDialog) {
        AddStudentDialog(
            isSubmitting = mutationState.isSubmitting,
            onDismiss = { if (!mutationState.isSubmitting) showAddStudentDialog = false },
            onSubmit = { studentName, className, rollNo, parentName, parentContact, notes ->
                viewModel.addStudentAndNotifyParent(
                    studentName = studentName,
                    className = className,
                    rollNo = rollNo,
                    parentName = parentName,
                    parentContact = parentContact,
                    notes = notes
                )
            }
        )
    }

    queryDraft?.let { (direction, receiverName, studentName) ->
        SendQueryDialog(
            activeRole = activeRole,
            initialDirection = direction,
            initialReceiverName = receiverName,
            initialStudentName = studentName,
            isSubmitting = mutationState.isSubmitting,
            onDismiss = { if (!mutationState.isSubmitting) queryDraft = null },
            onSubmit = { chosenDir, chosenReceiver, subject, message, cleanStudent ->
                viewModel.sendComplaintOrQuery(
                    direction = chosenDir,
                    receiverName = chosenReceiver,
                    subject = subject,
                    message = message,
                    studentName = cleanStudent
                )
            }
        )
    }

    replyTarget?.let { item ->
        ReplyComplaintDialog(
            complaint = item,
            isSubmitting = mutationState.isSubmitting,
            onDismiss = { if (!mutationState.isSubmitting) replyTarget = null },
            onSubmit = { newStatus, replyNote ->
                viewModel.respondToComplaint(
                    complaint = item,
                    newStatus = newStatus,
                    replyNote = replyNote
                )
            }
        )
    }
}
