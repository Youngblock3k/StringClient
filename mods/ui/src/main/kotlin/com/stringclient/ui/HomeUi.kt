package com.stringclient.ui

import androidx.compose.ui.graphics.asComposePath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A picture as ARGB pixels, row by row (the game's font sheet, a face, a server's icon). */
class Glyphs(@JvmField val width: Int, @JvmField val height: Int, @JvmField val argb: IntArray)

/** Part of a line of text in one colour. */
data class Run(val text: String, val colour: Int)

/** A server or world, as shown in "Last played" and on a Recent card. */
data class Place(
    val name: String,
    val sub: String,
    val motd: List<List<Run>>,
    val logo: Glyphs?,
    /** Signal bars lit, 0 to 5, or -1 for a world. */
    val bars: Int,
    val ping: String,
    val server: Boolean,
)

/** Everything on the Home screen that can change. The picture is only redrawn when this does. */
data class HomeModel(
    val name: String,
    val clock: String,
    val face: Glyphs?,
    val places: List<Place>,
    val song: String,
    val artist: String,
    val progress: Float,
    val playing: Boolean,
    val art: Glyphs?,
    val note: String,
    val hover: String,
    /** Where the name tag sits, in layout units. */
    val tagX: Float,
    val tagY: Float,
    /** The game draws the song's name, progress and time itself, so they move smoothly. */
    val live: Boolean = false,
    /** Which dropdown is open: "", "account", "lobby", "more", "quit" or "music". */
    val open: String = "",
    val played: String = "",
    val theme: Int = 0,
    /** Saved accounts for the account panel. */
    val accounts: List<Row> = emptyList(),
    val lobbyMusic: Boolean = true,
    val musicVol: Float = 0f,
    val gameVol: Float = 0f,
)

/** The left side is drawn this much smaller than the design, each part holding its own corner. */
private const val LEFT = 0.86f
private fun Hit.shrunk(px: Float, py: Float) = Hit(id, px + (x - px) * LEFT, py + (y - py) * LEFT, w * LEFT, h * LEFT)
val THEME_NAMES = listOf("Night sword", "Midnight blue", "Snowy meadow", "Last spot")

/** A row of a list panel: accounts, or skin files. */
data class Row(val id: String, val label: String, val detail: String, val on: Boolean)

/** A small panel with a list and some buttons, used by Accounts and the skin changer. */
data class PanelModel(
    val title: String,
    val sub: String,
    val rows: List<Row>,
    val buttons: List<Row>,
    val note: String,
    val hover: String,
)

fun panelBox(f: Frame) = Hit("panel", 100f + f.dx * 0.25f, 120f + f.dy / 2, 640f, 480f)

fun panelHits(f: Frame, m: PanelModel): List<Hit> = buildList {
    val p = panelBox(f)
    m.rows.take(5).forEachIndexed { i, r -> add(Hit(r.id, p.x + 30, p.y + 100 + i * 52, 580f, 46f)) }
    val n = m.buttons.size
    if (n > 0) {
        val w = (580f - 12f * (n - 1)) / n
        m.buttons.forEachIndexed { i, b -> add(Hit(b.id, p.x + 30 + i * (w + 12), p.y + 410, w, 44f)) }
    }
}

/** One tile on a setup question: a name, a line about it, and a swatch when it is a colour. */
data class Choice(val name: String, val about: String, val swatch: Int, val on: Boolean)

/** The first-launch screen. Step 0 asks about the extras; the others are one question each. */
data class WelcomeModel(
    val step: Int,
    val steps: Int,
    val title: String,
    val sub: String,
    val choices: List<Choice>,
    val hover: String,
    /** "terms" or "privacy" while that page is open, otherwise empty. */
    val page: String = "",
)

/** Where the welcome panel sits, so the game can start the player behind it. */
fun welcomePanel(f: Frame) = Hit("panel", 100f + f.dx * 0.25f, 170f + f.dy / 2, 680f, 380f)

/** Where the two links sit inside the "Agree to the ..." line. */
private const val LINE_UNIT = 1.5f
private val AGREE_LINE = listOf("Agree to the", "Terms of Service", "and", "Privacy Policy", "to use the extras.")

fun welcomeHits(f: Frame, m: WelcomeModel, width: (String) -> Int): List<Hit> = buildList {
    val p = welcomePanel(f)
    if (m.page.isNotEmpty()) {
        add(Hit("close", p.x + 500, p.y + 310, 140f, 44f))
    } else if (m.step == 0) {
        var x = p.x + p.w / 2 - (AGREE_LINE.sumOf { width(it) } + 4 * 5) * LINE_UNIT / 2
        AGREE_LINE.forEachIndexed { i, part ->
            val w = width(part) * LINE_UNIT
            if (i == 1) add(Hit("terms", x, p.y + 175, w, 22f))
            if (i == 3) add(Hit("privacy", x, p.y + 175, w, 22f))
            x += w + 5 * LINE_UNIT
        }
        add(Hit("decline", p.x + 326, p.y + 310, 156f, 44f))
        add(Hit("agree", p.x + 498, p.y + 310, 142f, 44f))
    } else {
        val n = m.choices.size
        val w = (600f - 12f * (n - 1)) / n
        for (i in 0 until n) add(Hit("choice:$i", p.x + 40 + i * (w + 12), p.y + 130, w, 130f))
        add(Hit("back", p.x + 40, p.y + 310, 140f, 44f))
        add(Hit("next", p.x + 460, p.y + 310, 180f, 44f))
    }
}

private val TERMS = listOf(
    "StringClient is a free set of mods that runs on your own PC.",
    "You still need your own Minecraft account, and Mojang's",
    "rules and each server's rules still apply to you.",
    "It comes as it is, with no promises. Back up worlds you care about.",
    "It is not made or approved by Mojang or Microsoft.",
)

private val PRIVACY = listOf(
    "StringClient has no servers and collects nothing.",
    "With the extras on, it reads the title of the song your PC is",
    "playing, and saves your play time and last spot in your game folder.",
    "Minecraft servers you see here are pinged to show players and ping,",
    "so those servers see your IP, the same as the normal server list.",
)

data class Hit(val id: String, val x: Float, val y: Float, val w: Float, val h: Float) {
    fun contains(px: Double, py: Double) = px >= x && px < x + w && py >= y && py < y + h
}

