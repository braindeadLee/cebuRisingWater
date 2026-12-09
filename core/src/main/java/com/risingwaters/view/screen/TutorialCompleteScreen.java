package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;
import com.risingwaters.view.ui.UiTheme;

/** Isolated tutorial completion screen that returns to the menu without altering campaign saves. */
public final class TutorialCompleteScreen extends ScreenAdapter {
    private final CebuRisingWatersGame game;
    private final boolean success;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(1280, 720, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Texture background;
    private final TextureRegion backgroundFrame;
    private final boolean frozenFrame;
    private final BitmapFont titleFont;
    private final BitmapFont bodyFont;
    private final BitmapFont buttonFont;
    private final GlyphLayout glyph = new GlyphLayout();
    private final Vector2 point = new Vector2();
    private final Rectangle[] actions = {
        new Rectangle(295, 139, 315, 65),
        new Rectangle(670, 139, 315, 65)
    };
    private boolean changed;

    private final InputAdapter input = new InputAdapter() {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            if (button != Input.Buttons.LEFT) return false;
            point.set(x, y);
            viewport.unproject(point);
            for (int i = 0; i < actions.length; i++) {
                if (actions[i].contains(point)) {
                    go(i);
                    return true;
                }
            }
            return false;
        }
    };

    public TutorialCompleteScreen(CebuRisingWatersGame game, boolean success) {
        this(game, success, null);
    }

    public TutorialCompleteScreen(CebuRisingWatersGame game, boolean success, Pixmap lastFrame) {
        this.game = game;
        this.success = success;
        frozenFrame = lastFrame != null;
        background = frozenFrame ? new Texture(lastFrame)
                : new Texture(Gdx.files.internal("images/main-menu-bg.png"));
        backgroundFrame = new TextureRegion(background);
        if (frozenFrame) backgroundFrame.flip(false, true);
        background.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        FreeTypeFontGenerator g = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        titleFont = font(g, 40);
        bodyFont = font(g, 25);
        buttonFont = font(g, 21);
        g.dispose();

        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private static BitmapFont font(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.kerning = true;
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        return generator.generateFont(p);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(input);
        game.getAudio().stopLevelAmbience();
        if (success) {
            game.getAudio().playVictoryMusic();
        } else {
            game.getAudio().playLossMusic();
        }
    }

    @Override public void hide() {
        if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null);
    }

    private void go(int i) {
        if (changed) return;
        changed = true;
        if (i == 0) game.setScreen(new TalambanGameScreen(game, true));
        else game.setScreen(new MainMenuScreen(game));
        dispose();
    }

    private void center(BitmapFont f, String text, float x, float y, Color c) {
        glyph.setText(f, text);
        f.setColor(c);
        f.draw(batch, text, x - glyph.width / 2f, y);
    }

    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            go(1);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            go(success ? 1 : 0);
            return;
        }

        viewport.apply();
        camera.update();
        ScreenUtils.clear(0.05f, 0.08f, 0.13f, 1);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        if (frozenFrame) {
            batch.setColor(0.60f, 0.66f, 0.70f, 1f);
            batch.draw(backgroundFrame, 0, 0, 1280, 720);
            batch.setColor(Color.WHITE);
        } else {
            UiTheme.background(batch, background, 1280, 720);
        }
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiTheme.panel(shapes, 90, 82, 1100, 556);
        UiTheme.frame(shapes, 125, 513, 1030, 95, UiTheme.PANEL_ALT, UiTheme.BORDER);
        UiTheme.frame(shapes, 125, 249, 1030, 235, UiTheme.PANEL_ALT, UiTheme.MUTED);
        point.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(point);
        for (int i = 0; i < actions.length; i++) {
            UiTheme.button(shapes, actions[i].x, actions[i].y, actions[i].width, actions[i].height,
                    actions[i].contains(point), false);
        }
        shapes.end();

        batch.begin();
        center(titleFont, success ? "TRAINING COMPLETE" : "TRAINING FAILED", 640, 574,
                success ? UiTheme.MINT : UiTheme.RED);
        center(bodyFont, success
                ? "You are ready to launch a campaign from the Main Menu!"
                : "Practice your rescue skills and try again.", 640, 430, UiTheme.WHITE);
        center(bodyFont, success ? "RESCUE FUNDAMENTALS MASTERED" : "TUTORIAL NOT COMPLETED",
                640, 374, success ? UiTheme.GOLD : UiTheme.MUTED);
        center(bodyFont, "Boat launch  /  Civilian rescue  /  Garbage and drainage cleanup  /  Boat repair",
                640, 314, UiTheme.MUTED);
        center(buttonFont, success ? "REPLAY TUTORIAL" : "TRY AGAIN",
                actions[0].x + actions[0].width / 2f, 180, UiTheme.WHITE);
        center(buttonFont, "MAIN MENU",
                actions[1].x + actions[1].width / 2f, 180, UiTheme.GOLD);
        batch.end();
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }

    @Override public void dispose() {
        hide();
        titleFont.dispose();
        bodyFont.dispose();
        buttonFont.dispose();
        background.dispose();
        shapes.dispose();
        batch.dispose();
    }
}