package io.github.zahakj.tandem.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

/**
 * A whole home saved under a name, to come back to with one press (Look & feel › Setups): the layout and the theme
 * with every look setting, the wallpapers, the icons (system art and the app icon pack), the other screen's style,
 * the dock (its apps and whether it shows) and the widgets. What isn't how the home looks stays as it is when a
 * setup comes back: buttons and their swaps, the screens' roles, sounds and music ([SetupRules.restore]).
 */
@Serializable
data class SavedSetup(
    val id: String,
    val name: String,
    /** When it was saved (ms since 1970). */
    val saved: Long = 0,
    val look: Look = Look(),
    /** [Settings.bottomMode]. */
    val bottomMode: String = "details",
    val showTitles: Boolean = false,
    val keepCoverRatio: Boolean = false,
    /** [HomeSettings.dock]: null for the starting set. */
    val dock: List<String>? = null,
    val showDock: Boolean = true,
    /** [WidgetConfig.widgets]: null for the starting set. */
    val widgets: List<Widget>? = null,
    val widgetsOnHome: Boolean = true,
    val widgetRows: Int = 0,
)

/** Saving and wearing a setup, as plain functions of the stores' data (SetupsTest). */
object SetupRules {
    /** The home as it is now, as a setup named [name]. */
    fun capture(id: String, name: String, now: Long, settings: Settings, home: HomeSettings, widgets: WidgetConfig) = SavedSetup(
        id = id, name = name, saved = now, look = settings.look,
        bottomMode = settings.bottomMode, showTitles = settings.showTitles, keepCoverRatio = settings.keepCoverRatio,
        dock = home.dock, showDock = home.showDock,
        widgets = widgets.widgets, widgetsOnHome = widgets.homeEnabled, widgetRows = widgets.homeRows,
    )

    /**
     * [settings], [home] and [widgets] with [setup] put on: its look, except what is about buttons, screens and sound,
     * which stays as it is now; its dock and widgets, the Up next list and everything else kept.
     */
    fun restore(setup: SavedSetup, settings: Settings, home: HomeSettings, widgets: WidgetConfig): Triple<Settings, HomeSettings, WidgetConfig> {
        val now = settings.look
        val look = setup.look.copy(
            prompts = now.prompts, hintStyle = now.hintStyle, swapAB = now.swapAB, swapXY = now.swapXY, xButton = now.xButton,
            singleScreen = now.singleScreen, swapScreens = now.swapScreens,
            sounds = now.sounds, soundVolume = now.soundVolume, soundPack = now.soundPack, soundFiles = now.soundFiles,
            music = now.music, musicVolume = now.musicVolume, myMusic = now.myMusic, soundtrack = now.soundtrack,
            soundtrackPicked = now.soundtrackPicked, musicShuffle = now.musicShuffle, pipVoice = now.pipVoice,
            gameSoundbites = now.gameSoundbites, gameSoundbiteVolume = now.gameSoundbiteVolume, gameSoundbiteDelayMs = now.gameSoundbiteDelayMs,
        )
        return Triple(
            settings.copy(look = look, bottomMode = setup.bottomMode, showTitles = setup.showTitles, keepCoverRatio = setup.keepCoverRatio),
            home.copy(dock = setup.dock, showDock = setup.showDock),
            widgets.copy(widgets = setup.widgets, homeEnabled = setup.widgetsOnHome, homeRows = setup.widgetRows),
        )
    }

    /** True when the home now looks as [setup] does (what [restore] would change is already so). */
    fun matches(setup: SavedSetup, settings: Settings, home: HomeSettings, widgets: WidgetConfig): Boolean =
        restore(setup, settings, home, widgets) == Triple(settings, home, widgets)

    /** A name not taken yet: [base] alone, else "[base] 2", "[base] 3"... ([numbered] writes it in the language). */
    fun freeName(base: String, taken: Collection<String>, numbered: (Int) -> String): String {
        if (base !in taken) return base
        var n = 2
        while (numbered(n) in taken) n++
        return numbered(n)
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    fun encode(list: List<SavedSetup>): String = json.encodeToString(list)

    /** The saved setups in [text]; none when it can't be read. */
    fun decode(text: String): List<SavedSetup> = runCatching { json.decodeFromString<List<SavedSetup>>(text) }.getOrDefault(emptyList())
}

/** The saved setups, as `setups.json` in the app's files folder, kept the way [WidgetStore] keeps its own. */
object SetupStore {
    const val FILE = "setups.json"
    private val writer = Executors.newSingleThreadExecutor()
    private var dir: File? = null

    var setups by mutableStateOf<List<SavedSetup>>(emptyList())
        private set

    /** Safe to call any number of times; reads the file once. */
    fun init(ctx: Context) {
        if (dir != null) return
        dir = ctx.applicationContext.filesDir
        reload()
    }

    fun reload() {
        val d = dir ?: return
        val list = File(d, FILE).takeIf { it.isFile }?.let { runCatching { SetupRules.decode(it.readText()) }.getOrNull() }.orEmpty()
        synchronized(this) { setups = list }
    }

    fun update(change: (List<SavedSetup>) -> List<SavedSetup>) {
        val snapshot = synchronized(this) { change(setups).also { setups = it } }
        val d = dir ?: return
        val text = SetupRules.encode(snapshot)
        writer.execute {
            val tmp = File(d, "$FILE.tmp")
            tmp.writeText(text)
            tmp.renameTo(File(d, FILE))
        }
    }

    fun newId(): String = "setup-" + java.lang.Long.toString(System.currentTimeMillis(), 36)
}
