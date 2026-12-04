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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Person2
import androidx.compose.material.icons.rounded.Person3
import androidx.compose.material.icons.rounded.Person4
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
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
    @Composable @ReadOnlyComposable get() = when (this) {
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

private val personIcons = listOf(
    Icons.Rounded.Person,
    Icons.Rounded.Person2,
    Icons.Rounded.Person3,
    Icons.Rounded.Person4,
)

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
            Icon(
                imageVector = personIcons[member.id.mod(personIcons.size)],
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(size * 0.62f),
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
