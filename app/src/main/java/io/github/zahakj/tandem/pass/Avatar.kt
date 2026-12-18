package io.github.zahakj.tandem.pass

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * The parts of a Tandem Pass character, in the order they are encoded (append new parts at the end, never reorder:
 * old cards must still read). [count] is how many numbers the part takes. The characters are Duos (Pip's kin, drawn by
 * ui/AvatarArt.kt): the names are the ones the parts had when the characters were people, kept because the numbers on
 * cards and in plaza.json are the same. [DuoParts] says what each number means for a Duo; the colours are
 * [AvatarColors].
 */
enum class AvatarPart(val count: Int, val classic: Int = 0) {
    Shape(6), Skin(18), Eyes(20), EyeColor(16), Brows(6), Mouth(8), Cheeks(4),
    Hair(34), HairColor(18), Headwear(37), Top(38), TopColor(18), Glasses(15), Earrings(10), Theme(10),
    // Added with the wardrobe.
    FaceExtra(8), Beard(5),
    // Added with the maker's second edition: steps for height, build, eye size and eye spacing. A step's [classic] is
    // its middle, the look every character had before, and what a number out of range reads as.
    Nose(8), Height(5, 2), Build(5, 2), EyeSize(5, 2), EyeGap(5, 2),
    ;

    /** A step (height, build, eye size, eye spacing): an amount rather than a style, shown least to most. */
    val isStep: Boolean get() = classic != 0
}

/**
 * A character, as plain numbers: one choice per [AvatarPart]. Saved by name in plaza.json, and as [AvatarCodec]'s 23
 * bytes on a card. Any number out of range reads as the part's first choice (a step's middle), so a card from a newer
 * Tandem with more choices still draws. What the numbers draw is [DuoParts]'s business.
 */
