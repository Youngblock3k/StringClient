package me.stringclient.util.font;


import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.DynamicTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.Closeable;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

/**
 * Custom antialiased font renderer for String Client.
 * Rasterizes glyphs via AWT (real subpixel/text antialiasing, unlike vanilla's bitmap font),
 * packs them into paged atlas textures, uploads through Minecraft's DynamicTexture with
 * linear filtering, and draws via GuiGraphics.blit so it composites correctly with GUI scale.
 */
public class FontRenderer implements Closeable {

    private static final Map<Character, float[]> COLOR_CODES = new HashMap<>();
    static {
        int[][] hex = {
                {0x00,0x00,0x00}, {0x00,0x00,0xAA}, {0x00,0xAA,0x00}, {0x00,0xAA,0xAA},
                {0xAA,0x00,0x00}, {0xAA,0x00,0xAA}, {0xFF,0xAA,0x00}, {0xAA,0xAA,0xAA},
                {0x55,0x55,0x55}, {0x55,0x55,0xFF}, {0x55,0xFF,0x55}, {0x55,0xFF,0xFF},
                {0xFF,0x55,0x55}, {0xFF,0x55,0xFF}, {0xFF,0xFF,0x55}, {0xFF,0xFF,0xFF}
        };
        char[] keys = {'0','1','2','3','4','5','6','7','8','9','a','b','c','d','e','f'};
        for (int i = 0; i < keys.length; i++) {
            COLOR_CODES.put(keys[i], new float[]{ hex[i][0]/255f, hex[i][1]/255f, hex[i][2]/255f });
        }
    }

