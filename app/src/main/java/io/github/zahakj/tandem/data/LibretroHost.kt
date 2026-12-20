package io.github.zahakj.tandem.data

/**
 * Where libretro-thumbnails' pictures are served from: its own server, or the same files in its GitHub repositories
 * (one per system) when that server answers nothing for a system.
 */
enum class LibretroHost(val marker: String) {
    Server("server"),
    GitHub("github");

    /** The address of the picture called [name] in [folder] ("Named_Boxarts"…) of [system] ("Sega - Mega Drive - Genesis"). */
    fun url(system: String, folder: String, name: String): String = when (this) {
        Server -> "https://thumbnails.libretro.com/${Net.enc(system)}/$folder/${Net.enc(name)}.png"
        GitHub -> "https://raw.githubusercontent.com/$ORG/${repository(system)}/$BRANCH/$folder/${Net.enc(name)}.png"
    }

    companion object {
        const val ORG = "libretro-thumbnails"
        const val BRANCH = "master"

        /** The repository of a system: its libretro name with every space an underscore ("Sega - Master System" → "Sega_-_Master_System"). */
        fun repository(system: String): String = system.replace(' ', '_')

        /** GitHub's listing of every file in a system's repository, in one answer. */
        fun treeUrl(system: String): String = "https://api.github.com/repos/$ORG/${repository(system)}/git/trees/$BRANCH?recursive=1"

        /** When GitHub's listings may be asked for again, after it refused one ([refused]); 0 while it answers. */
        @Volatile var gitHubRetryAt = 0L

        /** True when [error] is GitHub saying this address asked too much (403 or 429), not that a repository is missing. */
        fun refused(error: Throwable): Boolean = error is HttpError && (error.code == 403 || error.code == 429)
    }
}

/** The picture names of one folder of a system, and which host listed them (kept on disk, so a cached list knows where to fetch from). */
class LibretroListing(val host: LibretroHost, val names: List<String>) {
    /** The cache file's text: a first line naming the host, then one picture name per line. */
    fun serialize(): String = "#${host.marker}\n" + names.joinToString("\n")

    companion object {
        private const val PICTURE = ".png"

        /** Reads [serialize]'s text; a file with no host line (older ones) came from the server. */
        fun parse(lines: List<String>): LibretroListing {
            val first = lines.firstOrNull().orEmpty()
            val host = LibretroHost.entries.firstOrNull { first == "#${it.marker}" }
            val body = if (first.startsWith("#")) lines.drop(1) else lines
            return LibretroListing(host ?: LibretroHost.Server, body.filter { it.isNotBlank() })
        }

        private const val REGULAR_FILE = "100644"

        /**
         * The names of [folder]'s pictures in GitHub's tree answer for a repository, e.g. `"path":"Named_Boxarts/Alien (USA).png",
         * "mode":"100644"` gives `Alien (USA)`. Other folders and types are left out, and so are the symbolic links
         * (mode 120000), many of the repositories' files: the raw address of a link answers with the name of its target
         * as text, not a picture, and the target itself stays listed.
         */
        fun fromGitHubTree(json: String, folder: String): List<String> =
            Regex(""""path":"${Regex.escape(folder)}/([^"/]+)\.png","mode":"(\d+)"""").findAll(json)
                .filter { it.groupValues[2] == REGULAR_FILE }.map { it.groupValues[1] }.toList()
    }
}
