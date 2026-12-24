package io.github.zahakj.tandem.ui

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import io.github.zahakj.tandem.AndroidApps
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.AynRam
import io.github.zahakj.tandem.data.AynRamControl
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun candidates(ctx: Context, packages: List<String>): Map<String, String> {
    val pm = ctx.packageManager
    return packages.distinct().associateWith { name ->
        runCatching { pm.getApplicationLabel(pm.getApplicationInfo(name, 0)).toString() }.getOrDefault(name)
    }
}

/** AynRamScript's folder, as last found on its page (null: not found, or not looked for yet; the row hides). */
private var scriptDir by mutableStateOf<File?>(null)

@Composable
internal fun aynRamSettings(): SettingSection {
    val title = Tx.s(R.string.aynram_title)
    val help = Tx.s(R.string.aynram_help)
    fun section(rows: List<SettingRow>) = SettingSection(title, rows, en = "AynRamScript")
    val ctx = LocalContext.current
    val open = Nav.route == Route.SettingsPage("play/perf")
    // Look for the scripts each time this page opens, off the main thread; elsewhere only the last answer is used.
    if (open) LaunchedEffect(Unit) {
        scriptDir = withContext(Dispatchers.IO) {
            val chosen = ctx.getSharedPreferences("aynram", Context.MODE_PRIVATE).getString("folder", null)?.let(::File)
            AynRam.locate(chosen, File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AYNRAMSCRIPT"))
        }
    }
    // Most devices have no AynRamScript: no row at all.
    val found = scriptDir ?: return section(emptyList())
    // The catalog is built for search too. Only touch storage while this page is open.
    if (!open) return section(listOf(
        SettingRow(title, "", Palette.Mint, Glyph.Memory, help, en = title) {},
    ))

    val scope = rememberCoroutineScope()
    val prefs = remember { ctx.getSharedPreferences("aynram", Context.MODE_PRIVATE) }
    var dir by remember { mutableStateOf(found) }
    var snapshot by remember { mutableStateOf<AynRam.Snapshot?>(null) }
    var draft by remember { mutableStateOf(emptyList<String>()) }
    var labels by remember { mutableStateOf(emptyMap<String, String>()) }
    var expanded by remember { mutableStateOf(false) }
    var pending by remember(dir) { mutableStateOf<Pair<AynRamControl.Action, Long>?>(null) }
    var launchable by remember { mutableStateOf(emptyMap<String, String>()) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var invalid by remember { mutableStateOf(false) }
    val resumes = settingsResumes()
    LaunchedEffect(expanded, resumes) {
        if (expanded) launchable = withContext(Dispatchers.IO) {
            AndroidApps.list(ctx).associate { it.packageName to it.label } + candidates(ctx, listOf(ctx.packageName))
        }
    }
    LaunchedEffect(dir, refresh, resumes) {
        loading = true
        val folder = dir
        val (found, data) = withContext(Dispatchers.IO) {
            val found = AynRam.installed(folder)
            found to runCatching { AynRam.load(folder, System.currentTimeMillis() - SystemClock.elapsedRealtime()) }.getOrNull()
        }
        val names = data?.config?.let(AynRam::selected).orEmpty()
        labels = withContext(Dispatchers.IO) { candidates(ctx, names) }
        invalid = found && data == null
        if (snapshot?.config != data?.config) draft = names
        pending?.let { (action, time) ->
            val confirmed = data != null && AynRamControl.confirmed(action, data.report, time)
            Toasts.show(Tx.s(if (confirmed) R.string.aynram_done else R.string.aynram_no_report))
            pending = null
        }
        snapshot = data
        loading = false
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            val folder = treePath(uri)?.let { File(it) }
            if (folder == null || !withContext(Dispatchers.IO) { AynRam.installed(folder) }) {
                Toasts.show(Tx.s(R.string.aynram_missing))
            } else {
                prefs.edit().putString("folder", folder.path).apply()
                dir = folder
                scriptDir = folder
                refresh++
            }
        }
    }
    fun choose() {
        try { picker.launch(null) }
        catch (_: android.content.ActivityNotFoundException) { Toasts.show(Tx.s(R.string.aynram_missing)) }
    }
    val data = snapshot
    val report = data?.report
    val status = when {
        loading -> R.string.aynram_reading
        invalid -> R.string.aynram_invalid
        data == null -> R.string.aynram_choose
        report?.state == AynRam.State.STOPPED -> R.string.aynram_stopped
        report?.state != AynRam.State.RUNNING -> R.string.aynram_unknown
        report.mode == "plus" -> R.string.aynram_plus
        report.mode == "basic" -> R.string.aynram_basic
        else -> R.string.aynram_running
    }
    val details = if (data == null) Tx.s(if (invalid) R.string.aynram_bad_help else R.string.aynram_missing)
        else listOfNotNull(report?.time, report?.boot?.let { Tx.s(R.string.aynram_boot, onOff(it)) }, help).joinToString("\n")
    val rows = mutableListOf(
        SettingRow(title, Tx.s(status), Palette.Mint, Glyph.Memory, details, opens = true, en = title) {
            if (!loading && !saving) {
                if (data == null) choose() else expanded = !expanded
            }
        },
    )
    if (expanded && data != null) {
        val changed = draft != AynRam.selected(data.config)
        val self = ctx.packageName
        val add = Tx.s(R.string.aynram_add)
        val addHelp = Tx.s(R.string.aynram_add_help)
        val busy = loading || saving
        rows += SettingRow(add, draft.size.toString(), Palette.Mint, Glyph.Gamepad, addHelp, opens = true) {
            if (!busy) {
                val options = AynRam.available(launchable, draft)
                if (options.isEmpty()) Toasts.show(Tx.s(R.string.aynram_none))
                else ChoicePicker.open(SettingRow(add, "", Palette.Mint, Glyph.Gamepad, addHelp,
                    options = options, optionDetails = options.associate { it.first to it.first },
                    pick = { draft = AynRam.add(draft, it, self) }) {})
            }
        }
        rows += SettingRow(Tx.s(R.string.aynram_save), Tx.s(when {
            saving -> R.string.aynram_saving
            changed -> R.string.aynram_pending
            else -> R.string.aynram_saved
        }), Palette.Sky, Glyph.Save, Tx.s(R.string.aynram_save_help)) {
            when {
                busy -> Unit
                draft.isEmpty() -> Toasts.show(Tx.s(R.string.aynram_empty))
                !changed -> Toasts.show(Tx.s(R.string.aynram_saved))
                else -> {
                    saving = true
                    val folder = dir
                    val apps = draft
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { AynRam.save(folder, data.config, apps) }
                        saving = false
                        Toasts.show(Tx.s(when (result) {
                            AynRam.Save.OK -> R.string.aynram_restart
                            AynRam.Save.CHANGED -> R.string.aynram_changed
                            AynRam.Save.FAILED -> R.string.aynram_failed
                        }))
                        refresh++
                    }
                }
            }
        }
        val run = Tx.s(R.string.aynram_run)
        val actions = mapOf(
            AynRamControl.Action.BASIC to Tx.s(R.string.aynram_run_basic),
            AynRamControl.Action.PLUS to Tx.s(R.string.aynram_run_plus),
            AynRamControl.Action.STOP to Tx.s(R.string.aynram_stop),
        )
        val runHelp = Tx.s(R.string.aynram_run_help)
        rows += SettingRow(run, "", Palette.Mint,
            Glyph.Memory, runHelp, opens = true) {
            if (!busy) ChoicePicker.open(SettingRow(run, "", Palette.Mint, Glyph.Memory, runHelp,
                options = actions.map { it.key.name to it.value },
                optionDetails = actions.keys.associate { it.name to it.file }, pick = { id ->
                    val action = AynRamControl.Action.valueOf(id)
                    val label = actions.getValue(action)
                    when {
                        action != AynRamControl.Action.STOP && changed -> Toasts.show(Tx.s(R.string.aynram_save_first))
                        action != AynRamControl.Action.STOP && draft.isEmpty() -> Toasts.show(Tx.s(R.string.aynram_empty))
                        else -> {
                            val folder = dir
                            scope.launch {
                                val script = File(folder, action.file)
                                if (!withContext(Dispatchers.IO) { script.isFile }) {
                                    Toasts.show(Tx.s(R.string.aynram_missing_script, action.file))
                                    return@launch
                                }
                                Confirm.ask(label, Tx.s(R.string.aynram_handoff, script.path),
                                    Tx.s(R.string.aynram_open_settings)) {
                                    val intent = Intent(Intent.ACTION_MAIN).setClassName(
                                        "com.rp.settings", "com.ro.settings.activity.MainSettingsActivity")
                                    pending = action to System.currentTimeMillis()
                                    if (runCatching { ctx.startActivity(intent) }.isFailure) {
                                        pending = null
                                        Toasts.show(Tx.s(R.string.aynram_manual, action.file))
                                    }
                                }
                            }
                        }
                    }
                }) {})
        }
        rows += SettingRow(Tx.s(R.string.aynram_refresh), data.report.time?.takeLast(8).orEmpty(), Palette.Mint,
            Glyph.Refresh, Tx.s(R.string.aynram_refresh_help)) { if (!busy) refresh++ }
        rows += SettingRow(Tx.s(R.string.aynram_folder), dir.name, Palette.Sky, Glyph.Folder, dir.path, opens = true) {
            if (!busy) choose()
        }
        for (pkg in draft) {
            val label = labels[pkg] ?: launchable[pkg] ?: pkg
            val description = Tx.s(if (pkg == self) R.string.aynram_self else R.string.aynram_app, pkg)
            rows += toggle(label, if (pkg == self) Glyph.Memory else Glyph.Gamepad, Palette.Mint, description, true, en = pkg) { on ->
                if (!busy && !on) draft = draft - pkg
            }
        }
    }
    return section(rows)
}
