package com.example.efficiency.ui.owner

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto

fun LazyListScope.roleSections(
    members: List<MemberDto>,
    roleOf: (MemberDto) -> AccessRole?,
    memberContent: @Composable (MemberDto) -> Unit,
) {
    AccessRole.entries.reversed().forEach { role ->
        val inRole = members.filter { roleOf(it) == role }
        if (inRole.isEmpty()) return@forEach
        item(key = "role-$role") { RoleSectionHeader(role, inRole.size) }
        items(inRole, key = { it.id }) { member -> memberContent(member) }
    }
}
