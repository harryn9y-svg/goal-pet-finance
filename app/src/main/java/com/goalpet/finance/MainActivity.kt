package com.goalpet.finance

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.goalpet.finance.ui.GoalPetApp
import com.goalpet.finance.ui.theme.GoalPetFinanceTheme
import com.goalpet.finance.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WidgetLaunchRequest(
    val action: String,
    val goalId: String? = null,
    val token: Long = System.nanoTime()
)

class MainActivity : FragmentActivity() {

    var onAppBackgrounded: (() -> Unit)? = null
    var suppressNextAutoLock: Boolean = false

    private val _widgetLaunchRequest = MutableStateFlow<WidgetLaunchRequest?>(null)
    val widgetLaunchRequest = _widgetLaunchRequest.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetIntent(intent)
        setContent {
            GoalPetFinanceTheme {
                GoalPetApp(
                    widgetLaunchRequestFlow = widgetLaunchRequest,
                    onConsumeWidgetRequest = { _widgetLaunchRequest.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val action = intent?.getStringExtra(WidgetUpdater.EXTRA_WIDGET_ACTION) ?: return
        val goalId = intent.getStringExtra(WidgetUpdater.EXTRA_GOAL_ID)
        _widgetLaunchRequest.value = WidgetLaunchRequest(action = action, goalId = goalId)
        intent.removeExtra(WidgetUpdater.EXTRA_WIDGET_ACTION)
        intent.removeExtra(WidgetUpdater.EXTRA_GOAL_ID)
    }

    override fun onStop() {
        super.onStop()
        WidgetUpdater.refreshAll(this)
        if (!isChangingConfigurations) {
            if (suppressNextAutoLock) {
                suppressNextAutoLock = false
            } else {
                onAppBackgrounded?.invoke()
            }
        }
    }
}
