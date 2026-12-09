package com.risingwaters.view.effect;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/**
 * Plays the supplied main-menu video as a silent, looping frame sequence.
 * LibGDX does not decode MP4 directly; these frames are extracted from mainbg.mp4.
 */
public final class LoopingMenuBackground implements Disposable {
    private static final int FRAME_COUNT = 120;
    private static final float FRAMES_PER_SECOND = 12f;
    private static final String FRAME_DIRECTORY = "images/menu-video/frame_";
    private final Texture[] frames = new Texture[FRAME_COUNT];
    private float elapsed;

    public LoopingMenuBackground() {
        for (int i = 0; i < FRAME_COUNT; i++) {
            String path = FRAME_DIRECTORY + String.format(java.util.Locale.ROOT, "%03d", i + 1) + ".jpg";
            frames[i] = new Texture(Gdx.files.internal(path));
            frames[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
    }

    public void render(SpriteBatch batch, float delta, float width, float height) {
        elapsed = (elapsed + Math.max(0f, delta)) % (FRAME_COUNT / FRAMES_PER_SECOND);
        int frame = Math.min(FRAME_COUNT - 1, (int) (elapsed * FRAMES_PER_SECOND));
        batch.draw(frames[frame], 0f, 0f, width, height);
    }

    @Override public void dispose() {
        for (Texture frame : frames) {
            if (frame != null) frame.dispose();
        }
    }
}
