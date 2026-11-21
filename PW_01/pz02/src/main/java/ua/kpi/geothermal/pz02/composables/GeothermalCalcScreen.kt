package ua.kpi.geothermal.pz02.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.kpi.geothermal.pz02.logic.GeothermalCalculator
import ua.kpi.geothermal.pz02.logic.GeothermalParameters
import java.util.Locale

/** Простий інженерний калькулятор геотермальної електростанції (ПЗ 2). */
@Composable
fun GeothermalCalcScreen() {
    var flowInput by remember { mutableStateOf("120.0") }
    var inletInput by remember { mutableStateOf("190.0") }
    var outletInput by remember { mutableStateOf("70.0") }
    var effInput by remember { mutableStateOf("22.0") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var result by remember {
        mutableStateOf(GeothermalCalculator.calculate(GeothermalParameters(120.0, 190.0, 70.0, 22.0)).getOrNull())
    }

    fun calculate() {
        val f = flowInput.toDoubleOrNull()
        val ti = inletInput.toDoubleOrNull()
        val to = outletInput.toDoubleOrNull()
        val e = effInput.toDoubleOrNull()
        if (f == null || ti == null || to == null || e == null) {
            errorText = "Введіть коректні числа."
            return
        }
        GeothermalCalculator.calculate(GeothermalParameters(f, ti, to, e))
            .onSuccess { result = it; errorText = null }
            .onFailure { errorText = it.message }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Калькулятор ГеоТЕС (Варіант 7)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { flowInput = "120.0"; inletInput = "190.0"; outletInput = "70.0"; effInput = "22.0"; calculate() },
                modifier = Modifier.weight(1f)
            ) { Text("Свердловина №1") }
            OutlinedButton(
                onClick = { flowInput = "165.0"; inletInput = "250.0"; outletInput = "75.0"; effInput = "26.0"; calculate() },
                modifier = Modifier.weight(1f)
            ) { Text("Свердловина №2") }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ParamField(flowInput, { flowInput = it }, "Витрата (кг/с)", Modifier.weight(1f))
            ParamField(effInput, { effInput = it }, "ККД (%)", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ParamField(inletInput, { inletInput = it }, "T входу (°C)", Modifier.weight(1f))
            ParamField(outletInput, { outletInput = it }, "T виходу (°C)", Modifier.weight(1f))
        }

        Button(onClick = { calculate() }, modifier = Modifier.fillMaxWidth()) {
            Text("Розрахувати")
        }

        errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        result?.let { res ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(String.format(Locale.US, "Теплова потужність: %.2f МВт", res.thermalPowerMw))
                    Text(String.format(Locale.US, "Електрична потужність: %.2f МВт", res.electricPowerMw))
                    Text(String.format(Locale.US, "ККД Карно: %.2f %%", res.carnotEfficiencyPercent))
                    Text(String.format(Locale.US, "Добовий виробіток: %.1f МВт·год", res.dailyEnergyMwh))
                }
            }
            Text("Добовий графік (MPAndroidChart):", style = MaterialTheme.typography.titleMedium)
            PowerBarChart(forecast = res.hourlyForecastMw)
        }
    }
}

@Composable
private fun ParamField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
