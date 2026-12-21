package io.github.zahakj.tandem.ui

import android.content.Context
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import io.github.zahakj.tandem.Emulators
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.PeanutsNative
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.AynRam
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
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var invalid by remember { mutableStateOf(false) }
    val resumes = settingsResumes()
    val libraries = Libraries.all
    val installed = Emulators.installed
    LaunchedEffect(dir, refresh, resumes, libraries, installed) {
        loading = true
        val folder = dir
        val players = libraries.orEmpty().filterNot { it.platform.isApps }.flatMap { it.platform.players }.map { it.packageName }
        val (found, data) = withContext(Dispatchers.IO) {
            val found = AynRam.installed(folder)
            found to runCatching { AynRam.load(folder) }.getOrNull()
        }
        val names = data?.config?.apps.orEmpty() + (PeanutsNative.PACKAGES + players).filter { it in installed } + ctx.packageName
        labels = withContext(Dispatchers.IO) { candidates(ctx, names) }
        invalid = found && data == null
        if (snapshot?.config != data?.config) draft = data?.config?.apps.orEmpty()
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
        val changed = draft != data.config.apps
        rows += SettingRow(Tx.s(R.string.aynram_save), Tx.s(when {
            saving -> R.string.aynram_saving
            changed -> R.string.aynram_pending
            else -> R.string.aynram_saved
        }), Palette.Sky, Glyph.Save, Tx.s(R.string.aynram_save_help)) {
            when {
                saving || loading -> Unit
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
        rows += SettingRow(Tx.s(R.string.aynram_refresh), data.report.time?.takeLast(8).orEmpty(), Palette.Mint,
            Glyph.Refresh, Tx.s(R.string.aynram_refresh_help)) { if (!saving) refresh++ }
        rows += SettingRow(Tx.s(R.string.aynram_folder), dir.name, Palette.Sky, Glyph.Folder, dir.path, opens = true) {
            if (!saving && !loading) choose()
        }
        val self = ctx.packageName
        for ((pkg, label) in labels.entries.sortedBy { if (it.key == self) 0 else 1 }) {
            val description = Tx.s(if (pkg == self) R.string.aynram_self else R.string.aynram_app, pkg)
            rows += toggle(label, if (pkg == self) Glyph.Memory else Glyph.Gamepad, Palette.Mint, description, pkg in draft, en = pkg) { on ->
                if (!loading && !saving) draft = when {
                    !on -> draft - pkg
                    pkg == self -> draft + pkg
                    else -> draft.filterNot { it == self } + pkg + draft.filter { it == self }
                }
            }
        }
    }
    return section(rows)
}
