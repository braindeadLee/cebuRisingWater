package com.risingwaters.view.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

// Shared pixel-art frames and colors. UI drawing never changes gameplay state.
public final class UiTheme {
    public static final Color BG = Color.valueOf("0B192B");
    public static final Color PANEL = Color.valueOf("13283D");
    public static final Color PANEL_ALT = Color.valueOf("1C4050");
    public static final Color BORDER = Color.valueOf("F0C56C");
    public static final Color MINT = Color.valueOf("62E0C7");
    public static final Color GOLD = Color.valueOf("FFD57C");
    public static final Color RED = Color.valueOf("F27879");
    public static final Color WHITE = Color.valueOf("F1F5EC");
    public static final Color MUTED = Color.valueOf("AFBFCA");
    private static final Color DEEP = Color.valueOf("071321");
    private static final Color EDGE = Color.valueOf("426A76");
    private UiTheme() { }

    // Filled pixel corners rather than generic smooth rectangular panels.
    public static void panel(ShapeRenderer shapes, float x, float y, float w, float h) {
        frame(shapes, x, y, w, h, PANEL, BORDER);
    }
    public static void frame(ShapeRenderer shapes, float x, float y, float w, float h,
                             Color fill, Color outline) {
        shapes.setColor(DEEP);
        shapes.rect(x + 5, y - 5, w, h);
        shapes.setColor(outline);
        pixelRect(shapes, x, y, w, h, 7);
        shapes.setColor(fill);
        pixelRect(shapes, x + 3, y + 3, w - 6, h - 6, 6);
        shapes.setColor(EDGE);
        shapes.rect(x + 13, y + h - 8, Math.max(0, w - 26), 2);
        shapes.setColor(DEEP);
        shapes.rect(x + 13, y + 6, Math.max(0, w - 26), 2);
    }
    private static void pixelRect(ShapeRenderer shapes, float x, float y, float w, float h, float cut) {
        shapes.rect(x + cut, y, w - 2 * cut, h);
        shapes.rect(x, y + cut, w, h - 2 * cut);
        shapes.rect(x + cut * 0.5f, y + cut * 0.5f, w - cut, h - cut);
    }
    public static void button(ShapeRenderer shapes, float x, float y, float w, float h,
                              boolean active, boolean disabled) {
        frame(shapes, x, y, w, h, disabled ? DEEP : active ? Color.valueOf("086E72") : PANEL_ALT,
                active ? GOLD : disabled ? EDGE : Color.valueOf("9AADB1"));
        if (!disabled && active) {
            shapes.setColor(MINT);
            shapes.rect(x + 14, y + 6, Math.max(0, w - 28), 3);
        }
    }
    public static void bar(ShapeRenderer shapes, float x, float y, float w, float h, float value, Color accent) {
        shapes.setColor(DEEP);
        shapes.rect(x, y, w, h);
        shapes.setColor(EDGE);
        shapes.rect(x + 2, y + 2, w - 4, h - 4);
        shapes.setColor(accent);
        shapes.rect(x + 3, y + 3, Math.max(0f, (w - 6) * Math.max(0f, Math.min(1f, value))), Math.max(1, h - 6));
    }
    public static void text(SpriteBatch batch, BitmapFont font, String value, float x, float y, Color color) {
        font.setColor(color);
        font.draw(batch, value == null ? "" : value, x, y);
    }
    public static void background(SpriteBatch batch, Texture texture, float w, float h) {
        batch.setColor(0.66f, 0.77f, 0.84f, 1f);
        batch.draw(texture, 0, 0, w, h);
        batch.setColor(Color.WHITE);
    }
    public static String shortText(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 3)) + "...";
    }
}
