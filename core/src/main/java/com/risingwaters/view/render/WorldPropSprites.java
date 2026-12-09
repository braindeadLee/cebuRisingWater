package com.risingwaters.view.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

// Draws the environment props without changing their collision or interaction logic.
public final class WorldPropSprites {
    private final Texture[] garbage = new Texture[6];
    private final Texture[] traffic = new Texture[8];
    private final Texture drain;

    public WorldPropSprites() {
        for (int i = 0; i < garbage.length; i++) {
            garbage[i] = load("garbage_" + i + ".png");
        }
        for (int i = 0; i < traffic.length; i++) {
            traffic[i] = load("traffic_" + i + ".png");
        }
        drain = load("drain.png");
    }

    private Texture load(String file) {
        Texture texture = new Texture(Gdx.files.internal("sprites/worldprops/" + file));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private void centered(SpriteBatch batch, Texture texture, float x, float y, float width, float height) {
        batch.draw(texture, x - width * 0.5f, y - height * 0.5f, width, height);
    }

    public void garbage(SpriteBatch batch, float x, float y, int index) {
        Texture texture = garbage[Math.floorMod(index, garbage.length)];
        float width = 53f;
        centered(batch, texture, x, y, width, width * texture.getHeight() / texture.getWidth());
    }

    public void traffic(SpriteBatch batch, float x, float y, int index) {
        Texture texture = traffic[Math.floorMod(index, traffic.length)];
        float height = 68f;
        centered(batch, texture, x, y, height * texture.getWidth() / texture.getHeight(), height);
    }

    public void trafficIcon(SpriteBatch batch, float x, float y, int index, float size) {
        Texture texture = traffic[Math.floorMod(index, traffic.length)];
        centered(batch, texture, x, y, size * texture.getWidth() / texture.getHeight(), size);
    }

    public void drain(SpriteBatch batch, float x, float y) {
        centered(batch, drain, x, y, 45f, 45f * drain.getHeight() / drain.getWidth());
    }

    public void dispose() {
        for (Texture texture : garbage) texture.dispose();
        for (Texture texture : traffic) texture.dispose();
        drain.dispose();
    }
}
