package com.example.efficiency.ui.owner

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.ui.common.GroupHeader
import com.example.efficiency.ui.common.labelRes

fun LazyListScope.roleSections(
    members: List<MemberDto>,
    roleOf: (MemberDto) -> AccessRole?,
    memberContent: @Composable (MemberDto) -> Unit,
) {
    AccessRole.entries.reversed().forEach { role ->
        val inRole = members.filter { roleOf(it) == role }
        if (inRole.isEmpty()) return@forEach
        item(key = "role-$role") {
            GroupHeader(stringResource(R.string.role_section, stringResource(role.labelRes()), inRole.size))
        }
        items(inRole, key = { it.id }) { member -> memberContent(member) }
    }
}
