package ua.kpi.geothermal.pz04.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.geothermal.pz04.logic.OperatorSession

private enum class AuthTab(val title: String) {
    LOGIN("Вхід"),
    REGISTER("Реєстрація")
}

/** Простий екран входу та реєстрації оператора геотермальної станції (ПЗ 4). */
@Composable
fun AuthRootScreen() {
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var session by remember { mutableStateOf<OperatorSession?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AuthHeader(
            title = "Авторизація оператора",
            subtitle = "Геотермальна електростанція (Варіант 7)"
        )

        if (session != null) {
            OperatorWelcomeCard(session = session!!, onLogout = { session = null })
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AuthTab.entries.forEach { tab ->
                    if (tab == activeTab) {
                        Button(onClick = { activeTab = tab }, modifier = Modifier.weight(1f)) {
                            Text(tab.title)
                        }
                    } else {
                        OutlinedButton(onClick = { activeTab = tab }, modifier = Modifier.weight(1f)) {
                            Text(tab.title)
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    when (activeTab) {
                        AuthTab.LOGIN -> LoginForm(onAuthenticated = { session = it })
                        AuthTab.REGISTER -> RegistrationForm(onRegistered = { session = it })
                    }
                }
            }
        }
    }
}
