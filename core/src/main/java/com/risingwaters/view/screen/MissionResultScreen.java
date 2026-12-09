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
import com.risingwaters.mission.MissionResult;
import com.risingwaters.view.ui.UiTheme;

/** Final mission summary, checkpoint retry, and progression into the between mission shop. */
public final class MissionResultScreen extends ScreenAdapter {
    private static final float W = 1280f;
    private static final float H = 720f;

    private final CebuRisingWatersGame game;
    private final MissionResult result;
    private final int missionNumber;
    private final int nextMission;
    private final int routesCleared;
    private final int routesTotal;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(W, H, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Texture background;
    private final TextureRegion backgroundFrame;
    private final boolean frozenFrame;
    private final BitmapFont titleFont;
    private final BitmapFont labelFont;
    private final BitmapFont textFont;
    private final GlyphLayout layout = new GlyphLayout();
    private final Rectangle[] actions = new Rectangle[3];
    private final String[] labels;
    private final Vector2 mouse = new Vector2();
    private boolean switched;

    private final InputAdapter input = new InputAdapter() {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            if (button != Input.Buttons.LEFT) return false;
            mouse.set(x, y);
            viewport.unproject(mouse);
            for (int i = 0; i < actions.length; i++) {
                if (actions[i].contains(mouse)) {
                    activate(i);
                    return true;
                }
            }
            return false;
        }
    };

    public MissionResultScreen(CebuRisingWatersGame game, MissionResult result) {
        this(game, result, 1, 0, 0, null);
    }

    public MissionResultScreen(CebuRisingWatersGame game, MissionResult result,
                               int missionNumber, int routesCleared, int routesTotal) {
        this(game, result, missionNumber, routesCleared, routesTotal, null);
    }

    public MissionResultScreen(CebuRisingWatersGame game, MissionResult result,
                               int missionNumber, int routesCleared, int routesTotal, Pixmap lastFrame) {
        this.game = game;
        this.result = result;
        this.missionNumber = missionNumber;
        this.nextMission = game.getNextMissionAfter(missionNumber);
        this.routesCleared = routesCleared;
        this.routesTotal = routesTotal;

        this.labels = new String[] {
            result.isSuccess() ? "REPLAY" : "TRY AGAIN",
            nextMission > 0 ? "SHOP & NEXT" : "SHOP",
            "MAIN MENU"
        };

        frozenFrame = lastFrame != null;
        if (frozenFrame) {
            background = new Texture(lastFrame);
            backgroundFrame = new TextureRegion(background);
            backgroundFrame.flip(false, true);
        } else {
            String mapPath = missionNumber == 3 ? "maps/mission3/A.S Fortuna.png"
                    : missionNumber == 2 ? "maps/mission2/Banilad.png"
                    : "maps/mission1/Talamban.png";
            background = new Texture(Gdx.files.internal(mapPath));
            backgroundFrame = new TextureRegion(background);
        }
        background.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        FreeTypeFontGenerator g = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        titleFont = font(g, 34);
        labelFont = font(g, 21);
        textFont = font(g, 17);
        g.dispose();

        for (int i = 0; i < 3; i++) {
            actions[i] = new Rectangle(208f + i * 299f, 115f, 265f, 55f);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private static BitmapFont font(FreeTypeFontGenerator g, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.kerning = true;
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        return g.generateFont(p);
    }

    private void activate(int index) {
        if (switched) return;
        if (index == 1 && !result.isSuccess()) return;
        switched = true;
        if (index == 0) {
            game.setScreen(game.createMissionScreen(missionNumber));
        } else if (index == 1) {
            game.setScreen(new ShopScreen(game, nextMission));
        } else {
            game.setScreen(new MainMenuScreen(game));
        }
        dispose();
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(input);
        game.getAudio().stopLevelAmbience();
        if (result.isSuccess()) {
            game.getAudio().playVictoryMusic();
        } else {
            game.getAudio().playLossMusic();
        }
    }

    @Override public void hide() {
        if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null);
    }

    private void write(BitmapFont font, String text, float x, float y, Color color) {
        font.setColor(color);
        font.draw(batch, text, x, y);
    }

    private void center(BitmapFont font, String text, float x, float y, Color color) {
        layout.setText(font, text);
        write(font, text, x - layout.width / 2f, y, color);
    }

    private String title() {
        return missionNumber == 3 ? "A.S. FORTUNA  /  MISSION 3"
                : missionNumber == 2 ? "BANILAD  /  MISSION 2"
                : "TALAMBAN  /  MISSION 1";
    }

    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            activate(2);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            activate(0);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            activate(result.isSuccess() ? 1 : 0);
            return;
        }
        if (result.isSuccess() && Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            activate(1);
            return;
        }

