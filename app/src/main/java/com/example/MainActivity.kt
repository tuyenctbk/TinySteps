package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ai.configureAppCheck
import com.example.ui.TinyStepsApp
import com.example.widget.TinyStepsWidgetProvider

class MainActivity : ComponentActivity() {

    private var pendingWidgetAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any Compose UI or Firebase calls.
        configureAppCheck(this, intent)
        if (savedInstanceState == null) {
            val action = intent?.getStringExtra(TinyStepsWidgetProvider.EXTRA_WIDGET_ACTION)
            if (!action.isNullOrBlank()) {
                pendingWidgetAction = action
                intent?.removeExtra(TinyStepsWidgetProvider.EXTRA_WIDGET_ACTION)
            }
        }

        enableEdgeToEdge()
        setContent {
            TinyStepsApp(
                widgetAction = pendingWidgetAction,
                onConsumeWidgetAction = { pendingWidgetAction = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val action = intent.getStringExtra(TinyStepsWidgetProvider.EXTRA_WIDGET_ACTION)
        if (!action.isNullOrBlank()) {
            pendingWidgetAction = action
            intent.removeExtra(TinyStepsWidgetProvider.EXTRA_WIDGET_ACTION)
        }
    }
}
