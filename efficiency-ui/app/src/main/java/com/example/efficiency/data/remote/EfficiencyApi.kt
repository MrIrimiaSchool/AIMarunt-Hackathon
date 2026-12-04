package com.example.efficiency.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface EfficiencyApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponseDto

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponseDto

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

    @GET("api/tasks")
    suspend fun getTasks(
        @Query("status") status: TaskStatus? = null,
        @Query("assigneeId") assigneeId: Int? = null,
    ): List<TaskDto>

    @GET("api/tasks/{id}")
    suspend fun getTask(@Path("id") id: Int): TaskDto

    @POST("api/tasks")
    suspend fun createTask(@Body request: CreateTaskRequest): TaskDto

    @PUT("api/tasks/{id}/assignee")
    suspend fun assignTask(@Path("id") id: Int, @Body request: AssignTaskRequest): TaskDto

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
