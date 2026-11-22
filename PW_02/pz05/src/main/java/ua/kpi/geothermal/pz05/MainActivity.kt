package ua.kpi.geothermal.pz05

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.geothermal.pz05.model.StationSettings
import ua.kpi.geothermal.pz05.ui.MenuScreen
import ua.kpi.geothermal.pz05.ui.SettingsScreen
import ua.kpi.geothermal.pz05.ui.WellDetailScreen

/** Головна Activity з Jetpack Navigation Compose (ПЗ 5). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    var settings by remember { mutableStateOf(StationSettings()) }

                    NavHost(navController = navController, startDestination = "menu") {
                        composable("menu") {
                            MenuScreen(
                                settings = settings,
                                onOpenWell = { well, temp -> navController.navigate("well/$well/$temp") },
                                onOpenSettings = { navController.navigate("settings") }
                            )
                        }
                        composable(
                            route = "well/{wellName}/{temp}",
                            arguments = listOf(
                                navArgument("wellName") { type = NavType.StringType },
                                navArgument("temp") { type = NavType.IntType }
                            )
                        ) { backStack ->
                            val well = backStack.arguments?.getString("wellName") ?: "Well-A"
                            val temp = backStack.arguments?.getInt("temp") ?: 200
                            WellDetailScreen(
                                wellName = well,
                                tempC = temp,
                                alertThresholdC = settings.alertTempC,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                current = settings,
                                onSave = { updated ->
                                    settings = updated
                                    navController.popBackStack()
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
