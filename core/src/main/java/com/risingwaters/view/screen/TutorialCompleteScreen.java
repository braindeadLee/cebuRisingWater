package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;

// Training has no fund reward; it only unlocks the first mission.
public final class TutorialCompleteScreen extends ScreenAdapter {
    private final CebuRisingWatersGame game;
    private final boolean success;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(960, 600, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();

    public TutorialCompleteScreen(CebuRisingWatersGame game, boolean success) {
        this.game = game;
        this.success = success;
        font.getData().setScale(1.8f);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            game.setScreen(new TalambanGameScreen(game, true));
            dispose();
            return;
        }
        if (success && Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            game.setScreen(new TalambanGameScreen(game));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            game.setScreen(new MainMenuScreen(game));
            dispose();
            return;
        }
        viewport.apply();
        ScreenUtils.clear(0.055f, 0.085f, 0.13f, 1f);
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.setColor(success ? Color.GREEN : Color.SCARLET);
        font.draw(batch, success ? "TRAINING COMPLETE!" : "TRAINING FAILED", 105, 470);
        font.setColor(Color.WHITE);
        font.draw(batch, success ? "Mission 1: Talamban is now available." : "Try again and practice the controls.", 105, 380);
        font.draw(batch, "Tutorial reward: 0 funds", 105, 315);
        font.draw(batch, success ? "ENTER: Mission 1   R: Replay   ESC: Menu"
                : "R: Retry   ESC: Menu", 105, 210);
        batch.end();
    }
    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() { font.dispose(); batch.dispose(); }
}
