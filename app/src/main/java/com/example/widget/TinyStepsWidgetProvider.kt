package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesStore

class TinyStepsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        const val EXTRA_WIDGET_ACTION = "com.soloprono.tinysteps.WIDGET_ACTION"
        const val ACTION_UNFREEZE = "unfreeze"
        const val ACTION_RESUME = "resume"
        const val ACTION_RESCUE = "rescue"

        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, TinyStepsWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    val views = buildRemoteViews(context)
                    ids.forEach { id -> manager.updateAppWidget(id, views) }
                }
            }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences(
                PreferencesStore.WIDGET_PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val pebbles = prefs.getInt(PreferencesStore.WIDGET_KEY_PEBBLES, 0)
            val hasSession = prefs.getBoolean(PreferencesStore.WIDGET_KEY_HAS_SESSION, false)
            val activeTask = prefs.getString(PreferencesStore.WIDGET_KEY_TASK_TITLE, "").orEmpty()
            val activeStep = prefs.getString(PreferencesStore.WIDGET_KEY_STEP_TEXT, "").orEmpty()

            val views = RemoteViews(context.packageName, R.layout.widget_tinysteps)
            val pebbleLabel = when (pebbles) {
                0 -> context.getString(R.string.widget_pebbles_zero)
                1 -> "1 pebble"
                else -> "$pebbles pebbles"
            }
            views.setTextViewText(R.id.widget_pebble_badge, pebbleLabel)

            if (hasSession && activeTask.isNotBlank()) {
                val preview = if (activeStep.isNotBlank()) {
                    "$activeTask • $activeStep"
                } else {
                    "Paused: $activeTask"
                }
                views.setTextViewText(R.id.widget_status_line, preview)
                views.setTextViewText(
                    R.id.widget_primary_action,
                    context.getString(R.string.widget_action_resume)
                )
            } else {
                views.setTextViewText(
                    R.id.widget_status_line,
                    context.getString(R.string.widget_default_prompt)
                )
                views.setTextViewText(
                    R.id.widget_primary_action,
                    context.getString(R.string.widget_action_unfreeze)
                )
            }

            val primaryAction = if (hasSession && activeTask.isNotBlank()) ACTION_RESUME else ACTION_UNFREEZE
            views.setOnClickPendingIntent(
                R.id.widget_primary_action,
                createLaunchPendingIntent(context, primaryAction, requestCode = 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_rescue_action,
                createLaunchPendingIntent(context, ACTION_RESCUE, requestCode = 102)
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, primaryAction, requestCode = 103)
            )

            return views
        }

        private fun createLaunchPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_WIDGET_ACTION, action)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
