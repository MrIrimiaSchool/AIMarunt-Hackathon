package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.CreateMemberRequest
import com.example.efficiency.data.remote.CreateUserRequest
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.remote.SetRoleRequest

class MemberRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
) {

    suspend fun getMembers(): Result<List<MemberDto>> =
        errors.safeApiCall { api.getMembers() }

    suspend fun getMember(id: Int): Result<MemberDto> =
        errors.safeApiCall { api.getMember(id) }

    suspend fun createMember(name: String, type: MemberType, groupId: Int, role: AccessRole): Result<MemberDto> =
        errors.safeApiCall { api.createMember(CreateMemberRequest(name, type, groupId, role)) }

    suspend fun createUser(request: CreateUserRequest): Result<MemberDto> =
        errors.safeApiCall { api.createUser(request) }

    suspend fun setAccessRole(memberId: Int, role: AccessRole): Result<MemberDto> =
        errors.safeApiCall { api.setAccessRole(memberId, SetRoleRequest(role)) }
}