        viewport.apply();
        camera.update();
        ScreenUtils.clear(0.055f, 0.085f, 0.13f, 1f);
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        if (frozenFrame) {
            batch.setColor(0.60f, 0.66f, 0.70f, 1f);
            batch.draw(backgroundFrame, 0, 0, W, H);
        } else {
            float scale = Math.max(W / background.getWidth(), H / background.getHeight());
            float bgW = background.getWidth() * scale;
            float bgH = background.getHeight() * scale;
            batch.setColor(0.57f, 0.64f, 0.67f, 1f);
            batch.draw(backgroundFrame, (W - bgW) * 0.5f, (H - bgH) * 0.5f, bgW, bgH);
        }
        batch.setColor(Color.WHITE);
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiTheme.panel(shapes, 160, 87, 960, 548);
        UiTheme.frame(shapes, 189, 511, 902, 95, UiTheme.PANEL_ALT, UiTheme.BORDER);
        UiTheme.frame(shapes, 189, 193, 902, 292, UiTheme.PANEL_ALT, UiTheme.MUTED);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);
        for (int i = 0; i < 3; i++) {
            boolean disabled = i == 1 && !result.isSuccess();
            UiTheme.button(shapes, actions[i].x, actions[i].y, actions[i].width, actions[i].height,
                    !disabled && actions[i].contains(mouse), disabled);
        }
        shapes.end();

        batch.begin();
        write(titleFont, result.isSuccess() ? "VICTORY!" : "GAME OVER...", 219, 577,
                result.isSuccess() ? UiTheme.MINT : UiTheme.RED);
        write(labelFont, title(), 219, 536, UiTheme.GOLD);
        write(textFont, UiTheme.shortText(result.getReason(), 85), 219, 451, UiTheme.WHITE);
        write(labelFont, "MISSION PERFORMANCE", 219, 410, UiTheme.GOLD);

        write(textFont, "Civilians saved:  " + result.getRescued() + " / " + result.getCivilians(),
                221, 374, UiTheme.WHITE);
        write(textFont, "Blocked drains unclogged:  " + result.getDrainsCleared() + " / " + result.getTotalDrains(),
                221, 337, UiTheme.WHITE);
        write(textFont, "Barriers deployed:  " + result.getBarriersPlaced(),
                221, 300, UiTheme.WHITE);

        String extraStat = missionNumber == 2
                ? "Traffic obstacles cleared:  " + routesCleared + " / " + routesTotal
                : missionNumber == 3
                ? "Relief sectors supplied:  " + routesCleared + " / " + routesTotal
                : "Repair kits used:  " + result.getKitsUsed();
        write(textFont, extraStat, 655, 374, UiTheme.WHITE);
        write(textFont, "Boat / Player HP:  " + result.getBoatHealth() + " / " + result.getPlayerHealth(),
                655, 337, UiTheme.WHITE);
        int minutes = (int) result.getSeconds() / 60;
        int seconds = (int) result.getSeconds() % 60;
        write(textFont, String.format("Time:  %02d:%02d", minutes, seconds),
                655, 300, UiTheme.WHITE);

        String checkpointNote = result.isSuccess()
                ? (nextMission > 0 ? "Checkpoint saved: Mission " + nextMission : "All campaign missions completed!")
                : "Try again from Mission " + missionNumber + " checkpoint";
        write(textFont, checkpointNote, 221, 239, UiTheme.MUTED);
        write(textFont, "Funds earned: " + result.getReward() + "   |   Balance: " + game.getFunds(),
                655, 239, UiTheme.GOLD);

        for (int i = 0; i < 3; i++) {
            boolean disabled = i == 1 && !result.isSuccess();
            center(labelFont, labels[i], actions[i].x + actions[i].width / 2f,
                    actions[i].y + 36, disabled ? UiTheme.MUTED : UiTheme.WHITE);
        }
        batch.end();
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }

    @Override public void dispose() {
        hide();
        titleFont.dispose();
        labelFont.dispose();
        textFont.dispose();
        background.dispose();
        shapes.dispose();
        batch.dispose();
    }
}