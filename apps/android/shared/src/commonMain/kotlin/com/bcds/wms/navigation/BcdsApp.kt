package com.bcds.wms.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bcds.wms.AppGraph
import com.bcds.wms.core.data.session.SessionState
import com.bcds.wms.core.data.settings.AccountSettings
import com.bcds.wms.core.data.settings.ThemeMode
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.feature.auth.LoginRoute
import com.bcds.wms.feature.auth.MfaRoute

/**
 * The whole app on either platform: applies the saved theme, counts touches
 * as activity for the idle sign-out, and shows the sign-in gate.
 */
@Composable
fun BcdsRoot(graph: AppGraph) {
    val session by graph.sessionManager.state.collectAsStateWithLifecycle()
    val settingsFlow = remember(graph) { graph.preferences.watch() }
    val account by settingsFlow.collectAsStateWithLifecycle(AccountSettings())
    val dark = when (account.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    // Timers pause while the device sleeps, so check the idle limit on return.
    LifecycleResumeEffect(graph) {
        graph.sessionManager.checkIdle()
        onPauseOrDispose {}
    }
    BcdsTheme(darkTheme = dark, highContrast = account.highContrast) {
        Box(
            Modifier.fillMaxSize().pointerInput(graph) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        graph.sessionManager.onUserInteraction()
                    }
                }
            },
        ) {
            BcdsApp(
                graph = graph,
                session = session,
                displayName = account.displayName,
                onSignOut = { graph.sessionManager.signOut() },
            )
        }
    }
}

/**
 * Sign-in gate. Nothing past Login is reachable without a session, and
 * signing out (or the idle timeout) drops the whole signed-in graph.
 */
@Composable
fun BcdsApp(
    graph: AppGraph,
    session: SessionState,
    onSignOut: () -> Unit,
    displayName: String? = null,
) {
    when (session) {
        SessionState.Restoring -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is SessionState.SignedOut -> LoginRoute(graph.sessionManager)
        is SessionState.MfaPending -> MfaRoute(graph.sessionManager)
        is SessionState.SignedIn -> BcdsNavHost(
            graph = graph,
            profile = session.profile,
            displayName = displayName,
            onSignOut = onSignOut,
        )
    }
}
