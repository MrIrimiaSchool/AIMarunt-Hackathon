package com.example.efficiency.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.ui.theme.AiBadgeContainer
import com.example.efficiency.ui.theme.AiBadgeContent
import com.example.efficiency.ui.theme.RoleManagerContainer
import com.example.efficiency.ui.theme.RoleManagerContent
import com.example.efficiency.ui.theme.RoleMemberContainer
import com.example.efficiency.ui.theme.RoleMemberContent
import com.example.efficiency.ui.theme.RoleOwnerContainer
import com.example.efficiency.ui.theme.RoleOwnerContent
import com.example.efficiency.ui.theme.RoleTeamLeadContainer
import com.example.efficiency.ui.theme.RoleTeamLeadContent

data class RoleColors(val container: Color, val content: Color)

val AccessRole.colors: RoleColors
    get() = when (this) {
        AccessRole.Owner -> RoleColors(RoleOwnerContainer, RoleOwnerContent)
        AccessRole.Manager -> RoleColors(RoleManagerContainer, RoleManagerContent)
        AccessRole.TeamLead -> RoleColors(RoleTeamLeadContainer, RoleTeamLeadContent)
        AccessRole.Member -> RoleColors(RoleMemberContainer, RoleMemberContent)
    }

@StringRes
fun AccessRole.shortLabelRes(): Int = when (this) {
    AccessRole.TeamLead -> R.string.role_team_lead_short
    else -> labelRes()
}

@StringRes
fun AccessRole.descriptionRes(): Int = when (this) {
    AccessRole.Owner -> R.string.role_owner_description
    AccessRole.Manager -> R.string.role_manager_description
    AccessRole.TeamLead -> R.string.role_team_lead_description
    AccessRole.Member -> R.string.role_member_description
}

val MemberDto.isAi: Boolean get() = type == MemberType.Agent

val MemberDto.initials: String
    get() = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

@Composable
fun UserAvatar(member: MemberDto, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val colors = member.accessRole.colors
    val container = if (member.isAi) MaterialTheme.colorScheme.surfaceVariant else colors.container
    val content = if (member.isAi) MaterialTheme.colorScheme.onSurfaceVariant else colors.content
    Box(
        modifier = modifier.size(size).background(container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (member.isAi) {
            Icon(
                imageVector = Icons.Outlined.SmartToy,
                contentDescription = stringResource(R.string.member_agent),
                tint = content,
                modifier = Modifier.size(size * 0.5f),
            )
        } else {
            Text(
                text = member.initials,
                color = content,
                fontWeight = FontWeight.Medium,
                fontSize = (size.value * 0.34f).sp,
            )
        }
    }
}

@Composable
fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = content,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun RolePill(role: AccessRole, modifier: Modifier = Modifier) {
    val colors = role.colors
    Pill(stringResource(role.labelRes()), colors.container, colors.content, modifier)
}

@Composable
fun AiPill(modifier: Modifier = Modifier) {
    Pill(stringResource(R.string.ai_badge), AiBadgeContainer, AiBadgeContent, modifier)
}

@Composable
fun GroupAvatar(group: GroupDto, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val palette = AccessRole.entries.map { it.colors }
    val colors = palette[group.id.mod(palette.size)]
    Box(
        modifier = modifier.size(size).background(colors.container, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = group.name.trim().take(1).uppercase().ifEmpty { "?" },
            color = colors.content,
            fontWeight = FontWeight.Medium,
            fontSize = (size.value * 0.4f).sp,
        )
    }
}
