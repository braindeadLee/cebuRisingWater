package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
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
import com.risingwaters.shop.Shop;
import com.risingwaters.view.ui.UiTheme;

// Between mission upgrade shop leading straight into the next campaign mission.
public final class ShopScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final float LEFT = 112f;
    private static final float ROW_X = 136f;
    private static final float ROW_W = 1008f;
    private static final float ROW_H = 61f;
    private static final float ROW_STEP = 70f;
    private static final float ROW_TOP = 510f;
    private static final String[] ICONS = {
        "capacity", "speed", "health", "repair", "barrier", "volunteer"
    };
    private static final Color PANEL = Color.valueOf("0C2235");
    private static final Color ROW = Color.valueOf("173344");
    private static final Color ROW_ALT = Color.valueOf("193A49");
    private static final Color HOVER = Color.valueOf("235264");
    private static final Color EDGE = Color.valueOf("547684");
    private static final Color DULL = Color.valueOf("79919A");
    private static final Color DARK = Color.valueOf("071725");

    private final CebuRisingWatersGame game;
    private final int nextMission;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 pointer = new Vector2();
    private final Texture background = new Texture(Gdx.files.internal("images/main-menu-bg.png"));
    private final Texture[] icons = new Texture[ICONS.length];
    private final BitmapFont titleFont;
    private final BitmapFont labelFont;
    private final BitmapFont bodyFont;
    private final BitmapFont smallFont;
    private final Rectangle menuButton = new Rectangle(ROW_X, 42f, 260f, 52f);
    private final Rectangle nextButton = new Rectangle(ROW_X + ROW_W - 360f, 42f, 360f, 52f);
    private boolean switched = false;

    public ShopScreen(CebuRisingWatersGame game) {
        this(game, game.hasSave() ? game.getCheckpointMission() : 0);
    }

    public ShopScreen(CebuRisingWatersGame game, int nextMission) {
        this.game = game;
        this.nextMission = nextMission;
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                Gdx.files.internal("fonts/Roboto-Bold.ttf"));
        titleFont = makeFont(generator, 32);
        labelFont = makeFont(generator, 21);
        bodyFont = makeFont(generator, 17);
        smallFont = makeFont(generator, 14);
        generator.dispose();
        background.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        for (int i = 0; i < icons.length; i++) {
            icons[i] = new Texture(Gdx.files.internal("ui/icons/" + ICONS[i] + ".png"));
            icons[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override
    public void show() {
        game.getAudio().stopLevelAmbience();
        game.getAudio().playMenuMusic();
    }

    private BitmapFont makeFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter settings =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
        settings.size = size;
        settings.color = Color.WHITE;
        settings.minFilter = Texture.TextureFilter.Linear;
        settings.magFilter = Texture.TextureFilter.Linear;
        settings.kerning = true;
        BitmapFont font = generator.generateFont(settings);
        font.getData().markupEnabled = false;
        return font;
    }

    private float rowY(int index) {
        return ROW_TOP - index * ROW_STEP;
    }

    private String nextButtonLabel() {
        if (nextMission == 2) return "NEXT: BANILAD (MISSION 2)";
        if (nextMission == 3) return "NEXT: A.S. FORTUNA (MISSION 3)";
        if (nextMission == 1) return "START MISSION 1";
        return "FINISH CAMPAIGN";
    }

    private void goToMenu() {
        if (switched) return;
        switched = true;
        game.setScreen(new MainMenuScreen(game));
        dispose();
    }

    private void proceedNext() {
        if (switched) return;
        switched = true;
        if (nextMission >= 1 && nextMission <= CebuRisingWatersGame.TOTAL_MISSIONS) {
            game.setScreen(game.createMissionScreen(nextMission));
        } else {
            game.setScreen(new MainMenuScreen(game));
        }
        dispose();
    }

    @Override
    public void render(float delta) {
        if (switched) return;

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            goToMenu();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            proceedNext();
            return;
        }

        Shop shop = game.getShop();
        int upgradeCount = Math.min(shop.getUpgrades().size, icons.length);
        for (int i = 0; i < upgradeCount; i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)
                    || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_1 + i)) {
                game.buyUpgrade(i);
            }
        }

        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(pointer);
        int hover = -1;
        if (pointer.x >= ROW_X && pointer.x <= ROW_X + ROW_W) {
            for (int i = 0; i < upgradeCount; i++) {
                if (pointer.y >= rowY(i) && pointer.y <= rowY(i) + ROW_H) {
                    hover = i;
                    break;
                }
            }
        }
        if (Gdx.input.justTouched()) {
            if (hover >= 0) {
                game.buyUpgrade(hover);
            } else if (menuButton.contains(pointer)) {
                goToMenu();
                return;
            } else if (nextButton.contains(pointer)) {
                proceedNext();
                return;
            }
        }

        viewport.apply();
        camera.update();
        ScreenUtils.clear(0.035f, 0.07f, 0.11f, 1f);
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setColor(0.78f, 0.86f, 0.93f, 1f);
        batch.draw(background, 0, 0, WIDTH, HEIGHT);
        batch.setColor(Color.WHITE);
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawFrame(LEFT, 22, 1056, 676, PANEL, UiTheme.GOLD, 4);
        drawFrame(ROW_X, 583, ROW_W, 103, ROW, EDGE, 2);
        drawFrame(ROW_X + 14, 588, 260, 29, Color.valueOf("07575C"), UiTheme.MINT, 2);

        for (int i = 0; i < upgradeCount; i++) {
            Shop.Upgrade upgrade = shop.getUpgrades().get(i);
            int level = shop.getLevel(i);
            int max = upgrade.getMaxLevel();
            float y = rowY(i);
            Color fill = i == hover ? HOVER : i % 2 == 0 ? ROW : ROW_ALT;
            drawFrame(ROW_X, y, ROW_W, ROW_H, fill, i == hover ? UiTheme.GOLD : EDGE, 2);

            shapes.setColor(DARK);
            shapes.rect(ROW_X + 8, y + 7, 55, ROW_H - 14);
            shapes.setColor(EDGE);
            shapes.rect(ROW_X + 74, y + 9, 2, ROW_H - 18);
            shapes.setColor(DULL);
            shapes.rect(ROW_X + 654, y + 11, 1, ROW_H - 22);

            float bx = ROW_X + 667;
            float by = y + 14;
            shapes.setColor(DARK);
            shapes.rect(bx, by, 103, 10);
            for (int piece = 0; piece < max; piece++) {
                shapes.setColor(piece < level ? UiTheme.MINT : Color.valueOf("375563"));
                float width = (101f - (max - 1) * 2f) / max;
                shapes.rect(bx + 1 + piece * (width + 2), by + 1, width, 8);
            }
            boolean maxed = level >= max;
            boolean affordable = game.getFunds() >= shop.getCost(i);
            drawFrame(ROW_X + 817, y + 10, 180, 41,
                    maxed ? DARK : affordable ? Color.valueOf("075C60") : Color.valueOf("293B48"),
                    maxed ? UiTheme.MINT : affordable ? UiTheme.GOLD : DULL, 2);
        }

        drawFrame(ROW_X, 108, ROW_W, 38, ROW_ALT, EDGE, 2);
        UiTheme.button(shapes, menuButton.x, menuButton.y, menuButton.width, menuButton.height,
                menuButton.contains(pointer), false);
        UiTheme.button(shapes, nextButton.x, nextButton.y, nextButton.width, nextButton.height,
                nextButton.contains(pointer), false);
        shapes.end();

        batch.begin();
        drawText(titleFont, "RESPONSE EQUIPMENT SHOP", ROW_X + 26, 650, UiTheme.WHITE);
        drawText(bodyFont, "FUNDS", ROW_X + 28, 596, UiTheme.WHITE);
        drawText(labelFont, formatFunds(game.getFunds()), ROW_X + 111, 597, UiTheme.GOLD);
        drawText(smallFont, "Choose an upgrade  |  Keys 1 to 6", ROW_X + 735, 597, UiTheme.MUTED);

        for (int i = 0; i < upgradeCount; i++) {
            Shop.Upgrade upgrade = shop.getUpgrades().get(i);
            int level = shop.getLevel(i);
            int max = upgrade.getMaxLevel();
            float y = rowY(i);
            batch.draw(icons[i], ROW_X + 11, y + 6, 48, 48);
            drawText(labelFont, upgrade.getName(), ROW_X + 90, y + 43, UiTheme.WHITE);
            drawText(bodyFont, upgrade.getDescription(), ROW_X + 91, y + 22, UiTheme.MUTED);
            drawText(bodyFont, "Lv " + level + "/" + max, ROW_X + 669, y + 40, UiTheme.GOLD);
            boolean maxed = level >= max;
            boolean affordable = game.getFunds() >= shop.getCost(i);
            drawCentered(bodyFont,
                    maxed ? "MAX" : "Cost " + formatFunds(shop.getCost(i)),
                    ROW_X + 817, y + 27, 180,
                    maxed ? UiTheme.MINT : affordable ? UiTheme.WHITE : DULL);
        }

        drawText(bodyFont, fitText(shop.getMessage(), 68), ROW_X + 15, 121, UiTheme.MINT);
        drawCentered(labelFont, "MAIN MENU", menuButton.x, menuButton.y + 34f, menuButton.width, UiTheme.WHITE);
        drawCentered(labelFont, nextButtonLabel(), nextButton.x, nextButton.y + 34f, nextButton.width, UiTheme.GOLD);
        batch.end();
    }

    private void drawFrame(float x, float y, float w, float h, Color fill, Color border, int thickness) {
        shapes.setColor(DARK);
        shapes.rect(x + 4, y - 4, w, h);
        shapes.setColor(border);
        shapes.rect(x + 5, y, w - 10, h);
        shapes.rect(x, y + 5, w, h - 10);
        shapes.setColor(fill);
        shapes.rect(x + thickness + 5, y + thickness, w - 2 * (thickness + 5), h - 2 * thickness);
        shapes.rect(x + thickness, y + thickness + 5, w - 2 * thickness, h - 2 * (thickness + 5));
    }

    private void drawText(BitmapFont font, String text, float x, float baseline, Color color) {
        font.setColor(color);
        font.draw(batch, text, x, baseline);
    }

    private void drawCentered(BitmapFont font, String text, float x, float baseline, float width, Color color) {
        layout.setText(font, text);
        drawText(font, text, x + (width - layout.width) / 2f, baseline, color);
    }

    private String formatFunds(int funds) {
        return String.format(java.util.Locale.US, "%,d", funds);
    }

    private String fitText(String text, int maxChars) {
        if (text == null) return "";
        return text.length() <= maxChars ? text : text.substring(0, maxChars - 3) + "...";
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        titleFont.dispose();
        labelFont.dispose();
        bodyFont.dispose();
        smallFont.dispose();
        shapes.dispose();
        batch.dispose();
        background.dispose();
        for (Texture icon : icons) icon.dispose();
    }
}