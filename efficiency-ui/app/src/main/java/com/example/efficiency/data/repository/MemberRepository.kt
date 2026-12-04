package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.CreateMemberRequest
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType

class MemberRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
) {

    suspend fun getMembers(): Result<List<MemberDto>> =
        errors.safeApiCall { api.getMembers() }

    suspend fun createMember(name: String, type: MemberType): Result<MemberDto> =
        errors.safeApiCall { api.createMember(CreateMemberRequest(name, type)) }
}
