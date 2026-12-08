package com.risingwaters.view.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.risingwaters.audio.AudioManager;

// One sprite renderer is shared by the tutorial and every playable mission.
public final class GameSprites implements Disposable {
    public static final float PLAYER_WIDTH = 44f;
    public static final float PLAYER_HEIGHT = 55f;
    public static final float CIVILIAN_WIDTH = 44f;
    public static final float CIVILIAN_HEIGHT = 55f;
    public static final float BOAT_SIZE = 58f;

    private static final int DOWN = 0, LEFT = 1, RIGHT = 2, UP = 3;
    private static final int IDLE_FRAME = 0;
    private static final int[] WALK_CYCLE = {1, 0, 2, 0};

    private final Texture[] textures = new Texture[6];
    private final TextureRegion[][][] frames = new TextureRegion[6][][];
    private final Texture yellowGlowTexture;
    private final Color tempTint = new Color();

    public GameSprites() {
        load(0, "responder.png", 48, 60, 3);
        load(1, "civilian_a.png", 48, 60, 3);
        load(2, "civilian_b.png", 48, 60, 3);
        load(3, "civilian_c.png", 48, 60, 3);
        load(4, "volunteer.png", 48, 60, 3);
        load(5, "rescue_boat.png", 64, 64, 2);
        yellowGlowTexture = createYellowGlowTexture(96);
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

    private Texture createYellowGlowTexture(int size) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float center = size * 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x + 0.5f - center) / center;
                float dy = (y + 0.5f - center) / center;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float falloff = MathUtils.clamp(1f - dist, 0f, 1f);
                float alpha = falloff * falloff;
                pixmap.setColor(1.0f, 0.90f, 0.22f, alpha);
                pixmap.drawPixel(x, y);
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        return texture;
    }

    public static int direction(float x, float y, int last) {
        if (x == 0f && y == 0f) return last;
        if (Math.abs(x) > Math.abs(y)) return x < 0f ? LEFT : RIGHT;
        return y < 0f ? DOWN : UP;
    }

    public void player(SpriteBatch batch, float x, float y, int direction, boolean moving, float time) {
        draw(batch, 0, x, y, direction, moving ? walkFrame(time) : IDLE_FRAME, PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    public void civilian(SpriteBatch batch, float x, float y, String id, boolean escorted, float time) {
        int variant = 1 + Math.floorMod(id.hashCode(), 3);
        float bob = escorted ? 0f : (float) Math.sin(time * 7f + (id.hashCode() & 7)) * 3.5f;
        float sway = escorted ? 0f : (float) Math.sin(time * 4f + (id.hashCode() & 7)) * 2f;
        int animFrame = escorted ? walkFrame(time) : frame(time + (id.hashCode() & 3) * 0.15f, 3);
        draw(batch, variant, x + sway, y + bob, DOWN, animFrame, CIVILIAN_WIDTH, CIVILIAN_HEIGHT);
    }

    public void civilianIcon(SpriteBatch batch, float centerX, float centerY,
                             String id, float width, float height, float time) {
        int variant = 1 + Math.floorMod(id.hashCode(), 3);
        TextureRegion region = frames[variant][DOWN][frame(time + (id.hashCode() & 3) * 0.15f, 3)];
        batch.draw(region, centerX - width * 0.5f, centerY - height * 0.5f, width, height);
    }

    public void volunteer(SpriteBatch batch, float x, float y, int direction, boolean moving, float time) {
        draw(batch, 4, x, y, direction, moving ? walkFrame(time) : IDLE_FRAME, PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    public void boat(SpriteBatch batch, float x, float y, int direction, boolean moving, float time) {
        boat(batch, x, y, direction, moving, time, 0f, false);
    }

    public void boat(SpriteBatch batch, float x, float y, int direction, boolean moving, float time,
                     float damageFlashRatio, boolean moraleBoostActive) {
        if (moraleBoostActive) {
            float pulse = 0.72f + 0.18f * MathUtils.sin(time * 9f);
            float glowSize = BOAT_SIZE * (1.85f + 0.12f * MathUtils.sin(time * 9f));
            float spriteCenterY = y + BOAT_SIZE * 0.15f;

            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(1f, 0.92f, 0.25f, pulse);
            batch.draw(yellowGlowTexture, x - glowSize * 0.5f, spriteCenterY - glowSize * 0.5f, glowSize, glowSize);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        tempTint.set(Color.WHITE);
        if (moraleBoostActive) {
            tempTint.lerp(1f, 0.94f, 0.58f, 1f, 0.35f);
        }
        if (damageFlashRatio > 0f) {
            tempTint.lerp(1f, 0.22f, 0.22f, 1f, damageFlashRatio * 0.80f);
        }

        batch.setColor(tempTint);
        draw(batch, 5, x, y, direction, moving ? frame(time, 2) : 0, BOAT_SIZE, BOAT_SIZE);
        batch.setColor(Color.WHITE);
    }

    private int walkFrame(float time) {
        return WALK_CYCLE[((int) (time * 6f)) % WALK_CYCLE.length];
    }

    private int frame(float time, int count) { return ((int) (time * 5f)) % count; }

    private void draw(SpriteBatch batch, int index, float centerX, float centerY,
                      int direction, int frame, float width, float height) {
        TextureRegion region = frames[index][direction][frame];
        batch.draw(region, centerX - width / 2f, centerY - height * 0.35f, width, height);
    }

    @Override public void dispose() {
        for (Texture texture : textures) if (texture != null) texture.dispose();
        if (yellowGlowTexture != null) yellowGlowTexture.dispose();
    }

    public static AudioManager.CivilianVoice civilianVoice(String id) {
        int variant = 1 + Math.floorMod(id.hashCode(), 3);
        if (variant == 1) return AudioManager.CivilianVoice.FEMALE;    // civilian_a.png
        if (variant == 2) return AudioManager.CivilianVoice.OLD;  // civilian_b.png
        return AudioManager.CivilianVoice.MALE;                       // civilian_c.png
    }
}