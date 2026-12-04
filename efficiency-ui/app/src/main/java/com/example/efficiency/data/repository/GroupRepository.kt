package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.GroupRequest
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.SetRoleRequest

class GroupRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
) {

    suspend fun getGroups(): Result<List<GroupDto>> =
        errors.safeApiCall { api.getGroups() }

    suspend fun getGroup(id: Int): Result<GroupDto> =
        errors.safeApiCall { api.getGroup(id) }

    suspend fun getGroupMembers(groupId: Int): Result<List<MemberDto>> =
        errors.safeApiCall { api.getGroupMembers(groupId) }

    suspend fun createGroup(name: String, description: String?): Result<GroupDto> =
        errors.safeApiCall { api.createGroup(GroupRequest(name, description)) }

    suspend fun setMemberRole(groupId: Int, memberId: Int, role: AccessRole): Result<MemberDto> =
        errors.safeApiCall { api.setGroupMemberRole(groupId, memberId, SetRoleRequest(role)) }

    suspend fun removeMember(groupId: Int, memberId: Int): Result<Unit> =
        errors.safeApiCall { api.removeGroupMember(groupId, memberId) }
}