@Serializable
data class AvatarSpec(
    @SerialName("shape") val shape: Int = 0,
    @SerialName("skin") val skin: Int = 2,
    @SerialName("eyes") val eyes: Int = 1,
    @SerialName("eyeColor") val eyeColor: Int = 1,
    @SerialName("brows") val brows: Int = 1,
    @SerialName("mouth") val mouth: Int = 0,
    @SerialName("cheeks") val cheeks: Int = 1,
    @SerialName("hair") val hair: Int = 2,
    @SerialName("hairColor") val hairColor: Int = 1,
    @SerialName("headwear") val headwear: Int = 0,
    @SerialName("top") val top: Int = 1,
    @SerialName("topColor") val topColor: Int = 5,
    @SerialName("glasses") val glasses: Int = 0,
    @SerialName("earrings") val earrings: Int = 0,
    @SerialName("theme") val theme: Int = 4,
    @SerialName("faceExtra") val faceExtra: Int = 0,
    @SerialName("beard") val beard: Int = 0,
    @SerialName("nose") val nose: Int = 0,
    @SerialName("height") val height: Int = 2,
    @SerialName("build") val build: Int = 2,
    @SerialName("eyeSize") val eyeSize: Int = 2,
    @SerialName("eyeGap") val eyeGap: Int = 2,
) {
    operator fun get(part: AvatarPart): Int = when (part) {
        AvatarPart.Shape -> shape
        AvatarPart.Skin -> skin
        AvatarPart.Eyes -> eyes
        AvatarPart.EyeColor -> eyeColor
        AvatarPart.Brows -> brows
        AvatarPart.Mouth -> mouth
        AvatarPart.Cheeks -> cheeks
        AvatarPart.Hair -> hair
        AvatarPart.HairColor -> hairColor
        AvatarPart.Headwear -> headwear
        AvatarPart.Top -> top
        AvatarPart.TopColor -> topColor
        AvatarPart.Glasses -> glasses
        AvatarPart.Earrings -> earrings
        AvatarPart.Theme -> theme
        AvatarPart.FaceExtra -> faceExtra
        AvatarPart.Beard -> beard
        AvatarPart.Nose -> nose
        AvatarPart.Height -> height
        AvatarPart.Build -> build
        AvatarPart.EyeSize -> eyeSize
        AvatarPart.EyeGap -> eyeGap
    }.let { if (it in 0 until part.count) it else part.classic }

    /** This character with [part] set to [value] (kept in range). */
    fun with(part: AvatarPart, value: Int): AvatarSpec {
        val v = ((value % part.count) + part.count) % part.count
        return when (part) {
            AvatarPart.Shape -> copy(shape = v)
            AvatarPart.Skin -> copy(skin = v)
            AvatarPart.Eyes -> copy(eyes = v)
            AvatarPart.EyeColor -> copy(eyeColor = v)
            AvatarPart.Brows -> copy(brows = v)
            AvatarPart.Mouth -> copy(mouth = v)
            AvatarPart.Cheeks -> copy(cheeks = v)
            AvatarPart.Hair -> copy(hair = v)
            AvatarPart.HairColor -> copy(hairColor = v)
            AvatarPart.Headwear -> copy(headwear = v)
            AvatarPart.Top -> copy(top = v)
            AvatarPart.TopColor -> copy(topColor = v)
            AvatarPart.Glasses -> copy(glasses = v)
            AvatarPart.Earrings -> copy(earrings = v)
            AvatarPart.Theme -> copy(theme = v)
            AvatarPart.FaceExtra -> copy(faceExtra = v)
            AvatarPart.Beard -> copy(beard = v)
            AvatarPart.Nose -> copy(nose = v)
            AvatarPart.Height -> copy(height = v)
            AvatarPart.Build -> copy(build = v)
            AvatarPart.EyeSize -> copy(eyeSize = v)
            AvatarPart.EyeGap -> copy(eyeGap = v)
        }
    }

    /** Every part kept in range (a hand-edited or newer file); a number out of range reads as the part's classic one. */
    fun clean(): AvatarSpec = AvatarPart.entries.fold(this) { s, p -> s.with(p, s[p]) }

    companion object {
        /**
         * A random Duo that looks put together: shells, faces and crests from every choice, a finish, a bezel, a
         * charm, a decal and a moving emblem only some of the time. Only the choices Me offers come
         * out, never a number that folds into another. [random] is passed in so tests and previews can repeat one.
         */
        fun random(random: Random = Random.Default): AvatarSpec {
            fun pick(p: AvatarPart): Int = DuoParts.options(p).let { it[random.nextInt(it.size)] }
            fun some(p: AvatarPart, chance: Float): Int {
                val o = DuoParts.options(p).filter { it != 0 }
                return if (random.nextFloat() < chance) o[random.nextInt(o.size)] else 0
            }
            val top = pick(AvatarPart.Skin)
            // A Bottom of another colour most of the time: a Duo is a pair.
            var bottom = pick(AvatarPart.TopColor)
            if (bottom == top && random.nextFloat() < 0.8f) bottom = pick(AvatarPart.TopColor)
            return AvatarSpec(
                shape = pick(AvatarPart.Shape),
                skin = top,
                eyes = pick(AvatarPart.Eyes),
                eyeColor = pick(AvatarPart.EyeColor),
                brows = if (random.nextFloat() < 0.6f) DuoParts.BROWS_NONE else pick(AvatarPart.Brows),
                // Mostly one of the smiles, so a crowd of strangers looks glad to be there.
                mouth = if (random.nextFloat() < 0.75f) DuoParts.CHEERFUL[random.nextInt(DuoParts.CHEERFUL.size)] else pick(AvatarPart.Mouth),
                cheeks = pick(AvatarPart.Cheeks),
                hair = pick(AvatarPart.Hair),
                hairColor = pick(AvatarPart.HairColor),
                headwear = some(AvatarPart.Headwear, 0.45f),
                top = pick(AvatarPart.Top),
                topColor = bottom,
                glasses = some(AvatarPart.Glasses, 0.25f),
                earrings = some(AvatarPart.Earrings, 0.25f),
                theme = pick(AvatarPart.Theme),
                faceExtra = some(AvatarPart.FaceExtra, 0.15f),
                beard = some(AvatarPart.Beard, 0.2f),
                nose = pick(AvatarPart.Nose),
                // Steps lean to the middle, so a crowd has a few tall and short ones rather than a funfair.
                height = step(random, AvatarPart.Height),
                build = step(random, AvatarPart.Build),
                eyeSize = step(random, AvatarPart.EyeSize),
                eyeGap = step(random, AvatarPart.EyeGap),
            )
        }

        /** A step from 0 until the part's count, most often the middle: the mean of two dice, rounded. */
        private fun step(random: Random, p: AvatarPart): Int = ((random.nextInt(p.count) + random.nextInt(p.count) + 1) / 2).coerceIn(0, p.count - 1)

        /** The version of a character saved today (see [migrate]). The Duos kept version 2's numbers. */
        const val VERSION = 2

        /**
         * Brings a character saved by an older Tandem ([from] its version) up to date. Version 1, before the maker's
         * second edition, had no nose, height, build or eye steps: each takes its classic value. Version 2's numbers,
         * from when the characters were people, read unchanged as a Duo ([DuoParts] folds them), so nothing is
         * rewritten. Numbers out of range (a hand-edited file, a newer Tandem's choice) are tidied either way.
         */
        fun migrate(spec: AvatarSpec, from: Int): AvatarSpec {
            var s = spec
            if (from < 2) s = s.copy(
                nose = AvatarPart.Nose.classic, height = AvatarPart.Height.classic, build = AvatarPart.Build.classic,
                eyeSize = AvatarPart.EyeSize.classic, eyeGap = AvatarPart.EyeGap.classic,
            )
            return s.clean()
        }
    }
}

