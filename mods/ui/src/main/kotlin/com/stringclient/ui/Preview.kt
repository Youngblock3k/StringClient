package com.stringclient.ui

import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Renders the Home screen without the game, with the design's example data. Args: out, art folder, window width, height. */
fun main(args: Array<String>) {
    val src = File(args[1])
    val w = args.getOrElse(2) { "1280" }.toInt()
    val h = args.getOrElse(3) { "720" }.toInt()
    fun glyphs(path: File): Glyphs {
        val i = ImageIO.read(path)
        return Glyphs(i.width, i.height, i.getRGB(0, 0, i.width, i.height, null, 0, i.width))
    }
    fun flat(c: Long) = Glyphs(32, 32, IntArray(1024) { c.toInt() })
    val soft = 0xFFC9C9CF.toInt()
    val cream = 0xFFE9E3D3.toInt()
    val places = listOf(
        Place("Minecraft Serverte", "128 / 500 players", listOf(listOf(Run("Survival, skyblock and minigames", soft)), listOf(Run("New season is open. Come say hi!", cream))), flat(0xFFFFD83D), 4, "46 ms", true),
        Place("New World", "Survival, normal", listOf(listOf(Run("Last opened yesterday", soft))), flat(0xFF6AB21C), -1, "", false),
        Place("Hypixel Network", "41,208 / 200,000", listOf(listOf(Run("SkyWars, BedWars and more", soft))), flat(0xFFE87FA0), 5, "18 ms", true),
    )
    HomeUi(w, h, glyphs(File(src, "ascii.png"))).use { ui ->
        val f = ui.frame
        val welcome = args[0].contains("welcome")
        val step = if (args[0].contains("welcome1")) 1 else 0
        val swatches = listOf("Cream", "Blue", "Mint", "Rose", "Violet").mapIndexed { i, n -> Choice(n, "", intArrayOf(cream, 0xFF6FA8FF.toInt(), 0xFF6EE7B7.toInt(), 0xFFF48FB1.toInt(), 0xFFB39DFF.toInt())[i], i == 0) }
        if (args[0].contains("panel")) ui.update(PanelModel("Accounts", "Start the game once with each account, then save it here",
            listOf(Row("a", "YoungBlock2k", "In use", true), Row("b", "SecondAccount", "Switch", false)),
            listOf(Row("back", "Back", "", false), Row("remove", "Remove one", "", false), Row("save", "Save this one", "", true)), "Saved YoungBlock2k", ""))
        else if (welcome) ui.update(WelcomeModel(step, 6, "Pick your colour", "For highlights on the other StringClient screens", if (step == 1) swatches else emptyList(), "", if (args[0].contains("privacy")) "privacy" else ""))
        else if (args[0].contains("settings")) ui.update(SettingsModel("Settings", listOf(SPage("Game", "Video"), SPage("Game", "Sound"), SPage("Game", "Controls"), SPage("StringClient", "FPS"), SPage("StringClient", "Clock")), 0,
            listOf(SRow("h", "header", "General", "", 0f, false), SRow("a", "slider", "FOV", "Quake Pro", 1f, false), SRow("b", "slider", "Render distance", "16 chunks", 0.45f, false),
                SRow("c", "toggle", "Fullscreen", "", 0f, true), SRow("d", "toggle", "View bobbing", "", 0f, false), SRow("e", "choice", "Clouds", "Fancy", 0f, false), SRow("f", "key", "Jump", "Space", 0f, false)), 0, "row:2", "Saved"))
        else ui.update(HomeModel("YoungBlock2k", "01:58", glyphs(File(src, "face.png")), places, "Shivers", "Ed Sheeran", 0.373f, true, null, "", "", 950f + f.dx, 252.6f + f.dy / 2,
            false, args[0].substringAfter("open-", "").substringBefore("."), "1h 12m", 0, listOf(Row("a", "YoungBlock2k", "Saved", true), Row("b", "SecondAccount", "Saved", false)), true, 0.6f, 1f))
        val pixels = ui.render(0)!!
        val image = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        val cover = maxOf(w / 2560.0, h / 1440.0)
        g.drawImage(ImageIO.read(File(src, "home_bg.png")), (w - 2560 * cover).toInt(), ((h - 1440 * cover) / 2).toInt(), (2560 * cover).toInt(), (1440 * cover).toInt(), null)
        val s = f.scale
        if (welcome) { g.color = java.awt.Color(8, 18, 56, 112); g.fillRect(0, 0, w, h) }
        g.drawImage(ImageIO.read(File(src, "home_rings.png")), ((798 + f.dx * (if (welcome) 0.6f else 1f) + (if (welcome) 40 else 0)) * s).toInt(), ((555 + f.dy / 2) * s).toInt(), (304 * s).toInt(), (70 * s).toInt(), null)
        // stand-in for the game's 3D player
        g.drawImage(ImageIO.read(File(src, "player.png")), ((768.5f + f.dx * (if (welcome) 0.6f else 1f) + (if (welcome) 40 else 0)) * s).toInt(), ((260.6f + f.dy / 2) * s).toInt(), (363 * s).toInt(), (453 * s).toInt(), null)
        val over = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        over.setRGB(0, 0, w, h, pixels, 0, w)
        g.drawImage(over, 0, 0, null)
        g.dispose()
        ImageIO.write(image, "png", File(args[0]))
        println("wrote ${args[0]}")
    }
}
