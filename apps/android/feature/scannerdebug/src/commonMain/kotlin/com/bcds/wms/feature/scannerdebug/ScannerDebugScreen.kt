package com.bcds.wms.feature.scannerdebug

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.core.designsystem.theme.MinTouchTarget
import com.bcds.wms.scanner.ScanEvent
import com.bcds.wms.scanner.ScanType
import com.bcds.wms.scanner.ScannerKind
import com.bcds.wms.scanner.ScannerService

/** Test tag of the "Unique tags / Raw reads" line, used by UI tests. */
const val RFID_COUNTS_TAG = "rfid-counts"

/** Stateful entry point used by the navigation graph. */
@Composable
fun ScannerDebugRoute(
    scanner: ScannerService,
    onBack: () -> Unit,
    viewModel: ScannerDebugViewModel = viewModel { ScannerDebugViewModel(scanner) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Never leave the reader running after the user leaves the screen.
    DisposableEffect(viewModel) { onDispose { viewModel.setReading(false) } }

    ScannerDebugScreen(
        state = state,
        onBack = onBack,
        onPlaceDemoTags = viewModel::placeDemoTags,
        onRemoveTags = viewModel::removeTags,
        onReadingChange = viewModel::setReading,
        onScanDemoBarcode = viewModel::scanDemoBarcode,
        onSubmitText = viewModel::submitText,
        onClear = viewModel::clear,
    )
}

/**
 * Debug-only panel for the emulator: put RFID tags in range, hold the
 * virtual trigger, fire a barcode and type codes. Shows the raw scan log and
 * the de-duplicated tag count.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerDebugScreen(
    state: ScannerDebugUiState,
    onBack: () -> Unit,
    onPlaceDemoTags: () -> Unit,
    onRemoveTags: () -> Unit,
    onReadingChange: (Boolean) -> Unit,
    onScanDemoBarcode: () -> Unit,
    onSubmitText: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Scanner test panel") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear log and counts")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        if (!state.canSimulate) {
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Using the ${state.scannerKind.name.lowercase()} scanner. Scan with the device hardware.")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { RfidSection(state, onPlaceDemoTags, onRemoveTags, onReadingChange) }
            item { HorizontalDivider() }
            item { BarcodeAndTextSection(onScanDemoBarcode, onSubmitText) }
            item { HorizontalDivider() }
            item {
                Text(
                    "Scan log",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (state.log.isEmpty()) {
                item { Text("No scans yet.", Modifier.padding(horizontal = 16.dp)) }
            }
            items(state.log) { ScanLogRow(it) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RfidSection(
    state: ScannerDebugUiState,
    onPlaceDemoTags: () -> Unit,
    onRemoveTags: () -> Unit,
    onReadingChange: (Boolean) -> Unit,
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("RFID", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPlaceDemoTags) { ButtonContent(Icons.Filled.Sell, "Place demo tags") }
            OutlinedButton(onClick = onRemoveTags) { ButtonContent(Icons.Filled.Clear, "Remove tags") }
        }
        Text("${state.tagsInRange} tags in range")
        HoldToReadButton(reading = state.reading, onReadingChange = onReadingChange)
        Text(
            "Unique tags: ${state.uniqueTags}   Raw reads: ${state.rawReads}",
            modifier = Modifier.testTag(RFID_COUNTS_TAG),
        )
    }
}

/**
 * Press and hold to read, like the hardware trigger. Screen-reader users get
 * a tap action that toggles reading instead.
 */
@Composable
private fun HoldToReadButton(reading: Boolean, onReadingChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (reading) colors.primaryContainer else colors.primary,
        contentColor = if (reading) colors.onPrimaryContainer else colors.onPrimary,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .semantics {
                role = Role.Button
                contentDescription = "Hold to read RFID tags"
                stateDescription = if (reading) "Reading" else "Not reading"
                onClick(label = if (reading) "Stop reading" else "Start reading") {
                    onReadingChange(!reading)
                    true
                }
            }
            .pointerInput(onReadingChange) {
                awaitEachGesture {
                    awaitFirstDown()
                    onReadingChange(true)
                    waitForUpOrCancellation()
                    onReadingChange(false)
                }
            },
    ) {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ButtonContent(
                if (reading) Icons.Filled.WifiTethering else Icons.Filled.TouchApp,
                if (reading) "Reading…" else "Hold to read",
            )
        }
    }
}

@Composable
private fun BarcodeAndTextSection(onScanDemoBarcode: () -> Unit, onSubmitText: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val submit = {
        onSubmitText(text)
        text = ""
    }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Barcode and text", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onScanDemoBarcode) { ButtonContent(Icons.Filled.QrCodeScanner, "Scan demo barcode") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Product code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = submit) { Text("Save") }
        }
    }
}

@Composable
private fun ScanLogRow(event: ScanEvent) {
    ListItem(
        leadingContent = { Icon(event.type.icon, contentDescription = event.type.name.lowercase()) },
        headlineContent = { Text(event.code) },
        supportingContent = {
            val type = event.type.name.lowercase()
            Text(if (event.rssi == null) type else "$type  RSSI ${event.rssi} dBm")
        },
    )
}

@Composable
private fun ButtonContent(icon: ImageVector, label: String) {
    Icon(icon, contentDescription = null)
    Spacer(Modifier.width(8.dp))
    Text(label)
}

private val ScanType.icon: ImageVector
    get() = when (this) {
        ScanType.RFID -> Icons.Filled.Sensors
        ScanType.BARCODE -> Icons.Filled.QrCode
        ScanType.TEXT -> Icons.Filled.Keyboard
    }

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ScannerDebugScreenPreview() {
    BcdsTheme {
        ScannerDebugScreen(
            state = ScannerDebugUiState(
                scannerKind = ScannerKind.MOCK,
                log = listOf(ScanEvent.of("9300601000017", ScanType.BARCODE)),
                uniqueTags = 5,
                rawReads = 120,
                tagsInRange = 5,
            ),
            onBack = {},
            onPlaceDemoTags = {},
            onRemoveTags = {},
            onReadingChange = {},
            onScanDemoBarcode = {},
            onSubmitText = {},
            onClear = {},
        )
    }
}
