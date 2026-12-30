package com.goalpet.finance.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.goalpet.finance.R
import com.goalpet.finance.data.AppPreferences
import com.goalpet.finance.ui.i18n.AppLanguage

class QuickVoiceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val isVi = AppPreferences(context).getLanguage() == AppLanguage.VI
        val title = if (isVi) "Đọc nhanh" else "Quick Voice"
        val subtitle = if (isVi) "Ghi chi tiêu" else "Log expenses"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_voice).apply {
                setTextViewText(R.id.widget_voice_title, title)
                setTextViewText(R.id.widget_voice_subtitle, subtitle)
                setOnClickPendingIntent(
                    R.id.widget_voice_root,
                    WidgetUpdater.createLaunchPendingIntent(
                        context = context,
                        requestCode = 1000 + widgetId,
                        action = WidgetUpdater.ACTION_QUICK_VOICE
                    )
                )
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
