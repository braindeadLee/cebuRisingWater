package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Preferences;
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

/** Menu keeps the current mission instance alive until Resume, Retry, or Quit. */
public final class PauseMenuScreen extends ScreenAdapter {
    private static final float W = 1280f;
    private static final float H = 720f;
    private static final String[] OPTIONS = {"RESUME", "RETRY MISSION", "SETTINGS", "MAIN MENU", "EXIT GAME"};

    private final CebuRisingWatersGame game;
    private final TalambanGameScreen pausedGame;
    private final boolean tutorial;
    private final int mission;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(W, H, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont titleFont;
    private final BitmapFont bodyFont;
    private final BitmapFont smallFont;
    private final GlyphLayout layout = new GlyphLayout();
    private final Rectangle[] buttons = new Rectangle[OPTIONS.length];
    private final Vector2 mouse = new Vector2();
    private Texture background;
    private TextureRegion frame;
    private boolean settings;
    private boolean vsync;
    private int selected;
    private boolean switched;

    private final InputAdapter input = new InputAdapter() {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            if (button != Input.Buttons.LEFT) return false;
            mouse.set(x, y);
            viewport.unproject(mouse);
            if (settings) {
                if (new Rectangle(463, 325, 354, 65).contains(mouse)) toggleVsync();
                else if (new Rectangle(463, 230, 354, 65).contains(mouse)) settings = false;
                return true;
            }
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i].contains(mouse)) {
                    selected = i;
                    choose(i);
                    return true;
                }
            }
            return false;
        }
    };

    public PauseMenuScreen(CebuRisingWatersGame game, TalambanGameScreen pausedGame,
                           boolean tutorial, int mission) {
        this.game = game;
        this.pausedGame = pausedGame;
        this.tutorial = tutorial;
        this.mission = mission;
        Preferences prefs = Gdx.app.getPreferences("cebu-rising-waters-ui");
        vsync = prefs.getBoolean("vsync", true);

        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        titleFont = makeFont(generator, 42);
        bodyFont = makeFont(generator, 23);
        smallFont = makeFont(generator, 18);
        generator.dispose();

        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = new Rectangle(445, 427 - i * 76, 390, 60);
        }
        try {
            Pixmap image = ScreenUtils.getFrameBufferPixmap(0, 0,
                    Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            background = new Texture(image);
            image.dispose();
            frame = new TextureRegion(background);
            frame.flip(false, true);
        } catch (RuntimeException ex) {
            background = new Texture(Gdx.files.internal("images/main-menu-bg.png"));
            frame = new TextureRegion(background);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private static BitmapFont makeFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        p.kerning = true;
        return generator.generateFont(p);
    }

    @Override public void show() { Gdx.input.setInputProcessor(input); }
    @Override public void hide() { if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }

    private void toggleVsync() {
        vsync = !vsync;
        Gdx.graphics.setVSync(vsync);
        Preferences p = Gdx.app.getPreferences("cebu-rising-waters-ui");
        p.putBoolean("vsync", vsync);
        p.flush();
    }

    private void choose(int index) {
        if (switched) return;
        switch (index) {
            case 0:
                switched = true;
                game.setScreen(pausedGame);
                dispose();
                break;
            case 1:
                switched = true;
                game.setScreen(tutorial ? new TalambanGameScreen(game, true)
                        : game.createMissionScreen(mission));
                pausedGame.dispose();
                dispose();
                break;
            case 2:
                settings = true;
                break;
            case 3:
                switched = true;
                game.setScreen(new MainMenuScreen(game));
                pausedGame.dispose();
                dispose();
                break;
            case 4:
                Gdx.app.exit();
                break;
            default:
                break;
        }
    }

    private void write(BitmapFont font, String text, float x, float y, Color color) {
        font.setColor(color);
        font.draw(batch, text, x, y);
    }

    private void centered(BitmapFont font, String text, float centerX, float baseline, Color color) {
        layout.setText(font, text);
        write(font, text, centerX - layout.width / 2f, baseline, color);
    }

    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (settings) settings = false;
            else choose(0);
            if (switched) return;
        }
        if (!settings) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) selected = (selected + OPTIONS.length - 1) % OPTIONS.length;
            if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) selected = (selected + 1) % OPTIONS.length;
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                choose(selected);
                if (switched) return;
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.V)) {
            toggleVsync();
        }

        viewport.apply();
        camera.update();
        ScreenUtils.clear(0.035f, 0.065f, 0.10f, 1f);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setColor(Color.valueOf("748C9DBB"));
        batch.draw(frame, 0, 0, W, H);
        batch.setColor(Color.WHITE);
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiTheme.panel(shapes, 360, 76, 560, 570);
        UiTheme.frame(shapes, 388, 543, 504, 77, UiTheme.PANEL_ALT, UiTheme.BORDER);
        if (!settings) {
            mouse.set(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(mouse);
            for (int i = 0; i < buttons.length; i++) {
                boolean hover = buttons[i].contains(mouse);
                UiTheme.button(shapes, buttons[i].x, buttons[i].y, buttons[i].width, buttons[i].height,
                        hover || selected == i, false);
            }
        } else {
            UiTheme.button(shapes, 463, 325, 354, 65, true, false);
            UiTheme.button(shapes, 463, 230, 354, 65, false, false);
        }
        shapes.end();

        batch.begin();
        centered(titleFont, settings ? "SETTINGS" : "GAME PAUSED", 640, 590, UiTheme.WHITE);
        if (!settings) {
            for (int i = 0; i < OPTIONS.length; i++) {
                centered(bodyFont, OPTIONS[i], 640, buttons[i].y + 40, UiTheme.WHITE);
            }
            centered(smallFont, "ESC: Resume    |    Up/Down + Enter: Select", 640, 109, UiTheme.MUTED);
        } else {
            centered(bodyFont, "VSYNC: " + (vsync ? "ON" : "OFF"), 640, 366, UiTheme.WHITE);
            centered(bodyFont, "BACK", 640, 271, UiTheme.WHITE);
            centered(smallFont, "Press V to toggle; ESC to return", 640, 151, UiTheme.MUTED);
        }
        batch.end();
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }

    @Override public void dispose() {
        hide();
        background.dispose();
        titleFont.dispose();
        bodyFont.dispose();
        smallFont.dispose();
        shapes.dispose();
        batch.dispose();
    }
}