/**
 * What a character's numbers mean for a Duo: a Top (a rounded shell with a glass face) on a Bottom (a second shell with a belly
 * screen), joined by a hinge. Each part's number is read through a fold: a style the Duos have reads as itself, and a
 * number left from when the characters were people (a hairstyle, an outfit, a hat, glasses) folds onto the
 * nearest Duo choice, so every card and plaza.json reads as it is. [options] are the numbers Me offers, one per Duo
 * choice, in the order it shows them.
 *
 * | Saved part | Duo |
 * | --- | --- |
 * | Shape | Top shape |
 * | Skin, TopColor | Top and Bottom shell colours ([AvatarColors.shell]) |
 * | Eyes, Mouth, Brows, Cheeks, EyeSize, EyeGap | the face, glowing on the glass |
 * | EyeColor | the glow's colour |
 * | Hair, HairColor | the crest or antenna and its colour (a two-tone shell's second tone too) |
 * | Top | the belly screen's emblem and the Bottom's shape |
 * | Headwear | the shells' finish (the people's hats fold onto one) |
 * | Glasses | the screen's bezel (the people's glasses fold onto one: a monocle is a camera lens) |
 * | Earrings | the charm hanging from the hinge |
 * | FaceExtra | a decal on the shell |
 * | Beard | how the belly emblem moves |
 * | Nose | the hinge |
 * | Height, Build | the Duo's size and the Bottom's height |
 * | Theme | the card's colour, which the hinge, bezel and decals wear too |
 */
object DuoParts {
    // --- Top shapes (Shape, read as it is) ---------------------------------------------------------------------------
    const val ROUND = 0; const val WIDE = 1; const val TALL = 2; const val SQUAT = 3; const val SOFT = 4; const val BOXY = 5

    // --- Eyes (as they are) ------------------------------------------------------------------------------------------
    object Eye {
        const val ROUND = 0; const val SPARKLE = 1; const val HAPPY = 2; const val SLEEPY = 3; const val OVAL = 4; const val DOT = 5
        const val PIXEL = 6; const val STAR = 7; const val HEART = 8; const val HALF = 9; const val LASH = 10; const val WINK = 11
        const val LINE = 12; const val SQUINT = 13; const val DIAMOND = 14; const val RING = 15; const val PLUS = 16; const val MOON = 17
        const val GLOSSY = 18; const val BUTTON = 19
        /** Eyes already shut or narrowed: a blink leaves them be. */
        fun closed(e: Int) = e == HAPPY || e == SLEEPY || e == LINE || e == SQUINT
    }

    object Mouth {
        const val SMILE = 0; const val OPEN = 1; const val CAT = 2; const val FLAT = 3; const val TONGUE = 4; const val O = 5; const val BIG = 6
        const val SMIRK = 7
    }

    /** The smiles a random Duo mostly wears. */
    internal val CHEERFUL = intArrayOf(Mouth.SMILE, Mouth.OPEN, Mouth.CAT, Mouth.TONGUE, Mouth.BIG)

