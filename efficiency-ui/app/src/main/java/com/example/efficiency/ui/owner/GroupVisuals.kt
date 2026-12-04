package com.example.efficiency.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.session.groupRole
import com.example.efficiency.ui.common.UserAvatar
import com.example.efficiency.ui.common.colors
import com.example.efficiency.ui.common.labelRes

private const val STACK_LIMIT = 5

@Composable
fun AvatarStack(members: List<MemberDto>, modifier: Modifier = Modifier, size: Dp = 30.dp) {
    val shown = members.take(STACK_LIMIT)
    val hidden = members.size - shown.size
    val step = size * 0.68f
    val ring = MaterialTheme.colorScheme.surface
    val slots = shown.size + if (hidden > 0) 1 else 0
    Box(modifier = modifier.width(if (slots == 0) 0.dp else step * (slots - 1) + size).height(size)) {
        shown.forEachIndexed { index, member ->
            UserAvatar(
                member = member,
                size = size,
                modifier = Modifier.padding(start = step * index).border(2.dp, ring, CircleShape),
            )
        }
        if (hidden > 0) {
            Box(
                modifier = Modifier
                    .padding(start = step * shown.size)
                    .size(size)
                    .border(2.dp, ring, CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.more_count, hidden),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun GroupCard(summary: GroupSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val group = summary.group
    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pluralStringResource(R.plurals.members_count, summary.members.size, summary.members.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (group.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = group.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarStack(summary.members)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = leadLine(summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun leadLine(summary: GroupSummary): String {
    val groupId = summary.group.id
    val lead = listOf(AccessRole.Manager, AccessRole.TeamLead).firstNotNullOfOrNull { role ->
        summary.members.filter { it.groupRole(groupId) == role }.takeIf { it.isNotEmpty() }?.let { role to it }
    } ?: return stringResource(R.string.group_no_lead)
    val (role, people) = lead
    val roleLabel = stringResource(role.labelRes()).lowercase()
    return if (people.size == 1) {
        stringResource(R.string.group_led_by, people.first().name, roleLabel)
    } else {
        stringResource(R.string.group_led_by_more, people.first().name, people.size - 1)
    }
}

data class GroupStat(val value: String, val label: String)

@Composable
fun GroupStats(stats: List<GroupStat>, modifier: Modifier = Modifier) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            stats.forEachIndexed { index, stat ->
                if (index > 0) {
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(stat.value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
                    Text(
                        text = stat.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun RoleSectionHeader(role: AccessRole, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).background(role.colors.content, CircleShape))
        Text(
            text = stringResource(role.labelRes()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
