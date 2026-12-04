package com.example.efficiency.data.session

import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus

val MaxGroupRole = AccessRole.Manager

val MemberDto.isOwner: Boolean get() = accessRole == AccessRole.Owner

fun MemberDto.groupRole(groupId: Int): AccessRole? = groups.firstOrNull { it.groupId == groupId }?.role

fun MemberDto.rankIn(groupId: Int): AccessRole? = if (isOwner) AccessRole.Owner else groupRole(groupId)

val MemberDto.canCreateTasks: Boolean get() = isOwner || groups.any { it.role >= AccessRole.TeamLead }

fun MemberDto.canCreateTasksIn(groupId: Int): Boolean = (rankIn(groupId) ?: AccessRole.Member) >= AccessRole.TeamLead

val MemberDto.managedGroups get() = groups.filter { it.role >= AccessRole.Manager }

val MemberDto.canAddMembers: Boolean get() = isOwner || managedGroups.isNotEmpty()

fun MemberDto.canDelegate(task: TaskDto, holderRank: AccessRole? = null): Boolean {
    if (task.status == TaskStatus.Done || task.remainingDelegations <= 0) return false
    val ownRank = rankIn(task.group.id) ?: return false
    if (ownRank == AccessRole.Member) return false
    val holder = task.assignee ?: task.createdBy
    return holder.id == id || isOwner || (holderRank != null && holderRank < ownRank)
}

fun MemberDto.canChangeStatus(task: TaskDto): Boolean =
    isOwner ||
        (task.assignee ?: task.createdBy).id == id ||
        task.createdBy.id == id ||
        task.delegations.any { it.from.id == id }

fun MemberDto.canReceiveFrom(delegator: MemberDto, groupId: Int): Boolean {
    val delegatorRank = delegator.rankIn(groupId) ?: return false
    val rank = rankIn(groupId) ?: return false
    return id != delegator.id && rank < delegatorRank
}

fun AccessRole.cappedToGroupRole(): AccessRole = if (this > MaxGroupRole) MaxGroupRole else this
