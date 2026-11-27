package com.firli.modulku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.ModulKuTheme
import com.firli.modulku.navigation.ModulKuNavGraph
import com.firli.modulku.utils.configureAppCheck
import com.firli.modulku.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before any Compose/ViewModel/Firebase initialization
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory)
            val themeSettings by authViewModel.appThemeSettings.collectAsStateWithLifecycle()
            val darkTheme = themeSettings.darkThemeOverride ?: isSystemInDarkTheme()

            ModulKuTheme(darkTheme = darkTheme) {
                ModulKuNavGraph(authViewModel = authViewModel)
            }
        }
    }
}
