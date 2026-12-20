package io.github.zahakj.tandem

/**
 * The emulators a game can be played in, as the emulator picker lists them (ui/EmulatorPicker.kt): each player's
 * name as people say it, what choosing it does, where it came from, and whether it is the system's default or the
 * game's own choice. Pure: the caller hands in what Peanuts Native knows of the game.
 *
 * Players imported from Cocoon/Daijisho (CocoonPlatforms) are named the way their file names them, which can be a
 * mode ("Eden (Resume)") or the name of the frontend ("Eden (Cocoon)", or a typo of it). Those words become the
 * description and the source tag instead of a second "Eden" that says nothing about how it differs.
 */
object PlayerChoices {
    /** What starting the game in a player does. */
    enum class Does {
        /** Opens the game. */
        Start,
        /** Goes through a resume helper (Thor Reaper): back to the game if it is still running, else starts it. */
        Resume,
        /** Is handed no game: opens the emulator on its own menu. */
        OwnMenu,
        /** An app the user picked that opens no files (a port): opens from its icon, with its own data. */
        OwnApp,
        /** Peanuts Native, for a game it has built: plays it natively. */
        Native,
        /** Peanuts Native, for a Switch game it may not have prepared (or Tandem can't tell). */
        NeedsPrepare,
        /** Asterwake or Banana Native: starts a game it has prepared, else opens its own screen to prepare it. */
        NativeOrPrepare,
        /** A native port of one game (VitaPorts): opens its own screen, where the game starts with its Play button. */
        NativePort,
        /** Starts through Cocoon's own launcher, which works only inside Cocoon: never listed. */
        CocoonOnly,
    }

    /** Where a player came from: [Other] is an app the user picked from their apps ([OtherApps]). */
    enum class Source { BuiltIn, Cocoon, Yours, Other }

    data class Option(
        val spec: LaunchSpec,
        /** The name to show, without the frontend's name or the mode in brackets. */
        val name: String,
        val does: Does,
        val source: Source,
        /** The app it ends up in: rows of one app sit together. */
        val app: String,
        /** The one the game plays in when nobody chose: the system's default, or Peanuts for a game it has built. */
        val isDefault: Boolean,
        /** The one this game was set to. */
        val chosen: Boolean,
    )

    /** Origin of a player that is in the user's own platforms.json and not in Tandem's (Platforms.builtIn). */
    const val YOURS = "platforms.json"

    /** "(Cocoon)", "(cacoon)", "(Daijisho)" and the like at the end of an imported player's name. */
    private val FRONTEND = Regex("""\s*[(\[]\s*(?:c[oa]c+o+n+|kokoon|daiji?sho)\s*[)\]]\s*$""", RegexOption.IGNORE_CASE)
    /** A mode word in brackets that the description says better. */
    private val MODE = Regex("""\s*[(\[]\s*(?:resume|resumes|continue|quick ?resume)\s*[)\]]\s*$""", RegexOption.IGNORE_CASE)

    /**
     * The custom Peanuts Native build's name in platforms.json. It stays the name a game's choice is kept under,
     * but people see [label]'s generic one instead.
     */
    const val CUSTOM_PEANUTS = "Peanuts Native+" // tx-ok: an id, never shown

    /**
     * [spec]'s name as people see it: the custom Peanuts Native build goes by a generic name, an app the user picked
     * by the app's own, others by their own.
     */
    fun label(spec: LaunchSpec): String = when {
        OtherApps.isOther(spec) -> OtherApps.label(spec.packageName)
        spec.packageName == PeanutsNative.PLUS && spec.name.trim() == CUSTOM_PEANUTS -> customPeanuts()
        VitaPorts.isPort(spec.packageName) -> nativePort()
        BananaNative.isVariant(spec.packageName) -> OtherApps.label(spec.packageName)
        else -> spec.name
    }

    private fun customPeanuts(): String =
        if (Tx.ready) Tx.s(R.string.menus_emu_peanuts_custom) else "Peanuts Native (custom build)" // tx-ok: no resources (tests)

    private fun nativePort(): String =
        if (Tx.ready) Tx.s(R.string.menus_emu_native_port) else "Native port" // tx-ok: no resources (tests)

    /** [spec]'s name to show: "Eden (cacoon)" and "Eden (Resume)" are both "Eden". */
    fun displayName(spec: LaunchSpec): String {
        var n = label(spec).trim()
        repeat(2) { n = n.replace(FRONTEND, "").replace(MODE, "").trim() }
        return n.ifEmpty { spec.name }
    }

    fun source(spec: LaunchSpec): Source = when {
        OtherApps.isOther(spec) -> Source.Other
        spec.origin == CocoonPlatforms.ORIGIN -> Source.Cocoon
        spec.origin == YOURS -> Source.Yours
        else -> Source.BuiltIn
    }

    /** The app a resume helper hands the game to ("--es target pkg/.Activity"), or null for any other player. */
    private fun target(spec: LaunchSpec): String? =
        spec.extras["target"]?.values?.singleOrNull()?.takeIf { '/' in it }?.substringBefore('/')

