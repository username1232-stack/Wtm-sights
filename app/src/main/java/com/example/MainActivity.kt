package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SightPreset
import com.example.ui.SightTab
import com.example.ui.SightViewModel
import com.example.ui.components.DeletePresetDialog
import com.example.ui.components.PresetNameDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.SightControlScreen
import com.example.ui.theme.ArmorOutline
import com.example.ui.theme.ArmorVoid
import com.example.ui.theme.BallisticAmber
import com.example.ui.theme.BallisticAmberContainer
import com.example.ui.theme.PhosphorGreen
import com.example.ui.theme.WtmSightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            WtmSightTheme {
                WtmSightApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WtmSightApp(vm: SightViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSaveAsDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<SightPreset?>(null) }
    var deleteTarget by remember { mutableStateOf<SightPreset?>(null) }

    // Refresh overlay permission whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshOverlayPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back handler returns to main Sight tab from Editor/Presets
    BackHandler(enabled = state.activeTab != SightTab.SIGHT) {
        vm.selectTab(SightTab.SIGHT)
    }

    // Snackbar feedback
    LaunchedEffect(state.userMessage) {
        state.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    // Overlay Permission Settings launcher
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        vm.refreshOverlayPermission()
    }

    // Android 13+ POST_NOTIFICATIONS launcher for foreground service notification
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Start overlay regardless of notification permission result (graceful fallback)
        vm.startOverlay()
    }

    // Zero-permission Photo Picker for PNG, JPG, WEBP
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.importImage(it) }
    }

    // SAF OpenDocument filtered strictly to PNG/JPEG/WEBP (great for transparent PNG files in Downloads)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.importImage(it) }
    }

    val requestOverlayPermission = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        overlayPermissionLauncher.launch(intent)
    }

    val startOverlayWithNotifCheck = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.startOverlay()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ArmorVoid)
    ) {
        val isLandscape = maxWidth >= 600.dp

        Scaffold(
            containerColor = ArmorVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isLandscape) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = ArmorVoid,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.app_short_title),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Surface(
                                    color = if (state.isServiceRunning) PhosphorGreen.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (state.isServiceRunning) PhosphorGreen else Color(0xFF707F75))
                                        )
                                        Text(
                                            text = if (state.isServiceRunning) "LIVE" else "IDLE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (state.isServiceRunning) PhosphorGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!isLandscape) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        SightTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BallisticAmber,
                                    selectedTextColor = BallisticAmber,
                                    indicatorColor = BallisticAmberContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isLandscape) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (state.isServiceRunning) PhosphorGreen else Color(0xFF707F75))
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        SightTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BallisticAmber,
                                    selectedTextColor = BallisticAmber,
                                    indicatorColor = BallisticAmberContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(ArmorOutline)
                    )
                }

                Crossfade(
                    targetState = state.activeTab,
                    label = "tab_crossfade",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        SightTab.SIGHT -> SightControlScreen(
                            state = state,
                            isLandscape = isLandscape,
                            onRequestPermission = requestOverlayPermission,
                            onStartOverlay = startOverlayWithNotifCheck,
                            onStopOverlay = { vm.stopOverlay() },
                            onToggleSight = { vm.toggleSightVisibility() },
                            onBackdropSelected = { vm.setBackdropMode(it) },
                            onPresetSelected = { vm.selectPreset(it) },
                            onOpenEditor = { vm.selectTab(SightTab.EDITOR) },
                            onButtonScaleChange = { vm.setButtonScale(it) },
                            onResetButtonPos = { vm.resetFloatingButtonPosition() }
                        )

                        SightTab.EDITOR -> EditorScreen(
                            state = state,
                            isLandscape = isLandscape,
                            onBackdropSelected = { vm.setBackdropMode(it) },
                            onUpdatePreset = { vm.updateEditorPreset(it) },
                            onImportGallery = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onImportFiles = {
                                documentPickerLauncher.launch(
                                    arrayOf("image/png", "image/jpeg", "image/webp")
                                )
                            },
                            onClearImage = { vm.clearImportedImage() },
                            onSaveChanges = {
                                if (state.editorPreset.isBuiltIn || state.editorPreset.id <= 0L) {
                                    showSaveAsDialog = true
                                } else {
                                    vm.saveChangesToCurrentPreset()
                                }
                            },
                            onSaveAsNew = { showSaveAsDialog = true }
                        )

                        SightTab.PRESETS -> PresetsScreen(
                            state = state,
                            isLandscape = isLandscape,
                            onSelectPreset = { vm.selectPreset(it) },
                            onEditPreset = { vm.selectPreset(it, openEditor = true) },
                            onDuplicatePreset = { vm.duplicatePreset(it) },
                            onRenamePreset = { renameTarget = it },
                            onDeletePreset = { deleteTarget = it },
                            onNewCustomSight = { vm.startNewCustomSight() }
                        )
                    }
                }
            }
        }
    }

    // Save As New dialog
    if (showSaveAsDialog) {
        PresetNameDialog(
            title = stringResource(R.string.dialog_save_title),
            initialName = if (state.editorPreset.isBuiltIn) {
                "${state.editorPreset.name} Custom".take(28)
            } else {
                state.editorPreset.name
            },
            confirmLabel = stringResource(R.string.dialog_save),
            onDismiss = { showSaveAsDialog = false },
            onConfirm = { name ->
                showSaveAsDialog = false
                vm.saveAsNewPreset(name)
            }
        )
    }

    // Rename Preset dialog
    renameTarget?.let { target ->
        PresetNameDialog(
            title = stringResource(R.string.dialog_rename_title),
            initialName = target.name,
            confirmLabel = stringResource(R.string.dialog_save),
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                vm.renamePreset(target, newName)
            }
        )
    }

    // Delete Confirmation dialog
    deleteTarget?.let { target ->
        DeletePresetDialog(
            presetName = target.name,
            onDismiss = { deleteTarget = null },
            onConfirmDelete = {
                deleteTarget = null
                vm.deletePreset(target)
            }
        )
    }
}

private fun tabIcon(tab: SightTab, selected: Boolean) = when (tab) {
    SightTab.SIGHT -> if (selected) Icons.Filled.GpsFixed else Icons.Outlined.GpsFixed
    SightTab.EDITOR -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    SightTab.PRESETS -> if (selected) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks
}

@Composable
private fun tabLabel(tab: SightTab): String = when (tab) {
    SightTab.SIGHT -> stringResource(R.string.nav_sight)
    SightTab.EDITOR -> stringResource(R.string.nav_editor)
    SightTab.PRESETS -> stringResource(R.string.nav_presets)
}