    /** Brows: soft arcs, none (the classic number, so the people's default brows read as a bare glass), straight, high, determined, worried. */
    const val BROWS_NONE = 1

    // --- Crests (Hair) -----------------------------------------------------------------------------------------------
    object Crest {
        const val NONE = 0; const val TUFT = 1; const val ANTENNA = 2; const val MOP = 3; const val SWOOP = 4; const val LEAF = 5
        const val BUNS = 6; const val FLUFF = 7; const val SPIKES = 8; const val TWIN = 9; const val BUNNY = 10; const val CAT = 11
        const val STAR = 12; const val BOW = 13; const val FIN = 14; const val FLAME = 15; const val SPRING = 16; const val SPROUT = 17
        const val HORNS = 18; const val DISH = 19; const val BEAR = 20; const val WINGS = 21; const val PROPELLER = 22; const val FLOWER = 23
        const val COUNT = 24
    }

    /** The people's ten last hairstyles, folded: a high ponytail, space buns, half-up, long curls, a curly fade, locs, cornrows, box braids, waves, a shaved head. */
    private val HAIR_FOLD = IntArray(AvatarPart.Hair.count) { it }.also {
        val rest = intArrayOf(Crest.TUFT, Crest.BUNS, Crest.SWOOP, Crest.MOP, Crest.FLUFF, Crest.MOP, Crest.FIN, Crest.MOP, Crest.SWOOP, Crest.NONE)
        for (i in rest.indices) it[Crest.COUNT + i] = rest[i]
    }

    private val CREST_ORDER = intArrayOf(
        Crest.NONE, Crest.ANTENNA, Crest.TWIN, Crest.STAR, Crest.SPRING, Crest.DISH, Crest.PROPELLER, Crest.LEAF, Crest.SPROUT,
        Crest.FLOWER, Crest.TUFT, Crest.SPIKES, Crest.FLAME, Crest.FIN, Crest.MOP, Crest.SWOOP, Crest.FLUFF, Crest.CAT, Crest.BEAR,
        Crest.BUNNY, Crest.BUNS, Crest.HORNS, Crest.WINGS, Crest.BOW,
    )

    // --- Finish (Headwear: the people's hats fold onto a finish) -----------------------------------------------------
    /** How both shells are made: glossy vinyl, soft matte, frosted see-through, metal, two-tone (the crest colour on the Top's crown and the Bottom's foot) or confetti speckles. */
    object Finish { const val GLOSS = 0; const val MATTE = 1; const val TWO_TONE = 2; const val METAL = 3; const val SPECKLE = 4; const val FROSTED = 5 }

    /** Soft hats go matte, caps and the beret two-tone, crowns and phones metal, bows and party things speckled, helmets and wizards frosted. */
    private val FINISH_FOLD = IntArray(AvatarPart.Headwear.count).also {
        for (h in intArrayOf(1, 9, 12, 15, 23, 26, 30, 35)) it[h] = Finish.MATTE
        for (h in intArrayOf(2, 13, 14, 16, 17, 24, 25, 27, 29, 31)) it[h] = Finish.TWO_TONE
        for (h in intArrayOf(3, 6, 20, 33)) it[h] = Finish.METAL
        for (h in intArrayOf(4, 11, 21, 28)) it[h] = Finish.SPECKLE
        for (h in intArrayOf(5, 18, 19, 32)) it[h] = Finish.FROSTED
    }

    private val FINISH_ORDER = intArrayOf(Finish.GLOSS, Finish.MATTE, Finish.FROSTED, Finish.METAL, Finish.TWO_TONE, Finish.SPECKLE)

    // --- Bezels (Glasses: the people's glasses fold onto a bezel) ---------------------------------------------------
    /** The frame round the Top's screen: slim, chunky, twin-lined, a wide visor, glowing, LEDs under it, bolted, or a camera lens in its corner. */
    object Bezel { const val SLIM = 0; const val CHUNKY = 1; const val TWIN = 2; const val VISOR = 3; const val LEDS = 4; const val GLOW = 7; const val BOLTS = 13; const val LENS = 14 }

