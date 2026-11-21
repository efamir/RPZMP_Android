package ua.kpi.geothermal.pz03.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.geothermal.pz03.logic.GeothermalStationController

@Composable
fun GeothermalControlScreen() {
    var uiState by remember { mutableStateOf(GeothermalStationController.initial()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StationHeader(selectedUnit = uiState.selectedUnit)
        GeothermalDiagramCard(state = uiState)
        WellSelectorRow(
            selectedUnit = uiState.selectedUnit,
            onSelect = { uiState = GeothermalStationController.selectUnit(uiState, it) }
        )
        TurbineControlPanel(
            state = uiState,
            onAdjustValve = { uiState = GeothermalStationController.adjustValve(uiState, it) },
            onToggleCooling = { uiState = GeothermalStationController.toggleCooling(uiState) },
            onReset = { uiState = GeothermalStationController.reset() }
        )
    }
}
