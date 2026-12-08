package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;

/** Main menu with individually clickable, pixel-art UI assets. */
public final class MainMenuScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final int COUNT = 6;
    private static final String MENU_PATH = "ui/menu/";

    private final CebuRisingWatersGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Texture background = new Texture(Gdx.files.internal("images/main-menu-bg.png"));
    private final Texture logo = new Texture(Gdx.files.internal(MENU_PATH + "title.png"));
    private final Texture frame = new Texture(Gdx.files.internal(MENU_PATH + "menu_frame.png"));
    private final Texture[] idle = new Texture[COUNT];
    private final Texture[] active = new Texture[COUNT];
    private final Rectangle[] targets = new Rectangle[COUNT];
    private final Vector2 pointer = new Vector2();
    private final InputAdapter inputHandler = new InputAdapter() {
        @Override public boolean mouseMoved(int screenX, int screenY) {
            updateHovered(screenX, screenY);
            return true;
        }
        @Override public boolean touchDown(int screenX, int screenY, int pointerId, int button) {
            if (button != Input.Buttons.LEFT) return false;
            pointer.set(screenX, screenY);
            viewport.unproject(pointer);
            for (int i = 0; i < targets.length; i++) {
                if (targets[i].contains(pointer)) {
                    selected = i;
                    activate(i);
                    return true;
                }
            }
            return false;
        }
    };
    private int selected = 0;

    public MainMenuScreen(CebuRisingWatersGame game) {
        this.game = game;
        background.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        logo.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        frame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        for (int i = 0; i < COUNT; i++) {
            idle[i] = new Texture(Gdx.files.internal(MENU_PATH + "button_" + i + "_idle.png"));
            active[i] = new Texture(Gdx.files.internal(MENU_PATH + "button_" + i + "_active.png"));
            idle[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            active[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            targets[i] = new Rectangle(442f, 386f - i * 61f, 396f, 54f);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(inputHandler);
    }

    private void updateHovered(int screenX, int screenY) {
        pointer.set(screenX, screenY);
        viewport.unproject(pointer);
        for (int i = 0; i < targets.length; i++) {
            if (targets[i].contains(pointer)) {
                selected = i;
                return;
            }
        }
    }

    private void activate(int index) {
        switch (index) {
            case 0:
                game.setScreen(new TalambanGameScreen(game, !game.isTutorialCompleted()));
                break;
            case 1:
                game.setScreen(new MissionSelectScreen(game));
                break;
            case 2:
                game.setScreen(new ShopScreen(game));
                break;
            case 3:
                game.setScreen(new InfoScreen(game, true));
                break;
            case 4:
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

    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) selected = (selected + 1) % COUNT;
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) selected = (selected + COUNT - 1) % COUNT;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            activate(selected);
            return;
        }

        ScreenUtils.clear(0.04f, 0.08f, 0.13f, 1f);
        viewport.apply();
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.draw(background, 0, 0, WIDTH, HEIGHT);
        batch.draw(logo, 290, 490, 700, 210);
        batch.draw(frame, 409, 62, 462, 410);
        for (int i = 0; i < targets.length; i++) {
            Rectangle box = targets[i];
            batch.draw(i == selected ? active[i] : idle[i], box.x, box.y, box.width, box.height);
        }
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
        background.dispose();
        logo.dispose();
        frame.dispose();
        for (Texture tex : idle) if (tex != null) tex.dispose();
        for (Texture tex : active) if (tex != null) tex.dispose();
    }
}
