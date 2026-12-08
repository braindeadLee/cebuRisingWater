package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;

public final class MissionSelectScreen extends ScreenAdapter {
    private final CebuRisingWatersGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(960, 600, camera);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();

    public MissionSelectScreen(CebuRisingWatersGame game) {
        this.game = game;
        game.getAudio().stopLevelAmbience();
        game.getAudio().playMenuMusic();
        font.getData().setScale(1.6f);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.setScreen(new MainMenuScreen(game));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0)) {
            game.setScreen(new TalambanGameScreen(game, true));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1) && game.isMissionUnlocked(1)) {
            game.setScreen(new TalambanGameScreen(game));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2) && game.isMissionUnlocked(2)) {
            game.setScreen(new BaniladColonGameScreen(game));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3) && game.isMissionUnlocked(3)) {
            game.setScreen(new FortunaGameScreen(game));
            dispose();
            return;
        }
        viewport.apply();
        ScreenUtils.clear(0.055f, 0.085f, 0.13f, 1f);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(Color.valueOf("152C40"));
        shapes.rect(85, 70, 790, 460);
        shapes.end();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.setColor(Color.valueOf("8DDFD5"));
        font.draw(batch, "MISSIONS", 112, 495);
        font.setColor(Color.WHITE);
        font.draw(batch, "0. Training Tutorial  [PLAY: press 0]", 112, 465);
        font.draw(batch, game.isMissionUnlocked(1)
                ? "1. Talamban - The First Warning  [PLAY: press 1]"
                : "1. Talamban - LOCKED: complete tutorial first", 112, 431);
        font.draw(batch, game.isMissionUnlocked(2)
                ? "2. Banilad / Colon - When the Roads Disappear [PLAY: press 2]"
                : "2. Banilad / Colon - LOCKED: finish Talamban", 112, 362);
        font.draw(batch, game.isMissionUnlocked(3)
                ? "3. A.S. Fortuna - Rising Pressure [PLAY: press 3]"
                : "3. A.S. Fortuna - Rising Pressure (locked)", 112, 293);
        font.draw(batch, game.isMission3Completed()
                ? "4. Guadalupe - Not included in this presentation build"
                : "4. Guadalupe - Development paused", 112, 224);
        font.setColor(Color.valueOf("F4DD92"));
        font.draw(batch, game.isMissionUnlocked(2)
                ? "Mission 2 ready: T clears traffic obstacles; rescue and restore access"
                : "Finish Talamban to unlock Mission 2", 112, 323);
        font.setColor(Color.LIGHT_GRAY);
        font.draw(batch, "Mission 3: J collect, K deliver relief supplies.", 112, 170);
        font.draw(batch, "ESC: Main menu", 112, 107);
        batch.end();
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void dispose() { shapes.dispose(); batch.dispose(); font.dispose(); }
}
