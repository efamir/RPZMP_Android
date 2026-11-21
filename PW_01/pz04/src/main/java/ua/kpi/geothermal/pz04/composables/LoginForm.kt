package ua.kpi.geothermal.pz04.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz04.logic.AuthValidator
import ua.kpi.geothermal.pz04.logic.OperatorSession

/** Форма входу оператора геотермальної станції. */
@Composable
fun LoginForm(onAuthenticated: (OperatorSession) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AuthInputField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = "Електронна пошта",
            placeholder = "operator@geothermal.ua",
            keyboardType = KeyboardType.Email
        )

        PasswordInputField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = "Пароль доступу"
        )

        errorMessage?.let { AuthErrorBanner(message = it) }

        AuthSubmitButton(
            text = "Увійти",
            isLoading = isLoading,
            onClick = {
                val check = AuthValidator.validateLogin(email, password)
                if (!check.isValid) {
                    errorMessage = check.errorMessage
                    return@AuthSubmitButton
                }
                scope.launch {
                    isLoading = true
                    delay(650)
                    isLoading = false
                    onAuthenticated(
                        OperatorSession(
                            operatorName = "Черговий інженер",
                            email = email.trim(),
                            stationCode = "GEO-07"
                        )
                    )
                }
            }
        )
    }
}
