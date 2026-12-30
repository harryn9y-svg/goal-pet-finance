package com.goalpet.finance.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.goalpet.finance.R
import com.goalpet.finance.data.AppPreferences
import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.domain.petStageForPercent
import com.goalpet.finance.ui.components.hamsterStageDrawableRes
import com.goalpet.finance.ui.i18n.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GoalCompanionWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = AppPreferences(appContext)
                val isVi = prefs.getLanguage() == AppLanguage.VI
                val currency = prefs.getCurrency()
                val isPinProtected = prefs.isPinEnabled()

                val db = AppDatabase.getInstance(appContext)
                val goals = db.goalDao().getAllSync()
                val walletsById = db.walletDao().getAllSync().associateBy { it.id }

                // Pick the highest-priority active goal, or fall back to most recent non-archived goal
                val featured = goals.firstOrNull { it.status == GoalStatus.ACTIVE }
                    ?: goals.firstOrNull { it.status != GoalStatus.ARCHIVED }

                val voiceLabel = if (isVi) "Đọc nhanh" else "Voice"
                val addLabel = if (isVi) "+ Ghi chi tiêu" else "+ Add expense"

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(appContext.packageName, R.layout.widget_goal_companion)

                    if (featured != null) {
                        val balance = walletsById[featured.walletId]?.balance ?: 0L
                        val pctInt = if (featured.targetAmount > 0L) {
                            ((balance.toDouble() / featured.targetAmount.toDouble()) * 100.0)
                                .toInt()
                                .coerceIn(0, 100)
                        } else 0
                        val stage = maxOf(
                            petStageForPercent(pctInt),
                            featured.highestStageUnlocked
                        ).coerceIn(0, 4)

                        views.setImageViewResource(R.id.widget_pet_image, hamsterStageDrawableRes(stage))
                        views.setTextViewText(R.id.widget_goal_title, featured.name)
                        views.setTextViewText(R.id.widget_goal_percent, "$pctInt%")
                        views.setProgressBar(R.id.widget_goal_progress, 100, pctInt, false)

                        val subtitle = if (isPinProtected) {
                            if (isVi) "Bé ${featured.petName} • Đang bảo vệ bằng PIN"
                            else "${featured.petName} • Protected by PIN"
                        } else {
                            "${formatMoney(balance, currency)} / ${formatMoney(featured.targetAmount, currency)}"
                        }
                        views.setTextViewText(R.id.widget_goal_subtitle, subtitle)

                        views.setOnClickPendingIntent(
                            R.id.widget_goal_header,
                            WidgetUpdater.createLaunchPendingIntent(
                                context = appContext,
                                requestCode = 2000 + widgetId,
                                action = WidgetUpdater.ACTION_OPEN_GOAL,
                                goalId = featured.id
                            )
                        )
                    } else {
                        views.setImageViewResource(R.id.widget_pet_image, R.drawable.pet_hamster_stage_1)
                        views.setTextViewText(R.id.widget_goal_title, "GoalPet Finance")
                        views.setTextViewText(R.id.widget_goal_percent, "0%")
                        views.setProgressBar(R.id.widget_goal_progress, 100, 0, false)
                        views.setTextViewText(
                            R.id.widget_goal_subtitle,
                            if (isVi) "Chạm để tạo mục tiêu tiết kiệm đầu tiên" else "Tap to create your first savings goal"
                        )
                        views.setOnClickPendingIntent(
                            R.id.widget_goal_header,
                            WidgetUpdater.createLaunchPendingIntent(
                                context = appContext,
                                requestCode = 2000 + widgetId,
                                action = WidgetUpdater.ACTION_OPEN_HOME
                            )
                        )
                    }

                    views.setTextViewText(R.id.widget_btn_voice_label, voiceLabel)
                    views.setTextViewText(R.id.widget_btn_add, addLabel)

                    views.setOnClickPendingIntent(
                        R.id.widget_btn_voice,
                        WidgetUpdater.createLaunchPendingIntent(
                            context = appContext,
                            requestCode = 3000 + widgetId,
                            action = WidgetUpdater.ACTION_QUICK_VOICE
                        )
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_add,
                        WidgetUpdater.createLaunchPendingIntent(
                            context = appContext,
                            requestCode = 4000 + widgetId,
                            action = WidgetUpdater.ACTION_QUICK_ADD
                        )
                    )

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