    /** The app [spec] ends up in: a resume helper's target, else its own package. */
    fun app(spec: LaunchSpec): String = target(spec) ?: spec.packageName

    /** Whether [spec] goes through Cocoon's own launcher (its package is Cocoon's). */
    fun throughCocoon(spec: LaunchSpec): Boolean = spec.packageName.contains("cocoon", ignoreCase = true)

    /**
     * What [spec] does. [plays] says whether Peanuts Native (when [spec] is one of it) plays the game as it is, and
     * whether an app the user picked opens the game's file (else it opens on its own, like a port).
     */
    fun does(spec: LaunchSpec, plays: Boolean = false): Does {
        if (OtherApps.isOther(spec)) return if (plays) Does.Start else Does.OwnApp
        if (PeanutsNative.isPeanuts(spec.packageName)) return if (plays) Does.Native else Does.NeedsPrepare
        if (BananaNative.isBanana(spec.packageName)) return Does.NativeOrPrepare
        if (VitaPorts.isPort(spec.packageName)) return Does.NativePort
        if (throughCocoon(spec)) return Does.CocoonOnly
        val activity = spec.component.substringAfter('/', "")
        if (target(spec) != null || activity.contains("resume", ignoreCase = true) || MODE.containsMatchIn(spec.name)) return Does.Resume
        if (spec.component == LaunchSpec.ANY_APP) return Does.Start
        val handsGame = spec.game != "none" || spec.data?.contains("{") == true ||
            spec.extras.values.any { e -> e.values.any { it.contains("{file") || it.contains("{tags") } } ||
            spec.byExtension.isNotEmpty()
        return if (handsGame) Does.Start else Does.OwnMenu
    }

    /**
     * The rows of the picker for a game whose players are [players] (installed, able to take its file, in the
     * system's order), [default] the one it plays in when nobody chose and [chosen] the name it was set to. Players
     * that only work inside Cocoon are left out. Rows of one app follow each other, in the order the apps first appear.
     */
    fun options(players: List<LaunchSpec>, default: LaunchSpec?, chosen: String?, plays: (LaunchSpec) -> Boolean): List<Option> {
        val rows = players.map { p ->
            Option(p, displayName(p), does(p, plays(p)), source(p), app(p), p == default, chosen != null && p.name == chosen)
        }.filter { it.does != Does.CocoonOnly }
        val order = rows.map { it.app }.distinct()
        return rows.sortedBy { order.indexOf(it.app) }
    }

    /**
     * [all] with one of the two "Eden Duo" entries, one per build: the installed build's (the first of
     * [GameScreens.PACKAGES] when both are), so a system never shows the same name twice.
     */
    fun oneEdenDuo(all: List<LaunchSpec>, installed: (String) -> Boolean = Emulators::isInstalled): List<LaunchSpec> {
        val keep = GameScreens.installed(installed) ?: GameScreens.PACKAGES.first()
        return all.filter { it.name != "Eden Duo" || it.packageName !in GameScreens.PACKAGES || it.packageName == keep }
    }

    /**
     * The players a Switch game may list, out of [all] (the system's, installed, in order). A Switch 2 game plays in
     * the custom Peanuts Native build and the Banana family ([BananaNative]) alone. A game kept unpacked or only as a
     * Peanuts package ([peanutsOnly]) plays only in the native apps, [app] (the Peanuts one it belongs to) first, the
     * Banana family last. Every other Switch game lists every player, the native apps too: a game Peanuts hasn't
     * prepared is still listed, its row saying it needs preparing there.
     */
    fun forSwitch(all: List<LaunchSpec>, switch2: Boolean, peanutsOnly: Boolean, app: String?): List<LaunchSpec> = when {
        switch2 -> all.filter { it.packageName == PeanutsNative.PLUS || BananaNative.isBanana(it.packageName) }
        peanutsOnly -> all.filter { BananaNative.isNative(it.packageName) }
            .sortedBy { if (it.packageName == app) 0 else if (PeanutsNative.isPeanuts(it.packageName)) 1 else 2 }
        else -> all
    }

    /**
     * Who a Switch game plays in when nobody chose, out of [ps] (from [forSwitch]): a Switch 2 game in the custom
     * Peanuts Native build, else in Asterwake or Banana Native. Otherwise Peanuts is passed over unless it [plays] the
     * game, so an unprepared game never lands there unasked, and the Banana family, which never says what it has
     * prepared, plays it only when nothing else can.
     */
    fun switchDefault(ps: List<LaunchSpec>, switch2: Boolean, plays: (LaunchSpec) -> Boolean): LaunchSpec? = when {
        switch2 -> ps.firstOrNull { it.packageName == PeanutsNative.PLUS } ?: ps.firstOrNull { BananaNative.isBanana(it.packageName) }
        else -> ps.firstOrNull { !BananaNative.isNative(it.packageName) || (PeanutsNative.isPeanuts(it.packageName) && plays(it)) }
            ?: ps.firstOrNull { BananaNative.isBanana(it.packageName) }
    }
}
