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

/** Final mission statistics and actions, without changing reward calculations. */
public final class MissionResultScreen extends ScreenAdapter {
    private static final float W = 1280f, H = 720f;
    private final CebuRisingWatersGame game;
    private final MissionResult result;
    private final int missionNumber, routesCleared, routesTotal;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(W, H, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Texture background;
    private final TextureRegion backgroundFrame;
    private final boolean frozenFrame;
    private final BitmapFont titleFont, labelFont, textFont;
    private final GlyphLayout layout = new GlyphLayout();
    private final Rectangle[] actions = new Rectangle[3];
    private final String[] labels = {"RETRY", "SHOP", "MAIN MENU"};
    private final Vector2 mouse = new Vector2();
    private boolean switched;
    private final InputAdapter input = new InputAdapter() {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            if (button != Input.Buttons.LEFT) return false;
            mouse.set(x, y); viewport.unproject(mouse);
            for (int i = 0; i < actions.length; i++) {
                if (actions[i].contains(mouse)) { activate(i); return true; }
            }
            return false;
        }
    };

    public MissionResultScreen(CebuRisingWatersGame game, MissionResult result) {
        this(game, result, 1, 0, 0);
        game.getAudio().stopLevelAmbience();
        if (result.isSuccess()) {
            game.getAudio().playVictoryMusic();
        } else {
            game.getAudio().playLossMusic();
        }
    }

