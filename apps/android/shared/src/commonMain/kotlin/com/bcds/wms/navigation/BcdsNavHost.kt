package com.bcds.wms.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bcds.wms.AppGraph
import com.bcds.wms.core.data.auth.UserProfile
import com.bcds.wms.feature.floor.AlertsRoute
import com.bcds.wms.feature.floor.InboundRoute
import com.bcds.wms.feature.floor.ReceiptRoute
import com.bcds.wms.feature.floor.ReviewRoute
import com.bcds.wms.feature.floor.SearchRoute
import com.bcds.wms.feature.floor.SettingsRoute
import com.bcds.wms.feature.floor.StocktakeRoute
import com.bcds.wms.feature.floor.SyncRoute
import com.bcds.wms.feature.home.HomeScreen
import com.bcds.wms.feature.shops.ReportsRoute
import com.bcds.wms.feature.shops.ShopDetailRoute
import com.bcds.wms.feature.shops.ShopsRoute
import com.bcds.wms.feature.scannerdebug.ScannerDebugRoute
import kotlinx.serialization.Serializable

// Type-safe destinations. Adding a module = add a route here and a
// composable() entry below (see docs/DEVELOPER.md, "Adding a feature module").

@Serializable
data object HomeDestination

@Serializable
data object ScannerDebugDestination

@Serializable
data object InboundDestination

@Serializable
data class ReceiptDestination(val receiptId: String)

@Serializable
data object SearchDestination

@Serializable
data object StocktakeDestination

@Serializable
data object ReviewDestination

@Serializable
data object SyncDestination

@Serializable
data object AlertsDestination

@Serializable
data object SettingsDestination

@Serializable
data object ShopsDestination

@Serializable
data class ShopDetailDestination(val shopId: String)

@Serializable
data object ReportsDestination

/**
 * The app's navigation graph.
 *
 * @param graph the services each route is given.
 * @param showDebugTools shows the scanner test panel (debug builds only).
 * @param profile the signed-in user; null in tests that only check navigation.
 */
@Composable
fun BcdsNavHost(
    graph: AppGraph,
    showDebugTools: Boolean = graph.showDebugTools,
    modifier: Modifier = Modifier,
    profile: UserProfile? = null,
    displayName: String? = null,
    onSignOut: (() -> Unit)? = null,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = HomeDestination,
        modifier = modifier,
    ) {
        composable<HomeDestination> {
            HomeScreen(
                onOpenScannerDebug = if (showDebugTools) {
                    { navController.navigate(ScannerDebugDestination) }
                } else {
                    null
                },
                userName = displayName?.takeIf { it.isNotBlank() } ?: profile?.fullName,
                storeName = profile?.storeName,
                onSignOut = onSignOut,
                onOpenInbound = { navController.navigate(InboundDestination) },
                onOpenSearch = { navController.navigate(SearchDestination) },
                onOpenStocktake = { navController.navigate(StocktakeDestination) },
                onOpenSync = { navController.navigate(SyncDestination) },
                onOpenAlerts = { navController.navigate(AlertsDestination) },
                onOpenSettings = { navController.navigate(SettingsDestination) },
                onOpenShops = { navController.navigate(ShopsDestination) },
                onOpenReports = { navController.navigate(ReportsDestination) },
            )
        }
        composable<ScannerDebugDestination> {
            ScannerDebugRoute(scanner = graph.scanner, onBack = { navController.popBackStack() })
        }
        composable<InboundDestination> {
            InboundRoute(
                repository = graph.floor,
                onBack = { navController.popBackStack() },
                onOpenReceipt = { navController.navigate(ReceiptDestination(it)) },
            )
        }
        composable<ReceiptDestination> { entry ->
            val id = entry.toRoute<ReceiptDestination>().receiptId
            ReceiptRoute(
                repository = graph.floor,
                receiptId = id,
                onBack = { navController.popBackStack() },
                onSubmitted = {
                    navController.navigate(SyncDestination) {
                        popUpTo(HomeDestination)
                    }
                },
            )
        }
        composable<SearchDestination> {
            SearchRoute(repository = graph.floor, onBack = { navController.popBackStack() })
        }
        composable<StocktakeDestination> {
            StocktakeRoute(
                repository = graph.floor,
                onBack = { navController.popBackStack() },
                onReview = { navController.navigate(ReviewDestination) },
            )
        }
        composable<ReviewDestination> {
            ReviewRoute(
                repository = graph.floor,
                onBack = { navController.popBackStack() },
                onSubmitted = {
                    navController.navigate(SyncDestination) {
                        popUpTo(HomeDestination)
                    }
                },
            )
        }
        composable<SyncDestination> {
            SyncRoute(repository = graph.floor, onBack = { navController.popBackStack() })
        }
        composable<AlertsDestination> {
            AlertsRoute(repository = graph.floor, onBack = { navController.popBackStack() })
        }
        composable<ShopsDestination> {
            ShopsRoute(
                repository = graph.warehouse,
                onBack = { navController.popBackStack() },
                onOpenShop = { navController.navigate(ShopDetailDestination(it)) },
                onOpenReports = { navController.navigate(ReportsDestination) },
            )
        }
        composable<ShopDetailDestination> { entry ->
            ShopDetailRoute(
                repository = graph.warehouse,
                shopId = entry.toRoute<ShopDetailDestination>().shopId,
                onBack = { navController.popBackStack() },
                scans = graph.scanner.scans,
            )
        }
        composable<ReportsDestination> {
            ReportsRoute(
                repository = graph.warehouse,
                onBack = { navController.popBackStack() },
                exporter = graph.exporter,
            )
        }
        composable<SettingsDestination> {
            SettingsRoute(
                preferences = graph.preferences,
                session = graph.sessionManager,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
