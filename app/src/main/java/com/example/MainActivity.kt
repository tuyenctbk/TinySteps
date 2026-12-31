package com.example

import com.example.review.InAppReviewAndShareManager

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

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
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }


    private var pendingWidgetAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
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
            InAppUpdateHost(controller = inAppUpdateController) {

            TinyStepsApp(
                widgetAction = pendingWidgetAction,
                onConsumeWidgetAction = { pendingWidgetAction = null }
            )
        
            }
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

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
    }
}
