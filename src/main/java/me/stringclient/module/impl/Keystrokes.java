package me.stringclient.module.impl;

import me.stringclient.module.HudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;

import java.awt.*;

public class Keystrokes extends HudModule {
    public Keystrokes() {
        super("Keystrokes", "Shows which keys are pressed.");
        this.icon = "\uE284";
    }


    public static enum KeystrokesMode {

        WASD(Key.W, Key.A, Key.S, Key.D),
        WASD_MOUSE(Key.W, Key.A, Key.S, Key.D, Key.LMB, Key.RMB),
        WASD_JUMP(Key.W, Key.A, Key.S, Key.D, Key.Jump1),
        WASD_JUMP_MOUSE(Key.W, Key.A, Key.S, Key.D, Key.LMB, Key.RMB, Key.Jump2);


        private final Key[] keys;
        private int width,height;

        private KeystrokesMode(Key... keysIn) {
            this.keys = keysIn;

            for(Key key : keys) {
                this.width = Math.max(this.width, key.getX() + key.getWidth());
                this.height = Math.max(this.height, key.getY() + key.getHeight());
            }
        }

        public int getHeight() {
            return height;
        }
        public int getWidth() {
            return width;
        }
        public Key[] getKeys() {
            return keys;
        }

    }

    public static class Key {
        private static MinecraftClient mc;

        private static final Key W = new Key("W", null, 21, 1, 18, 18);
        private static final Key A = new Key("A", null, 1, 21, 18, 18);
        private static final Key S = new Key("S", null, 21, 21, 18, 18);
        private static final Key D = new Key("D", null, 41, 21, 18, 18);

        private static final Key LMB = new Key("LMB", null, 1, 41, 28, 18);
        private static final Key RMB = new Key("RMB", null, 31, 41, 28, 18);

        private static final Key Jump1 = new Key("-----", null, 1, 41, 58, 18);
        private static final Key Jump2 = new Key("-----", null, 1, 61, 58, 18);

        private final String name;
        private KeyBinding keyBind;
        private final int x, y, w, h;

        public Key(String name, KeyBinding keyBind, int x, int y, int w, int h) {
            this.name = name;
            this.keyBind = keyBind;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        private static void initializeKeyBindings() {
            if (mc == null) {
                mc = MinecraftClient.getInstance();
                if (mc != null && mc.options != null) {
                    W.keyBind = mc.options.forwardKey;
                    A.keyBind = mc.options.leftKey;
                    S.keyBind = mc.options.backKey;
                    D.keyBind = mc.options.rightKey;
                    LMB.keyBind = mc.options.attackKey;
                    RMB.keyBind = mc.options.useKey;
                    Jump1.keyBind = mc.options.jumpKey;
                    Jump2.keyBind = mc.options.jumpKey;
                }
            }
        }

        public boolean isDown() {
            initializeKeyBindings();
            return keyBind != null && keyBind.isPressed();
        }
        private int getHeight() {
            return h;

        }
        public int getWidth() {
            return w;
        }
        public String getName() {
            return name;
        }
        public int getX() {
            return x;
        }
        public int getY() {
            return y;
        }


    }

    private KeystrokesMode mode = KeystrokesMode.WASD_JUMP_MOUSE;

    @Override
    public int getWidth() {
        return 58;
    }

    @Override
    public int getHeight() {
        return 72;
    }

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        for(Key key : mode.getKeys()) {
            int textWidth = mc.textRenderer.getWidth(key.getName());

            context.fill(getX() + key.getX(), getY() + key.getY(), getX() + key.getX() + key.getWidth(), getY() + key.getY() + key.getHeight(), key.isDown() ? new Color(0, 0, 0, 102).getRGB() : new Color(0,0,0, 120).getRGB());

            context.drawTextWithShadow(mc.textRenderer, key.getName(), getX() + key.getX() + key.getWidth() / 2 - textWidth / 2, getY() + key.getY() + key.getHeight() / 2 - 4, key.isDown() ? new Color(255, 0, 0, 255).getRGB() : -1);
        }
        super.render(context, tickCounter);
    }



}
