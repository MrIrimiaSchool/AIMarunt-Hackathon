package com.example.efficiency.data.session

import com.example.efficiency.data.remote.MemberDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Session(
    val accessToken: String,
    val member: MemberDto,
    val permissions: Set<String>,
) {
    fun can(permission: String) = permission in permissions
}

class SessionManager {

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    fun can(permission: String): Boolean = _session.value?.can(permission) == true

    fun start(session: Session) {
        _session.value = session
    }

    fun clear() {
        _session.value = null
    }
}
