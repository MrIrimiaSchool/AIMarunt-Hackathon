package com.example.efficiency.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.remote.TaskStatus

private val PriorityHigh = Color(0xFFD32F2F)
private val PriorityMedium = Color(0xFFFFB300)
private val PriorityLow = Color(0xFF9E9E9E)

@Composable
fun PriorityBadge(priority: TaskPriority, modifier: Modifier = Modifier) {
    val (background, content) = when (priority) {
        TaskPriority.High -> PriorityHigh to Color.White
        TaskPriority.Medium -> PriorityMedium to Color.Black
        TaskPriority.Low -> PriorityLow to Color.Black
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = background, contentColor = content) {
        Text(
            text = stringResource(priority.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun StatusChip(status: TaskStatus, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = stringResource(status.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun AssigneeLabel(assignee: MemberDto?, modifier: Modifier = Modifier) {
    if (assignee == null) {
        Text(
            text = stringResource(R.string.unassigned),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MemberIcon(assignee.type, Modifier.size(18.dp))
        Text(text = assignee.name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun MemberIcon(type: MemberType, modifier: Modifier = Modifier) {
    Icon(
        imageVector = type.icon(),
        contentDescription = stringResource(type.labelRes()),
        modifier = modifier,
        tint = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun MemberListItem(
    member: MemberDto,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    supportingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    ListItem(
        modifier = modifier,
        supportingContent = { Text(supportingText ?: stringResource(member.type.labelRes())) },
        leadingContent = { MemberIcon(member.type) },
        trailingContent = if (isSelected) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.cd_current_assignee),
                )
            }
        } else {
            trailingContent
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) {
        Text(member.name)
    }
}

@Composable
fun GroupHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

fun LazyListScope.groupedMembers(
    members: List<MemberDto>,
    memberContent: @Composable (MemberDto) -> Unit,
) {
    val (humans, agents) = members.partition { it.type == MemberType.Human }
    listOf(R.string.group_humans to humans, R.string.group_agents to agents).forEach { (titleRes, group) ->
        if (group.isEmpty()) return@forEach
        item(key = "header-$titleRes") { GroupHeader(stringResource(titleRes)) }
        items(group, key = { it.id }) { member -> memberContent(member) }
    }
}

@Composable
fun MemberTypeSelector(
    selected: MemberType,
    onSelected: (MemberType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val types = MemberType.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        types.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelected(type) },
                shape = SegmentedButtonDefaults.itemShape(index, types.size),
                label = { Text(stringResource(type.labelRes())) },
            )
        }
    }
}

@Composable
fun CharacterCounter(length: Int, max: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.char_counter, length, max),
        textAlign = TextAlign.End,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun LoadingContent(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun MessageContent(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ErrorContent(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
fun ButtonProgress(modifier: Modifier = Modifier) {
    CircularProgressIndicator(modifier = modifier.size(20.dp), strokeWidth = 2.dp)
}

@Composable
fun <T> ChoiceChipsRow(
    options: List<T>,
    selected: T?,
    onSelected: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelected(option) },
                label = { Text(label(option)) },
                enabled = enabled,
                shape = RoundedCornerShape(50),
            )
        }
    }
}

@Composable
fun RoleChips(
    roles: List<AccessRole>,
    selected: AccessRole?,
    onSelected: (AccessRole) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ChoiceChipsRow(
        options = roles,
        selected = selected,
        onSelected = onSelected,
        label = { stringResource(it.labelRes()) },
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun GroupChips(
    groups: List<GroupDto>,
    selectedId: Int?,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ChoiceChipsRow(
        options = groups,
        selected = groups.firstOrNull { it.id == selectedId },
        onSelected = { onSelected(it.id) },
        label = { it.name },
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = modifier)
}

@Composable
fun HintText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
