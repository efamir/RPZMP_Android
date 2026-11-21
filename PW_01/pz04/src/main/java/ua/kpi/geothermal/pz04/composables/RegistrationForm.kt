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

/** Форма реєстрації нового оператора у системі GeoThermal SCADA. */
@Composable
fun RegistrationForm(onRegistered: (OperatorSession) -> Unit) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var stationCode by remember { mutableStateOf("GEO-07") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AuthInputField(
            value = fullName,
            onValueChange = { fullName = it; errorMessage = null },
            label = "Ім'я оператора",
            placeholder = "Tymofii Kozinchenko"
        )
        AuthInputField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = "Електронна пошта",
            placeholder = "operator@geothermal.ua",
            keyboardType = KeyboardType.Email
        )
        AuthInputField(
            value = stationCode,
            onValueChange = { stationCode = it; errorMessage = null },
            label = "Код електростанції",
            placeholder = "GEO-07"
        )
        PasswordInputField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = "Пароль (мін. 6 символів і цифра)"
        )
        PasswordInputField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; errorMessage = null },
            label = "Підтвердження пароля"
        )

        errorMessage?.let { AuthErrorBanner(message = it) }

        AuthSubmitButton(
            text = "Зареєструватися",
            isLoading = isLoading,
            onClick = {
                val check = AuthValidator.validateRegistration(
                    fullName = fullName,
                    email = email,
                    stationCode = stationCode,
                    password = password,
                    confirmPassword = confirmPassword
                )
                if (!check.isValid) {
                    errorMessage = check.errorMessage
                    return@AuthSubmitButton
                }
                scope.launch {
                    isLoading = true
                    delay(650)
                    isLoading = false
                    onRegistered(
                        OperatorSession(
                            operatorName = fullName.trim(),
                            email = email.trim(),
                            stationCode = stationCode.trim().uppercase()
                        )
                    )
                }
            }
        )
    }
}
