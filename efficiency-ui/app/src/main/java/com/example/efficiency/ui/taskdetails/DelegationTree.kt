package com.example.efficiency.ui.taskdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.efficiency.R
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.session.groupRole
import com.example.efficiency.ui.common.Pill
import com.example.efficiency.ui.common.RolePill
import com.example.efficiency.ui.common.UserAvatar
import com.example.efficiency.ui.common.formatCreatedAt

private val AvatarSize = 40.dp
private val LevelIndent = 28.dp
private val NodeGap = 22.dp
private val CornerRadius = 10.dp

private data class ChainNode(val member: MemberDto, val caption: String)

@Composable
fun DelegationTree(task: TaskDto, people: Map<Int, MemberDto>, modifier: Modifier = Modifier) {
    val nodes = buildList {
        add(ChainNode(people[task.createdBy.id] ?: task.createdBy, stringResource(R.string.chain_created, formatCreatedAt(task.createdAt))))
        task.delegations.sortedBy { it.step }.forEach { delegation ->
            add(
                ChainNode(
                    people[delegation.to.id] ?: delegation.to,
                    stringResource(R.string.chain_delegated_by, delegation.from.name, formatCreatedAt(delegation.delegatedAt)),
                ),
            )
        }
    }
    val showPending = task.assignee == null && task.status != TaskStatus.Done
    val lineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        nodes.forEachIndexed { index, node ->
            val isHolder = index == nodes.lastIndex
            TreeRow(
                level = index,
                hasNext = !isHolder || showPending,
                lineColor = lineColor,
                avatar = {
                    UserAvatar(
                        member = node.member,
                        size = AvatarSize,
                        modifier = if (isHolder) {
                            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        } else {
                            Modifier
                        },
                    )
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = node.member.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    val role = people[node.member.id]?.let { it.groupRole(task.group.id) ?: it.accessRole }
                    if (role != null) {
                        Spacer(Modifier.width(8.dp))
                        RolePill(role)
                    }
                }
                Text(
                    text = node.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isHolder && !showPending) {
                    Spacer(Modifier.height(6.dp))
                    Pill(
                        text = stringResource(if (task.status == TaskStatus.Done) R.string.holder_done else R.string.holder_now),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (showPending) {
            TreeRow(
                level = nodes.size,
                hasNext = false,
                lineColor = lineColor,
                avatar = { PendingAvatar(lineColor) },
            ) {
                Text(
                    text = stringResource(R.string.chain_unassigned),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.chain_unassigned_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TreeRow(
    level: Int,
    hasNext: Boolean,
    lineColor: Color,
    avatar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val indent = LevelIndent * level
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = 2.dp.toPx()
                val radius = AvatarSize.toPx() / 2
                val left = indent.toPx()
                val centerX = left + radius
                if (level > 0) {
                    val parentX = centerX - LevelIndent.toPx()
                    val corner = CornerRadius.toPx()
                    val elbow = Path().apply {
                        moveTo(parentX, 0f)
                        lineTo(parentX, radius - corner)
                        quadraticTo(parentX, radius, parentX + corner, radius)
                        lineTo(left - 4.dp.toPx(), radius)
                    }
                    drawPath(elbow, lineColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
                }
                if (hasNext) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centerX, radius * 2 + 4.dp.toPx()),
                        end = Offset(centerX, size.height),
                        strokeWidth = stroke,
                    )
                }
            }
            .padding(start = indent, bottom = if (hasNext) NodeGap else 0.dp),
    ) {
        avatar()
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) { content() }
    }
}

@Composable
private fun PendingAvatar(color: Color) {
    Box(
        modifier = Modifier
            .size(AvatarSize)
            .drawBehind {
                drawCircle(
                    color = color,
                    radius = size.minDimension / 2 - 1.dp.toPx(),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.PersonOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun DelegationMeter(used: Int, total: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(total) { index ->
            Box(
                Modifier
                    .size(width = 14.dp, height = 6.dp)
                    .background(
                        color = if (index < used) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(3.dp),
                    ),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.delegations_used, used, total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun StatusTrack(status: TaskStatus, modifier: Modifier = Modifier) {
    val steps = TaskStatus.entries
    val reached = steps.indexOf(status)
    val active = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { index, _ ->
                if (index > 0) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(if (index <= reached) active else idle),
                    )
                }
                val isCurrent = index == reached
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 14.dp else 10.dp)
                        .then(
                            if (index <= reached) {
                                Modifier.background(active, CircleShape)
                            } else {
                                Modifier.border(2.dp, idle, CircleShape)
                            },
                        )
                        .then(
                            if (isCurrent) {
                                Modifier.border(3.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row {
            steps.forEachIndexed { index, step ->
                if (index > 0) Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(step.trackLabelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (index == reached) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

private fun TaskStatus.trackLabelRes(): Int = when (this) {
    TaskStatus.ToDo -> R.string.status_todo
    TaskStatus.InProgress -> R.string.status_in_progress
    TaskStatus.Done -> R.string.status_done
}