/**
 * The layout is the 1280 x 720 design. A window with another shape gets extra room: the right side stays on
 * the right edge ([dx]), the lower half stays on the bottom edge ([dy]).
 */
class Frame(widthPx: Int, heightPx: Int) {
    val scale: Float = min(widthPx / 1280f, heightPx / 720f)
    val width: Float = widthPx / scale
    val height: Float = heightPx / scale
    val dx: Float = width - 1280f
    val dy: Float = height - 720f
}

private val LINKS = listOf("Wardrobe" to 354.9f, "Store" to 470.8f, "Blog" to 552.7f)
private val LINK_WIDTHS = listOf(79.9f, 45.9f, 34f)
private val TOOLS = listOf("discord", "bell", "photo", "client", "gear_small", "dots", "quit")
private fun toolX(i: Int) = 731.5f + i * 30.7f
private val TILES = listOf("Multiplayer" to "server", "Singleplayer" to "world", "Friends" to "social", "Stats" to "stats", "MC Settings" to "gear_big")
private val TILE_LABEL_X = floatArrayOf(59.6f, 162.4f, 285.9f, 401.8f, 490.3f)
private val CARD_X = floatArrayOf(48f, 271f, 494.1f)

private fun toolFor(id: String) = when (id) { "photo" -> "lobby"; "dots" -> "more"; "quit" -> "quit"; else -> "" }

/** The account panel: where each row sits, counted from the top of the panel. */
private fun accountHits(f: Frame, n: Int): List<Hit> = buildList {
    val x = 976f + f.dx + 12
    var y = 80f + 68
    repeat(n) { add(Hit("acct:$it", x, y, 236f, 40f)); y += 46 }
    add(Hit("acct:save", x, y, 236f, 40f)); y += 46 + 30
    add(Hit("menu:discord", x, y, 236f, 40f)); y += 46
    add(Hit("menu:skin", x, y, 236f, 40f)); y += 46
    add(Hit("menu:stats", x, y, 236f, 40f))
}
private fun accountHeight(n: Int) = 68f + (n + 1) * 46f + 30f + 3 * 46f + 12f

private fun lobbyBox(f: Frame) = Hit("p", 936f + f.dx, 80f, 300f, 322f)
private fun lobbyHits(f: Frame): List<Hit> = buildList {
    val b = lobbyBox(f)
    add(Hit("slider:lobby", b.x + 16, b.y + 220, 268f, 24f))
    add(Hit("toggle:lobby", b.x + 8, b.y + 176, 284f, 40f))
    for (i in 0 until 4) add(Hit("scene:$i", b.x + 16 + (i % 2) * 146f, b.y + 68 + (i / 2) * 52f, 134f, 44f))
    add(Hit("menu:shots", b.x + 8, b.y + 262, 284f, 40f))
}
private fun moreBox(f: Frame) = Hit("p", 800f + f.dx, 72f, 180f, 90f)
private fun moreHits(f: Frame): List<Hit> {
    val b = moreBox(f)
    return listOf(Hit("menu:setup", b.x + 6, b.y + 8, 168f, 36f), Hit("menu:shots", b.x + 6, b.y + 46, 168f, 36f))
}
private fun musicBox(f: Frame) = Hit("p", 976f + f.dx, 626f + f.dy - 134f, 260f, 126f)
private fun musicHits(f: Frame): List<Hit> {
    val b = musicBox(f)
    return listOf(Hit("slider:music", b.x + 16, b.y + 30, 228f, 24f), Hit("slider:game", b.x + 16, b.y + 74, 228f, 24f), Hit("menu:sound", b.x + 8, b.y + 96, 244f, 26f))
}

fun homeHits(f: Frame, places: Int, open: String = "", accounts: Int = 0): List<Hit> = buildList {
    // the open dropdown first, so it wins over whatever is under it
    when (open) {
        "quit" -> { add(Hit("quit:no", 752f + f.dx, 124f, 90f, 32f)); add(Hit("quit:yes", 850f + f.dx, 124f, 90f, 32f)) }
        "account" -> addAll(accountHits(f, accounts))
        "lobby" -> addAll(lobbyHits(f))
        "more" -> addAll(moreHits(f))
        "music" -> addAll(musicHits(f))
    }
    val mid = f.dx / 2
    LINKS.forEachIndexed { i, (n, x) -> add(Hit("link:$n", x + mid - 6, 34f, LINK_WIDTHS[i] + 12, 34f)) }
    TOOLS.forEachIndexed { i, n -> add(Hit("tool:$n", toolX(i) + f.dx, 34.4f, 29.6f, 29.6f)) }
    add(Hit("friend", 1199.2f + f.dx, 34f, 30.4f, 30.4f))
    add(Hit("card", 1036f + f.dx, 26f, 160f, 46.4f))
    TILES.forEachIndexed { i, (n, _) -> add(Hit("tile:$n", 48f + i * 108, 106f, 92f, 98f).shrunk(48f, 106f)) }
    add(Hit("join", 48f, 461.9f + f.dy, 155.8f, 44.3f).shrunk(48f, 662f + f.dy))
    add(Hit("list", 213.6f, 461.9f + f.dy, 137.8f, 44.3f).shrunk(48f, 662f + f.dy))
    for (i in 0 until min(3, places)) add(Hit("recent:$i", CARD_X[i], 545.6f + f.dy, 213.2f, 116.4f).shrunk(48f, 662f + f.dy))
    val mx = 840f + f.dx
    val my = 626f + f.dy
    add(Hit("prev", mx + 257, my + 13, 30f, 30f))
    add(Hit("play", mx + 289, my + 13, 30f, 30f))
    add(Hit("next", mx + 321, my + 13, 30f, 30f))
    add(Hit("tool:music", mx + 356, my + 13, 30f, 30f))
}

// ---------------------------------------------------------------- settings screen (Minecraft settings, mod menu)

/** One line of a settings page. kind: header, toggle, slider, choice, key or button. */
data class SRow(val id: String, val kind: String, val label: String, val value: String, val frac: Float, val on: Boolean)

data class SPage(val group: String, val name: String)

data class SettingsModel(
    val title: String,
    val pages: List<SPage>,
    val page: Int,
    val rows: List<SRow>,
    val scroll: Int,
    val hover: String,
    val note: String,
    val capture: String = "",
)

