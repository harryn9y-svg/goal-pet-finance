package com.goalpet.finance.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.goalpet.finance.MainActivity

object WidgetUpdater {
    const val EXTRA_WIDGET_ACTION = "com.goalpet.finance.EXTRA_WIDGET_ACTION"
    const val EXTRA_GOAL_ID = "com.goalpet.finance.EXTRA_GOAL_ID"

    const val ACTION_QUICK_VOICE = "QUICK_VOICE"
    const val ACTION_QUICK_ADD = "QUICK_ADD"
    const val ACTION_OPEN_GOAL = "OPEN_GOAL"
    const val ACTION_OPEN_HOME = "OPEN_HOME"

    fun createLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        goalId: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, action)
            if (!goalId.isNullOrBlank()) {
                putExtra(EXTRA_GOAL_ID, goalId)
            }
            // Unique action string ensures Android doesn't coalesce distinct PendingIntents
            this.action = "com.goalpet.finance.widget.$action.${goalId ?: "default"}"
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        listOf(
            QuickVoiceWidgetProvider::class.java,
            GoalCompanionWidgetProvider::class.java
        ).forEach { providerClass ->
            val component = ComponentName(appContext, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val updateIntent = Intent(appContext, providerClass).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(updateIntent)
            }
        }
    }
}
