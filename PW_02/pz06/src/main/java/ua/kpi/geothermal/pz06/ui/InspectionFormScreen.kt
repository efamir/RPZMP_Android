package ua.kpi.geothermal.pz06.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz06.logic.FormValidator
import ua.kpi.geothermal.pz06.logic.InspectionErrors

/** Заголовок форми техогляду. */
@Composable
fun FormHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Багаторазове поле введення з підказкою та рядком помилки. */
@Composable
fun LabeledInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    helperText: String,
    error: String?,
    isPassword: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            isError = error != null,
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            supportingText = {
                Text(error ?: helperText)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Кнопка відправки форми з індикатором обробки даних. */
@Composable
fun SubmitBtn(isLoading: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Збереження...")
        } else {
            Text("Надіслати звіт")
        }
    }
}

/** Екран форми введення та перевірки даних для ГеоТЕС (ПЗ 6). */
@Composable
fun InspectionFormScreen() {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf(InspectionErrors()) }
    var isLoading by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormHeader("Журнал огляду свердловини", "Варіант 7 • Валідація форми (ПЗ 6)")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledInput(
                value = name,
                onValueChange = { name = it; savedMessage = null },
                label = "Оператор",
                helperText = "Мін. 3 символи",
                error = errors.nameError,
                modifier = Modifier.weight(1f)
            )
            LabeledInput(
                value = temp,
                onValueChange = { temp = it; savedMessage = null },
                label = "T (°C)",
                helperText = "80–350 °C",
                error = errors.tempError,
                modifier = Modifier.weight(1f)
            )
        }

        LabeledInput(
            value = email,
            onValueChange = { email = it; savedMessage = null },
            label = "Email",
            helperText = "Приклад: engineer@geothermal.ua",
            error = errors.emailError
        )

        LabeledInput(
            value = password,
            onValueChange = { password = it; savedMessage = null },
            label = "Код доступу (пароль)",
            helperText = "Мін. 6 символів, велика літера й цифра",
            error = errors.passwordError,
            isPassword = true
        )

        SubmitBtn(
            isLoading = isLoading,
            onClick = {
                val res = FormValidator.validate(name, email, temp, password)
                errors = res
                if (!res.hasErrors) {
                    scope.launch {
                        isLoading = true
                        delay(500)
                        isLoading = false
                        savedMessage = "Запис збережено: $name ($temp °C, $email)"
                    }
                }
            }
        )

        savedMessage?.let { msg ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(text = msg, modifier = Modifier.padding(12.dp))
            }
        }
    }
}
