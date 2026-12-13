package com.bcds.wms

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bcds.wms.navigation.BcdsRoot

/**
 * The single activity. Every screen is a shared Compose destination; the
 * same [BcdsRoot] runs on iOS. The Zebra RFID and DataWedge integrations
 * attach here in milestone M8.
 */
class MainActivity : ComponentActivity() {

    private val graph: AppGraph get() = (application as BcdsApplication).graph

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { BcdsRoot(graph) }
    }

    // Hardware keys (including scan triggers) count as activity; touches are
    // counted inside BcdsRoot.
    // Activity.dispatchKeyEvent is public framework API; androidx.core only
    // re-declares it as restricted, which lint reports as RestrictedApi.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        graph.sessionManager.onUserInteraction()
        return super.dispatchKeyEvent(event)
    }
}
