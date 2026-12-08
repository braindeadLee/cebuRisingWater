package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;
import com.risingwaters.view.ui.UiTheme;

// Mission cards only; the saved unlocks and mission logic stay in the game.
public final class MissionSelectScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final float CARD_X = 65f;
    private static final float CARD_W = 1150f;
    private static final float CARD_H = 112f;
    private static final float FIRST_Y = 446f;
    private static final float CARD_STEP = 116f;
    private static final int COUNT = 4;
    private static final String[] NAMES = {
        "Training Tutorial", "The First Warning", "When the Roads Disappear", "Rising Pressure"
    };
    private static final String[] PLACES = {
        "Learn the rescue and cleanup controls", "TALAMBAN  /  Mission 1",
        "BANILAD  /  Mission 2", "A.S. FORTUNA  /  Mission 3"
    };
    private static final String[] DETAILS = {
        "Practice civilian rescue, evacuation and barriers",
        "Residential flooding and emergency response",
        "Flooded roads and blocked emergency routes",
        "Severe flooding and limited relief resources"
    };
    private static final Color INK = Color.valueOf("091B2B");
    private static final Color CARD = Color.valueOf("183547");
    private static final Color CARD_ALT = Color.valueOf("1B3D4D");
    private static final Color LOCKED = Color.valueOf("122738");
    private static final Color LINE = Color.valueOf("5A7C86");

    private final CebuRisingWatersGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final Texture background = new Texture(Gdx.files.internal("images/main-menu-bg.png"));
    private final BitmapFont headingFont;
    private final BitmapFont nameFont;
    private final BitmapFont bodyFont;
    private final BitmapFont smallFont;
    private final GlyphLayout glyphs = new GlyphLayout();
    private final Vector2 pointer = new Vector2();
    private final Rectangle[] cardBounds = new Rectangle[COUNT];
    private int selected = -1;

    // Handle clicks only when this screen receives a NEW mouse press.
    // Polling justTouched() reused the Main Menu click and immediately launched a mission.
    private final InputAdapter inputHandler = new InputAdapter() {
        @Override public boolean touchDown(int screenX, int screenY, int pointerId, int button) {
            if (button != Input.Buttons.LEFT) return false;
            pointer.set(screenX, screenY);
            viewport.unproject(pointer);
            if (backButtonBounds().contains(pointer)) {
                backToMenu();
                return true;
            }
            for (int i = 0; i < COUNT; i++) {
                if (cardBounds[i].contains(pointer)) {
                    if (available(i)) openMission(i);
                    return true;
                }
            }
            return false;
        }
    };

    public MissionSelectScreen(CebuRisingWatersGame game) {
        this.game = game;
        game.getAudio().stopLevelAmbience();
        game.getAudio().playMenuMusic();
        FreeTypeFontGenerator fontSource = new FreeTypeFontGenerator(
            Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        headingFont = newFont(fontSource, 36);
        nameFont = newFont(fontSource, 25);
        bodyFont = newFont(fontSource, 18);
        smallFont = newFont(fontSource, 16);
        fontSource.dispose();
        background.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        for (int i = 0; i < COUNT; i++) {
            cardBounds[i] = new Rectangle(CARD_X, yFor(i), CARD_W, CARD_H);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private static BitmapFont newFont(FreeTypeFontGenerator source, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter params =
            new FreeTypeFontGenerator.FreeTypeFontParameter();
        params.size = size;
        params.color = Color.WHITE;
        params.minFilter = Texture.TextureFilter.Linear;
        params.magFilter = Texture.TextureFilter.Linear;
        params.kerning = true;
        return source.generateFont(params);
    }

    private static float yFor(int index) {
        return FIRST_Y - index * CARD_STEP;
    }

    private boolean available(int index) {
        return index == 0 || game.isMissionUnlocked(index);
    }

    private boolean completed(int index) {
        switch (index) {
            case 0: return game.isTutorialCompleted();
            case 1: return game.isMissionUnlocked(2);
            case 2: return game.isMissionUnlocked(3);
            case 3: return game.isMission3Completed();
            default: return false;
        }
    }

    private int nextAvailable(int from, int delta) {
        for (int n = 0; n < COUNT; n++) {
            int index = (from + delta * (n + 1) + COUNT * 4) % COUNT;
            if (available(index)) return index;
        }
        return 0;
    }

    private void openMission(int index) {
        if (!available(index)) return;
        switch (index) {
            case 0: game.setScreen(new TalambanGameScreen(game, true)); break;
            case 1: game.setScreen(new TalambanGameScreen(game)); break;
            case 2: game.setScreen(new BaniladColonGameScreen(game)); break;
            case 3: game.setScreen(new FortunaGameScreen(game)); break;
            default: return;
        }
        dispose();
    }

    private void backToMenu() {
        game.setScreen(new MainMenuScreen(game));
        dispose();
    }

    private Rectangle backButtonBounds() {
        return new Rectangle(70f, 46f, 206f, 40f);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToMenu();
            return;
        }
        for (int i = 0; i < COUNT; i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0 + i)
                || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_0 + i)) {
                openMission(i);
                return;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            selected = nextAvailable(selected < 0 ? COUNT - 1 : selected, 1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            selected = nextAvailable(selected < 0 ? 0 : selected, -1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            if (selected >= 0) {
                openMission(selected);
                return;
            }
        }
        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(pointer);
        int hovered = -1;
        for (int i = 0; i < COUNT; i++) {
            if (cardBounds[i].contains(pointer)) {
                hovered = i;
                break;
            }
        }
        int highlighted = hovered >= 0 ? hovered : selected;

        ScreenUtils.clear(0.04f, 0.08f, 0.13f, 1f);
        viewport.apply();
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        UiTheme.background(batch, background, WIDTH, HEIGHT);
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // Compact outer panel; each mission row has its own generous text spacing.
        UiTheme.panel(shapes, 40, 30, 1200, 660);
        UiTheme.frame(shapes, 65, 572, 1150, 97, CARD, LINE);
        for (int i = 0; i < COUNT; i++) {
            float y = yFor(i);
            boolean unlocked = available(i);
            boolean active = unlocked && highlighted == i;
            UiTheme.frame(shapes, CARD_X, y, CARD_W, CARD_H,
                unlocked ? (i % 2 == 0 ? CARD : CARD_ALT) : LOCKED,
                active ? UiTheme.GOLD : LINE);
            shapes.setColor(INK);
            shapes.rect(CARD_X + 18, y + 18, 69, 76);
            shapes.setColor(LINE);
            shapes.rect(CARD_X + 105, y + 18, 2, 76);
            UiTheme.button(shapes, CARD_X + 930, y + 26, 202, 60, active, !unlocked);
        }
        Rectangle back = backButtonBounds();
        UiTheme.button(shapes, back.x, back.y, back.width, back.height, false, false);
        shapes.end();

        batch.begin();
        draw(headingFont, "SELECT A MISSION", 91, 636, UiTheme.WHITE);
        draw(smallFont, "Choose a stage  /  press 0-3", 91, 605, UiTheme.MUTED);
        rightAligned(smallFont, "Complete each mission to unlock the next", 1189, 605, UiTheme.MUTED);
        for (int i = 0; i < COUNT; i++) {
            float y = yFor(i);
            boolean unlocked = available(i);
            boolean done = completed(i);
            Color textColor = unlocked ? UiTheme.WHITE : UiTheme.MUTED;
            centered(nameFont, i == 0 ? "T" : String.valueOf(i),
                CARD_X + 18, y + 68, 69, unlocked ? UiTheme.GOLD : UiTheme.MUTED);
            draw(nameFont, NAMES[i], CARD_X + 130, y + 82, textColor);
            draw(smallFont, PLACES[i], CARD_X + 130, y + 56,
                unlocked ? UiTheme.MINT : UiTheme.MUTED);
            draw(bodyFont, DETAILS[i], CARD_X + 130, y + 29, UiTheme.MUTED);
            String status = done ? "COMPLETED" : unlocked ? "AVAILABLE" : "LOCKED";
            draw(smallFont, status, CARD_X + 752, y + 64,
                done ? UiTheme.MINT : unlocked ? UiTheme.GOLD : UiTheme.MUTED);
            centered(bodyFont, unlocked ? (done ? "REPLAY" : "PLAY") : "LOCKED",
                CARD_X + 930, y + 62, 202,
                unlocked ? UiTheme.WHITE : UiTheme.MUTED);
        }
        centered(bodyFont, "BACK", back.x, back.y + 28, back.width, UiTheme.WHITE);
        centered(bodyFont, "GUADALUPE  /  Mission 4     Coming soon",
            365, 63, 560, UiTheme.MUTED);
        batch.end();
    }

    private void draw(BitmapFont font, String value, float x, float baseline, Color color) {
        font.setColor(color);
        font.draw(batch, value, x, baseline);
    }

    private void centered(BitmapFont font, String value, float x, float baseline,
                          float width, Color color) {
        glyphs.setText(font, value);
        draw(font, value, x + (width - glyphs.width) / 2f, baseline, color);
    }


    private void rightAligned(BitmapFont font, String value, float right, float baseline, Color color) {
        glyphs.setText(font, value);
        draw(font, value, right - glyphs.width, baseline, color);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(inputHandler);
    }

    @Override public void hide() {
        if (Gdx.input.getInputProcessor() == inputHandler) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override public void dispose() {
        hide();
        shapes.dispose();
        batch.dispose();
        background.dispose();
        headingFont.dispose();
        nameFont.dispose();
        bodyFont.dispose();
        smallFont.dispose();
    }
}