    /** Round rims go chunky, squares twin, shades and visors a visor, stars and hearts LEDs, cat-eyes glow, goggles bolts, the monocle a lens. */
    private val BEZEL_FOLD = IntArray(AvatarPart.Glasses.count) { it }.also {
        it[5] = Bezel.CHUNKY; it[6] = Bezel.TWIN; it[8] = Bezel.VISOR; it[9] = Bezel.TWIN; it[10] = Bezel.VISOR; it[11] = Bezel.LEDS; it[12] = Bezel.LEDS
    }

    private val BEZEL_ORDER = intArrayOf(Bezel.SLIM, Bezel.CHUNKY, Bezel.TWIN, Bezel.VISOR, Bezel.GLOW, Bezel.LEDS, Bezel.BOLTS, Bezel.LENS)

    // --- Decals (FaceExtra) and the belly's motion (Beard), read as they are -----------------------------------------
    object Decal { const val NONE = 0; const val SPOTS = 1; const val HEART = 2; const val PLASTER = 3; const val STAR = 4; const val STRIPES = 5; const val FLOWER = 6; const val BOLT = 7 }
    object Motion { const val STILL = 0; const val PULSE = 1; const val BLINK = 2; const val SCROLL = 3; const val SHINE = 4 }

    // --- The charm hanging from the hinge (Earrings) -----------------------------------------------------------------
    object Charm { const val NONE = 0; const val BELL = 1; const val RING = 2; const val STAR = 3; const val PEARL = 4; const val HEART = 6; const val GEM = 7; const val MOON = 8; const val LANTERN = 9 }

    private val CHARM_FOLD = IntArray(AvatarPart.Earrings.count) { it }.also { it[5] = Charm.RING }

    // --- The Bottom (Top: the belly emblem and the Bottom's shape) ---------------------------------------------------
    object Emblem { const val PAD = 0; const val HEART = 1; const val STAR = 2; const val BOLT = 3; const val MOON = 4; const val LEAF = 5; const val NOTE = 6; const val WAVE = 7; const val BARS = 8; const val COUNT = 9 }
    /** The Bottom's shape: rounded, wide, a pill, boxy (where the people's neckwear was: a scarf is wide, a bow a pill, a collar boxy). */
    object Base { const val ROUNDED = 0; const val WIDE = 1; const val PILL = 2; const val BOXY = 3; const val COUNT = 4 }

    /**
     * A Top number's Bottom: emblem and shape as one number, emblem + 9 × shape. The people's blazer (5) reads as the
     * plain pad on a boxy Bottom and swaps places with it (27); pyjamas and a bomber jacket fold.
     */
    private val TOP_FOLD = IntArray(AvatarPart.Top.count) { it }.also {
        it[5] = Emblem.PAD + Emblem.COUNT * Base.BOXY
        it[27] = Emblem.LEAF
        it[36] = Emblem.MOON
        it[37] = Emblem.BOLT
    }

    fun emblemOf(top: Int): Int = TOP_FOLD[top.coerceIn(0, TOP_FOLD.size - 1)] % Emblem.COUNT
    fun baseOf(top: Int): Int = TOP_FOLD[top.coerceIn(0, TOP_FOLD.size - 1)] / Emblem.COUNT

    /** The Top number Me saves for [emblem] on a Bottom of shape [base]. */
    fun topFor(emblem: Int, base: Int): Int {
        val c = emblem.coerceIn(0, Emblem.COUNT - 1) + Emblem.COUNT * base.coerceIn(0, Base.COUNT - 1)
        return canonical(TOP_FOLD, c)
    }

    // --- Shell colours -----------------------------------------------------------------------------------------------

    /** The first number that folds onto [art]: the one Me saves for it. */
    private fun canonical(fold: IntArray, art: Int): Int {
        for (i in fold.indices) if (fold[i] == art) return i
        return 0
    }

    private fun fold(p: AvatarPart): IntArray? = when (p) {
        AvatarPart.Hair -> HAIR_FOLD
        AvatarPart.Headwear -> FINISH_FOLD
        AvatarPart.Glasses -> BEZEL_FOLD
        AvatarPart.Earrings -> CHARM_FOLD
        AvatarPart.Top -> TOP_FOLD
        else -> null
    }

    /** What [part]'s number [value] draws as (the same number for most parts). */
    fun art(part: AvatarPart, value: Int): Int {
        val v = if (value in 0 until part.count) value else part.classic
        return fold(part)?.get(v) ?: v
    }