private const val ROW = 50f
fun settingsBox(f: Frame) = Hit("box", 36f, 92f, 1208f + f.dx, 592f + f.dy)
fun settingsVisible(f: Frame) = ((settingsBox(f).h - 104f) / ROW).toInt()

fun settingsHits(f: Frame, m: SettingsModel): List<Hit> = buildList {
    val b = settingsBox(f)
    add(Hit("back", b.x + 16, b.y + 14, 160f, 40f))
    var y = b.y + 80
    var group = ""
    m.pages.forEachIndexed { i, pg ->
        if (pg.group != group) { group = pg.group; y += 26 }
        add(Hit("page:$i", b.x + 16, y, 204f, 38f)); y += 42
    }
    val cx = b.x + 250
    val cw = b.w - 250 - 34
    for (k in 0 until settingsVisible(f)) {
        val idx = m.scroll + k
        if (idx >= m.rows.size) break
        val r = m.rows[idx]
        val ry = b.y + 80 + k * ROW
        if (r.kind == "header") continue
        if (r.kind == "slider") add(Hit("track:$idx", cx + cw * 0.40f, ry, cw * 0.44f, ROW - 6))
        add(Hit("row:$idx", cx, ry, cw, ROW - 6))
    }
}

/** Draws the Home screen with Compose into pixels the game can upload. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class HomeUi(private val widthPx: Int, private val heightPx: Int, font: Glyphs) : AutoCloseable {
    val frame = Frame(widthPx, heightPx)
    private val painter = Painter(frame, PixelFont(font))
    private var model by mutableStateOf<Any?>(null)
    private val scene = ImageComposeScene(widthPx, heightPx, Density(1f)) {
        val m = model
        Canvas(Modifier.fillMaxSize()) {
            if (m != null) scale(frame.scale, frame.scale, Offset.Zero) {
                with(painter) {
                    if (m is HomeModel) home(m) else if (m is WelcomeModel) welcome(m) else if (m is PanelModel) panel(m) else if (m is SettingsModel) settings(m)
                }
            }
        }
    }
    private var dirty = true

    fun update(next: Any) {
        if (next != model) { model = next; dirty = true }
    }

    /** New ARGB pixels, or null when nothing changed since the last call. */
    fun render(nanos: Long): IntArray? {
        if (!dirty && !scene.hasInvalidations()) return null
        dirty = false
        val image = scene.render(nanos)
        val bitmap = Bitmap()
        bitmap.allocPixels(ImageInfo(widthPx, heightPx, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL))
        image.readPixels(bitmap)
        val bytes = bitmap.readPixels()!!
        bitmap.close()
        image.close()
        val out = IntArray(widthPx * heightPx)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(out)
        return out
    }

    override fun close() = scene.close()
}

/** Width of each line in the game font, for placing click boxes. */
fun fontWidths(sheet: Glyphs): (String) -> Int {
    val font = PixelFont(sheet)
    return { font.width(it) }
}

/** Smooth outlines of a clean sans font (drawn as vector shapes, so edges stay sharp at any scale). Sizes are in "font pixels", 8 tall. */
private class PixelFont(@Suppress("UNUSED_PARAMETER") sheet: Glyphs) {
    private val face = org.jetbrains.skia.FontMgr.default.let { mgr ->
        val file = java.io.File("C:/Windows/Fonts/segoeui.ttf")
        (if (file.exists()) mgr.makeFromFile(file.path) else null) ?: mgr.matchFamilyStyle("Segoe UI", org.jetbrains.skia.FontStyle.NORMAL)
            ?: mgr.matchFamilyStyle("Arial", org.jetbrains.skia.FontStyle.NORMAL)
    }
    private val skFont = org.jetbrains.skia.Font(face, 10.5f).apply { isSubpixel = true; edging = org.jetbrains.skia.FontEdging.ANTI_ALIAS }
    private val advances = HashMap<Char, Float>()

    private fun advance(c: Char): Float = advances.getOrPut(c) { skFont.getWidths(skFont.getStringGlyphs(c.toString()))[0] }

    /** Width in font pixels. */
    fun width(s: String): Int = if (s.isEmpty()) 0 else Math.ceil(s.sumOf { advance(it).toDouble() }).toInt()

    fun fit(s: String, pixels: Float): String {
        if (width(s) <= pixels) return s
        var n = s.length
        while (n > 0 && width(s.take(n).trimEnd() + "...") > pixels) n--
        return s.take(n).trimEnd() + "..."
    }

    private val paths = HashMap<String, Path>()

    fun path(s: String): Path = paths.getOrPut(s) {
        if (paths.size > 400) paths.clear()
        Path().apply {
            var at = 0f
            for (ch in s) {
                if (ch != ' ') {
                    val glyph = skFont.getStringGlyphs(ch.toString())[0]
                    skFont.getPath(glyph)?.let { addPath(it.asComposePath(), androidx.compose.ui.geometry.Offset(at, 7.4f)) }
                }
                at += advance(ch)
            }
        }
    }
}

private val CREAM = Color(0xFFE9E3D3)
private val INK = Color(0xFF101218)
private val SOLID = Color(0xFF1D1D21)
private val SOLID_OVER = Color(0xFF2B2B31)
private val LIP = Color(0xFF060607)
private val CREAM_LIP = Color(0xFFA39D8D)
private val GREY = Color(0xFF9A9AA2)
private val SOFT = Color(0xFFC9C9CF)
private val GREEN = Color(0xFF6EE787)

private class Painter(private val f: Frame, private val font: PixelFont) {
    private val art = HashMap<String, ImageBitmap>()
    private val pictures = java.util.IdentityHashMap<Glyphs, ImageBitmap>()

    private fun asset(name: String): ImageBitmap = art.getOrPut(name) {
        val bytes = Painter::class.java.getResourceAsStream("/assets/stringclient-ui/home/$name.png")!!.use { it.readBytes() }
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }

    private fun picture(g: Glyphs): ImageBitmap = pictures.getOrPut(g) {
        if (pictures.size > 64) pictures.clear()
        val bytes = ByteBuffer.allocate(g.width * g.height * 4).order(ByteOrder.LITTLE_ENDIAN)
        bytes.asIntBuffer().put(g.argb)
        val bitmap = Bitmap()
        bitmap.allocPixels(ImageInfo(g.width, g.height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL))
        bitmap.installPixels(bytes.array())
        bitmap.asComposeImageBitmap()
    }

