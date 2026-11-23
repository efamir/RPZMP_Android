package ua.kpi.geothermal.pz11

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz11.auth.JwtTokenManager
import ua.kpi.geothermal.pz11.auth.createSecureApi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme { Surface(modifier = Modifier.fillMaxSize()) { JwtAuthScreen() } }
        }
    }
}

@Composable
fun JwtAuthScreen() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("jwt_prefs", Context.MODE_PRIVATE) }
    var login by remember { mutableStateOf("admin") }
    var token by remember { mutableStateOf(prefs.getString("jwt", null)) }
    var role by remember { mutableStateOf(JwtTokenManager.parseRoleAndValid(token).first) }
    var status by remember { mutableStateOf("Виберіть роль для тестування токена") }
    val api = remember { createSecureApi { token } }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("JWT Авторизація та ролі (ПЗ 11)", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Логін (admin або operator)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val issuedRole = if (login.trim().lowercase() == "admin") "admin" else "operator"
                    val t = JwtTokenManager.issueMockJwt(login, issuedRole)
                    token = t
                    role = issuedRole
                    prefs.edit().putString("jwt", t).apply()
                    status = "Видано JWT для ролі: $issuedRole"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Увійти") }
            OutlinedButton(
                onClick = {
                    token = JwtTokenManager.issueMockJwt(login, "operator", expired = true)
                    role = "guest"
                    status = "Встановлено протермінований токен"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Прострочений JWT") }
        }

        Button(
            onClick = {
                scope.launch {
                    status = try {
                        val res = api.getProtectedData()
                        "${res.message} (роль: ${res.role})"
                    } catch (e: Exception) {
                        "Доступ заборонено: ${e.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Запит захищеного API") }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Статус: $status")
                Text("Активна роль: $role", style = MaterialTheme.typography.bodySmall)
                if (role == "admin") {
                    Text("Панель адміністратора: керування аварійними клапанами доступне")
                } else {
                    Text("Режим перегляду телеметрії (без прав керування)")
                }
            }
        }
    }
}