    /** [spec]'s [part], as the Duo draws it. */
    fun art(spec: AvatarSpec, part: AvatarPart): Int = art(part, spec[part])

    /** Whether [a] and [b] draw the same for [part] (a folded number and the one Me offers for it). */
    fun same(part: AvatarPart, a: Int, b: Int): Boolean = art(part, a) == art(part, b)

    /**
     * The numbers Me offers for [part], one per Duo choice, in the order it shows them: colours sorted, the rest
     * grouped by kind. Never a number that folds onto another. The Top part's choices are every emblem on every
     * Bottom shape (Me shows them as two rows, [topFor]).
     */
    fun options(part: AvatarPart): IntArray = when (part) {
        AvatarPart.Hair -> CREST_ORDER
        AvatarPart.Headwear -> FINISH_ORDER
        AvatarPart.Glasses -> BEZEL_ORDER
        AvatarPart.Earrings -> intArrayOf(Charm.NONE, Charm.BELL, Charm.LANTERN, Charm.RING, Charm.HEART, Charm.PEARL, Charm.STAR, Charm.MOON, Charm.GEM)
        AvatarPart.Top -> IntArray(Emblem.COUNT * Base.COUNT) { c -> topFor(c % Emblem.COUNT, c / Emblem.COUNT) }
        AvatarPart.Shape -> intArrayOf(ROUND, WIDE, TALL, SQUAT, SOFT, BOXY)
        AvatarPart.Brows -> intArrayOf(BROWS_NONE, 0, 2, 3, 4, 5)
        else -> AvatarColors.order(part) ?: IntArray(part.count) { it }
    }

    init {
        // Every fold lands on a choice that is offered, and every offered choice is its own.
        for (p in AvatarPart.entries) {
            val o = options(p)
            check(o.map { art(p, it) }.toSet().size == o.size) { "${p.name} offers a choice twice" }
            for (v in 0 until p.count) check(o.any { art(p, it) == art(p, v) }) { "${p.name} $v folds onto nothing offered" }
        }
    }
}

/**
 * The card's form of an [AvatarSpec]: a version byte, then one byte per [AvatarPart] in order (23 bytes today).
 * Reading is forgiving both ways: a shorter (older) encoding leaves the parts it lacks at their defaults, a longer
 * (newer) one has its extra parts ignored, and a value out of range reads as the first choice (a step's middle).
 */
object AvatarCodec {
    const val VERSION = 1
    /** Bytes a card spends on the character today: the version and one per part. */
    val SIZE: Int get() = 1 + AvatarPart.entries.size
    /** What a card allows for it, room for parts to come. */
    const val MAX_BYTES = 32

    fun encode(spec: AvatarSpec): ByteArray {
        val out = ByteArray(SIZE)
        out[0] = VERSION.toByte()
        for (p in AvatarPart.entries) out[1 + p.ordinal] = spec[p].toByte()
        return out
    }

    /** The character in [bytes], or null when there is none (empty, or a version of 0). */
    fun decode(bytes: ByteArray): AvatarSpec? {
        if (bytes.isEmpty() || bytes[0].toInt() == 0 || bytes.size > MAX_BYTES) return null
        var s = AvatarSpec()
        for (p in AvatarPart.entries) {
            val v = bytes.getOrNull(1 + p.ordinal)?.toInt()?.and(0xff) ?: continue
            s = s.with(p, if (v < p.count) v else p.classic)
        }
        return s
    }
}

/** The colours of the parts that come in colours, as ARGB, so the pure code and the drawing agree. */
object AvatarColors {
    /**
     * The shells' colours, for the Top (Skin) and the Bottom (TopColor) alike: soft vinyl-toy pastels and a few deep
     * ones. The numbers are fixed (cards carry them): 2 is Pip's mint and 10 Pip's sky, so a Duo that never changed
     * colour looks like Pip's kin. [shellOrder] is the order Me shows them in.
     */
    val shell = longArrayOf(
        0xFFF6F3FF, 0xFFF2E8D5, 0xFF8EECC8, 0xFFF6A96B, 0xFFFFB4A2, 0xFFFF9DB0, 0xFFEE8BB8, 0xFFF27D72, 0xFFA98BE8,
        0xFFB8A8FF, 0xFF8FD3FF, 0xFF63A8EE, 0xFF3D5A9E, 0xFFFFE49A, 0xFF6FCF9F, 0xFF3FB6B0, 0xFFD9A93A, 0xFF4A4A57,
    )
    /** Light to warm, round the wheel through pinks and purples to blues and greens, then gold and charcoal. */
    val shellOrder = intArrayOf(0, 1, 13, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 2, 14, 15, 16, 17)

