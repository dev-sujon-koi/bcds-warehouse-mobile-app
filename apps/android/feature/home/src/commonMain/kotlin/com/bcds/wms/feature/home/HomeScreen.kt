package com.bcds.wms.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MoveToInbox
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bcds.wms.core.designsystem.component.BcdsCard
import com.bcds.wms.core.designsystem.component.BcdsTopBar
import com.bcds.wms.core.designsystem.component.InitialsAvatar
import com.bcds.wms.core.designsystem.component.SectionHeader
import com.bcds.wms.core.designsystem.theme.BcdsTheme

/**
 * Main menu, grouped into Operations, Shops and reporting, and System.
 * Outbound stays "Coming soon" because it is out of scope for this release.
 *
 * @param onOpenScannerDebug `null` hides the debug-only scanner test panel.
 * @param userName signed-in worker, shown with [storeName] in the header.
 * @param onSignOut `null` hides the sign-out button.
 */
@Composable
fun HomeScreen(
    onOpenScannerDebug: (() -> Unit)?,
    modifier: Modifier = Modifier,
    userName: String? = null,
    storeName: String? = null,
    onSignOut: (() -> Unit)? = null,
    onOpenInbound: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    onOpenStocktake: (() -> Unit)? = null,
    onOpenSync: (() -> Unit)? = null,
    onOpenAlerts: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenShops: (() -> Unit)? = null,
    onOpenReports: (() -> Unit)? = null,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BcdsTopBar(
                title = "BCDS WMS",
                subtitle = "Warehouse Management System",
                actions = {
                    if (onOpenSettings != null) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    }
                    if (onSignOut != null) {
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            if (userName != null) {
                item(span = { GridItemSpan(maxLineSpan) }) { SignedInPanel(userName, storeName) }
            }
            header("Operations")
            item { HomeTile(Icons.Filled.MoveToInbox, "Inbound", onClick = onOpenInbound, description = "Receive deliveries") }
            item { HomeTile(Icons.Filled.Radar, "Search", onClick = onOpenSearch, description = "Locate a tag or item") }
            item { HomeTile(Icons.Filled.Inventory2, "Stocktake", onClick = onOpenStocktake, description = "Count stock on hand") }
            item { HomeTile(Icons.Filled.LocalShipping, "Outbound", onClick = null) }
            header("Shops and reporting")
            item { HomeTile(Icons.Filled.Store, "Shops", onClick = onOpenShops, description = "Shop stock and scanning") }
            item { HomeTile(Icons.Filled.Assessment, "Reports", onClick = onOpenReports, description = "Summaries and orders") }
            if (onOpenSync != null || onOpenAlerts != null || onOpenSettings != null || onOpenScannerDebug != null) {
                header("System")
            }
            if (onOpenSync != null) item { HomeTile(Icons.Filled.Sync, "Sync", onClick = onOpenSync, description = "Queued submissions") }
            if (onOpenAlerts != null) item { HomeTile(Icons.Filled.Notifications, "Alerts", onClick = onOpenAlerts, description = "Server messages") }
            if (onOpenSettings != null) item { HomeTile(Icons.Filled.Settings, "Settings", onClick = onOpenSettings, description = "Device and account") }
            if (onOpenScannerDebug != null) {
                item {
                    HomeTile(Icons.Filled.BugReport, "Scanner test panel", onClick = onOpenScannerDebug, description = "Debug builds only")
                }
            }
        }
    }
}

private fun LazyGridScope.header(title: String) {
    item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader(title) }
}

@Composable
private fun SignedInPanel(userName: String, storeName: String?) {
    BcdsCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InitialsAvatar(userName)
            Column(Modifier.weight(1f)) {
                Text("Signed in", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(listOfNotNull(userName, storeName).joinToString(" · "), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HomeScreenPreview() {
    BcdsTheme { HomeScreen(onOpenScannerDebug = {}, userName = "Sam Worker", storeName = "Main Warehouse") }
}
