package io.github.tobsef.niimstudio.ui

import androidx.compose.ui.platform.testTag
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import io.github.tobsef.niimstudio.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tobsef.niimstudio.data.Store
import io.github.tobsef.niimstudio.model.TextEl
import io.github.tobsef.niimstudio.printer.ConnState
import io.github.tobsef.niimstudio.printer.PrinterManager

@Composable
fun EditorScreen(vm: EditorViewModel, onOpenSettings: () -> Unit, onOpenProfiles: () -> Unit) {
    val ctx = LocalContext.current
    // Back leaves sub-pages (pickers, element tabs, templates …) first; only the start page exits.
    BackHandler(enabled = !vm.atHome) { vm.navigateBack() }
    BackHandler(enabled = vm.inlineEditId != null) { vm.endInlineEdit() }
    val conn by PrinterManager.state.collectAsState()
    val profiles by Store.profiles.collectAsState()
    val settings by Store.settings.collectAsState()
    var profileMenu by remember { mutableStateOf(false) }
    var printerMenu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmNew by remember { mutableStateOf(false) }
    var saveOpen by remember { mutableStateOf(false) }
    var printOpen by remember { mutableStateOf(false) }
    var overflowMenu by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    // SafeDrawing insets are applied at the activity root, so an open keyboard already shrinks
    // this screen. Detect it only to hide the duplicate Save/Print row while typing.
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val compact = maxWidth < 400.dp
        // A short window (landscape) is too small for bars + canvas + panel stacked vertically:
        // there the panel moves next to the canvas instead of under it.
        val sidePanel = maxWidth > maxHeight
        val topBarHeight = 57.dp
        val profileBarHeight = 44.dp
        val tabRowHeight = 52.dp
        val actionBarHeight = 61.dp
        val bottomActionHeight = if (imeVisible) 0.dp else actionBarHeight
        // All heights are derived from the real window size. The canvas keeps at least a fifth of
        // the screen and the panel is capped, so small phones still show the label instead of
        // letting the bottom panel swallow it.
        val minCanvasHeight = (maxHeight * 0.2f).coerceIn(72.dp, 160.dp)
        val panelBodyHeight = if (!vm.panelExpanded) 0.dp else
            (maxHeight - topBarHeight - profileBarHeight - tabRowHeight - minCanvasHeight - bottomActionHeight)
                .coerceIn(72.dp, 200.dp)
        val sidePanelWidth = (maxWidth * 0.42f).coerceIn(240.dp, 340.dp)
        val sidePanelBodyHeight =
            (maxHeight - topBarHeight - (if (imeVisible) 0.dp else tabRowHeight) - bottomActionHeight)
                .coerceAtLeast(0.dp)

        // ---- top bar
        val topBar: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { confirmNew = true }) { Icon(Icons.Outlined.Close, stringResource(R.string.new_label), Modifier.size(28.dp)) }
                IconButton(onClick = vm::undo, enabled = vm.canUndo) { Icon(Icons.AutoMirrored.Outlined.Undo, stringResource(R.string.undo), Modifier.size(28.dp)) }
                IconButton(onClick = vm::redo, enabled = vm.canRedo) { Icon(Icons.AutoMirrored.Outlined.Redo, stringResource(R.string.redo), Modifier.size(28.dp)) }
                Spacer(Modifier.weight(1f))
                if (compact) {
                    // Narrow phones cannot fit six actions plus the printer status: keep the
                    // essential ones and move the rest into an overflow menu.
                    Box {
                        IconButton(onClick = { overflowMenu = true }) {
                            Icon(Icons.Filled.MoreVert, stringResource(R.string.more), Modifier.size(28.dp))
                        }
                        DropdownMenu(overflowMenu, { overflowMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.clear_all)) },
                                leadingIcon = { Icon(Icons.Outlined.CleaningServices, null) },
                                enabled = vm.doc.elements.isNotEmpty(),
                                onClick = { overflowMenu = false; confirmClear = true },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.rotate_label)) },
                                leadingIcon = { Icon(Icons.Outlined.ScreenRotation, null) },
                                onClick = { overflowMenu = false; vm.togglePortrait() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings)) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                onClick = { overflowMenu = false; onOpenSettings() },
                            )
                        }
                    }
                } else {
                    IconButton(onClick = { confirmClear = true }, Modifier.testTag("clear_all"), enabled = vm.doc.elements.isNotEmpty()) {
                        Icon(Icons.Outlined.CleaningServices, stringResource(R.string.clear_all), Modifier.size(28.dp))
                    }
                    IconButton(onClick = vm::togglePortrait) { Icon(Icons.Outlined.ScreenRotation, stringResource(R.string.rotate_label), Modifier.size(28.dp)) }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings), Modifier.size(28.dp)) }
                }
                Box {
                    val connected = conn as? ConnState.Connected
                    val (icon, tint) = when (conn) {
                        is ConnState.Connected -> Icons.Filled.BluetoothConnected to AppColors.Ok
                        is ConnState.Connecting -> Icons.AutoMirrored.Filled.BluetoothSearching to AppColors.Orange
                        is ConnState.Failed -> Icons.Filled.Bluetooth to AppColors.Accent
                        ConnState.Disconnected -> Icons.Filled.Bluetooth to Color(0xFF9A9AA0)
                    }
                    // In the connected state model, battery and Bluetooth are one control.
                    Row(
                        Modifier.clickable { printerMenu = true }.padding(horizontal = if (compact) 2.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
                    ) {
                        if (connected != null) {
                            if (!compact) {
                                Text(printerModelName(connected.info), fontSize = 13.sp, color = Color(0xFF333333), maxLines = 1)
                            }
                            BatteryIndicator(connected.info.battery)
                        }
                        Box(Modifier.size(if (compact) 36.dp else 42.dp), contentAlignment = Alignment.Center) {
                            Icon(icon, stringResource(R.string.printer), tint = tint)
                        }
                    }
                    DropdownMenu(printerMenu, { printerMenu = false }) {
                        val s = settings
                        Text(
                            when (val c = conn) {
                                is ConnState.Connected -> "${c.name}\n${printerSummary(c.info)}"
                                else -> connText(c, s)
                            },
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 13.sp, color = AppColors.TextGrey,
                        )
                        HorizontalDivider()
                        if (conn is ConnState.Connected) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.disconnect)) }, onClick = { PrinterManager.disconnect(); printerMenu = false })
                        } else if (s.deviceAddress != null) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.connect)) }, onClick = { PrinterManager.connectSaved(ctx); printerMenu = false })
                        }
                        DropdownMenuItem(text = { Text(stringResource(R.string.choose_printer_menu)) }, onClick = { onOpenSettings(); printerMenu = false })
                    }
                }
            }
        }

        // ---- profile bar
        val profileBar: @Composable () -> Unit = {
            Row(
                Modifier.fillMaxWidth().height(44.dp).background(Color.White).padding(horizontal = if (compact) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    Row(Modifier.clickable { profileMenu = true }, verticalAlignment = Alignment.CenterVertically) {
                        Text(profileName(vm.doc.profile), fontSize = 16.sp, color = Color(0xFF333333), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color(0xFF666666))
                    }
                    DropdownMenu(profileMenu, { profileMenu = false }) {
                        for (p in profiles) {
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(profileName(p), fontWeight = if (p.id == vm.doc.profile.id) FontWeight.SemiBold else FontWeight.Normal)
                                        Text(p.sizeLabel, fontSize = 12.sp, color = AppColors.TextGrey)
                                    }
                                },
                                leadingIcon = { if (p.id == vm.doc.profile.id) Icon(Icons.Filled.Check, null, tint = AppColors.Accent) else Spacer(Modifier.width(24.dp)) },
                                onClick = { vm.setProfile(p); profileMenu = false },
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.manage_profiles)) },
                            leadingIcon = { Icon(Icons.Outlined.Tune, null) },
                            onClick = { profileMenu = false; onOpenProfiles() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.new_profile_menu)) },
                            leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { profileMenu = false; onOpenProfiles() },
                        )
                    }
                }
                Icon(Icons.Outlined.Info, null, Modifier.size(20.dp), tint = Color(0xFF666666))
                Text(
                    " ${vm.doc.profile.sizeLabel}" + when (vm.doc.sides) {
                        io.github.tobsef.niimstudio.model.SideMode.SINGLE -> ""
                        io.github.tobsef.niimstudio.model.SideMode.FLAG -> " · " + stringResource(R.string.sides_flag_short)
                        io.github.tobsef.niimstudio.model.SideMode.WRAP -> " · " + stringResource(R.string.sides_wrap_short)
                    } + (vm.doc.templateName?.let { " · $it" } ?: ""),
                    fontSize = 14.sp, color = Color(0xFF555555), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // ---- Save/Print
        val actionBar: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(color = AppColors.Divider)
                Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.weight(1f).fillMaxSize().testTag("save").clickable { saveOpen = true },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Save, null, Modifier.size(28.dp))
                        Text("  " + stringResource(R.string.save), fontSize = 18.sp)
                    }
                    Box(Modifier.width(1.dp).height(28.dp).background(AppColors.Divider))
                    Row(
                        Modifier.weight(1f).fillMaxSize().testTag("print").clickable { printOpen = true },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Print, null, Modifier.size(28.dp))
                        Text("  " + stringResource(R.string.print), fontSize = 18.sp)
                    }
                }
            }
        }

        if (sidePanel) {
            // Landscape: canvas on the left, panel on the right. Nothing is stacked under the
            // canvas, so both stay usable even though the window is only ~250 dp high.
            Column(Modifier.fillMaxSize()) {
                topBar()
                HorizontalDivider(color = AppColors.Divider)
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        profileBar()
                        LabelCanvas(vm, Modifier.weight(1f).fillMaxWidth())
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(AppColors.Divider))
                    Column(Modifier.width(sidePanelWidth).fillMaxHeight()) {
                        // While typing there is no room for the tab row: give it to the field.
                        BottomPanel(
                            vm,
                            bodyHeight = if (vm.panelExpanded) sidePanelBodyHeight else 0.dp,
                            showTabs = !imeVisible,
                        )
                        Spacer(Modifier.weight(1f))
                        if (!imeVisible) actionBar()
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                topBar()
                HorizontalDivider(color = AppColors.Divider)
                profileBar()

                // ---- canvas: takes the rest, Save/Print and the panel never overlap it
                LabelCanvas(vm, Modifier.weight(1f).fillMaxWidth())
                BottomPanel(vm, bodyHeight = panelBodyHeight)
                if (!imeVisible) actionBar()
            }
        }
    }

    if (confirmClear) ConfirmDialog(stringResource(R.string.clear_all_title), stringResource(R.string.clear_all_text), stringResource(R.string.action_delete), { confirmClear = false }) { vm.clearAll() }
    if (confirmNew) ConfirmDialog(stringResource(R.string.new_label_title), stringResource(R.string.new_label_text), stringResource(R.string.new_action), { confirmNew = false }) { vm.newLabel() }
    if (saveOpen) SaveTemplateDialog(vm) { saveOpen = false }
    if (printOpen) PrintSheet(vm, onDismiss = { printOpen = false }, onOpenSettings = { printOpen = false; onOpenSettings() })
}
