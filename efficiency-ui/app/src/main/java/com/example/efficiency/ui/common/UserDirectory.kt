package com.example.efficiency.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto

data class DirectoryFilter(
    val query: String = "",
    val role: AccessRole? = null,
)

fun List<MemberDto>.filteredBy(filter: DirectoryFilter): List<MemberDto> {
    val query = filter.query.trim()
    return filter { member ->
        (filter.role == null || member.accessRole == filter.role) &&
            (
                query.isEmpty() ||
                    member.name.contains(query, ignoreCase = true) ||
                    member.email.orEmpty().contains(query, ignoreCase = true) ||
                    member.username.orEmpty().contains(query, ignoreCase = true)
                )
    }
}

@Composable
fun directorySummary(members: List<MemberDto>): String {
    val agents = members.count { it.isAi }
    val humans = members.size - agents
    return stringResource(
        R.string.member_role_line,
        pluralStringResource(R.plurals.users_count, humans, humans),
        pluralStringResource(R.plurals.agents_count, agents, agents),
    )
}

@Composable
fun UserDirectory(
    members: List<MemberDto>,
    filter: DirectoryFilter,
    onQueryChange: (String) -> Unit,
    onRoleFilterChange: (AccessRole?) -> Unit,
    modifier: Modifier = Modifier,
    onUserClick: ((MemberDto) -> Unit)? = null,
) {
    val visible = members.filteredBy(filter)
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchField(
                query = filter.query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.search_users),
                modifier = Modifier.weight(1f),
            )
            RoleFilterButton(members = members, selected = filter.role, onSelected = onRoleFilterChange)
        }
        filter.role?.let { role ->
            ActiveRoleFilter(
                role = role,
                onClear = { onRoleFilterChange(null) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (visible.isEmpty()) {
            EmptyResults(stringResource(R.string.no_matching_users), Modifier.fillMaxSize())
        } else {
            LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp)) {
                items(visible, key = { it.id }) { member ->
                    UserRow(member = member, onClick = onUserClick?.let { { it(member) } })
                    RowDivider()
                }
            }
        }
    }
}

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier,
    )
}

@Composable
private fun RoleFilterButton(members: List<MemberDto>, selected: AccessRole?, onSelected: (AccessRole?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        BadgedBox(badge = { if (selected != null) Badge() }) {
            FilledTonalIconButton(onClick = { expanded = true }) {
                Icon(Icons.Outlined.FilterList, contentDescription = stringResource(R.string.cd_filter_roles))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RoleMenuItem(
                label = stringResource(R.string.filter_all_users),
                count = members.size,
                dotColor = MaterialTheme.colorScheme.outline,
                selected = selected == null,
                onClick = {
                    expanded = false
                    onSelected(null)
                },
            )
            AccessRole.entries.reversed().forEach { role ->
                RoleMenuItem(
                    label = stringResource(role.labelRes()),
                    count = members.count { it.accessRole == role },
                    dotColor = role.colors.content,
                    selected = selected == role,
                    onClick = {
                        expanded = false
                        onSelected(role)
                    },
                )
            }
        }
    }
}

@Composable
private fun RoleMenuItem(label: String, count: Int, dotColor: Color, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.role_filter, label, count)) },
        onClick = onClick,
        leadingIcon = { Box(Modifier.size(10.dp).background(dotColor, CircleShape)) },
        trailingIcon = if (selected) {
            { Icon(Icons.Outlined.Check, contentDescription = null) }
        } else {
            null
        },
    )
}

@Composable
private fun ActiveRoleFilter(role: AccessRole, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val colors = role.colors
    InputChip(
        selected = true,
        onClick = onClear,
        label = { Text(stringResource(role.labelRes())) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_clear_filter),
                modifier = Modifier.size(18.dp),
            )
        },
        shape = RoundedCornerShape(50),
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = colors.container,
            selectedLabelColor = colors.content,
            selectedTrailingIconColor = colors.content,
        ),
        border = null,
        modifier = modifier,
    )
}

@Composable
fun UserRow(
    member: MemberDto,
    onClick: (() -> Unit)?,
    role: AccessRole = member.accessRole,
    supportingText: String? = null,
    showRole: Boolean = true,
) {
    val subtitle = supportingText ?: when {
        member.groups.isNotEmpty() -> member.groups.joinToString(", ") { it.groupName }
        !member.email.isNullOrBlank() -> member.email
        else -> stringResource(R.string.no_group)
    }
    ListItem(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        leadingContent = { UserAvatar(member) },
        supportingContent = if (subtitle.isNotEmpty()) {
            { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        } else {
            null
        },
        trailingContent = if (showRole) {
            { RolePill(role) }
        } else {
            null
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = member.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (member.isAi) {
                Spacer(Modifier.width(6.dp))
                AiPill()
            }
        }
    }
}

@Composable
fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
fun EmptyResults(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
