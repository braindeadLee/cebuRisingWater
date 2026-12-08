package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;
import com.risingwaters.view.ui.UiTheme;

public final class InfoScreen extends ScreenAdapter {
    private final CebuRisingWatersGame game;
    private final boolean settings;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(960, 600, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Texture background = new Texture(Gdx.files.internal("images/main-menu-bg.png"));
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = new BitmapFont();
    private final Vector2 point = new Vector2();
    private boolean vsync;

    public InfoScreen(CebuRisingWatersGame game, boolean settings) {
        this.game = game;
        game.getAudio().stopLevelAmbience();
        game.getAudio().playMenuMusic();
        this.settings = settings;
        this.vsync = Gdx.app.getPreferences("cebu-rising-waters-ui").getBoolean("vsync", true);
        font.getData().setScale(1.65f);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }
    private void toggleVsync() {
        vsync = !vsync;
        Gdx.graphics.setVSync(vsync);
        com.badlogic.gdx.Preferences pref = Gdx.app.getPreferences("cebu-rising-waters-ui");
        pref.putBoolean("vsync", vsync);
        pref.flush();
    }
    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            game.setScreen(new MainMenuScreen(game)); dispose(); return;
        }
        if (settings && Gdx.input.isKeyJustPressed(Input.Keys.V)) toggleVsync();
        if (Gdx.input.justTouched()) {
            point.set(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(point);
            if (settings && point.x >= 120 && point.x <= 840 && point.y >= 298 && point.y <= 345) toggleVsync();
            if (point.x >= 120 && point.x <= 840 && point.y >= 85 && point.y <= 132) {
                game.setScreen(new MainMenuScreen(game)); dispose(); return;
            }
        }
        viewport.apply(); camera.update();
        ScreenUtils.clear(0.062f, 0.118f, 0.176f, 1f);
        batch.setProjectionMatrix(camera.combined); batch.begin();
        UiTheme.background(batch, background, 960, 600); batch.end();
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiTheme.panel(shapes, 90, 65, 780, 470);
        UiTheme.panel(shapes, 118, 85, 724, 50);
        if (settings) UiTheme.panel(shapes, 118, 295, 724, 50);
        shapes.end();
        batch.setProjectionMatrix(camera.combined); batch.begin();
        UiTheme.text(batch, font, settings ? "SETTINGS" : "CREDITS", 122, 496, UiTheme.MINT);
        if (settings) {
            UiTheme.text(batch, font, "DISPLAY OPTIONS", 130, 405, UiTheme.GOLD);
            UiTheme.text(batch, font, "V / Click: Vertical sync  " + (vsync ? "ON" : "OFF"), 140, 328, UiTheme.WHITE);
            UiTheme.text(batch, font, "Menu ambience plays automatically; voices are planned later.", 130, 234, UiTheme.MUTED);
            UiTheme.text(batch, font, "No on-screen sound button.", 130, 194, UiTheme.MUTED);
        } else {
            UiTheme.text(batch, font, "CEBU: RISING WATERS", 130, 430, UiTheme.GOLD);
            UiTheme.text(batch, font, "NATURAL  |  CIS 2103 Object-Oriented Programming", 130, 382, UiTheme.WHITE);
            UiTheme.text(batch, font, "Dave Emmanuel Cabizares", 130, 327, UiTheme.MUTED);
            UiTheme.text(batch, font, "Trent Lee Guevara", 130, 287, UiTheme.MUTED);
            UiTheme.text(batch, font, "Vince Aldrin S. Reales", 130, 247, UiTheme.MUTED);
            UiTheme.text(batch, font, "Review external asset licenses in project documentation.", 130, 174, UiTheme.MUTED);
        }
        UiTheme.text(batch, font, "BACK TO MENU  |  ESC", 140, 117, UiTheme.WHITE);
        batch.end();
    }
    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() { batch.dispose(); shapes.dispose(); font.dispose(); background.dispose(); }
}