    private static final ExecutorService ASYNC_WORKER = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "stringclient-font-prebake");
        t.setDaemon(true);
        return t;
    });

    private final Font[] originalFonts;
    private final float originalSize;
    private final int charsPerPage;
    private final int padding;
    private final String prebakeCharacters;

    private Font[] scaledFonts;
    private int scaleMul = 1;
    private int previousGuiScale = -1;
    private boolean initialized = false;
    private boolean roundCoordinates = true;

    private final List<GlyphMap> maps = new ArrayList<>();
    private final Map<Character, Glyph> allGlyphs = new HashMap<>();
    private Future<Void> prebakeFuture;

    public FontRenderer(Font font, float sizePx) {
        this(new Font[]{font.deriveFont(sizePx)}, sizePx, 256, 5, null);
    }

    public FontRenderer(Font[] fonts, float sizePx) {
        this(fonts, sizePx, 256, 5, null);
    }

    public FontRenderer(Font[] fonts, float sizePx, int charactersPerPage,
                        int paddingBetweenCharacters, String prebakeCharacters) {
        this.originalFonts = Arrays.copyOf(fonts, fonts.length);
        this.originalSize = sizePx;
        this.charsPerPage = charactersPerPage;
        this.padding = paddingBetweenCharacters;
        this.prebakeCharacters = prebakeCharacters;
        init();
    }

    public FontRenderer roundCoordinates(boolean round) {
        this.roundCoordinates = round;
        return this;
    }

    public boolean isRoundCoordinates() {
        return roundCoordinates;
    }

    private void init() {
        if (initialized) throw new IllegalStateException("Double init()");
        initialized = true;

        previousGuiScale = currentGuiScale();
        scaleMul = Math.max(1, previousGuiScale);

        scaledFonts = new Font[originalFonts.length];
        for (int i = 0; i < originalFonts.length; i++) {
            scaledFonts[i] = originalFonts[i].deriveFont(originalSize * scaleMul);
        }

        if (prebakeCharacters != null && !prebakeCharacters.isEmpty()) {
            prebakeFuture = ASYNC_WORKER.submit(() -> {
                for (char c : prebakeCharacters.toCharArray()) {
                    if (Thread.interrupted()) break;
                    locateGlyph(c);
                }
                return null;
            });
        }
    }

    @Override
    public void close() {
        if (prebakeFuture != null && !prebakeFuture.isDone()) {
            prebakeFuture.cancel(true);
        }
        for (GlyphMap map : maps) map.destroy();
        maps.clear();
        allGlyphs.clear();
        initialized = false;
    }

    /** Call once per frame (or before drawing) so a GUI-scale change rebakes at the right resolution. */
    private void sizeCheck() {
        int gs = currentGuiScale();
        if (gs != previousGuiScale) {
            close();
            init();
        }
    }

    private static int currentGuiScale() {
        return (int) 4;
    }

    private Glyph locateGlyph(char c) {
        return allGlyphs.computeIfAbsent(c, ch -> {
            int base = (c / charsPerPage) * charsPerPage;
            GlyphMap map = new GlyphMap((char) base, (char) (base + charsPerPage), scaledFonts, padding);
            maps.add(map);
            return map.getGlyph(c);
        });
    }

    public float getWidth(String text) {
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) { i++; continue; }
            w += locateGlyph(c).advance();
        }
        return w / scaleMul;
    }

    public float getHeight(String text) {
        float lineHeight = 0;
        float total = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) { i++; continue; }
            if (c == '\n') {
                total += lineHeight;
                lineHeight = 0;
                continue;
            }
            Glyph g = locateGlyph(c);
            float charH = (g.height() - padding * 2f) / scaleMul;
            lineHeight = Math.max(lineHeight, charH);
        }
        return total + lineHeight;
    }

    public float drawStringWithShadow(DrawContext context, String s, float x, float y, int color) {
        float cr = ((color >> 16) & 0xFF) / 255f;
        float cg = ((color >> 8) & 0xFF) / 255f;
        float cb = (color & 0xFF) / 255f;
        drawString(context, s, x + 1, y + 1, 0f, 0f, 0f, 0.35f);
        return drawString(context, s, x, y, cr, cg, cb, 1f);
    }

    public float drawString(DrawContext context, String s, float x, float y, int color) {
        float cr = ((color >> 16) & 0xFF) / 255f;
        float cg = ((color >> 8) & 0xFF) / 255f;
        float cb = (color & 0xFF) / 255f;
        return drawString(context, s, x, y, cr, cg, cb, 1f);
    }

    public float drawString(DrawContext context, String s, float x, float y,
                            float r, float g, float b, float a) {

        sizeCheck();

        if (roundCoordinates) {
            x = Math.round(x);
            y = Math.round(y);
        }

        int color = ((Math.round(a * 255) & 0xFF) << 24)
                | ((Math.round(r * 255) & 0xFF) << 16)
                | ((Math.round(g * 255) & 0xFF) << 8)
                |  (Math.round(b * 255) & 0xFF);

        org.joml.Matrix3x2fStack matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(1f / scaleMul, 1f / scaleMul);
        matrices.translate(-x, -y);

        float xOff = x;
        float startX = x;

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);

            if (c == '\u00a7' && i + 1 < s.length()) {
                char code = Character.toLowerCase(s.charAt(i + 1));
                float[] rgb = COLOR_CODES.get(code);
                if (rgb != null) {
                    color = ((Math.round(a * 255) & 0xFF) << 24)
                            | ((Math.round(rgb[0] * 255) & 0xFF) << 16)
                            | ((Math.round(rgb[1] * 255) & 0xFF) << 8)
                            |  (Math.round(rgb[2] * 255) & 0xFF);
                }
                i++;
                continue;
            }

            if (c == '\n') {
                xOff = startX;
                y += (getHeight(String.valueOf(c)) * scaleMul);
                continue;
            }

            Glyph glyph = locateGlyph(c);
            glyph.owner().ensureUploaded();

            float w = glyph.drawWidth() - padding * 2f;
            float h = glyph.height() - padding * 2f;

            int dx = Math.round(xOff);
            int dy = Math.round(y);

            context.drawTexture(
                    RenderPipelines.GUI_TEXTURED,
                    glyph.owner().bindToTexture,
                    dx, dy,
                    glyph.u() + padding, glyph.v() + padding,
                    (int) w, (int) h,
                    (int) w, (int) h,
                    glyph.owner().atlasWidth, glyph.owner().atlasHeight,
                    color
            );

            xOff += glyph.advance();
        }

        matrices.popMatrix();
        return xOff - startX;
    }

    private record Glyph(
            char value,
            GlyphMap owner,
            float advance,
            float drawWidth,
            float height,
            float ascent,
            int u,
            int v
    ) {}

    private static final class GlyphMap {

        final int atlasWidth;
        final int atlasHeight;
        Identifier bindToTexture;

        private final Map<Character, Glyph> glyphs = new HashMap<>();
        private NativeImage pendingImage;
        private boolean uploaded = false;

        GlyphMap(char from, char to, Font[] fonts, int padding) {

            BufferedImage img = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();

            g.setColor(Color.WHITE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int x = 0, y = 0, rowH = 0;

            for (char c = from; c < to; c++) {

                Font font = fonts[0];
                for (Font f : fonts) {
                    if (f.canDisplay(c)) {
                        font = f;
                        break;
                    }
                }

                g.setFont(font);
                FontMetrics fm = g.getFontMetrics();

                int charW = fm.charWidth(c);
                int charH = fm.getHeight();

                int drawW = charW + padding * 2;
                int drawH = charH + padding * 2;

                if (x + drawW >= img.getWidth()) {
                    x = 0;
                    y += rowH;
                    rowH = 0;
                }

                g.drawString(String.valueOf(c), x + padding, y + fm.getAscent() + padding);
                int ascent = fm.getAscent();
                glyphs.put(c, new Glyph(c, this, charW, drawW, drawH, ascent, x, y));

                x += drawW;
                rowH = Math.max(rowH, drawH);
            }

            g.dispose();

            this.atlasWidth = img.getWidth();
            this.atlasHeight = img.getHeight();

            NativeImage ni = new NativeImage(NativeImage.Format.RGBA, atlasWidth, atlasHeight, false);

            for (int px = 0; px < atlasWidth; px++) {
                for (int py = 0; py < atlasHeight; py++) {
                    int argb = img.getRGB(px, py);
                    int a2 = (argb >> 24) & 0xFF;
                    int r2 = (argb >> 16) & 0xFF;
                    int g2 = (argb >>  8) & 0xFF;
                    int b2 =  argb        & 0xFF;
                    ni.setColorArgb(px, py, (a2 << 24) | (b2 << 16) | (g2 << 8) | r2);
                }
            }

            this.pendingImage = ni;
            this.bindToTexture = Identifier.of("stringclient", "glyph_" + UUID.randomUUID());
        }

        Glyph getGlyph(char c) {
            return glyphs.get(c);
        }

        void ensureUploaded() {
            if (uploaded) return;
            uploaded = true;
            MinecraftClient.getInstance().getTextureManager()
                    .registerTexture(bindToTexture, new LinearFilteringBackendTexture(() -> "stringclient_glyph_" + bindToTexture.getPath(), pendingImage));
            pendingImage = null;
        }

        void destroy() {
            if (uploaded) {
                MinecraftClient.getInstance().getTextureManager().getTexture(bindToTexture).close();
            }
        }
    }
}