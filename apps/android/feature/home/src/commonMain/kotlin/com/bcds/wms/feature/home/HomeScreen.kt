package com.bcds.wms.feature.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bcds.wms.core.designsystem.theme.BcdsTheme

/**
 * Main menu. Each module's tile is enabled once its screen is delivered;
 * Outbound stays "Coming soon" because it is out of scope for this release.
 *
 * @param onOpenScannerDebug `null` hides the debug-only scanner test panel.
 * @param userName signed-in worker, shown with [storeName] under the title.
 * @param onSignOut `null` hides the sign-out button.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("BCDS WMS")
                        if (userName != null) {
                            Text(
                                listOfNotNull(userName, storeName).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                },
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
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
            item { HomeTile(Icons.Filled.MoveToInbox, "Inbound", onClick = onOpenInbound) }
            item { HomeTile(Icons.Filled.Radar, "Search", onClick = onOpenSearch) }
            item { HomeTile(Icons.Filled.Inventory2, "Stocktake", onClick = onOpenStocktake) }
            item { HomeTile(Icons.Filled.Store, "Shops", onClick = onOpenShops) }
            item { HomeTile(Icons.Filled.Assessment, "Reports", onClick = onOpenReports) }
            item { HomeTile(Icons.Filled.LocalShipping, "Outbound", onClick = null) }
            if (onOpenSync != null) item { HomeTile(Icons.Filled.Sync, "Sync", onClick = onOpenSync) }
            if (onOpenAlerts != null) item { HomeTile(Icons.Filled.Notifications, "Alerts", onClick = onOpenAlerts) }
            if (onOpenSettings != null) item { HomeTile(Icons.Filled.Settings, "Settings", onClick = onOpenSettings) }
            if (onOpenScannerDebug != null) {
                item { HomeTile(Icons.Filled.BugReport, "Scanner test panel", onClick = onOpenScannerDebug) }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HomeScreenPreview() {
    BcdsTheme { HomeScreen(onOpenScannerDebug = {}) }
}
