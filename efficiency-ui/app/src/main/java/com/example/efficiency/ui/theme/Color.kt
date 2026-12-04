package com.example.efficiency.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

val BrandNavy = Color(0xFF042C53)
val BrandAmber = Color(0xFFEF9F27)

@Composable
@ReadOnlyComposable
private fun pick(light: Color, dark: Color): Color = if (LocalDarkTheme.current) dark else light

val AuthBackground: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFF7F8FA), Color(0xFF0E1319))
val AuthField: Color
    @Composable @ReadOnlyComposable get() = pick(Color.White, Color(0xFF161D26))
val AuthFieldBorder: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFD5DAE1), Color(0xFF2C3642))
val AuthTextMuted: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFF6B7280), Color(0xFF9AA4B2))
val AuthInk: Color
    @Composable @ReadOnlyComposable get() = pick(BrandNavy, Color(0xFFE3EAF3))
val AuthButton: Color
    @Composable @ReadOnlyComposable get() = pick(BrandNavy, Color(0xFF1F5A96))

val RoleOwnerContainer: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFEEEDFE), Color(0xFF2E2A5C))
val RoleOwnerContent: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFF3C3489), Color(0xFFCECBF6))
val RoleManagerContainer: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFE1F5EE), Color(0xFF0E3A30))
val RoleManagerContent: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFF085041), Color(0xFF9FE1CB))
val RoleTeamLeadContainer: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFFAECE7), Color(0xFF4A2112))
val RoleTeamLeadContent: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFF712B13), Color(0xFFF5C4B3))
val RoleMemberContainer: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFF1EFE8), Color(0xFF34342F))
val RoleMemberContent: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFF444441), Color(0xFFD3D1C7))
val AiBadgeContainer: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFFFBEAF0), Color(0xFF4B1A2C))
val AiBadgeContent: Color
    @Composable @ReadOnlyComposable get() = pick(Color(0xFF72243E), Color(0xFFF4C0D1))
