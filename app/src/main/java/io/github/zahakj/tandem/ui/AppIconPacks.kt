package io.github.zahakj.tandem.ui

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import android.util.Log
import android.util.Xml
import io.github.zahakj.tandem.Emulators
import io.github.zahakj.tandem.data.AppFilter
import io.github.zahakj.tandem.data.Store

/**
 * Android launcher icon packs (the ADW / Nova kind, from the Play Store or F-Droid) for Android app icons: the dock,
 * All apps, the icon grid, Android games and the companion. The pack is Look.appIconPack (null for none); with
 * Look.appIconMask on, apps the pack doesn't draw are fitted with its iconback / iconmask / iconupon.
 *
 * Every app icon goes through [icon]; caches key their pictures with [stamp], so a new pack, or an app installed or
 * removed, draws everything again.
 */
object AppIconPacks {
    /** The intents icon packs answer to. */
    private val ACTIONS = listOf(
        "org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.teslacoilsw.launcher.THEME", "com.gau.go.launcherex.theme",
        "com.anddoes.launcher.THEME", "com.fede.launcher.THEME_ICONPACK", "com.dlto.atom.launcher.THEME",
        "org.adw.launcher.icons.ACTION_PICK_ICON", "ch.deletescape.lawnchair.ICONPACK", "app.lawnchair.icons.THEMED_ICON",
    )

    private class Pack(val key: String, val pkg: String, val res: Resources, val filter: AppFilter, val fit: Boolean)

    @Volatile private var pack: Pack? = null

    /** Changes when app icons look different: another pack, fitting on or off, or an app installed or removed. */
    val stamp: String get() {
        val look = Store.settings.look
        return "${look.appIconPack}|${look.appIconMask}|${Emulators.changes}"
    }

    /** Installed icon packs as (package, name), sorted by name. Blocking. */
    fun installed(ctx: Context): List<Pair<String, String>> {
        val pm = ctx.packageManager
        return ACTIONS.flatMap { a -> runCatching { pm.queryIntentActivities(Intent(a), 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }
            .map { it.packageName to it.loadLabel(pm).toString() }
            .sortedBy { it.second.lowercase() }
    }

    /** [pkg]'s icon: the pack's own, the app's fitted to the pack, or the app's. Blocking. */
    fun icon(ctx: Context, pkg: String): Drawable? {
        val own = runCatching { ctx.packageManager.getApplicationIcon(pkg) }.getOrNull()
        val p = current(ctx) ?: return own
        val activity = runCatching { ctx.packageManager.getLaunchIntentForPackage(pkg)?.component?.className }.getOrNull()
        p.filter.drawableFor(pkg, activity)?.let { name -> drawable(p, name)?.let { return it } }
        if (own == null || !p.fit || !p.filter.canFit) return own
        return runCatching { fit(p, pkg, own) }.getOrNull() ?: own
    }

    private fun current(ctx: Context): Pack? {
        val look = Store.settings.look
        val want = look.appIconPack ?: return null
        val key = stamp
        pack?.takeIf { it.key == key }?.let { return it }
        synchronized(this) {
            pack?.takeIf { it.key == key }?.let { return it }
            val loaded = runCatching { load(ctx, want, key, look.appIconMask) }
                .onFailure { Log.w("Tandem", "Couldn't read icon pack $want", it) }.getOrNull()
            pack = loaded
            return loaded
        }
    }

    private fun load(ctx: Context, packPkg: String, key: String, fit: Boolean): Pack {
        val res = ctx.packageManager.getResourcesForApplication(packPkg)
        @android.annotation.SuppressLint("DiscouragedApi")
        val xmlId = res.getIdentifier("appfilter", "xml", packPkg)
        val filter = if (xmlId != 0) res.getXml(xmlId).use { AppFilter.parse(it) }
        else res.assets.open("appfilter.xml").use { input ->
            AppFilter.parse(Xml.newPullParser().apply { setInput(input, null) })
        }
        return Pack(key, packPkg, res, filter, fit)
    }

    @android.annotation.SuppressLint("DiscouragedApi")
    private fun drawable(p: Pack, name: String): Drawable? = runCatching {
        val id = p.res.getIdentifier(name, "drawable", p.pkg).takeIf { it != 0 } ?: p.res.getIdentifier(name, "mipmap", p.pkg)
        if (id == 0) null else p.res.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null)
    }.getOrNull()

    private fun bitmap(d: Drawable, px: Int): Bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also {
        d.setBounds(0, 0, px, px)
        d.draw(Canvas(it))
    }

    /** The app's icon scaled into the pack's back, cut by its mask, with its overlay on top (how ADW and Nova do it). */
    private fun fit(p: Pack, pkg: String, own: Drawable): Drawable {
        val px = 192
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val inner = (px * p.filter.scale).toInt().coerceIn(1, px)
        val at = (px - inner) / 2
        own.setBounds(at, at, at + inner, at + inner)
        own.draw(c)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        p.filter.mask?.let { drawable(p, it) }?.let { m ->
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            c.drawBitmap(bitmap(m, px), 0f, 0f, paint)
        }
        p.filter.upon?.let { drawable(p, it) }?.let { u ->
            paint.xfermode = null
            c.drawBitmap(bitmap(u, px), 0f, 0f, paint)
        }
        p.filter.backFor(pkg)?.let { drawable(p, it) }?.let { b ->
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            c.drawBitmap(bitmap(b, px), 0f, 0f, paint)
        }
        return BitmapDrawable(p.res, out)
    }
}
