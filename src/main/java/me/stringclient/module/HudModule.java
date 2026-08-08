package me.stringclient.module;

public class HudModule extends Module {
    public int x;
    public int y;
    public int width;
    public int height;

    public HudModule(String name, String description) {
        super(name, description);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}
