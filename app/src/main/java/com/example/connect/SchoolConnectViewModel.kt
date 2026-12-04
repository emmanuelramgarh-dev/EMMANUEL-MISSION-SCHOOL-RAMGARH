package com.example.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectMutationState(
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolConnectViewModel(
    private val repository: SchoolConnectRepository
) : ViewModel() {

    private val _activeRole = MutableStateFlow(repository.loadActiveRole())
    val activeRole: StateFlow<PortalRole> = _activeRole.asStateFlow()

    private val _displayName = MutableStateFlow(repository.loadDisplayName(_activeRole.value))
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    private val _mutationState = MutableStateFlow(ConnectMutationState())
    val mutationState: StateFlow<ConnectMutationState> = _mutationState.asStateFlow()

    val students: StateFlow<List<StudentRecord>> =
        repository.observeAllStudents()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val complaints: StateFlow<List<ComplaintQuery>> =
        _activeRole.flatMapLatest { role ->
            repository.observeComplaintsForRole(role)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val notifications: StateFlow<List<AppNotification>> =
        _activeRole.flatMapLatest { role ->
            repository.observeNotificationsForRole(role)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val totalUnreadCount: StateFlow<Int> =
        repository.observeTotalUnreadCount()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = 0
            )

    val unreadByRole: StateFlow<Map<PortalRole, Int>> =
        repository.observeUnreadCountsByRole()
            .map { counts ->
                counts.associate { PortalRole.fromWire(it.recipientRole) to it.unreadCount }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap()
            )

    fun selectRole(role: PortalRole) {
        repository.saveActiveRole(role)
        _activeRole.value = role
        _displayName.value = repository.loadDisplayName(role)
    }

    fun updateDisplayName(name: String) {
        val role = _activeRole.value
        repository.saveDisplayName(role, name)
        _displayName.value = repository.loadDisplayName(role)
    }

    fun addStudentAndNotifyParent(
        studentName: String,
        className: String,
        rollNo: String,
        parentName: String,
        parentContact: String,
        notes: String
    ) {
        viewModelScope.launch {
            _mutationState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = repository.addStudentAndNotifyParent(
                studentName = studentName,
                className = className,
                rollNo = rollNo,
                parentName = parentName,
                parentContact = parentContact,
                notes = notes,
                teacherName = _displayName.value
            )
            result.fold(
                onSuccess = {
                    _mutationState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Student added and Parent notified",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _mutationState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Could not add student"
                        )
                    }
                }
            )
        }
    }

    fun deleteStudent(studentId: Long) {
        viewModelScope.launch {
            repository.deleteStudent(studentId)
        }
    }

    fun sendComplaintOrQuery(
        direction: ComplaintDirection,
        receiverName: String,
        subject: String,
        message: String,
        studentName: String
    ) {
        viewModelScope.launch {
            _mutationState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = repository.sendComplaintAndNotify(
                direction = direction,
                receiverName = receiverName,
                subject = subject,
                message = message,
                studentName = studentName,
                senderName = _displayName.value
            )
            result.fold(
                onSuccess = {
                    _mutationState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "${direction.receiverRole.label} notified",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _mutationState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Failed to send message"
                        )
                    }
                }
            )
        }
    }

    fun respondToComplaint(
        complaint: ComplaintQuery,
        newStatus: ComplaintStatus,
        replyNote: String
    ) {
        viewModelScope.launch {
            _mutationState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = repository.respondToComplaintAndNotify(
                complaint = complaint,
                newStatus = newStatus,
                replyNote = replyNote,
                responderName = _displayName.value
            )
            result.fold(
                onSuccess = {
                    _mutationState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Updated to ${newStatus.label} and ${complaint.senderRoleEnum().label} notified",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _mutationState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Failed to update query"
                        )
                    }
                }
            )
        }
    }

    fun markNotificationRead(notificationId: Long) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllReadForActiveRole() {
        val role = _activeRole.value
        viewModelScope.launch {
            repository.markAllReadForRole(role)
        }
    }

    fun clearMutationMessages() {
        _mutationState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
