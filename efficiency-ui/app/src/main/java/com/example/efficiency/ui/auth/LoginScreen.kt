package com.example.efficiency.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.theme.AuthBackground
import com.example.efficiency.ui.theme.AuthFieldBorder
import com.example.efficiency.ui.theme.AuthTextMuted
import com.example.efficiency.ui.theme.BrandAmber
import com.example.efficiency.ui.theme.BrandNavy
import com.example.efficiency.ui.theme.EfficiencyTheme

private val FieldShape = RoundedCornerShape(12.dp)

@Composable
fun LoginRoute(
    onCreateAccount: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginScreen(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onLogin = viewModel::onLogin,
        onCreateAccount = onCreateAccount,
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLogin: () -> Unit,
    onCreateAccount: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        if (state.canSubmit) {
            focusManager.clearFocus()
            onLogin()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBackground)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            contentAlignment = Alignment.Center,
        ) {
            Wordmark()
        }

        Text(
            text = stringResource(R.string.login_welcome),
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = BrandNavy,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.login_subtitle),
            fontSize = 14.sp,
            color = AuthTextMuted,
        )

        Spacer(Modifier.height(24.dp))

        LoginTextField(
            value = state.username,
            onValueChange = onUsernameChange,
            placeholder = stringResource(R.string.field_username),
            icon = Icons.Outlined.Person,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        )

        Spacer(Modifier.height(12.dp))

        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            isVisible = state.isPasswordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            enabled = !state.isLoading,
            label = null,
            placeholder = { Text(stringResource(R.string.field_password)) },
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            shape = FieldShape,
            colors = loginFieldColors(),
            onDone = submit,
        )

        if (state.error != null) {
            Text(
                text = state.error,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Spacer(Modifier.height(24.dp))

        PrimaryButton(
            text = stringResource(R.string.login_button),
            enabled = state.canSubmit,
            isLoading = state.isLoading,
            onClick = submit,
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(32.dp))

        CreateAccountRow(onCreateAccount = onCreateAccount, enabled = !state.isLoading)

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = BrandNavy)) { append(stringResource(R.string.wordmark)) }
            withStyle(SpanStyle(color = BrandAmber)) { append(".") }
        },
        fontSize = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1).sp,
        modifier = modifier,
    )
}

@Composable
private fun loginFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    disabledContainerColor = Color.White,
    focusedBorderColor = BrandNavy,
    unfocusedBorderColor = AuthFieldBorder,
    focusedLeadingIconColor = BrandNavy,
    unfocusedLeadingIconColor = AuthTextMuted,
    focusedTrailingIconColor = BrandNavy,
    unfocusedTrailingIconColor = AuthTextMuted,
    cursorColor = BrandNavy,
    focusedTextColor = BrandNavy,
    unfocusedTextColor = BrandNavy,
    focusedPlaceholderColor = AuthTextMuted,
    unfocusedPlaceholderColor = AuthTextMuted,
)

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        singleLine = true,
        enabled = enabled,
        shape = FieldShape,
        colors = loginFieldColors(),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = FieldShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandNavy,
            contentColor = Color.White,
            disabledContainerColor = BrandNavy.copy(alpha = 0.35f),
            disabledContentColor = Color.White,
        ),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CreateAccountRow(onCreateAccount: () -> Unit, enabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.no_account), color = AuthTextMuted, fontSize = 13.sp)
        TextButton(
            onClick = onCreateAccount,
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.create_account),
                color = BrandNavy,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginScreenPreview() {
    EfficiencyTheme {
        LoginScreen(
            state = LoginUiState(username = "admin", error = "Invalid username or password."),
            onUsernameChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLogin = {},
            onCreateAccount = {},
        )
    }
}