    private fun DrawScope.text(s: String, x: Float, y: Float, unit: Float, colour: Color, shadow: Boolean = false) {
        val path = font.path(s)
        for (pass in (if (shadow) 0 else 1)..1) {
            val off = if (pass == 0) unit else 0f
            drawContext.canvas.save()
            drawContext.canvas.translate(x + off, y + off)
            drawContext.canvas.scale(unit, unit)
            drawPath(path, if (pass == 0) Color(0xFF222222) else colour)
            drawContext.canvas.restore()
        }
    }

    private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, r: Float, colour: Color) =
        drawRoundRect(colour, Offset(x, y), Size(w, h), CornerRadius(r, r))

    /** A solid button with a darker bottom edge, like a block. */
    private fun DrawScope.block(x: Float, y: Float, w: Float, h: Float, r: Float, face: Color, lip: Color, drop: Float = 4f) {
        box(x, y + drop, w, h, r, lip)
        box(x, y, w, h, r, face)
    }

    private fun DrawScope.image(img: ImageBitmap, x: Float, y: Float, w: Float, h: Float, quality: FilterQuality = FilterQuality.Medium) {
        // draw at four times the design size and scale down, so places between whole units stay exact
        drawContext.canvas.save()
        drawContext.canvas.translate(x, y)
        drawContext.canvas.scale(0.25f, 0.25f)
        drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset.Zero, IntSize((w * 4).roundToInt(), (h * 4).roundToInt()), filterQuality = quality)
        drawContext.canvas.restore()
    }

    private fun DrawScope.rounded(img: Glyphs, x: Float, y: Float, size: Float, r: Float) {
        val clip = Path().apply { addRoundRect(RoundRect(x, y, x + size, y + size, CornerRadius(r, r))) }
        clipPath(clip) { image(picture(img), x, y, size, size, if (img.width <= 16) FilterQuality.None else FilterQuality.Medium) }
    }

    /** An exported icon sits in a 40 unit square around its middle. */
    private fun DrawScope.icon(name: String, cx: Float, cy: Float) = image(asset(name), cx - 20, cy - 20, 40f, 40f)

    private fun DrawScope.bars(x: Float, y: Float, lit: Int) {
        val heights = floatArrayOf(3.3f, 5.7f, 8.2f, 10.7f, 13.1f)
        for (i in 0 until 5) drawRect(if (i < lit) GREEN else Color(0xFF44444A), Offset(x + i * 4.1f, y + 13.1f - heights[i]), Size(2.5f, heights[i]))
    }

    private fun DrawScope.motd(lines: List<List<Run>>, x: Float, y: Float, step: Float, unit: Float, width: Float) {
        lines.take(2).forEachIndexed { row, runs ->
            val all = runs.joinToString("") { it.text }
            val size = min(unit, width / max(1, font.width(all)))     // shrink a long line rather than cut it
            var at = x
            for (run in runs) {
                if (run.text.isEmpty()) continue
                text(run.text, at, y + row * step, size, Color(run.colour))
                at += (font.width(run.text) + 1) * size
            }
        }
    }

    private fun DrawScope.centred(s: String, cx: Float, y: Float, unit: Float, colour: Color) =
        text(s, cx - font.width(s) * unit / 2, y, unit, colour)

    private fun DrawScope.button(h: Hit, label: String, cream: Boolean, over: Boolean) {
        val face = if (cream) (if (over) Color.White else CREAM) else if (over) Color(0xFF3A3A42) else SOLID_OVER
        block(h.x, h.y, h.w, h.h, 12f, face, if (cream) CREAM_LIP else LIP)
        centred(label, h.x + h.w / 2, h.y + h.h / 2 - 7, 1.8f, if (cream) INK else Color.White)
    }

    fun DrawScope.welcome(m: WelcomeModel) {
        val p = welcomePanel(f)
        val hits = welcomeHits(f, m) { font.width(it) }.associateBy { it.id }
        val mid = p.x + p.w / 2
        // solid on purpose: the player walks out from behind it
        box(p.x - 2, p.y - 2, p.w + 4, p.h + 4, 26f, Color(0xFF283047))
        box(p.x, p.y, p.w, p.h, 24f, Color(0xFF131827))
        if (m.page.isNotEmpty()) {
            val terms = m.page == "terms"
            centred(if (terms) "Terms of Service" else "Privacy Policy", mid, p.y + 46, 2.8f, Color.White)
            (if (terms) TERMS else PRIVACY).forEachIndexed { i, line -> centred(line, mid, p.y + 116 + i * 30, 1.4f, SOFT) }
            button(hits.getValue("close"), "Back", false, m.hover == "close")
        } else if (m.step == 0) {
            centred("Welcome to", mid, p.y + 42, 2f, SOFT)
            val left = mid - (44f + 14f + font.width("STRINGCLIENT") * 3.8f) / 2
            image(asset("logo"), left, p.y + 82, 44f, 46.8f)
            text("STRINGCLIENT", left + 58, p.y + 91, 3.8f, Color.White)
            val links = listOf("terms", "privacy").map { hits.getValue(it) }
            var x = mid - (AGREE_LINE.sumOf { font.width(it) } + 4 * 5) * LINE_UNIT / 2
            AGREE_LINE.forEachIndexed { i, part ->
                val w = font.width(part) * LINE_UNIT
                val link = i == 1 || i == 3
                val lit = link && m.hover == links[i / 2].id
                text(part, x, p.y + 180, LINE_UNIT, if (lit) Color.White else if (link) CREAM else SOFT)
                if (link) drawRect(if (lit) Color.White else CREAM, Offset(x, p.y + 194), Size(w, 1.5f))
                x += w + 5 * LINE_UNIT
            }
            listOf(
                "Declining only turns off the extras: the song player, play time",
                "stats, the saved last spot and the Discover server tab.",
                "Minecraft singleplayer and multiplayer still work.",
            ).forEachIndexed { i, line -> centred(line, mid, p.y + 222 + i * 22, 1.25f, GREY) }
            val no = hits.getValue("decline")
            val yes = hits.getValue("agree")
            button(no, "    Decline", false, m.hover == "decline")
            button(yes, "    Agree", true, m.hover == "agree")
            // a cross and an arrow beside the words
            val nx = no.x + 34
            val ny = no.y + 22
            drawLine(Color.White, Offset(nx - 6, ny - 6), Offset(nx + 6, ny + 6), 2.2f)
            drawLine(Color.White, Offset(nx - 6, ny + 6), Offset(nx + 6, ny - 6), 2.2f)
            val ax = yes.x + 34
            val ay = yes.y + 22
            drawLine(INK, Offset(ax - 8, ay), Offset(ax + 8, ay), 2.2f)
            drawLine(INK, Offset(ax + 1, ay - 7), Offset(ax + 8, ay), 2.2f)
            drawLine(INK, Offset(ax + 1, ay + 7), Offset(ax + 8, ay), 2.2f)
        } else {
            centred(m.title, mid, p.y + 40, 2.8f, Color.White)
            centred(m.sub, mid, p.y + 84, 1.35f, GREY)
            m.choices.forEachIndexed { i, c ->
                val h = hits.getValue("choice:$i")
                block(h.x, h.y, h.w, h.h, 14f, if (m.hover == h.id) SOLID_OVER else SOLID, LIP)
                if (c.on) drawRoundRect(CREAM, Offset(h.x + 1, h.y + 1), Size(h.w - 2, h.h - 2), CornerRadius(13f, 13f), style = Stroke(2f))
                val cx = h.x + h.w / 2
                val unit = min(1.7f, (h.w - 12) / font.width(c.name))
                if (c.swatch != 0) {
                    drawCircle(Color(c.swatch), 22f, Offset(cx, h.y + 52))
                    centred(c.name, cx, h.y + 96, unit, if (c.on) Color.White else GREY)
                } else {
                    centred(c.name, cx, h.y + 44, unit, if (c.on) CREAM else Color.White)
                    centred(c.about, cx, h.y + 80, min(1.2f, (h.w - 14) / font.width(c.about)), GREY)
                }
            }
            for (i in 1 until m.steps) box(mid - (m.steps - 1) * 10f + (i - 1) * 20f, p.y + 282, if (i == m.step) 14f else 8f, 8f, 4f, if (i == m.step) CREAM else Color(0x40FFFFFF))
            button(hits.getValue("back"), "Back", false, m.hover == "back")
            button(hits.getValue("next"), if (m.step == m.steps - 1) "Let's play" else "Next", true, m.hover == "next")
        }
    }

    private fun DrawScope.slider(x: Float, y: Float, w: Float, frac: Float, hot: Boolean) {
        box(x, y - 2.5f, w, 5f, 2.5f, Color(0x40FFFFFF))
        box(x, y - 2.5f, max(5f, w * frac.coerceIn(0f, 1f)), 5f, 2.5f, CREAM)
        drawCircle(Color.White, if (hot) 8.5f else 7f, Offset(x + w * frac.coerceIn(0f, 1f), y))
    }

    private fun DrawScope.switch(x: Float, y: Float, on: Boolean) {
        box(x, y, 40f, 22f, 11f, if (on) CREAM else Color(0xFF3A3A42))
        drawCircle(if (on) INK else Color(0xFFB4B4B8), 8f, Offset(if (on) x + 29 else x + 11, y + 11))
    }

    private fun DrawScope.speaker(cx: Float, cy: Float) {
        drawPath(Path().apply {
            moveTo(cx - 9, cy - 3.5f); lineTo(cx - 5, cy - 3.5f); lineTo(cx + 1, cy - 8f); lineTo(cx + 1, cy + 8f); lineTo(cx - 5, cy + 3.5f); lineTo(cx - 9, cy + 3.5f); close()
        }, Color.White)
        drawArc(Color.White, -45f, 90f, false, Offset(cx - 3f, cy - 6f), Size(12f, 12f), style = Stroke(1.8f))
        drawArc(Color.White, -45f, 90f, false, Offset(cx - 6f, cy - 10f), Size(20f, 20f), style = Stroke(1.8f))
    }

    private fun DrawScope.panelBox(x: Float, y: Float, w: Float, h: Float) {
        box(x - 1.5f, y - 1.5f, w + 3f, h + 3f, 15f, Color(0xFF2B2B31))
        block(x, y, w, h, 14f, Color(0xFF16161A), LIP)
    }

    fun DrawScope.settings(m: SettingsModel) {
        val b = settingsBox(f)
        val hits = settingsHits(f, m).associateBy { it.id }
        fun over(id: String) = m.hover == id
        box(b.x - 2, b.y - 2, b.w + 4, b.h + 4, 26f, Color(0xFF283047))
        box(b.x, b.y, b.w, b.h, 24f, Color(0xFF111115))
        val back = hits.getValue("back")
        if (over("back")) box(back.x, back.y, back.w, back.h, 10f, Color(0x1FFFFFFF))
        drawLine(Color.White, Offset(back.x + 18, back.y + 20), Offset(back.x + 32, back.y + 20), 2.4f)
        drawLine(Color.White, Offset(back.x + 18, back.y + 20), Offset(back.x + 24, back.y + 14), 2.4f)
        drawLine(Color.White, Offset(back.x + 18, back.y + 20), Offset(back.x + 24, back.y + 26), 2.4f)
        text(m.title, back.x + 46, back.y + 9, 2.8f, Color.White)
        if (m.note.isNotEmpty()) text(font.fit(m.note, 300f / 1.3f), b.x + b.w - 30 - min(300f, font.width(m.note) * 1.3f), b.y + 24, 1.3f, CREAM)
        drawRect(Color(0x1FFFFFFF), Offset(b.x + 232, b.y + 70), Size(1.5f, b.h - 90))

        // sidebar
        var group = ""
        m.pages.forEachIndexed { i, pg ->
            val h = hits.getValue("page:$i")
            if (pg.group != group) { group = pg.group; text(pg.group.uppercase(), h.x + 8, h.y - 20, 1.05f, GREY) }
            val on = i == m.page
            if (on) box(h.x, h.y, h.w, h.h, 9f, Color(0xFF2B2B31)) else if (over("page:$i")) box(h.x, h.y, h.w, h.h, 9f, Color(0xFF1D1D21))
            if (on) box(h.x, h.y + 8, 3f, h.h - 16, 1.5f, CREAM)
            text(font.fit(pg.name, 170f / 1.45f), h.x + 16, h.y + 12, 1.45f, if (on) Color.White else SOFT)
        }

        // rows
        val cx = b.x + 250
        val cw = b.w - 250 - 34
        val vis = settingsVisible(f)
        for (k in 0 until vis) {
            val idx = m.scroll + k
            if (idx >= m.rows.size) break
            val r = m.rows[idx]
            val ry = b.y + 80 + k * ROW
            if (r.kind == "header") { text(r.label.uppercase(), cx + 4, ry + 24, 1.15f, GREY); continue }
            val hot = over("row:$idx") || over("track:$idx")
            box(cx, ry, cw, ROW - 6, 11f, if (hot) Color(0xFF26262B) else SOLID)
            val capturing = m.capture == r.id
            text(font.fit(r.label, cw * 0.38f / 1.55f), cx + 18, ry + 14, 1.55f, Color.White)
            when (r.kind) {
                "toggle" -> switch(cx + cw - 58, ry + 11, r.on)
                "slider" -> {
                    val tx = cx + cw * 0.40f
                    val tw = cw * 0.44f
                    slider(tx, ry + 22, tw, r.frac, hot)
                    text(r.value, cx + cw - 18 - font.width(r.value) * 1.35f, ry + 15, 1.35f, SOFT)
                }
                "key" -> {
                    val v = if (capturing) "Press a key..." else r.value
                    val w = font.width(v) * 1.35f + 28
                    box(cx + cw - 18 - w, ry + 7, w, 30f, 8f, if (capturing) CREAM else Color(0xFF2B2B31))
                    text(v, cx + cw - 18 - w + 14, ry + 15, 1.35f, if (capturing) INK else Color.White)
                }
                "choice" -> {
                    val w = font.width(r.value) * 1.35f + 28
                    box(cx + cw - 18 - w, ry + 7, w, 30f, 8f, Color(0xFF2B2B31))
                    text(r.value, cx + cw - 18 - w + 14, ry + 15, 1.35f, CREAM)
                }
                else -> if (r.value.isNotEmpty()) text(r.value, cx + cw - 18 - font.width(r.value) * 1.35f, ry + 15, 1.35f, if (r.on) CREAM else GREY)
            }
        }
        if (m.rows.size > vis) {
            val trackH = vis * ROW
            val thumb = trackH * vis / m.rows.size
            val top = b.y + 80 + (trackH - thumb) * m.scroll / max(1, m.rows.size - vis)
            box(b.x + b.w - 20, b.y + 80, 4f, trackH, 2f, Color(0x14FFFFFF))
            box(b.x + b.w - 20, top, 4f, thumb, 2f, Color(0x55FFFFFF))
        }
    }

    fun DrawScope.panel(m: PanelModel) {
        val p = panelBox(f)
        val hits = panelHits(f, m).associateBy { it.id }
        val mid = p.x + p.w / 2
        box(p.x - 2, p.y - 2, p.w + 4, p.h + 4, 26f, Color(0xFF283047))
        box(p.x, p.y, p.w, p.h, 24f, Color(0xFF141418))
        centred(m.title, mid, p.y + 30, 2.8f, Color.White)
        centred(font.fit(m.sub, 580f / 1.25f), mid, p.y + 72, 1.25f, GREY)
        m.rows.take(5).forEach { r ->
            val h = hits.getValue(r.id)
            box(h.x, h.y, h.w, h.h, 12f, if (m.hover == r.id) SOLID_OVER else SOLID)
            if (r.on) drawRoundRect(CREAM, Offset(h.x + 1, h.y + 1), Size(h.w - 2, h.h - 2), CornerRadius(11f, 11f), style = Stroke(2f))
            text(font.fit(r.label, 360f / 1.6f), h.x + 18, h.y + 16, 1.6f, Color.White)
            text(r.detail, h.x + h.w - 18 - font.width(r.detail) * 1.25f, h.y + 18, 1.25f, GREY)
        }
        if (m.note.isNotEmpty()) centred(font.fit(m.note, 580f / 1.25f), mid, p.y + 378, 1.25f, CREAM)
        m.buttons.forEach { button(hits.getValue(it.id), it.label, it.on, m.hover == it.id) }
    }

    fun DrawScope.home(m: HomeModel) {
        val dx = f.dx
        val dy = f.dy
        fun over(id: String) = m.hover == id

        // header
        scale(LEFT, LEFT, Offset(44f, 22f)) {
            image(asset("logo"), 44f, 22f, 51.2f, 54.4f)
            text("StringClient", 104f, 38f, 2.4f, Color.White, true)
        }
        LINKS.forEachIndexed { i, (n, x) ->
            val w = LINK_WIDTHS[i]
            text(n, x + dx / 2, 41f, 1.7f, Color.White)
            val lit = n == "Store" || over("link:$n")
            drawRect(if (lit) CREAM else Color(0x4DFFFFFF), Offset(x + dx / 2, 60.6f), Size(w, 2f))
        }
        TOOLS.forEachIndexed { i, n ->
            val x = toolX(i) + dx
            val lit = toolFor(n).let { it.isNotEmpty() && m.open == it } || (n == "photo" && false)
            if (lit || over("tool:$n")) box(x, 34.4f, 29.6f, 29.6f, 9.6f, Color(0x33FFFFFF))
            if (n == "dots") for (d in -1..1) drawCircle(Color.White, 1.9f, Offset(x + 14.8f, 49.2f + d * 6.4f))
            else icon(n, x + 14.8f, 49.2f)
        }
        text(m.clock, 966f + dx, 41f, 1.7f, Color.White, true)

        // name card
        block(1036f + dx, 26f, 200f, 46.4f, 12f, SOLID, LIP)
        drawCircle(CREAM.copy(alpha = 0.95f), 18.6f, Offset(1059.2f + dx, 49.2f), style = Stroke(1.6f))
        m.face?.let { rounded(it, 1043.2f + dx, 33.2f, 32f, 16f) }
        text(font.fit(m.name, 76f), 1087.2f + dx, 35.6f, 1.44f, Color.White, true)
        drawCircle(GREEN, 3.2f, Offset(1092f + dx, 59.6f))
        text("Online", 1100f + dx, 54f, 1.2f, Color(0xFFB4B4B8), true)
        drawCircle(Color.White.copy(alpha = if (over("friend")) 0.26f else 0.14f), 15.2f, Offset(1214.4f + dx, 49.2f))
        icon("addfriend", 1214.4f + dx, 49.2f)

        // tiles
        scale(LEFT, LEFT, Offset(48f, 106f)) {
        TILES.forEachIndexed { i, (n, picture) ->
            val x = 48f + i * 108
            val first = i == 0
            val face = if (first) (if (over("tile:$n")) Color.White else CREAM) else if (over("tile:$n")) SOLID_OVER else SOLID
            block(x, 106f, 92f, 72f, 12f, face, if (first) CREAM_LIP else LIP)
            icon(picture, x + 46, 142f)
            text(n, TILE_LABEL_X[i], 190f, 1.3f, if (first || over("tile:$n")) Color.White else GREY)
        }
        }

        scale(LEFT, LEFT, Offset(48f, 662f + dy)) {
        // last played
        val hero = m.places.firstOrNull()
        text("Last played", 48f, 350.4f + dy, 1.23f, GREY)
        if (hero != null) {
            hero.logo?.let { rounded(it, 48f, 370.1f + dy, 75.4f, 10.6f) } ?: box(48f, 370.1f + dy, 75.4f, 75.4f, 10.6f, SOLID)
            text(font.fit(hero.name, 150f), 138.2f, 371.7f + dy, 2.79f, Color.White)
            motd(hero.motd, 138.2f, 402.9f + dy, 16.4f, 1.31f, 330f)
            var x = 138.2f
            if (hero.bars >= 0) { bars(x, 434f + dy, hero.bars); x = 162.8f }
            if (hero.ping.isNotEmpty()) { text(hero.ping, x, 437.3f + dy, 1.15f, GREY); x = max(213.6f, x + font.width(hero.ping) * 1.15f + 14) }
            if (hero.sub.isNotEmpty()) { text(hero.sub, x, 437.3f + dy, 1.15f, GREY); x = max(338.3f, x + font.width(hero.sub) * 1.15f + 18) }
            text("Fabric 1.21.11", x, 437.3f + dy, 1.15f, GREY)
        } else {
            text("Nothing played yet", 48f, 371.7f + dy, 2.79f, Color.White)
            text("Join a server or open a world and it will show up here.", 48f, 402.9f + dy, 1.31f, SOFT)
        }

        block(48f, 461.9f + dy, 155.8f, 44.3f, 9.8f, if (over("join")) Color.White else CREAM, CREAM_LIP, 3.28f)
        icon("play", 96.4f, 484f + dy)
        text("Join", 118.5f, 477.5f + dy, 1.8f, INK)
        block(213.6f, 461.9f + dy, 137.8f, 44.3f, 9.8f, if (over("list")) SOLID_OVER else SOLID, LIP, 3.28f)
        val list = if (hero?.server == false) "World list" else "Server list"
        text(list, 282.5f - font.width(list) * 1.31f / 2, 479.1f + dy, 1.31f, Color.White)

        // recent
        text("Recent", 48f, 525.9f + dy, 1.23f, GREY)
        m.places.take(3).forEachIndexed { i, p ->
            val x = CARD_X[i]
            val y = 545.6f + dy
            block(x, y, 213.2f, 116.4f, 9.8f, if (over("recent:$i")) SOLID_OVER else SOLID, LIP, 3.28f)
            if (i == 0) drawRoundRect(CREAM, Offset(x + 0.8f, y + 0.8f), Size(211.6f, 114.8f), CornerRadius(9f, 9f), style = Stroke(1.64f))
            p.logo?.let { rounded(it, x + 9.8f, y + 9.8f, 39.4f, 5.5f) } ?: box(x + 9.8f, y + 9.8f, 39.4f, 39.4f, 5.5f, SOLID_OVER)
            text(font.fit(p.name, 148f / 1.23f), x + 57.4f, y + 14.7f, 1.23f, Color.White)
            text(font.fit(p.sub, 148f / 1.02f), x + 57.4f, y + 32.8f, 1.02f, GREY)
            motd(p.motd, x + 9.8f, y + 59f, 13.9f, 1.02f, 193f)
            if (p.bars >= 0) {
                bars(x + 9.8f, y + 93.4f, p.bars)
                text(p.ping, x + 34.4f, y + 97.5f, 1.02f, GREY)
            } else text("Singleplayer", x + 9.8f, y + 97.5f, 1.02f, GREY)
        }
        }

        // name tag over the player
        val tag = font.fit(m.name, 150f)
        val tw = font.width(tag) * 1.8f + 26
        box(m.tagX - tw / 2, m.tagY, tw, 28f, 8f, Color(0x8C101218))
        drawRoundRect(Color(0x29FFFFFF), Offset(m.tagX - tw / 2, m.tagY), Size(tw, 28f), CornerRadius(8f, 8f), style = Stroke(1.5f))
        text(tag, m.tagX - font.width(tag) * 1.8f / 2, m.tagY + 7, 1.8f, Color.White, true)

        // music
        val x = 840f + dx
        val y = 626f + dy
        block(x, y, 396f, 76f, 14f, SOLID, LIP)
        if (m.art != null) rounded(m.art, x + 10, y + 10, 52f, 8f) else {
            drawCircle(Color(0xFF2E2E33), 24f, Offset(x + 36, y + 36))
            drawCircle(GREEN, 7f, Offset(x + 36, y + 36))
        }
        if (!m.live) {
            text(font.fit(m.song, 176f / 1.7f), x + 74, y + 13, 1.7f, Color.White, true)
            text(font.fit(m.artist, 176f / 1.3f), x + 74, y + 36, 1.3f, Color(0xFFB4B4B8), true)
            drawRect(Color(0x40FFFFFF), Offset(x + 74, y + 61), Size(226f, 3f))
            drawRect(CREAM, Offset(x + 74, y + 61), Size(226f * m.progress.coerceIn(0f, 1f), 3f))
        }
        for ((i, n) in listOf("prev", if (m.playing) "pause" else "play_white", "next").withIndex()) {
            val cx = x + 272 + i * 32
            val cy = y + 28
            if (over(listOf("prev", "play", "next")[i])) drawCircle(Color(0x26FFFFFF), 16f, Offset(cx, cy))
            if (n == "play_white") {
                drawPath(Path().apply { moveTo(cx - 6, cy - 10); lineTo(cx + 10, cy); lineTo(cx - 6, cy + 10); close() }, Color.White)
            } else image(asset(n), cx - 26, cy - 26, 52f, 52f)
        }
        if (over("tool:music") || m.open == "music") drawCircle(Color(0x26FFFFFF), 16f, Offset(x + 371, y + 28))
        speaker(x + 371, y + 28)

        when (m.open) {
            "quit" -> {
                val x0 = 740f + dx
                block(x0, 76f, 212f, 92f, 12f, SOLID, LIP)
                text("Played for ${m.played}", x0 + 14, 90f, 1.4f, Color.White)
                text("Quit the game?", x0 + 14, 108f, 1.15f, GREY)
                button(Hit("quit:no", 752f + dx, 124f, 90f, 32f), "Cancel", false, over("quit:no"))
                button(Hit("quit:yes", 850f + dx, 124f, 90f, 32f), "Quit", true, over("quit:yes"))
            }
            "more" -> {
                val b = moreBox(f)
                panelBox(b.x, b.y, b.w, b.h)
                for ((h, label) in moreHits(f).zip(listOf("Setup again", "Screenshots"))) {
                    if (over(h.id)) box(h.x, h.y, h.w, h.h, 8f, SOLID_OVER)
                    text(label, h.x + 14, h.y + 12, 1.4f, SOFT)
                }
            }
            "lobby" -> {
                val b = lobbyBox(f)
                panelBox(b.x, b.y, b.w, b.h)
                text("Customize your lobby", b.x + 16, b.y + 16, 1.6f, Color.White)
                text("Scene", b.x + 16, b.y + 50, 1.15f, GREY)
                for (i in 0 until 4) {
                    val h = lobbyHits(f).first { it.id == "scene:$i" }
                    box(h.x, h.y, h.w, h.h, 10f, if (over(h.id)) SOLID_OVER else SOLID)
                    if (i == m.theme) drawRoundRect(CREAM, Offset(h.x + 1, h.y + 1), Size(h.w - 2, h.h - 2), CornerRadius(9f, 9f), style = Stroke(1.8f))
                    text(font.fit(THEME_NAMES[i], (h.w - 20) / 1.25f), h.x + 12, h.y + 16, 1.25f, if (i == m.theme) Color.White else SOFT)
                }
                text("Lobby music", b.x + 20, b.y + 188, 1.45f, Color.White)
                switch(b.x + 240, b.y + 185, m.lobbyMusic)
                slider(b.x + 16, b.y + 232, 268f, m.musicVol, over("slider:lobby"))
                val h = lobbyHits(f).first { it.id == "menu:shots" }
                if (over(h.id)) box(h.x, h.y, h.w, h.h, 8f, SOLID_OVER)
                text("Open screenshots folder", h.x + 14, h.y + 13, 1.35f, SOFT)
            }
            "music" -> {
                val b = musicBox(f)
                panelBox(b.x, b.y, b.w, b.h)
                text("Menu music", b.x + 16, b.y + 12, 1.3f, Color.White)
                val pct = "${(m.musicVol * 100).roundToInt()}%"
                text(pct, b.x + 244 - font.width(pct) * 1.3f, b.y + 12, 1.3f, GREY)
                slider(b.x + 16, b.y + 42, 228f, m.musicVol, over("slider:music"))
                text("Game volume", b.x + 16, b.y + 56, 1.3f, Color.White)
                val pg = "${(m.gameVol * 100).roundToInt()}%"
                text(pg, b.x + 244 - font.width(pg) * 1.3f, b.y + 56, 1.3f, GREY)
                slider(b.x + 16, b.y + 86, 228f, m.gameVol, over("slider:game"))
                text("Sound settings...", b.x + 16, b.y + 104, 1.2f, if (over("menu:sound")) Color.White else CREAM)
            }
            "account" -> {
                val n = m.accounts.size
                val px = 976f + dx
                panelBox(px, 80f, 260f, accountHeight(n))
                text("Accounts", px + 16, 94f, 1.6f, Color.White)
                text("Minecraft accounts", px + 16, 126f, 1.1f, GREY)
                val hits = accountHits(f, n)
                m.accounts.forEachIndexed { i, a ->
                    val h = hits[i]
                    if (over(h.id)) box(h.x, h.y, h.w, h.h, 8f, SOLID_OVER)
                    if (a.on) drawCircle(GREEN, 4f, Offset(h.x + 14, h.y + 20)) else drawCircle(Color(0xFF55555B), 4f, Offset(h.x + 14, h.y + 20))
                    text(font.fit(a.label, 120f / 1.4f), h.x + 28, h.y + 8, 1.4f, Color.White)
                    text(font.fit(a.detail, 120f / 1.05f), h.x + 28, h.y + 24, 1.05f, GREY)
                    if (a.on) text("In use", h.x + 232 - font.width("In use") * 1.1f, h.y + 14, 1.1f, GREEN)
                }
                val save = hits[n]
                if (over(save.id)) box(save.x, save.y, save.w, save.h, 8f, SOLID_OVER)
                text("Save this account", save.x + 14, save.y + 14, 1.35f, CREAM)
                text("Connected", px + 16, save.y + 46 + 6, 1.1f, GREY)
                val rest = hits.drop(n + 1)
                for ((h, label) in rest.zip(listOf("Discord", "Skin changer", "Your stats"))) {
                    if (over(h.id)) box(h.x, h.y, h.w, h.h, 8f, SOLID_OVER)
                    text(label, h.x + 14, h.y + 14, 1.4f, SOFT)
                    if (h.id == "menu:discord") {
                        box(h.x + 168, h.y + 8, 56f, 24f, 8f, CREAM)
                        text("Link", h.x + 168 + 28 - font.width("Link") * 1.2f / 2, h.y + 14, 1.2f, INK)
                    }
                }
            }
        }

        if (m.note.isNotEmpty()) {
            val nw = font.width(m.note) * 1.4f + 28
            val ny = m.tagY + 270          // just above the player's feet
            val nx = (m.tagX - nw / 2).coerceIn(8f, f.width - nw - 8)
            box(nx, ny, nw, 32f, 10f, Color(0xEE1D1D21))
            text(m.note, nx + 14, ny + 11, 1.4f, Color.White)
        }
    }
}