    public MissionResultScreen(CebuRisingWatersGame game, MissionResult result,
                               int missionNumber, int routesCleared, int routesTotal) {
        this(game, result, missionNumber, routesCleared, routesTotal, null);
    }
    public MissionResultScreen(CebuRisingWatersGame game, MissionResult result,
                               int missionNumber, int routesCleared, int routesTotal, Pixmap lastFrame) {
        this.game = game; this.result = result; this.missionNumber = missionNumber;
        this.routesCleared = routesCleared; this.routesTotal = routesTotal;
        frozenFrame = lastFrame != null;
        if (frozenFrame) {
            background = new Texture(lastFrame);
            backgroundFrame = new TextureRegion(background);
            backgroundFrame.flip(false, true); // OpenGL frame buffer has a bottom-left origin.
        } else {
            String mapPath = missionNumber == 3 ? "maps/mission3/A.S Fortuna.png"
                    : missionNumber == 2 ? "maps/mission2/Banilad.png"
                    : "maps/mission1/Talamban.png";
            background = new Texture(Gdx.files.internal(mapPath));
            backgroundFrame = new TextureRegion(background);
        }
        background.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        FreeTypeFontGenerator g = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        titleFont = font(g, 34); labelFont = font(g, 21); textFont = font(g, 17); g.dispose();
        for (int i = 0; i < 3; i++) actions[i] = new Rectangle(208 + i * 299, 115, 265, 55);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }
    private static BitmapFont font(FreeTypeFontGenerator g, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size; p.kerning = true;
        p.minFilter = Texture.TextureFilter.Linear; p.magFilter = Texture.TextureFilter.Linear;
        return g.generateFont(p);
    }
    private void activate(int index) {
        if (switched) return;
        if (index == 1 && !result.isSuccess()) return;
        switched = true;
        if (index == 0) game.setScreen(missionNumber == 2 ? new BaniladColonGameScreen(game)
                : missionNumber == 3 ? new FortunaGameScreen(game) : new TalambanGameScreen(game));
        else if (index == 1) game.setScreen(new ShopScreen(game));
        else game.setScreen(new MainMenuScreen(game));
        dispose();
    }
    @Override public void show() { Gdx.input.setInputProcessor(input); }
    @Override public void hide() { if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }
    private void write(BitmapFont font, String text, float x, float y, Color color) {
        font.setColor(color); font.draw(batch, text, x, y);
    }
    private void center(BitmapFont font, String text, float x, float y, Color color) {
        layout.setText(font, text); write(font, text, x - layout.width / 2, y, color);
    }
    private String title() { return missionNumber == 3 ? "A.S. FORTUNA  /  MISSION 3"
            : missionNumber == 2 ? "BANILAD  /  MISSION 2" : "TALAMBAN  /  MISSION 1"; }
    @Override public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { activate(2); return; }
        if (result.isSuccess() && (Gdx.input.isKeyJustPressed(Input.Keys.S)
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER))) { activate(1); return; }
        viewport.apply(); camera.update();
        ScreenUtils.clear(0.055f, 0.085f, 0.13f, 1f);
        batch.setProjectionMatrix(camera.combined); batch.begin();
        // The actual last gameplay frame stays frozen at the same camera location.
        if (frozenFrame) {
            batch.setColor(0.60f, 0.66f, 0.70f, 1f);
            batch.draw(backgroundFrame, 0, 0, W, H);
        } else {
            float scale = Math.max(W / background.getWidth(), H / background.getHeight());
            float bgW = background.getWidth() * scale, bgH = background.getHeight() * scale;
            batch.setColor(0.57f, 0.64f, 0.67f, 1f);
            batch.draw(backgroundFrame, (W - bgW) * 0.5f, (H - bgH) * 0.5f, bgW, bgH);
        }
        batch.setColor(Color.WHITE);
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // Compact result panel; details have their own inner frame.
        UiTheme.panel(shapes, 160, 87, 960, 548);
        UiTheme.frame(shapes, 189, 511, 902, 95, UiTheme.PANEL_ALT, UiTheme.BORDER);
        UiTheme.frame(shapes, 189, 193, 902, 292, UiTheme.PANEL_ALT, UiTheme.MUTED);
        mouse.set(Gdx.input.getX(), Gdx.input.getY()); viewport.unproject(mouse);
        for (int i = 0; i < 3; i++) {
            UiTheme.button(shapes, actions[i].x, actions[i].y, actions[i].width, actions[i].height,
                    actions[i].contains(mouse), i == 1 && !result.isSuccess());
        }
        shapes.end();

        batch.begin();
        write(titleFont, result.isSuccess() ? "MISSION COMPLETE" : "MISSION FAILED", 219, 577,
                result.isSuccess() ? UiTheme.MINT : UiTheme.RED);
        write(labelFont, title(), 219, 536, UiTheme.GOLD);
        write(textFont, UiTheme.shortText(result.getReason(), 85), 219, 451, UiTheme.WHITE);
        write(labelFont, "MISSION PERFORMANCE", 219, 410, UiTheme.GOLD);

        // Two balanced columns, with extra bottom padding above the action row.
        write(textFont, "Civilians evacuated:  " + result.getRescued() + " / " + result.getCivilians(), 221, 374, UiTheme.WHITE);
        write(textFont, "Garbage cleared:  " + result.getGarbageCleared() + " / " + result.getTotalGarbage(), 221, 337, UiTheme.WHITE);
        write(textFont, "Drainage cleared:  " + result.getDrainsCleared() + " / " + result.getTotalDrains(), 221, 300, UiTheme.WHITE);
        write(textFont, missionNumber == 2 ? "Routes cleared:  " + routesCleared + " / " + routesTotal
                : missionNumber == 3 ? "Relief sectors:  " + routesCleared + " / " + routesTotal
                : "Barriers placed:  " + result.getBarriersPlaced(), 655, 374, UiTheme.WHITE);
        write(textFont, "Boat / Player HP:  " + result.getBoatHealth() + " / " + result.getPlayerHealth(), 655, 337, UiTheme.WHITE);
        int minutes = (int)result.getSeconds() / 60, seconds = (int)result.getSeconds() % 60;
        write(textFont, String.format("Time:  %02d:%02d", minutes, seconds), 655, 300, UiTheme.WHITE);
        write(textFont, "Repair kits: " + result.getKitsUsed() + "   |   Cleaners: " + result.getCleanersUsed(), 221, 239, UiTheme.MUTED);
        write(textFont, "Funds earned: " + result.getReward() + "   |   Balance: " + game.getFunds(), 655, 239, UiTheme.GOLD);
        for (int i = 0; i < 3; i++) center(labelFont, labels[i], actions[i].x + actions[i].width / 2f,
                actions[i].y + 36, i == 1 && !result.isSuccess() ? UiTheme.MUTED : UiTheme.WHITE);
        batch.end();
    }
    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() {
        titleFont.dispose(); labelFont.dispose(); textFont.dispose();
        background.dispose(); shapes.dispose(); batch.dispose();
    }
    
}
