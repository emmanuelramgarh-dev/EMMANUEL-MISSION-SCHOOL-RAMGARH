package com.example.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.WarmIvory

@Composable
fun AddStudentDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        studentName: String,
        className: String,
        rollNo: String,
        parentName: String,
        parentContact: String,
        notes: String
    ) -> Unit
) {
    var studentName by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var rollNo by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf("") }
    var parentContact by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Student & Notify Parent",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Saving a student links them to the Parent section and sends an immediate notification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it; validationError = null },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_student_name")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it; validationError = null },
                        label = { Text("Class / Sec *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_class_name")
                    )
                    OutlinedTextField(
                        value = rollNo,
                        onValueChange = { rollNo = it; validationError = null },
                        label = { Text("Roll No *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_roll_no")
                    )
                }
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it; validationError = null },
                    label = { Text("Parent / Guardian Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_parent_name")
                )
                OutlinedTextField(
                    value = parentContact,
                    onValueChange = { parentContact = it; validationError = null },
                    label = { Text("Parent Phone / ID (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_parent_contact")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Remarks (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcademicNavy,
                    contentColor = WarmIvory
                ),
                modifier = Modifier.testTag("submit_add_student_button"),
                onClick = {
                    val err = when {
                        studentName.isBlank() -> "Enter student name."
                        className.isBlank() -> "Enter class and section."
                        rollNo.isBlank() -> "Enter roll number."
                        parentName.isBlank() -> "Enter parent / guardian name."
                        !SchoolValidation.isValidContact(parentContact) -> "Contact must be 3–120 characters."
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        onSubmit(studentName, className, rollNo, parentName, parentContact, notes)
                    }
                }
            ) {
                Text(if (isSubmitting) "Saving…" else "Save & Notify")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SendQueryDialog(
    activeRole: PortalRole,
    initialDirection: ComplaintDirection,
    initialReceiverName: String,
    initialStudentName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        direction: ComplaintDirection,
        receiverName: String,
        subject: String,
        message: String,
        studentName: String
    ) -> Unit
) {
    val allowedDirections = remember(activeRole) {
        when (activeRole) {
            PortalRole.TEACHER -> listOf(
                ComplaintDirection.TEACHER_TO_PARENT,
                ComplaintDirection.TEACHER_TO_PRINCIPAL
            )
            PortalRole.PARENT -> listOf(ComplaintDirection.PARENT_TO_TEACHER)
            PortalRole.PRINCIPAL -> listOf(
                ComplaintDirection.TEACHER_TO_PRINCIPAL,
                ComplaintDirection.TEACHER_TO_PARENT,
                ComplaintDirection.PARENT_TO_TEACHER
            )
        }
    }

    var direction by remember(initialDirection) {
        mutableStateOf(
            if (initialDirection in allowedDirections) initialDirection else allowedDirections.first()
        )
    }
    var receiverName by remember(initialReceiverName, direction) {
        mutableStateOf(initialReceiverName.ifBlank { direction.receiverRole.defaultDisplayName })
    }
    var studentName by remember(initialStudentName) { mutableStateOf(initialStudentName) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Send Complaint or Query",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (allowedDirections.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allowedDirections.forEach { option ->
                            FilterChip(
                                selected = direction == option,
                                onClick = {
                                    direction = option
                                    if (receiverName.isBlank() ||
                                        PortalRole.entries.any { it.defaultDisplayName == receiverName }
                                    ) {
                                        receiverName = option.receiverRole.defaultDisplayName
                                    }
                                    validationError = null
                                },
                                label = { Text(option.label) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Route: ${direction.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = receiverName,
                    onValueChange = { receiverName = it; validationError = null },
                    label = { Text("Recipient (${direction.receiverRole.label})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_query_receiver_name")
                )
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Student Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; validationError = null },
                    label = { Text("Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_query_subject")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it; validationError = null },
                    label = { Text("Complaint / Query Details *") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("input_query_message")
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcademicNavy,
                    contentColor = WarmIvory
                ),
                modifier = Modifier.testTag("submit_send_query_button"),
                onClick = {
                    val err = when {
                        subject.trim().length < 2 -> "Enter a short subject (min 2 chars)."
                        message.trim().length < 2 -> "Enter message details (min 2 chars)."
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        onSubmit(direction, receiverName, subject, message, studentName)
                    }
                }
            ) {
                Text(if (isSubmitting) "Sending…" else "Send & Notify")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ReplyComplaintDialog(
    complaint: ComplaintQuery,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (status: ComplaintStatus, replyNote: String) -> Unit
) {
    var selectedStatus by remember(complaint.id) {
        mutableStateOf(
            if (complaint.statusEnum() == ComplaintStatus.OPEN) {
                ComplaintStatus.ACKNOWLEDGED
            } else {
                ComplaintStatus.RESOLVED
            }
        )
    }
    var replyNote by remember(complaint.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Respond to ${complaint.senderRoleEnum().label}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = complaint.subject,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = complaint.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (complaint.statusEnum() == ComplaintStatus.OPEN) {
                        FilterChip(
                            selected = selectedStatus == ComplaintStatus.ACKNOWLEDGED,
                            onClick = { selectedStatus = ComplaintStatus.ACKNOWLEDGED },
                            label = { Text("Acknowledge") }
                        )
                    }
                    FilterChip(
                        selected = selectedStatus == ComplaintStatus.RESOLVED,
                        onClick = { selectedStatus = ComplaintStatus.RESOLVED },
                        label = { Text("Resolve") }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = replyNote,
                    onValueChange = { replyNote = it },
                    label = { Text("Reply Note (notifies sender)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("input_reply_note")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcademicNavy,
                    contentColor = WarmIvory
                ),
                modifier = Modifier.testTag("submit_reply_button"),
                onClick = { onSubmit(selectedStatus, replyNote) }
            ) {
                Text(if (isSubmitting) "Updating…" else "Update & Notify")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}
