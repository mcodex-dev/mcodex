package com.remodex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.navigation.compose.rememberNavController
import com.remodex.domain.usecase.ObserveSettingsUseCase
import com.remodex.service.push.EXTRA_NAVIGATE_TO
import com.remodex.service.push.EXTRA_THREAD_ID
import com.remodex.service.push.EXTRA_TURN_ID
import com.remodex.service.push.NotificationNavigationTarget
import com.remodex.ui.navigation.RenodexNavGraph
import com.remodex.ui.theme.RemodexTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var observeSettingsUseCase: ObserveSettingsUseCase

    private val pendingNotificationTarget = MutableStateFlow<NotificationNavigationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchNotificationTarget = parseNotificationTarget(intent)

        setContent {
            val startDestination by produceState<String?>(initialValue = null) {
                val settings = observeSettingsUseCase().first()
                val onboardingCompleted = settings.onboardingCompleted
                value = when {
                    !onboardingCompleted -> "onboarding"
                    launchNotificationTarget != null -> launchNotificationTarget.route
                    else -> "home"
                }
            }

            RemodexTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (startDestination == null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val navController = rememberNavController()
                        val pendingTarget by pendingNotificationTarget.collectAsState()
                        RenodexNavGraph(
                            navController = navController,
                            startDestination = startDestination!!,
                            pendingNotificationTarget = pendingTarget,
                            onPendingNotificationTargetConsumed = {
                                pendingNotificationTarget.value = null
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNotificationTarget.value = parseNotificationTarget(intent)
    }

    private fun parseNotificationTarget(intent: android.content.Intent?): NotificationNavigationTarget? {
        return NotificationNavigationTarget.fromValues(
            destination = intent?.getStringExtra(EXTRA_NAVIGATE_TO),
            threadId = intent?.getStringExtra(EXTRA_THREAD_ID),
            turnId = intent?.getStringExtra(EXTRA_TURN_ID),
        )
    }
}
