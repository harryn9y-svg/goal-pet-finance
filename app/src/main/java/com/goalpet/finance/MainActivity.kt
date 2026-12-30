package com.goalpet.finance

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.goalpet.finance.ui.GoalPetApp
import com.goalpet.finance.ui.theme.GoalPetFinanceTheme

class MainActivity : FragmentActivity() {

    var onAppBackgrounded: (() -> Unit)? = null
    var suppressNextAutoLock: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoalPetFinanceTheme {
                GoalPetApp()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            if (suppressNextAutoLock) {
                suppressNextAutoLock = false
            } else {
                onAppBackgrounded?.invoke()
            }
        }
    }
}
