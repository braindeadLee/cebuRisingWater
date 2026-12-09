package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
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

/** Main menu with campaign save controls, isolated tutorial entry, and overwrite prompt. */
public final class MainMenuScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final String MENU_PATH = "ui/menu/";
    private static final String[] LABELS = {
        "NEW GAME",
        "CONTINUE FROM LAST SAVE",
        "TUTORIAL",
        "CONTROLS",
        "ABOUT",
        "EXIT"
    };

    private final CebuRisingWatersGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Texture background = new Texture(Gdx.files.internal("images/main-menu-bg.png"));
    private final Texture logo = new Texture(Gdx.files.internal(MENU_PATH + "title.png"));
    private final Texture frame = new Texture(Gdx.files.internal(MENU_PATH + "menu_frame.png"));
    private final BitmapFont buttonFont;
    private final BitmapFont titleFont;
    private final BitmapFont bodyFont;
    private final GlyphLayout layout = new GlyphLayout();

    private final Rectangle[] targets = new Rectangle[LABELS.length];
    private final Rectangle overwriteBtn = new Rectangle(376f, 232f, 240f, 56f);
    private final Rectangle cancelBtn = new Rectangle(664f, 232f, 240f, 56f);
    private final Vector2 pointer = new Vector2();

    private int selected = 0;
    private boolean confirmNewGame = false;
    private int modalSelected = 1; // Defaults to CANCEL for safety
    private boolean switched = false;

    private final InputAdapter inputHandler = new InputAdapter() {
        @Override public boolean mouseMoved(int screenX, int screenY) {
            updateHovered(screenX, screenY);
            return true;
        }

        @Override public boolean touchDown(int screenX, int screenY, int pointerId, int button) {
            if (button != Input.Buttons.LEFT || switched) return false;
            pointer.set(screenX, screenY);
            viewport.unproject(pointer);
            if (confirmNewGame) {
                if (overwriteBtn.contains(pointer)) {
                    startFreshCampaign();
                    return true;
                }
                if (cancelBtn.contains(pointer)) {
                    confirmNewGame = false;
                    return true;
                }
                return true;
            }
            for (int i = 0; i < targets.length; i++) {
                if (targets[i].contains(pointer)) {
                    if (isDisabled(i)) return true;
                    selected = i;
                    activate(i);
                    return true;
                }
            }
            return false;
        }
    };

    public MainMenuScreen(CebuRisingWatersGame game) {
        this.game = game;
        background.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        logo.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        frame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        buttonFont = makeFont(generator, 21);
        titleFont = makeFont(generator, 30);
        bodyFont = makeFont(generator, 19);
        generator.dispose();

        for (int i = 0; i < LABELS.length; i++) {
            targets[i] = new Rectangle(442f, 396f - i * 58f, 396f, 48f);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private static BitmapFont makeFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.kerning = true;
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        return generator.generateFont(p);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(inputHandler);
        game.getAudio().stopLevelAmbience();
        game.getAudio().playMenuMusic();
        if (isDisabled(selected)) selected = 0;
    }

    private boolean isDisabled(int index) {
        return index == 1 && !game.hasSave();
    }

    private void moveSelection(int step) {
        for (int attempt = 0; attempt < LABELS.length; attempt++) {
            selected = (selected + step + LABELS.length) % LABELS.length;
            if (!isDisabled(selected)) return;
        }
    }

    private void updateHovered(int screenX, int screenY) {
        pointer.set(screenX, screenY);
        viewport.unproject(pointer);
        if (confirmNewGame) {
            if (overwriteBtn.contains(pointer)) modalSelected = 0;
            else if (cancelBtn.contains(pointer)) modalSelected = 1;
            return;
        }
        for (int i = 0; i < targets.length; i++) {
            if (targets[i].contains(pointer) && !isDisabled(i)) {
                selected = i;
                return;
            }
        }
    }

    private void startFreshCampaign() {
        if (switched) return;
        switched = true;
        game.startNewGame();
        dispose();
    }

    private void activate(int index) {
        if (switched || isDisabled(index)) return;
        switch (index) {
            case 0:
                if (game.hasSave()) {
                    confirmNewGame = true;
                    modalSelected = 1;
                    return;
                }
                startFreshCampaign();
                return;
            case 1:
                switched = true;
                game.continueFromLastSave();
                break;
            case 2:
                switched = true;
                game.setScreen(new TalambanGameScreen(game, true));
                break;
            case 3:
                switched = true;
                game.setScreen(new InfoScreen(game, true));
                break;
            case 4:
                switched = true;
                game.setScreen(new InfoScreen(game, false));
                break;
            case 5:
                Gdx.app.exit();
                return;
            default:
                return;
        }
        dispose();
    }

    private void drawCentered(BitmapFont font, String text, float centerX, float baseline, Color color) {
        layout.setText(font, text);
        font.setColor(color);
        font.draw(batch, text, centerX - layout.width * 0.5f, baseline);
    }

    @Override public void render(float delta) {
        if (switched) return;

        if (confirmNewGame) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                confirmNewGame = false;
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)
                    || Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) {
                modalSelected = 1 - modalSelected;
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                    || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                if (modalSelected == 0) {
                    startFreshCampaign();
                    return;
                }
                confirmNewGame = false;
            }
        } else {
            if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) moveSelection(1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) moveSelection(-1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                    || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                activate(selected);
                if (switched) return;
            }
        }

        ScreenUtils.clear(0.04f, 0.08f, 0.13f, 1f);
        viewport.apply();
        camera.update();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.draw(background, 0, 0, WIDTH, HEIGHT);
        batch.draw(logo, 290, 490, 700, 210);
        batch.draw(frame, 409, 62, 462, 410);
        batch.end();

        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(pointer);

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < targets.length; i++) {
            Rectangle box = targets[i];
            boolean disabled = isDisabled(i);
            boolean highlighted = !confirmNewGame && !disabled
                    && (i == selected || box.contains(pointer));
            UiTheme.button(shapes, box.x, box.y, box.width, box.height, highlighted, disabled);
        }
        shapes.end();

        batch.begin();
        for (int i = 0; i < targets.length; i++) {
            Rectangle box = targets[i];
            boolean disabled = isDisabled(i);
            String label = LABELS[i];
            if (i == 1 && game.hasSave()) {
                label = "CONTINUE (MISSION " + game.getCheckpointMission() + ")";
            }
            drawCentered(buttonFont, label, box.x + box.width * 0.5f, box.y + 32f,
                    disabled ? UiTheme.MUTED : UiTheme.WHITE);
        }
        batch.end();

        if (confirmNewGame) {
            drawOverwriteDialog();
        }
    }

    private void drawOverwriteDialog() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.68f);
        shapes.rect(0f, 0f, WIDTH, HEIGHT);
        UiTheme.panel(shapes, 320f, 198f, 640f, 324f);
        UiTheme.frame(shapes, 348f, 424f, 584f, 70f, UiTheme.PANEL_ALT, UiTheme.BORDER);
        UiTheme.button(shapes, overwriteBtn.x, overwriteBtn.y, overwriteBtn.width, overwriteBtn.height,
                modalSelected == 0 || overwriteBtn.contains(pointer), false);
        UiTheme.button(shapes, cancelBtn.x, cancelBtn.y, cancelBtn.width, cancelBtn.height,
                modalSelected == 1 || cancelBtn.contains(pointer), false);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawCentered(titleFont, "OVERWRITE EXISTING SAVE?", 640f, 470f, UiTheme.GOLD);
        drawCentered(bodyFont, "Starting a new game will overwrite your last checkpoint,",
                640f, 376f, UiTheme.WHITE);
        drawCentered(bodyFont, "saved funds, and all purchased upgrades.",
                640f, 342f, UiTheme.MUTED);
        drawCentered(buttonFont, "OVERWRITE", overwriteBtn.x + overwriteBtn.width * 0.5f,
                overwriteBtn.y + 36f, UiTheme.RED);
        drawCentered(buttonFont, "CANCEL", cancelBtn.x + cancelBtn.width * 0.5f,
                cancelBtn.y + 36f, UiTheme.WHITE);
        batch.end();
    }

    @Override public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override public void hide() {
        if (Gdx.input.getInputProcessor() == inputHandler) Gdx.input.setInputProcessor(null);
    }

    @Override public void dispose() {
        hide();
        batch.dispose();
        shapes.dispose();
        background.dispose();
        logo.dispose();
        frame.dispose();
        buttonFont.dispose();
        titleFont.dispose();
        bodyFont.dispose();
    }
}