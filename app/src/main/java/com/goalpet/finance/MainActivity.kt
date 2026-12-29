package com.goalpet.finance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.goalpet.finance.ui.GoalPetApp
import com.goalpet.finance.ui.theme.GoalPetFinanceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoalPetFinanceTheme {
                GoalPetApp()
            }
        }
    }
}