    /** The glow of the face on the glass: near-whites first, then the bright ones. 1 is Pip's warm white. */
    val glow = longArrayOf(
        0xFFEAFFF8, 0xFFF6F3FF, 0xFFFFE49A, 0xFF8EECC8, 0xFF8FD3FF, 0xFFFF9DB0, 0xFFB8A8FF, 0xFFFFB4A2,
        0xFFDFF4FF, 0xFFFFF3D6, 0xFFFF8A80, 0xFF9DFFB0, 0xFFFFD666, 0xFFC9B8FF, 0xFF7FE7FF, 0xFFFFC2E6,
    )
    val glowOrder = intArrayOf(1, 0, 8, 9, 15, 2, 12, 7, 10, 5, 13, 6, 4, 14, 3, 11)

    /** Crests: an antenna's bulb, ears, a sprout, a flame. 1 is the golden bulb Pip's kin are born with. */
    val crest = longArrayOf(
        0xFFFF9DB0, 0xFFFFE49A, 0xFF8EECC8, 0xFF8FD3FF, 0xFFB8A8FF, 0xFFFFB4A2, 0xFFF6F3FF, 0xFFE9C98A, 0xFFD9486E,
        0xFFA98BE8, 0xFF6FCF9F, 0xFFFFD666, 0xFFFF9D5C, 0xFF63A8EE, 0xFF4A4A57, 0xFFF27D72, 0xFF3FB6B0, 0xFF7A3F6E,
    )
    val crestOrder = intArrayOf(6, 7, 1, 11, 12, 5, 15, 0, 8, 17, 9, 4, 3, 13, 2, 10, 16, 14)

    /** A card's own colour: its frame, and the Duo's hinge and neckwear. */
    val theme = longArrayOf(0xFFFFB3A7, 0xFFFFD39A, 0xFFFFE98F, 0xFFA8E6C1, 0xFF9FD9F2, 0xFFB5C3FF, 0xFFD3B5FF, 0xFFFFB8DA, 0xFFC9D6A3, 0xFFE0E0EA)

    init {
        check(shell.size == AvatarPart.Skin.count && shell.size == AvatarPart.TopColor.count)
        check(crest.size == AvatarPart.HairColor.count && glow.size == AvatarPart.EyeColor.count && theme.size == AvatarPart.Theme.count)
        check(shellOrder.sorted() == shell.indices.toList() && glowOrder.sorted() == glow.indices.toList() && crestOrder.sorted() == crest.indices.toList())
    }

    /** The colour [part]'s number [value] stands for, or null for a part that isn't a colour. */
    fun of(part: AvatarPart, value: Int): Long? = when (part) {
        AvatarPart.Skin, AvatarPart.TopColor -> shell[value]
        AvatarPart.EyeColor -> glow[value]
        AvatarPart.HairColor -> crest[value]
        AvatarPart.Theme -> theme[value]
        else -> null
    }

    /** The order Me shows [part]'s colours in, or null for a part that isn't a colour (or the card's, as numbered). */
    fun order(part: AvatarPart): IntArray? = when (part) {
        AvatarPart.Skin, AvatarPart.TopColor -> shellOrder
        AvatarPart.EyeColor -> glowOrder
        AvatarPart.HairColor -> crestOrder
        else -> null
    }
}

/**
 * The greetings a card can carry: preset lines only, never free text, so a stranger can't put words on your screen.
 * A card holds the number; each Tandem shows it in its own language (strings_plaza.xml, `plaza_greeting_<n>`).
 * Numbers are forever: add new ones at the end.
 */
object Greetings {
    const val COUNT = 16
    val ids: List<Int> = (1..COUNT).toList()
    const val DEFAULT = 1

    /** A greeting number from a card, or the default when it is one this Tandem doesn't know. */
    fun known(id: Int): Int = if (id in 1..COUNT) id else DEFAULT
}
