package com.risingwaters.view.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

// One sprite renderer is shared by the tutorial and every playable mission.
public final class GameSprites implements Disposable {
    private static final int DOWN = 0, LEFT = 1, RIGHT = 2, UP = 3;
    private final Texture[] textures = new Texture[6];
    private final TextureRegion[][][] frames = new TextureRegion[6][][];

    public GameSprites() {
        load(0, "responder.png", 48, 60, 3);
        load(1, "civilian_a.png", 48, 60, 3);
        load(2, "civilian_b.png", 48, 60, 3);
        load(3, "civilian_c.png", 48, 60, 3);
        load(4, "volunteer.png", 48, 60, 3);
        load(5, "rescue_boat.png", 64, 64, 2);
    }

    private void load(int index, String name, int width, int height, int count) {
        Texture texture = new Texture(Gdx.files.internal("sprites/" + name));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures[index] = texture;
        frames[index] = new TextureRegion[4][count];
        for (int direction = 0; direction < 4; direction++)
            for (int frame = 0; frame < count; frame++)
                frames[index][direction][frame] = new TextureRegion(texture,
                        frame * width, direction * height, width, height);
    }

    public static int direction(float x, float y, int last) {
        if (x == 0f && y == 0f) return last;
        if (Math.abs(x) > Math.abs(y)) return x < 0f ? LEFT : RIGHT;
        return y < 0f ? DOWN : UP;
    }

    public void player(SpriteBatch batch, float x, float y, int direction, boolean moving, float time) {
        draw(batch, 0, x, y, direction, moving ? frame(time, 3) : 1, 44f, 55f);
    }

    public void civilian(SpriteBatch batch, float x, float y, String id, boolean escorted, float time) {
        // Identical IDs get the same outfit on every retry.
        int variant = 1 + Math.floorMod(id.hashCode(), 3);
        // Stranded civilians bob and struggle to stay afloat until boarded.
        float bob = escorted ? 0f : (float)Math.sin(time * 7f + (id.hashCode() & 7)) * 3.5f;
        float sway = escorted ? 0f : (float)Math.sin(time * 4f + (id.hashCode() & 7)) * 2f;
        draw(batch, variant, x + sway, y + bob, DOWN,
                escorted ? frame(time, 3) : frame(time + (id.hashCode() & 3) * 0.15f, 3), 44f, 55f);
    }

    public void volunteer(SpriteBatch batch, float x, float y, int direction, boolean moving, float time) {
        draw(batch, 4, x, y, direction, moving ? frame(time, 3) : 1, 44f, 55f);
    }

    public void boat(SpriteBatch batch, float x, float y, int direction, boolean moving, float time) {
        draw(batch, 5, x, y, direction, moving ? frame(time, 2) : 0, 58f, 58f);
    }

    private int frame(float time, int count) { return ((int)(time * 5f)) % count; }

    private void draw(SpriteBatch batch, int index, float centerX, float centerY,
                      int direction, int frame, float width, float height) {
        TextureRegion region = frames[index][direction][frame];
        // Only the art moves here; collisions use the original hitboxes.
        batch.draw(region, centerX - width / 2f, centerY - height * 0.35f, width, height);
    }

    @Override public void dispose() {
        for (Texture texture : textures) if (texture != null) texture.dispose();
    }
}
