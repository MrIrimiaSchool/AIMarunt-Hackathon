package com.example.efficiency.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface EfficiencyApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponseDto

    @GET("api/auth/me")
    suspend fun me(): MemberDto

    @GET("api/health")
    suspend fun health(): HealthDto

    @GET("api/members")
    suspend fun getMembers(): List<MemberDto>

    @GET("api/members/{id}")
    suspend fun getMember(@Path("id") id: Int): MemberDto

    @POST("api/members")
    suspend fun createMember(@Body request: CreateMemberRequest): MemberDto

    @POST("api/members/users")
    suspend fun createUser(@Body request: CreateUserRequest): MemberDto

    @PUT("api/members/{id}/access-role")
    suspend fun setAccessRole(@Path("id") id: Int, @Body request: SetRoleRequest): MemberDto

    @GET("api/groups")
    suspend fun getGroups(): List<GroupDto>

    @GET("api/groups/{id}")
    suspend fun getGroup(@Path("id") id: Int): GroupDto

    @GET("api/groups/{id}/members")
    suspend fun getGroupMembers(@Path("id") id: Int): List<MemberDto>

    @POST("api/groups")
    suspend fun createGroup(@Body request: GroupRequest): GroupDto

    @PUT("api/groups/{id}/members/{memberId}")
    suspend fun setGroupMemberRole(
        @Path("id") groupId: Int,
        @Path("memberId") memberId: Int,
        @Body request: SetRoleRequest,
    ): MemberDto

    @DELETE("api/groups/{id}/members/{memberId}")
    suspend fun removeGroupMember(@Path("id") groupId: Int, @Path("memberId") memberId: Int)

    @GET("api/tasks")
    suspend fun getTasks(
        @Query("status") status: TaskStatus? = null,
        @Query("assigneeId") assigneeId: Int? = null,
        @Query("groupId") groupId: Int? = null,
    ): List<TaskDto>

    @GET("api/tasks/{id}")
    suspend fun getTask(@Path("id") id: Int): TaskDto

    @POST("api/tasks")
    suspend fun createTask(@Body request: CreateTaskRequest): TaskDto

    @PUT("api/tasks/{id}/assignee")
    suspend fun delegateTask(@Path("id") id: Int, @Body request: AssignTaskRequest): TaskDto

    @PUT("api/tasks/{id}/status")
    suspend fun updateStatus(@Path("id") id: Int, @Body request: UpdateStatusRequest): TaskDto

    @GET("api/notifications")
    suspend fun getNotifications(@Query("unreadOnly") unreadOnly: Boolean = false): List<NotificationDto>

    @GET("api/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): UnreadCountDto

    @PUT("api/notifications/{id}/read")
    suspend fun markNotificationAsRead(@Path("id") id: Int): NotificationDto

    @PUT("api/notifications/read-all")
    suspend fun markAllNotificationsAsRead()
}
