package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Align;
import com.risingwaters.view.dialogue.DialogueScript;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.risingwaters.CebuRisingWatersGame;
import com.risingwaters.ability.MoraleBoost;
import com.risingwaters.audio.AudioManager;
import com.risingwaters.controller.RescueController;
import com.risingwaters.controller.ResourceController;
import com.risingwaters.controller.TrafficController;
import com.risingwaters.event.FlashFloodEvent;
import com.risingwaters.mission.BaniladColonMission;
import com.risingwaters.mission.FortunaMission;
import com.risingwaters.mission.Mission;
import com.risingwaters.mission.MissionObjective;
import com.risingwaters.mission.MissionResult;
import com.risingwaters.mission.TalambanMission;
import com.risingwaters.model.Civilian;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.CleanupTarget;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.model.TrafficObstacle;
import com.risingwaters.shop.Shop;
import com.risingwaters.system.FloodSystem;
import com.risingwaters.view.render.GameSprites;
import com.risingwaters.view.render.WorldPropSprites;

// Shared rescue gameplay screen for the isolated tutorial and the three campaign missions.
public class TalambanGameScreen extends ScreenAdapter {
    private static final String MAP_PATH = "maps/mission1/Talamban.tmx";
    private static final String TUTORIAL_MAP_PATH = "maps/tutorial/tutorial_training.tmx";
    private static final String FONT_PATH = "fonts/Roboto-Bold.ttf";

    private static final float VIEW_WIDTH = 960f;
    private static final float VIEW_HEIGHT = 540f;
    private static final float CAMERA_PLAYER_SCALE = 15f;
    private static final float CAMERA_FOLLOW_SPEED = 7f;
    private static final float SPEED = 215f;
    private static final float PLAYER_SIZE = 27f;
    private static final float FOOT_KNOCKBACK_SPEED = 145f;
    private static final float FOOT_KNOCKBACK_DRAG = 11f;
    private static final float PLAYER_WATER_DAMAGE_INTERVAL = 2.0f;
    private static final int PLAYER_MAX_HEALTH = 3;

    private static final float POPUP_FADE_IN = 0.4f;
    private static final float POPUP_HOLD = 1.0f;
    private static final float POPUP_FADE_OUT = 0.6f;
    private static final float POPUP_TOTAL = POPUP_FADE_IN + POPUP_HOLD + POPUP_FADE_OUT;
    private static final float POPUP_SPEED = 28f;
    private static final float END_BANNER_DURATION = 2.6f;

    private static final int RAIN_LIGHT_COUNT = 70;
    private static final int RAIN_HEAVY_COUNT = 165;
    private static final int RAIN_SPLASH_COUNT = 42;
    private static final int FLOW_ARROW_COUNT = 54;

    private static final Color LIGHT_RED = new Color(1.0f, 0.42f, 0.44f, 1f);
    private static final Color LIGHT_GREEN = new Color(0.48f, 0.96f, 0.56f, 1f);
    private static final Color LIGHT_BLUE = new Color(0.48f, 0.84f, 1.0f, 1f);
    private static final Color ORANGE_WARN = new Color(1.0f, 0.66f, 0.25f, 1f);
    private static final Color DISABLED_GRAY = new Color(0.54f, 0.58f, 0.63f, 0.88f);
    private static final Color FLOW_CALM_COLOR = new Color(0.76f, 0.94f, 1.0f, 1f);
    private static final Color FLOW_HARSH_COLOR = new Color(0.05f, 0.28f, 0.98f, 1f);

    private static final String[] DAMAGE_QUIPS = {"Ouch!", "Arayy!", "Tangina!"};
    private static final String[] DEEP_WATER_QUIPS = {"Too deep!", "Water's too high!", "Arayy!"};
    private static final String[] RESCUE_QUIPS = {"Oh thank you!", "Hay salamat!"};
    private static final String[] UNLOAD_QUIPS = {"Safe and sound!", "Salamat kaayo!", "Nakaabot ra gyud!"};
    private static final String[] REPAIR_QUIPS = {"Patching her up!", "Good as new!"};
    private static final String[] FULL_BOAT_QUIPS = {"Boat is full!", "No more room!"};
    private static final String[] FLOOD_SURGE_QUIPS = {"Flash flood incoming!", "Hold steady!"};

    private enum MarkerType {
        CIVILIAN,
        TRAFFIC,
        SUPPLY,
        ZONE
    }

    private static final class OffscreenMarker {
        MarkerType type;
        String id;
        boolean priorityOne;
        float iconX, iconY;
        float iconW, iconH;
        float circleRadius;
        float dirX, dirY;
    }

    private static final class FloatingPopup {
        String text;
        float worldX, worldY;
        float vx, vy;
        Color color;
        float age;

        float alpha() {
            if (age < POPUP_FADE_IN) return MathUtils.clamp(age / POPUP_FADE_IN, 0f, 1f);
            if (age < POPUP_FADE_IN + POPUP_HOLD) return 1f;
            float fadeElapsed = age - (POPUP_FADE_IN + POPUP_HOLD);
            return MathUtils.clamp(1f - fadeElapsed / POPUP_FADE_OUT, 0f, 1f);
        }
    }

    private static final class RainDrop {
        float x, y;
        float depth;
        float length;
        float speed;
    }

    private static final class RainSplash {
        float worldX, worldY;
        float age, maxAge;
        float maxRadius;
        boolean active;
    }

    private static final class FlowArrow {
        float worldX, worldY;
        float age, lifetime;
        float lengthScale;
        boolean active;
    }

    private final int missionNumber;
    private final boolean tutorial;
    private final boolean missionOne;
    private final boolean missionTwo;
    private final boolean missionThree;
    private ResourceController resources;
    private TrafficController traffic;
    private Rectangle tutorialCheckpoint = new Rectangle();
    private boolean tutorialWalked;
    private boolean tutorialLaunched;
    private boolean tutorialRepaired;
    private boolean tutorialBoatDamaged;

    // Dialogue sections pause gameplay and resume from the same mission state.
    private DialogueScript dialogueScript;
    private Texture captainPortrait;
    private final Array<String> dialogueQueue = new Array<>();
    private String[] activeDialogueLines = new String[0];
    private int activeDialogueLine;
    private boolean dialoguePaused;
    private boolean finishDialogueQueued;
    private boolean tutorialCheckpointSpoken;
    private boolean tutorialBoatSpoken;
    private boolean tutorialRescueSpoken;
    private boolean tutorialRepairSpoken;
    private boolean tutorialCleanupSpoken;
    private boolean rescueSpoken;
    private boolean cleanupSpoken;
    private boolean floodSpoken;
    private boolean trafficFirstSpoken;
    private boolean trafficAllSpoken;
    private int lastTrafficCleared;
    private boolean firstSupplySpoken;
    private boolean firstDeliverySpoken;
    private boolean sectorsSpoken;
    private int lastCompletedSectors;

    private final CebuRisingWatersGame game;
    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapes;
    private GameSprites sprites;
    private WorldPropSprites props;
    private float spriteTime;
    private int playerFacing = 0;
    private int boatFacing = 3;
    private boolean playerWalking;
    private boolean boatMoving;
    private SpriteBatch batch;

    private BitmapFont debugFont;
    private BitmapFont objectiveFont;
    private BitmapFont timerFont;
    private BitmapFont announcementFont;
    private BitmapFont promptFont;
    private BitmapFont healthFont;
    private BitmapFont abilityKeyFont;
    private BitmapFont abilityLabelFont;
    private BitmapFont bannerTitleFont;
    private BitmapFont bannerSubFont;
    private final GlyphLayout glyph = new GlyphLayout();
    private final Vector3 projVec = new Vector3();
    private final Vector2 promptScreenPos = new Vector2();

    private float mapWidth;
    private float mapHeight;
    private float safeSpawnX;
    private float safeSpawnY;
    private float prevCamX;
    private float prevCamY;
    private final Rectangle player = new Rectangle();
    private final Array<Rectangle> walls = new Array<>();
    private final Rectangle evacuationGate = new Rectangle();
    private final Rectangle unloadZone = new Rectangle();
    private final Vector2 input = new Vector2();
    private final Vector2 activeInputDir = new Vector2();
    private final Vector2 playerVelocity = new Vector2();
    private final Vector2 playerKnockback = new Vector2();
    private float playerKnockbackCooldown;
    private final Vector2 arrowCurrent = new Vector2();
    private final Vector2 arrowDir = new Vector2();
    private final Vector2 arrowWaterDir = new Vector2();
    private final Color arrowColor = new Color();
    private final Vector2 tempFlow = new Vector2();
    private final Color tempFlowColor = new Color();

    private boolean debugHud = false;
    private boolean collisionDebug = false;
    private boolean floodDebug = false;
    private boolean disposed = false;

    private RescueController rescue;
    private OrthographicCamera hudCamera;
    private ScreenViewport hudViewport;
    private RescueBoat boat;
    private FloodSystem flood;
    private final Vector2 current = new Vector2();
    private float collisionCooldown;
    private int playerHealth = PLAYER_MAX_HEALTH;
    private int repairKits;
    private String healthMessage = "Stay in the boat when the water is deep.";
    private boolean drivingBoat;
    private boolean boatSummoned;
    private Mission mission;
    private final MoraleBoost moraleBoost = new MoraleBoost();
    private final FlashFloodEvent flashFlood = new FlashFloodEvent();
    private boolean wasFlashFloodActive;
    private CleanupTarget cleaningTarget;
    private float cleaningProgress;
    private static final float CLEANUP_RANGE = 98f;
    private final Texture hudSupplyIcon = new Texture(Gdx.files.internal("sprites/worldprops/supply_crate.png"));
    private final Texture hudZoneIcon = new Texture(Gdx.files.internal("sprites/worldprops/relief_zone.png"));
    private String abilityMessage = "Shift: Morale Boost | F: Repair | C: Cleanup";
    private float waterDamageCooldown;
    private String boatMessage = "Press E at the evacuation gate to launch your rescue boat.";

    // Button context prompt state (including full boat greyed out and text only hurt shake)
    private String promptLabel = "";
    private String promptKey = "E";
    private float promptTargetX;
    private float promptTargetY;
    private float promptAlpha;
    private boolean promptDisabled;
    private float promptHurtTimer;
    private float promptShakeX;
    private float promptShakeY;

    // Context feedback for unavailable actions.
    private String redHelperText = "";
    private float redHelperTimer;
    private float redHelperShakeX;
    private float redHelperShakeY;

    // Foreground rain, splashes, and staggered water flow arrows
    private final RainDrop[] rainDrops = new RainDrop[RAIN_HEAVY_COUNT];
    private final RainSplash[] rainSplashes = new RainSplash[RAIN_SPLASH_COUNT];
    private final FlowArrow[] flowArrows = new FlowArrow[FLOW_ARROW_COUNT];
    private float stormIntensity;

    // Centered Victory / Game Over banner prior to MissionResultScreen
    private MissionResult pendingResult;
    private float endBannerTimer;

    private final Array<OffscreenMarker> offscreenMarkers = new Array<>();
    private final Array<FloatingPopup> popups = new Array<>();

    public TalambanGameScreen(CebuRisingWatersGame game) {
        this(game, false);
    }

    public TalambanGameScreen(CebuRisingWatersGame game, boolean tutorial) {
        this(game, tutorial ? 0 : 1);
    }

    protected TalambanGameScreen(CebuRisingWatersGame game, int missionNumber) {
        this.game = game;
        this.missionNumber = missionNumber;
        this.tutorial = missionNumber == 0;
        this.missionOne = missionNumber == 1;
        this.missionTwo = missionNumber == 2;
        this.missionThree = missionNumber == 3;

        map = new TmxMapLoader().load(tutorial ? TUTORIAL_MAP_PATH
                : missionTwo ? "maps/mission2/Banilad.tmx"
                : missionThree ? "maps/mission3/A.S Fortuna.tmx" : MAP_PATH);
        mapWidth = ((Number) map.getProperties().get("width")).floatValue()
                * ((Number) map.getProperties().get("tilewidth")).floatValue();
        mapHeight = ((Number) map.getProperties().get("height")).floatValue()
                * ((Number) map.getProperties().get("tileheight")).floatValue();
        mapRenderer = new OrthogonalTiledMapRenderer(map, 1f);
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
        shapes = new ShapeRenderer();
        sprites = new GameSprites();
        props = new WorldPropSprites();
        batch = new SpriteBatch();
        initFonts();
        dialogueScript = new DialogueScript(
                Gdx.files.internal("dialogue/tutorial_missions_1_3.txt").readString("UTF-8"));
        captainPortrait = new Texture(Gdx.files.internal("ui/captain_portrait.png"));
        captainPortrait.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        loadBuildingCollisions();
        loadGateAreas();
        loadPlayerSpawn();
        if (tutorial) tutorialCheckpoint = readZone("TutorialCheckpoint");
        loadRescueObjects();
        loadBoat();
        loadFloodCleanup();
        if (missionTwo) traffic = new TrafficController(map, walls);
        if (missionThree) {
            resources = new ResourceController(map);
            traffic = TrafficController.forFortuna(walls);
        }
        mission = missionTwo ? new BaniladColonMission(rescue, flood, traffic)
                : missionThree ? new FortunaMission(rescue, flood, resources, traffic)
                : new TalambanMission(rescue, flood);
        movePlayerToSafeStart();

        hudCamera = new OrthographicCamera();
        hudViewport = new ScreenViewport(hudCamera);

        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        configureCameraZoom();
        snapCameraToTarget();
        prevCamX = camera.position.x;
        prevCamY = camera.position.y;
        hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        initRainAndFlowEffects();
        queueDialogueSection(tutorial ? "tutorial.opening"
                : missionOne ? "mission1.opening"
                : missionTwo ? "mission2.opening" : "mission3.opening");
    }

    @Override
    public void show() {
        if (pendingResult == null) {
            game.getAudio().playMissionMusic(missionNumber);
            game.getAudio().startLevelAmbience();
        }
        if (Gdx.graphics.getWidth() > 0 && Gdx.graphics.getHeight() > 0) {
            viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
            configureCameraZoom();
            clampCameraToMap();
            camera.update();
            hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        }
    }

    private void initRainAndFlowEffects() {
        float w = Math.max(1280f, Gdx.graphics.getWidth());
        float h = Math.max(720f, Gdx.graphics.getHeight());
        for (int i = 0; i < rainDrops.length; i++) {
            RainDrop d = new RainDrop();
            d.x = MathUtils.random(0f, w);
            d.y = MathUtils.random(0f, h);
            d.depth = MathUtils.random(0.45f, 1.0f);
            d.length = MathUtils.lerp(13f, 28f, d.depth);
            d.speed = MathUtils.lerp(420f, 820f, d.depth);
            rainDrops[i] = d;
        }
        for (int i = 0; i < rainSplashes.length; i++) {
            RainSplash s = new RainSplash();
            s.active = false;
            rainSplashes[i] = s;
        }
        for (int i = 0; i < flowArrows.length; i++) {
            FlowArrow a = new FlowArrow();
            a.active = false;
            a.age = MathUtils.random(0f, 2.2f);
            a.lifetime = MathUtils.random(1.8f, 3.2f);
            flowArrows[i] = a;
        }
    }

    private AudioManager.CivilianVoice civilianVoiceFor(String id) {
        int variant = 1 + Math.floorMod(id.hashCode(), 3);
        if (variant == 1) return AudioManager.CivilianVoice.MALE;
        if (variant == 2) return AudioManager.CivilianVoice.FEMALE;
        return AudioManager.CivilianVoice.OLD;
    }

    private void initFonts() {
        debugFont = new BitmapFont();
        FreeTypeFontGenerator generator = null;
        try {
            if (Gdx.files.internal(FONT_PATH).exists()) {
                generator = new FreeTypeFontGenerator(Gdx.files.internal(FONT_PATH));
                objectiveFont = buildFont(generator, 19, 1.5f);
                timerFont = buildFont(generator, 32, 2.0f);
                announcementFont = buildFont(generator, 26, 2.2f);
                promptFont = buildFont(generator, 18, 1.6f);
                healthFont = buildFont(generator, 16, 1.2f);
                abilityKeyFont = buildFont(generator, 14, 1.5f);
                abilityLabelFont = buildFont(generator, 13, 1.2f);
                bannerTitleFont = buildFont(generator, 56, 3.0f);
                bannerSubFont = buildFont(generator, 25, 2.0f);
                return;
            }
        } catch (Exception e) {
            Gdx.app.error("Talamban", "FreeType font init failed, falling back to default font", e);
        } finally {
            if (generator != null) generator.dispose();
        }
        objectiveFont = scaledFallback(1.25f);
        timerFont = scaledFallback(2.0f);
        announcementFont = scaledFallback(1.6f);
        promptFont = scaledFallback(1.2f);
        healthFont = scaledFallback(1.1f);
        abilityKeyFont = scaledFallback(1.0f);
        abilityLabelFont = scaledFallback(0.95f);
        bannerTitleFont = scaledFallback(3.2f);
        bannerSubFont = scaledFallback(1.6f);
    }

    private BitmapFont buildFont(FreeTypeFontGenerator generator, int size, float borderWidth) {
        FreeTypeFontParameter param = new FreeTypeFontParameter();
        param.size = size;
        param.color = Color.WHITE;
        param.borderWidth = borderWidth;
        param.borderColor = new Color(0f, 0f, 0f, 0.85f);
        param.shadowOffsetX = 1;
        param.shadowOffsetY = 2;
        param.shadowColor = new Color(0f, 0f, 0f, 0.55f);
        return generator.generateFont(param);
    }

    private BitmapFont scaledFallback(float scale) {
        BitmapFont f = new BitmapFont();
        f.getData().setScale(scale);
        return f;
    }

    private void configureCameraZoom() {
        float desiredVisibleWidth = GameSprites.BOAT_SIZE * CAMERA_PLAYER_SCALE;
        camera.zoom = desiredVisibleWidth / viewport.getWorldWidth();
    }

    private float activeTargetX() {
        return drivingBoat ? boat.getPosition().x : centerX();
    }

    private float activeTargetY() {
        return drivingBoat ? boat.getPosition().y : centerY();
    }

    private void snapCameraToTarget() {
        camera.position.set(activeTargetX(), activeTargetY(), 0f);
        clampCameraToMap();
        camera.update();
    }

    private void updateCamera(float delta) {
        prevCamX = camera.position.x;
        prevCamY = camera.position.y;
        float alpha = 1f - (float) Math.exp(-CAMERA_FOLLOW_SPEED * delta);
        camera.position.x = MathUtils.lerp(camera.position.x, activeTargetX(), alpha);
        camera.position.y = MathUtils.lerp(camera.position.y, activeTargetY(), alpha);
        clampCameraToMap();
        camera.update();
    }

    private void clampCameraToMap() {
        float halfW = (camera.viewportWidth * camera.zoom) * 0.5f;
        float halfH = (camera.viewportHeight * camera.zoom) * 0.5f;

        if (mapWidth > halfW * 2f) {
            camera.position.x = MathUtils.clamp(camera.position.x, halfW, mapWidth - halfW);
        } else {
            camera.position.x = mapWidth * 0.5f;
        }

        if (mapHeight > halfH * 2f) {
            camera.position.y = MathUtils.clamp(camera.position.y, halfH, mapHeight - halfH);
        } else {
            camera.position.y = mapHeight * 0.5f;
        }
    }

    private void loadBuildingCollisions() {
        MapLayer layer = map.getLayers().get("BuildingCollisions");
        if (layer == null) {
            Gdx.app.error("Talamban", "BuildingCollisions layer missing");
            return;
        }
        for (MapObject object : layer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                walls.add(new Rectangle(((RectangleMapObject) object).getRectangle()));
            }
        }
    }

    private Rectangle readZone(String layerName) {
        MapLayer layer = map.getLayers().get(layerName);
        if (layer == null) throw new IllegalStateException(layerName + " layer missing");
        for (MapObject object : layer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                return new Rectangle(((RectangleMapObject) object).getRectangle());
            }
        }
        throw new IllegalStateException(layerName + " needs a rectangle");
    }

    private void loadGateAreas() {
        evacuationGate.set(readZone("EvacuationGate"));
        unloadZone.set(readZone("BoatUnloadZone"));
        MapLayer fences = map.getLayers().get("EvacuationFence");
        if (fences == null) throw new IllegalStateException("EvacuationFence missing");
        for (MapObject object : fences.getObjects()) {
            if (object instanceof RectangleMapObject) {
                walls.add(new Rectangle(((RectangleMapObject) object).getRectangle()));
            }
        }
    }

    private void loadPlayerSpawn() {
        MapLayer layer = map.getLayers().get("PlayerSpawn");
        if (layer == null || layer.getObjects().getCount() == 0) {
            throw new IllegalStateException("PlayerSpawn layer is missing or empty");
        }
        MapObject spawn = layer.getObjects().get("player-start");
        if (spawn == null) spawn = layer.getObjects().get(0);
        float x = ((Number) spawn.getProperties().get("x")).floatValue();
        float y = ((Number) spawn.getProperties().get("y")).floatValue();
        player.set(x - PLAYER_SIZE / 2f, y - PLAYER_SIZE / 2f, PLAYER_SIZE, PLAYER_SIZE);
        player.x = MathUtils.clamp(player.x, 0, mapWidth - player.width);
        player.y = MathUtils.clamp(player.y, 0, mapHeight - player.height);
        safeSpawnX = player.x;
        safeSpawnY = player.y;
    }

    private void loadRescueObjects() {
        MapLayer civilianLayer = map.getLayers().get("Civilians");
        MapLayer zoneLayer = map.getLayers().get("EvacuationZone");
        if (civilianLayer == null || zoneLayer == null) {
            throw new IllegalStateException("Civilians / EvacuationZone object layer missing");
        }
        Array<Civilian> civilianModels = new Array<>();
        for (MapObject object : civilianLayer.getObjects()) {
            Object px = object.getProperties().get("x");
            Object py = object.getProperties().get("y");
            if (!(px instanceof Number) || !(py instanceof Number)) continue;
            boolean requiresBoat = Boolean.TRUE.equals(object.getProperties().get("requiresBoat"));
            boolean rescued = Boolean.TRUE.equals(object.getProperties().get("rescued"));
            civilianModels.add(new Civilian(object.getName(),
                    ((Number) px).floatValue(), ((Number) py).floatValue(), requiresBoat, rescued));
        }
        Rectangle evacuation = null;
        for (MapObject object : zoneLayer.getObjects()) {
            if (!(object instanceof RectangleMapObject)) continue;
            Rectangle area = ((RectangleMapObject) object).getRectangle();
            if (evacuation == null) {
                evacuation = area;
                rescue = new RescueController(civilianModels, evacuation);
            } else if (tutorial) {
                rescue.addEvacuationZone(area);
            }
        }
        if (evacuation == null) throw new IllegalStateException("No rectangle in EvacuationZone");
    }

    private void loadBoat() {
        if (tutorial) {
            boat = new RescueBoat(0f, 0f, 2, 175f, 100f);
            repairKits = 1;
        } else {
            boat = new RescueBoat(0f, 0f,
                    2 + game.getShop().getLevel(Shop.BOAT_CAPACITY),
                    175f * (1f + 0.15f * game.getShop().getLevel(Shop.BOAT_SPEED)),
                    100f + 25f * game.getShop().getLevel(Shop.BOAT_HEALTH));
            repairKits = 2 + game.getShop().getLevel(Shop.REPAIR_SUPPLIES);
        }
        boatSummoned = false;
    }

    private void movePlayerToSafeStart() {
        player.setPosition(safeSpawnX, safeSpawnY);
    }

    private boolean closeToDock(float x, float y) {
        return unloadZone.contains(x, y);
    }

    private boolean findBoatLaunch() {
        MapLayer spawnLayer = map.getLayers().get("BoatSpawn");
        if (spawnLayer != null) {
            for (MapObject object : spawnLayer.getObjects()) {
                float x = number(object, "x", -100f);
                float y = number(object, "y", -100f);
                if (!flood.canBoatOccupy(x, y, 18f)) continue;
                Rectangle hitbox = new Rectangle(x - 18f, y - 18f, 36f, 36f);
                boolean blocked = false;
                for (Rectangle wall : walls) if (wall.overlaps(hitbox)) { blocked = true; break; }
                if (!blocked) {
                    boat.getPosition().set(x, y);
                    return true;
                }
            }
        }
        Rectangle safe = rescue.getEvacuationZone();
        float right = safe.x + safe.width;
        float top = safe.y + safe.height;
        float[][] spots = {
                {right + 32f, safe.y + safe.height * 0.5f},
                {right + 44f, safe.y + safe.height * 0.7f},
                {right + 44f, safe.y + safe.height * 0.3f},
                {safe.x + safe.width * 0.75f, top + 35f},
                {safe.x + safe.width * 0.5f, top + 35f}
        };
        for (float[] spot : spots) {
            if (!flood.canBoatOccupy(spot[0], spot[1], 18f)) continue;
            Rectangle hitbox = new Rectangle(spot[0] - 18f, spot[1] - 18f, 36f, 36f);
            boolean blocked = false;
            for (Rectangle wall : walls) if (wall.overlaps(hitbox)) { blocked = true; break; }
            if (!blocked) {
                boat.getPosition().set(spot[0], spot[1]);
                return true;
            }
        }
        return false;
    }

    private void loadFloodCleanup() {
        flood = new FloodSystem(mapWidth, mapHeight, rescue.getEvacuationZone(),
                0,
                0);
        if (tutorial) {
            for (int i = 1; i < rescue.getEvacuationZones().size; i++) {
                flood.addEvacuationArea(rescue.getEvacuationZones().get(i));
            }
        }
        MapLayer drains = map.getLayers().get("Drainage");
        if (drains != null) {
            for (MapObject obj : drains.getObjects()) {
                float x = number(obj, "x", 0f);
                float y = number(obj, "y", 0f);
                boolean clogged = Boolean.TRUE.equals(obj.getProperties().get("clogged"));
                float time = number(obj, "cleaningTime", 5f);
                float reduction = number(obj, "floodReduction", 0.2f);
                flood.addDrain(new Drainage(obj.getName(), x, y, clogged, time, reduction));
            }
        }
        MapLayer garbageLayer = map.getLayers().get("Garbage");
        if (garbageLayer != null) {
            for (MapObject obj : garbageLayer.getObjects()) {
                flood.addGarbage(new GarbagePile(obj.getName(),
                        number(obj, "x", 0f), number(obj, "y", 0f)));
            }
        }
        MapLayer heavyLayer = map.getLayers().get("HeavyFloodZones");
        if (heavyLayer != null) {
            for (MapObject obj : heavyLayer.getObjects()) {
                if (obj instanceof RectangleMapObject) {
                    flood.addHeavyZone(((RectangleMapObject) obj).getRectangle());
                }
            }
        }
    }

    private float number(MapObject obj, String key, float fallback) {
        Object value = obj.getProperties().get(key);
        return value instanceof Number ? ((Number) value).floatValue() : fallback;
    }

    private float centerX() { return player.x + player.width / 2f; }
    private float centerY() { return player.y + player.height / 2f; }

    private boolean nearEvacuationGate() {
        float gx = evacuationGate.x + evacuationGate.width * 0.5f;
        float gy = evacuationGate.y + evacuationGate.height * 0.5f;
        return evacuationGate.contains(centerX(), centerY())
                || Vector2.dst2(centerX(), centerY(), gx, gy) <= 84f * 84f;
    }

    private void spawnPopup(String text, float worldX, float worldY, Color color) {
        FloatingPopup popup = new FloatingPopup();
        popup.text = text;
        popup.worldX = worldX;
        popup.worldY = worldY + 26f;
        float angleDeg = MathUtils.random(75f, 135f);
        popup.vx = MathUtils.cosDeg(angleDeg) * POPUP_SPEED;
        popup.vy = MathUtils.sinDeg(angleDeg) * POPUP_SPEED;
        popup.color = new Color(color);
        popup.age = 0f;
        popups.add(popup);
    }

    private void showRedHelper(String text) {
        redHelperText = text;
        redHelperTimer = 1.35f;
    }

    private String pick(String[] options) {
        return options[MathUtils.random(options.length - 1)];
    }

    private void updatePopups(float delta) {
        for (int i = popups.size - 1; i >= 0; i--) {
            FloatingPopup p = popups.get(i);
            p.age += delta;
            p.worldX += p.vx * delta;
            p.worldY += p.vy * delta;
            if (p.age >= POPUP_TOTAL) {
                popups.removeIndex(i);
            }
        }
        if (promptHurtTimer > 0f) {
            promptHurtTimer = Math.max(0f, promptHurtTimer - delta);
            float strength = (promptHurtTimer / 0.38f) * 6.5f;
            promptShakeX = MathUtils.random(-strength, strength);
            promptShakeY = MathUtils.random(-strength, strength);
        } else {
            promptShakeX = 0f;
            promptShakeY = 0f;
        }
        if (redHelperTimer > 0f) {
            redHelperTimer = Math.max(0f, redHelperTimer - delta);
            float shakeRatio = MathUtils.clamp((redHelperTimer - 1.0f) / 0.35f, 0f, 1f);
            float strength = shakeRatio * 5.5f;
            redHelperShakeX = MathUtils.random(-strength, strength);
            redHelperShakeY = MathUtils.random(-strength, strength);
        } else {
            redHelperShakeX = 0f;
            redHelperShakeY = 0f;
        }
    }

    private boolean repairBoatAtDock() {
        if (tutorial && !tutorialRepaired) return false;
        float missing = boat.getMaxHealth() - boat.getHealth();
        if (missing > 0.01f) {
            boat.repair(missing);
            game.getAudio().playRepair();
            return true;
        }
        return false;
    }

    private void toggleBoat() {
        if (drivingBoat) {
            float bx = boat.getPosition().x, by = boat.getPosition().y;
            if (!closeToDock(bx, by)) {
                boatMessage = "Sail to the green dock zone to dock the boat.";
                return;
            }
            boolean repaired = repairBoatAtDock();
            drivingBoat = false;
            boat.setParked(false);
            boat.clearMotion();
            boatSummoned = false;
            playerVelocity.setZero();
            playerKnockback.setZero();
            movePlayerToSafeStart();
            boatMessage = repaired
                    ? "Boat docked and fully repaired!"
                    : "Boat docked. Walk to the green zone and press E to launch again.";
            spawnPopup(repaired ? "Docked & repaired!" : "Boat docked!",
                    centerX(), centerY(), repaired ? LIGHT_GREEN : Color.WHITE);
            return;
        }
        if (!evacuationGate.contains(centerX(), centerY())) {
            boatMessage = "Go to the green launch zone to board the boat.";
            return;
        }
        if (rescue.isEscorting()) {
            boatMessage = "Finish your escort first.";
            spawnPopup("Finish escort first!", centerX(), centerY(), ORANGE_WARN);
            return;
        }
        if (!boat.canMove()) {
            boatMessage = "Repair your boat first (F).";
            spawnPopup("Repair the boat first!", centerX(), centerY(), ORANGE_WARN);
            return;
        }
        if (flood.getDepth() <= FloodSystem.BOAT_DEPTH) {
            boatMessage = "The water is too shallow for the boat.";
            spawnPopup("Water too shallow!", centerX(), centerY(), ORANGE_WARN);
            return;
        }
        if (!findBoatLaunch()) {
            boatMessage = "No clear launch space outside the gate.";
            return;
        }
        boatSummoned = true;
        boat.setParked(false);
        boat.clearMotion();
        drivingBoat = true;
        playerVelocity.setZero();
        playerKnockback.setZero();
        if (tutorial) {
            tutorialLaunched = true;
            if (!tutorialBoatDamaged) {
                boat.takeDamage(50f);
                game.getAudio().playDamage();
                tutorialBoatDamaged = true;
                spawnPopup(pick(DAMAGE_QUIPS) + " -50 HP", boat.getPosition().x, boat.getPosition().y, LIGHT_RED);
            }
        }
        player.setPosition(boat.getPosition().x - PLAYER_SIZE / 2f, boat.getPosition().y - PLAYER_SIZE / 2f);
        boatMessage = "Boat launched. Hold E to rescue civilians, press E at dock to unload.";
        spawnPopup("Boat deployed!", boat.getPosition().x, boat.getPosition().y, Color.WHITE);
    }

    private void handleBoatControls(float delta) {
        boat.updateVisuals(delta);

        boolean eJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.E);
        boolean eHeld = Gdx.input.isKeyPressed(Input.Keys.E);
        boolean shiftJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_RIGHT);

        if (drivingBoat) {
            input.set(0, 0);
            if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) input.x--;
            if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) input.x++;
            if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) input.y++;
            if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) input.y--;
            boatMoving = input.len2() > 0f;
            boatFacing = GameSprites.direction(input.x, input.y, boatFacing);
            activeInputDir.set(input);
            if (activeInputDir.len2() > 0f) activeInputDir.nor();
            if (input.len2() > 0) input.nor().scl(boat.getSpeed() * moraleBoost.getSpeedMultiplier());
            flood.currentAt(boat.getPosition().x, boat.getPosition().y, current);
            if (closeToDock(boat.getPosition().x, boat.getPosition().y)) current.scl(0.18f);
            boolean holdingAction = (eHeld && (rescue.getRescuingTarget() != null
                    || ((missionTwo || missionThree) && traffic != null && traffic.getActiveObstacle() != null)))
                    || (rescue.isComplete() && Gdx.input.isKeyPressed(Input.Keys.C));
            if (holdingAction) current.scl(0.15f);
            if (moraleBoost.isActive()) current.scl(0.75f);
            arrowCurrent.set(current);

            boolean hit = boat.sailWithVelocity(input.x + current.x, input.y + current.y, delta, flood, walls);
            if (hit && current.len() >= 30f
                    && !closeToDock(boat.getPosition().x, boat.getPosition().y)
                    && !flood.isProtected(boat.getPosition().x, boat.getPosition().y)
                    && collisionCooldown <= 0f) {
                boat.takeDamage(10f);
                game.getAudio().playDamage();
                collisionCooldown = 1.2f;
                boatMessage = "Strong current collision! -10 boat HP";
                spawnPopup(pick(DAMAGE_QUIPS) + " -10 HP", boat.getPosition().x, boat.getPosition().y, LIGHT_RED);
            }
            if (!boat.canMove()) {
                drivingBoat = false;
                boat.clearMotion();
                boatMessage = "Boat destroyed.";
            }
            player.setPosition(boat.getPosition().x - PLAYER_SIZE / 2f, boat.getPosition().y - PLAYER_SIZE / 2f);
        } else {
            updatePlayer(delta);
            flood.currentAt(centerX(), centerY(), arrowCurrent);
        }

        handleContextInteractE(delta, eJustPressed, eHeld);
        handleManualCleanup(delta);

        if (!drivingBoat) {
            int prevEvac = rescue.getEvacuatedCount();
            rescue.update(centerX(), centerY());
            if (rescue.getEvacuatedCount() > prevEvac) {
                spawnPopup(pick(UNLOAD_QUIPS), centerX(), centerY(), LIGHT_GREEN);
            }
        }

        // Repair boat: F
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) {
            if (canRepairBoat()) {
                boat.repair(35f);
                repairKits--;
                game.getAudio().playRepair();
                if (tutorial) tutorialRepaired = true;
                healthMessage = "Boat repaired (+35 HP).";
                spawnPopup(pick(REPAIR_QUIPS) + " +35 HP", activeTargetX(), activeTargetY(), LIGHT_GREEN);
            } else if (repairKits <= 0) {
                spawnPopup("No repair kits left!", activeTargetX(), activeTargetY(), ORANGE_WARN);
            }
        }

        // Ability: Shift activates Morale Boost
        if (shiftJustPressed) {
            if (!drivingBoat) {
                abilityMessage = "Board the boat before using Morale Boost.";
                spawnPopup("Board the boat first!", centerX(), centerY(), ORANGE_WARN);
            } else if (moraleBoost.activate()) {
                game.getAudio().triggerMoraleBoostStart();
                abilityMessage = "Morale Boost activated!";
                spawnPopup("Chaaarge!", boat.getPosition().x, boat.getPosition().y, Color.GOLD);
            } else {
                abilityMessage = "Morale Boost recharging.";
                spawnPopup("Boost recharging!", boat.getPosition().x, boat.getPosition().y, Color.YELLOW);
            }
        }

        // Mission 3 relief supplies (J collect, K deliver)
        if (missionThree) {
            float x = activeTargetX();
            float y = activeTargetY();
            if (Gdx.input.isKeyJustPressed(Input.Keys.J) && resources.collect(x, y)) {
                spawnPopup("Relief loaded: " + resources.getCarrying() + "/2", x, y, Color.GOLD);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.K)) {
                int prevCarry = resources.getCarrying();
                int prevDone = resources.getCompleted();
                resources.deliver(x, y);
                if (resources.getCarrying() < prevCarry || resources.getCompleted() > prevDone) {
                    spawnPopup("Relief delivered!", x, y, LIGHT_GREEN);
                }
            }
        }

        moraleBoost.update(delta);
        flood.update(delta);
        rescue.setAllowWalkingForAll(flood.getDepth() <= FloodSystem.WALKABLE_DEPTH);
        collisionCooldown = Math.max(0f, collisionCooldown - delta);
    }

    private boolean canRepairBoat() {
        return repairKits > 0
                && boat.getHealth() < boat.getMaxHealth()
                && (drivingBoat || rescue.isInEvacuationZone(centerX(), centerY()));
    }

    private void handleContextInteractE(float delta, boolean eJustPressed, boolean eHeld) {
        if (drivingBoat) {
            float bx = boat.getPosition().x;
            float by = boat.getPosition().y;

            // 1. Unload passengers at dock (with free full repairs)
            if (eJustPressed && closeToDock(bx, by) && boat.getPassengerCount() > 0) {
                rescue.cancelRescue();
                if (traffic != null) traffic.cancelClearing();
                int delivered = rescue.evacuateBoatPassengers(boat);
                boolean repaired = repairBoatAtDock();
                if (delivered > 0) {
                    boatMessage = delivered + " civilians evacuated at the center!";
                    spawnPopup(repaired ? pick(UNLOAD_QUIPS) + " (Full HP!)" : pick(UNLOAD_QUIPS),
                            bx, by, LIGHT_GREEN);
                }
                return;
            }

            // 2. Hold E to rescue nearby stranded civilian
            Civilian nearCiv = rescue.nearestBoatRescue(bx, by);
            if (nearCiv != null) {
                if (traffic != null) traffic.cancelClearing();
                if (!boat.hasRoom()) {
                    rescue.cancelRescue();
                    if (eJustPressed) {
                        promptHurtTimer = 0.38f;
                        game.getAudio().playBoatFull();
                        spawnPopup(pick(FULL_BOAT_QUIPS), bx, by, LIGHT_RED);
                    }
                } else {
                    Civilian boarded = rescue.holdBoatRescue(boat, delta, eHeld);
                    if (boarded != null) {
                        game.getAudio().playCivilianRescue(civilianVoiceFor(boarded.getId()));
                        spawnPopup(pick(RESCUE_QUIPS), boarded.getPosition().x, boarded.getPosition().y, Color.WHITE);
                    }
                }
                return;
            }
            rescue.cancelRescue();

            // 3. Dock boat at dock zone (transfers back to foot and grants free full repairs)
            if (eJustPressed && closeToDock(bx, by)) {
                if (traffic != null) traffic.cancelClearing();
                toggleBoat();
                return;
            }

            // 4. Hold E to clear nearby traffic in Missions 2 and 3.
            if ((missionTwo || missionThree) && traffic != null) {
                int prevCleared = traffic.getClearedCount();
                traffic.update(delta, bx, by, eHeld);
                if (traffic.getClearedCount() > prevCleared) {
                    spawnPopup("Road cleared!", bx, by, Color.GOLD);
                }
            }
            return;
        }

        if (traffic != null) traffic.cancelClearing();

        // On foot context sensitive E
        float cx = centerX();
        float cy = centerY();

        Civilian walkCiv = rescue.nearestAvailable(cx, cy);
        if (walkCiv != null && !rescue.isEscorting()) {
            Civilian rescued = rescue.holdWalkRescue(cx, cy, delta, eHeld);
            if (rescued != null) {
                game.getAudio().playCivilianRescue(civilianVoiceFor(rescued.getId()));
                spawnPopup(pick(RESCUE_QUIPS), rescued.getPosition().x, rescued.getPosition().y, Color.WHITE);
            }
            return;
        }
        rescue.cancelRescue();

        if (eJustPressed && evacuationGate.contains(cx, cy)) {
            toggleBoat();
        }
    }

    // Hold C near garbage or a blocked drain after the rescue phase.
    private void handleManualCleanup(float delta) {
        if (!rescue.isComplete() || !Gdx.input.isKeyPressed(Input.Keys.C)) {
            cleaningTarget = null;
            cleaningProgress = 0f;
            return;
        }
        float x = activeTargetX();
        float y = activeTargetY();
        CleanupTarget nearest = null;
        float best = CLEANUP_RANGE * CLEANUP_RANGE;
        for (GarbagePile pile : flood.getGarbage()) {
            if (pile.isCleared()) continue;
            float d = pile.getPosition().dst2(x, y);
            if (d < best) { best = d; nearest = pile; }
        }
        if (flood.isGarbageCleared()) {
            for (Drainage drain : flood.getDrains()) {
                if (drain.isCleared()) continue;
                float d = drain.getPosition().dst2(x, y);
                if (d < best) { best = d; nearest = drain; }
            }
        }
        if (nearest == null || !flood.canCleanTarget(nearest)) {
            cleaningTarget = null;
            cleaningProgress = 0f;
            return;
        }
        if (cleaningTarget != nearest) {
            cleaningTarget = nearest;
            cleaningProgress = 0f;
        }
        cleaningProgress += delta;
        float needed = nearest instanceof Drainage
                ? ((Drainage) nearest).getCleaningTime() : 2.2f;
        if (cleaningProgress >= needed && flood.finishManualCleanup(nearest)) {
            spawnPopup(nearest instanceof Drainage ? "Drain unclogged!" : "Garbage collected!",
                    nearest.getPosition().x, nearest.getPosition().y, LIGHT_GREEN);
            cleaningTarget = null;
            cleaningProgress = 0f;
        }
    }

    private void updateContextPrompt(float delta) {
        String label = null;
        String key = "E";
        boolean disabled = false;
        float tx = activeTargetX();
        float ty = activeTargetY();

        if (drivingBoat) {
            float bx = boat.getPosition().x;
            float by = boat.getPosition().y;
            Civilian nearCiv = rescue.nearestBoatRescue(bx, by);
            TrafficObstacle nearTraffic = ((missionTwo || missionThree) && traffic != null)
                    ? traffic.nearestObstacle(bx, by) : null;
            if (closeToDock(bx, by) && boat.getPassengerCount() > 0) {
                label = "Unload the Passengers";
                tx = unloadZone.x + unloadZone.width * 0.5f;
                ty = unloadZone.y + unloadZone.height * 0.5f;
            } else if (nearCiv != null) {
                label = "Rescue Civilian";
                disabled = !boat.hasRoom();
                tx = nearCiv.getPosition().x;
                ty = nearCiv.getPosition().y;
            } else if (nearTraffic != null) {
                Rectangle r = nearTraffic.getBounds();
                label = "Clear Traffic Obstacle";
                key = "E";
                tx = r.x + r.width * 0.5f;
                ty = r.y + r.height * 0.5f;
            } else if (missionThree && findNearestSupplyStation(bx, by) != null && resources.canCarryMore()) {
                ResourceController.SupplyStation st = findNearestSupplyStation(bx, by);
                label = "Collect Relief Supply";
                key = "J";
                tx = st.position.x;
                ty = st.position.y;
            } else if (missionThree && findNearestEmergencyZone(bx, by) != null && resources.getCarrying() > 0) {
                ResourceController.EmergencyZone z = findNearestEmergencyZone(bx, by);
                label = "Deliver Relief Supply";
                key = "K";
                tx = z.position.x;
                ty = z.position.y;
            } else if (closeToDock(bx, by)) {
                label = boat.getHealth() < boat.getMaxHealth()
                        ? "Dock & Repair Boat" : "Dock Evacuation Boat";
                tx = unloadZone.x + unloadZone.width * 0.5f;
                ty = unloadZone.y + unloadZone.height * 0.5f;
            }
        } else {
            float cx = centerX();
            float cy = centerY();
            Civilian walkCiv = rescue.nearestAvailable(cx, cy);
            if (walkCiv != null && !rescue.isEscorting()) {
                label = "Rescue Civilian";
                tx = walkCiv.getPosition().x;
                ty = walkCiv.getPosition().y;
            } else if (nearEvacuationGate()) {
                label = "Launch Evacuation Boat";
                tx = evacuationGate.x + evacuationGate.width * 0.5f;
                ty = evacuationGate.y + evacuationGate.height * 0.5f;
            }
        }

        // Rescue and cleanup are separate phases; highlight C cleanup targets nearby.
        if (rescue.isComplete()) {
            float px = activeTargetX();
            float py = activeTargetY();
            CleanupTarget target = null;
            float distSq = CLEANUP_RANGE * CLEANUP_RANGE;
            for (GarbagePile pile : flood.getGarbage()) {
                if (pile.isCleared()) continue;
                float d2 = pile.getPosition().dst2(px, py);
                if (d2 < distSq) { target = pile; distSq = d2; }
            }
            if (flood.isGarbageCleared()) {
                for (Drainage drain : flood.getDrains()) {
                    if (drain.isCleared()) continue;
                    float d2 = drain.getPosition().dst2(px, py);
                    if (d2 < distSq) { target = drain; distSq = d2; }
                }
            }
            if (target != null) {
                label = target instanceof Drainage ? "Hold C: Unclog Drain" : "Hold C: Collect Garbage";
                key = "C";
                tx = target.getPosition().x;
                ty = target.getPosition().y;
                disabled = false;
            }
        }

        if (label != null) {
            promptLabel = label;
            promptKey = key;
            promptDisabled = disabled;
            promptTargetX = tx;
            promptTargetY = ty;
            promptAlpha = Math.min(1f, promptAlpha + delta / 0.25f);
        } else {
            promptAlpha = Math.max(0f, promptAlpha - delta / 0.30f);
            if (promptAlpha <= 0.01f) promptDisabled = false;
        }
    }

    private ResourceController.SupplyStation findNearestSupplyStation(float x, float y) {
        if (resources == null) return null;
        ResourceController.SupplyStation nearest = null;
        float best = 175f * 175f;
        for (ResourceController.SupplyStation st : resources.getStations()) {
            if (st.stock <= 0) continue;
            float d2 = st.position.dst2(x, y);
            if (d2 <= best) { best = d2; nearest = st; }
        }
        return nearest;
    }

    private ResourceController.EmergencyZone findNearestEmergencyZone(float x, float y) {
        if (resources == null) return null;
        ResourceController.EmergencyZone nearest = null;
        float best = 175f * 175f;
        for (ResourceController.EmergencyZone z : resources.getZones()) {
            if (z.finished()) continue;
            float d2 = z.position.dst2(x, y);
            if (d2 <= best) { best = d2; nearest = z; }
        }
        return nearest;
    }

    private void updateRainAndFlow(float delta) {
        float targetStorm = flashFlood.isActive() ? 1f : 0f;
        stormIntensity = MathUtils.lerp(stormIntensity, targetStorm, Math.min(1f, delta * 2.2f));

        float screenW = Math.max(1f, Gdx.graphics.getWidth());
        float screenH = Math.max(1f, Gdx.graphics.getHeight());
        float camDx = camera.position.x - prevCamX;
        float camDy = camera.position.y - prevCamY;
        float pixelsPerWorld = viewport.getScreenWidth() / Math.max(1f, camera.viewportWidth * camera.zoom);

        float windRatio = MathUtils.lerp(0.22f, 0.42f, stormIntensity);
        float speedMult = MathUtils.lerp(0.88f, 1.48f, stormIntensity);
        int activeDrops = MathUtils.round(MathUtils.lerp(RAIN_LIGHT_COUNT, RAIN_HEAVY_COUNT, stormIntensity));

        for (int i = 0; i < activeDrops; i++) {
            RainDrop d = rainDrops[i];
            float fall = d.speed * speedMult * delta;
            d.y -= fall;
            d.x -= fall * windRatio;
            // Subtle parallax shift coupled to camera movement
            d.x -= camDx * pixelsPerWorld * (0.35f + 0.45f * d.depth);
            d.y -= camDy * pixelsPerWorld * (0.35f + 0.45f * d.depth);

            if (d.y < -35f) {
                d.y = screenH + MathUtils.random(5f, 45f);
                d.x = MathUtils.random(-60f, screenW + 140f);
            }
            if (d.x < -80f) d.x += screenW + 160f;
            else if (d.x > screenW + 140f) d.x -= screenW + 160f;
        }

        // World space water splash ripples
        float viewHalfW = (camera.viewportWidth * camera.zoom) * 0.5f;
        float viewHalfH = (camera.viewportHeight * camera.zoom) * 0.5f;
        int activeSplashes = MathUtils.round(MathUtils.lerp(18f, RAIN_SPLASH_COUNT, stormIntensity));

        for (int i = 0; i < rainSplashes.length; i++) {
            RainSplash s = rainSplashes[i];
            if (s.active) {
                s.age += delta;
                if (s.age >= s.maxAge) s.active = false;
            }
            if (!s.active && i < activeSplashes && MathUtils.random() < delta * MathUtils.lerp(3.5f, 9f, stormIntensity)) {
                float sx = camera.position.x + MathUtils.random(-viewHalfW, viewHalfW);
                float sy = camera.position.y + MathUtils.random(-viewHalfH, viewHalfH);
                if (flood.isWet(sx, sy)) {
                    s.worldX = sx;
                    s.worldY = sy;
                    s.age = 0f;
                    s.maxAge = MathUtils.random(0.28f, 0.52f);
                    s.maxRadius = MathUtils.random(5f, 10f) * MathUtils.lerp(0.85f, 1.3f, stormIntensity);
                    s.active = true;
                }
            }
        }

        // Staggered transparent water flow arrows drifting along local current vectors
        float padW = viewHalfW + 80f;
        float padH = viewHalfH + 80f;
        for (int i = 0; i < flowArrows.length; i++) {
            FlowArrow a = flowArrows[i];
            if (a.active) {
                a.age += delta;
                flood.currentAt(a.worldX, a.worldY, tempFlow);
                if (a.age >= a.lifetime || tempFlow.len2() < 4f
                        || Math.abs(a.worldX - camera.position.x) > padW + 60f
                        || Math.abs(a.worldY - camera.position.y) > padH + 60f) {
                    a.active = false;
                } else {
                    a.worldX += tempFlow.x * delta * 0.55f;
                    a.worldY += tempFlow.y * delta * 0.55f;
                }
            }
            if (!a.active) {
                for (int attempt = 0; attempt < 4; attempt++) {
                    float rx = camera.position.x + MathUtils.random(-padW, padW);
                    float ry = camera.position.y + MathUtils.random(-padH, padH);
                    if (flood.isWet(rx, ry)) {
                        flood.currentAt(rx, ry, tempFlow);
                        if (tempFlow.len2() >= 6f) {
                            a.worldX = rx;
                            a.worldY = ry;
                            a.age = 0f;
                            a.lifetime = MathUtils.random(1.9f, 3.3f);
                            a.lengthScale = MathUtils.random(0.85f, 1.25f);
                            a.active = true;
                            break;
                        }
                    }
                }
            }
        }
    }


    private void queueDialogueSection(String section) {
        if (dialogueScript.getSection(section).length == 0) return;
        if (dialoguePaused) {
            dialogueQueue.add(section);
        } else {
            showDialogueSection(section);
        }
    }

    private void showDialogueSection(String section) {
        activeDialogueLines = dialogueScript.getSection(section);
        if (activeDialogueLines.length == 0) return;
        activeDialogueLine = 0;
        dialoguePaused = true;
        rescue.cancelRescue();
        if (traffic != null) traffic.cancelClearing();
        game.getAudio().setBoatMotorActive(false);
    }

    private void advanceDialogue() {
        if (!dialoguePaused) return;
        if (!Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                && !Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) return;
        activeDialogueLine++;
        if (activeDialogueLine == activeDialogueLines.length) {
            activeDialogueLines = new String[0];
            dialoguePaused = false;
            if (dialogueQueue.size > 0) showDialogueSection(dialogueQueue.removeIndex(0));
        }
    }

    private void checkDialogueMilestones(boolean floodStarted) {
        if (floodStarted && !floodSpoken) {
            floodSpoken = true;
            if (!tutorial) queueDialogueSection(missionOne ? "mission1.flood"
                    : missionTwo ? "mission2.flood" : "mission3.flood");
        }

        if (tutorial) {
            if (tutorialWalked && !tutorialCheckpointSpoken) {
                tutorialCheckpointSpoken = true;
                queueDialogueSection("tutorial.checkpoint");
            }
            if (tutorialLaunched && !tutorialBoatSpoken) {
                tutorialBoatSpoken = true;
                queueDialogueSection("tutorial.boat");
            }
            if (tutorialRepaired && !tutorialRepairSpoken) {
                tutorialRepairSpoken = true;
                queueDialogueSection("tutorial.repair");
            }
            if (rescue.isComplete() && !tutorialRescueSpoken) {
                tutorialRescueSpoken = true;
                queueDialogueSection("tutorial.rescue");
            }
            if (rescue.isComplete() && flood.isCleanupComplete() && !tutorialCleanupSpoken) {
                tutorialCleanupSpoken = true;
                queueDialogueSection("tutorial.cleanup");
            }
            return;
        }

        if (rescue.isComplete() && !rescueSpoken) {
            rescueSpoken = true;
            queueDialogueSection(missionOne ? "mission1.rescue"
                    : missionTwo ? "mission2.rescue" : "mission3.rescue");
        }
        if ((missionTwo || missionThree) && traffic != null) {
            int cleared = traffic.getClearedCount();
            if (cleared > lastTrafficCleared) {
                lastTrafficCleared = cleared;
                if (!trafficFirstSpoken) {
                    trafficFirstSpoken = true;
                    if (missionTwo) queueDialogueSection("mission2.first_road");
                }
                if (traffic.allClear() && !trafficAllSpoken) {
                    trafficAllSpoken = true;
                    if (missionTwo) queueDialogueSection("mission2.all_roads");
                }
            }
        }
        if (missionThree && resources != null) {
            if (resources.getCarrying() > 0 && !firstSupplySpoken) {
                firstSupplySpoken = true;
                queueDialogueSection("mission3.first_supply");
            }
            if (!firstDeliverySpoken) {
                for (ResourceController.EmergencyZone zone : resources.getZones()) {
                    if (zone.delivered > 0) {
                        firstDeliverySpoken = true;
                        queueDialogueSection("mission3.first_delivery");
                        break;
                    }
                }
            }
            int completed = resources.getCompleted();
            if (completed > lastCompletedSectors) {
                lastCompletedSectors = completed;
                if (completed == resources.getTotal() && !sectorsSpoken) {
                    sectorsSpoken = true;
                    queueDialogueSection("mission3.sectors");
                }
            }
        }
        if (rescue.isComplete() && flood.isCleanupComplete() && !cleanupSpoken) {
            cleanupSpoken = true;
            queueDialogueSection(missionOne ? "mission1.cleanup"
                    : missionTwo ? "mission2.cleanup" : "mission3.cleanup");
        }
    }

    private String resultDialogueSection() {
        String key = tutorial ? "tutorial"
                : missionOne ? "mission1" : missionTwo ? "mission2" : "mission3";
        return key + (pendingResult.isSuccess() ? ".success" : ".failure");
    }

    private void drawDialogueOverlay() {
        if (!dialoguePaused || activeDialogueLine >= activeDialogueLines.length) return;
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        float scale = Math.max(0.75f, Math.min(h / 900f, 1.35f));
        float px = 24f * scale, py = 24f * scale;
        float pw = w - px * 2f, ph = 180f * scale;
        shapes.setProjectionMatrix(hudCamera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.02f, 0.05f, 0.11f, 0.94f);
        shapes.rect(px, py, pw, ph);
        shapes.setColor(0.95f, 0.53f, 0.13f, 1f);
        shapes.rect(px, py + ph - 4f, pw, 4f);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        String line = activeDialogueLines[activeDialogueLine];
        int divider = line.indexOf('|');
        String speaker = divider > 0 ? line.substring(0, divider) : "CAPTAIN";
        String message = divider > 0 ? line.substring(divider + 1) : line;
        boolean showPortrait = "CAPTAIN".equalsIgnoreCase(speaker);
        float portrait = ph - 18f * scale;
        float tx = showPortrait ? px + portrait + 25f * scale : px + 24f * scale;
        float available = Math.max(120f, px + pw - tx - 20f * scale);
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        if (showPortrait) batch.draw(captainPortrait, px + 8f * scale, py + 6f * scale, portrait, portrait);
        announcementFont.setColor(Color.GOLD);
        announcementFont.draw(batch, speaker, tx, py + ph - 27f * scale);
        objectiveFont.setColor(Color.WHITE);
        objectiveFont.draw(batch, message, tx, py + ph - 62f * scale, available, Align.left, true);
        promptFont.setColor(Color.LIGHT_GRAY);
        String prompt = "SPACE / ENTER: Continue (" + (activeDialogueLine + 1)
                + "/" + activeDialogueLines.length + ")";
        glyph.setText(promptFont, prompt);
        promptFont.draw(batch, prompt, px + pw - glyph.width - 16f * scale, py + 20f * scale);
        batch.end();
        announcementFont.setColor(Color.WHITE);
        promptFont.setColor(Color.WHITE);
    }

    @Override
    public void render(float delta) {
        advanceDialogue();
        if (pendingResult == null && !dialoguePaused) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                rescue.cancelRescue();
                if (traffic != null) traffic.cancelClearing();
                game.getAudio().stopLevelAmbience();
                game.setScreen(new PauseMenuScreen(game, this, tutorial, missionThree ? 3 : missionTwo ? 2 : 1));
                return;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) debugHud = !debugHud;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) collisionDebug = !collisionDebug;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) floodDebug = !floodDebug;

        float step = Math.min(delta, 1f / 30f);

        if (pendingResult == null && !dialoguePaused) {
            wasFlashFloodActive = flashFlood.isActive();
            flashFlood.update(step, !tutorial && flood.getDepth() > 0.35f);
            game.getAudio().setFlashFloodActive(flashFlood.isActive());
            boolean floodStarted = !wasFlashFloodActive && flashFlood.isActive();
            if (floodStarted) {
                spawnPopup(pick(FLOOD_SURGE_QUIPS), activeTargetX(), activeTargetY(), ORANGE_WARN);
            }
            flood.setSurgeBonus(flashFlood.getSurgeAmount());

            handleBoatControls(step);

            if (tutorial && !tutorialWalked && tutorialCheckpoint.contains(centerX(), centerY())) {
                tutorialWalked = true;
            }

            if (tutorial) {
                if (mission instanceof TalambanMission) {
                    ((TalambanMission) mission).syncProgress(rescue, flood);
                }
                boolean trainingDone = tutorialWalked && tutorialLaunched
                        && tutorialRepaired && rescue.isComplete() && flood.isCleanupComplete();
                if (!boat.canMove() || trainingDone) {
                    mission.update(step, rescue, flood, boat, playerHealth);
                }
            } else {
                mission.update(step, rescue, flood, boat, playerHealth);
            }

            checkDialogueMilestones(floodStarted);
            game.getAudio().setBoatMotorActive(drivingBoat && !mission.isFinished() && !dialoguePaused);
            game.getAudio().syncMoraleBoostLoop(drivingBoat && moraleBoost.isActive(), moraleBoost.getRemaining());

            if (mission.isFinished()) {
                rescue.cancelRescue();
                if (traffic != null) traffic.cancelClearing();
                boat.clearMotion();
                game.getAudio().stopLevelAmbience();
                pendingResult = mission.makeResult(rescue, flood, boat, playerHealth, repairKits,
                        tutorial ? 1 : 2 + game.getShop().getLevel(Shop.REPAIR_SUPPLIES), 0);
                endBannerTimer = END_BANNER_DURATION;
                if (pendingResult.isSuccess()) {
                    game.getAudio().playVictoryMusic();
                } else {
                    game.getAudio().playLossMusic();
                }
                if (!finishDialogueQueued) {
                    finishDialogueQueued = true;
                    queueDialogueSection(resultDialogueSection());
                }
            }
        } else if (pendingResult != null && !dialoguePaused) {
            endBannerTimer -= step;
            flood.update(step);
        } else {
            game.getAudio().setBoatMotorActive(false);
        }

        spriteTime += Math.min(delta, 0.05f);
        updateCamera(step);
        updateRainAndFlow(step);
        if (pendingResult == null) {
            updateContextPrompt(step);
        } else {
            promptAlpha = 0f;
        }
        updatePopups(step);
        computeOffscreenMarkers();

        // World Pass
        viewport.apply();
        ScreenUtils.clear(0.10f, 0.12f, 0.14f, 1f);
        mapRenderer.setView(camera);
        mapRenderer.render();
        drawFlood();
        drawWaterFlowArrows();
        drawRainSplashes();
        drawDockAndLaunchZones();
        if (missionTwo || missionThree) drawTrafficMarkers();
        if (missionThree) drawResourceMarkers();

        drawCleanupTargets();
        drawActors();
        drawVelocityArrow();
        drawWorldProgressBars();
        drawCivilianStruggleEffects();

        if (tutorial && !tutorialWalked) {
            shapes.setProjectionMatrix(camera.combined);
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(Color.YELLOW);
            shapes.rect(tutorialCheckpoint.x, tutorialCheckpoint.y,
                    tutorialCheckpoint.width, tutorialCheckpoint.height);
            shapes.end();
        }
        if (floodDebug) {
            shapes.setProjectionMatrix(camera.combined);
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(Color.CYAN);
            shapes.rect(0, 0, mapWidth, mapHeight);
            Rectangle safe = flood.getEvacuation();
            shapes.setColor(Color.GREEN);
            shapes.rect(safe.x, safe.y, safe.width, safe.height);
            shapes.setColor(Color.MAGENTA);
            for (Rectangle zone : flood.getHeavyZones()) shapes.rect(zone.x, zone.y, zone.width, zone.height);
            shapes.end();
        }
        if (collisionDebug) {
            shapes.setProjectionMatrix(camera.combined);
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(Color.RED);
            for (Rectangle wall : walls) shapes.rect(wall.x, wall.y, wall.width, wall.height);
            shapes.setColor(Color.YELLOW);
            shapes.rect(player.x, player.y, player.width, player.height);
            shapes.end();
        }

        // Foreground Rain + HUD Pass
        hudViewport.apply();
        drawForegroundRain();
        drawHudShapes();
        drawHudSpritesAndText();
        drawLightningFlash();

        if (pendingResult != null && !dialoguePaused) {
            drawEndBanner();
            if (endBannerTimer <= 0f) {
                transitionToResultScreen();
                return;
            }
        }
        drawDialogueOverlay();
    }

    private void transitionToResultScreen() {
        Pixmap lastFrame = null;
        try {
            lastFrame = ScreenUtils.getFrameBufferPixmap(0, 0,
                    Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        } catch (RuntimeException ignored) {
            // Fallback art is used if frame capture fails.
        }
        try {
            if (tutorial) {
                if (pendingResult.isSuccess()) game.completeTutorial();
                game.setScreen(new TutorialCompleteScreen(game, pendingResult.isSuccess(), lastFrame));
            } else {
                if (pendingResult.isSuccess()) {
                    if (missionTwo) game.awardMission2Completion(pendingResult.getReward());
                    else if (missionThree) game.awardMission3Completion(pendingResult.getReward());
                    else game.awardTalambanCompletion(pendingResult.getReward());
                }
                game.setScreen(new MissionResultScreen(game, pendingResult,
                        missionThree ? 3 : missionTwo ? 2 : 1,
                        missionTwo ? traffic.getClearedCount() : missionThree ? resources.getCompleted() : 0,
                        missionTwo ? traffic.getTotalCount() : missionThree ? resources.getTotal() : 0,
                        lastFrame));
            }
        } finally {
            if (lastFrame != null) lastFrame.dispose();
            dispose();
        }
    }

    private void drawEndBanner() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        float elapsed = END_BANNER_DURATION - Math.max(0f, endBannerTimer);
        float alpha = MathUtils.clamp(elapsed / 0.35f, 0f, 1f);

        shapes.setProjectionMatrix(hudCamera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.02f, 0.05f, 0.09f, 0.72f * alpha);
        shapes.rect(0f, screenH * 0.5f - 98f, screenW, 196f);
        Color accent = pendingResult.isSuccess() ? LIGHT_GREEN : LIGHT_RED;
        shapes.setColor(accent.r, accent.g, accent.b, 0.85f * alpha);
        shapes.rect(0f, screenH * 0.5f + 94f, screenW, 4f);
        shapes.rect(0f, screenH * 0.5f - 98f, screenW, 4f);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        String titleText = pendingResult.isSuccess() ? "Victory!" : "Game Over...";
        String subText = pendingResult.isSuccess()
                ? "You saved " + pendingResult.getRescued() + " people!"
                : pendingResult.getReason();

        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        bannerTitleFont.setColor(accent.r, accent.g, accent.b, alpha);
        glyph.setText(bannerTitleFont, titleText);
        bannerTitleFont.draw(batch, titleText,
                screenW * 0.5f - glyph.width * 0.5f,
                screenH * 0.5f + 56f);

        bannerSubFont.setColor(1f, 1f, 1f, alpha);
        glyph.setText(bannerSubFont, subText);
        bannerSubFont.draw(batch, subText,
                screenW * 0.5f - glyph.width * 0.5f,
                screenH * 0.5f - 22f);
        bannerTitleFont.setColor(Color.WHITE);
        bannerSubFont.setColor(Color.WHITE);
        batch.end();
    }

    private void drawForegroundRain() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        float windRatio = MathUtils.lerp(0.22f, 0.42f, stormIntensity);
        float lenMult = MathUtils.lerp(0.95f, 1.48f, stormIntensity);
        int activeDrops = MathUtils.round(MathUtils.lerp(RAIN_LIGHT_COUNT, RAIN_HEAVY_COUNT, stormIntensity));

        shapes.setProjectionMatrix(hudCamera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Subtle storm gloom overlay during flash floods
        if (stormIntensity > 0.01f) {
            shapes.setColor(0.03f, 0.06f, 0.14f, 0.22f * stormIntensity);
            shapes.rect(0f, 0f, screenW, screenH);
        }

        for (int i = 0; i < activeDrops; i++) {
            RainDrop d = rainDrops[i];
            float len = d.length * lenMult;
            float thickness = MathUtils.lerp(1.1f, 2.2f, d.depth) * MathUtils.lerp(0.95f, 1.25f, stormIntensity);
            float alpha = MathUtils.lerp(0.14f, 0.34f, d.depth) * MathUtils.lerp(0.85f, 1.35f, stormIntensity);
            shapes.setColor(0.76f, 0.89f, 1.0f, Math.min(0.55f, alpha));
            shapes.rectLine(d.x, d.y, d.x - len * windRatio, d.y - len, thickness);
        }

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawRainSplashes() {
        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (int i = 0; i < rainSplashes.length; i++) {
            RainSplash s = rainSplashes[i];
            if (!s.active) continue;
            float t = MathUtils.clamp(s.age / s.maxAge, 0f, 1f);
            float r = MathUtils.lerp(1.5f, s.maxRadius, t);
            float alpha = (1f - t) * MathUtils.lerp(0.28f, 0.48f, stormIntensity);
            shapes.setColor(0.76f, 0.93f, 1.0f, alpha);
            shapes.ellipse(s.worldX - r, s.worldY - r * 0.55f, r * 2f, r * 1.1f, 14);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawWaterFlowArrows() {
        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < flowArrows.length; i++) {
            FlowArrow a = flowArrows[i];
            if (!a.active) continue;
            float harshness = flood.getCurrentHarshness(a.worldX, a.worldY, tempFlow);
            float speed = tempFlow.len();
            if (speed < 2f) continue;

            float dirX = tempFlow.x / speed;
            float dirY = tempFlow.y / speed;
            float perpX = -dirY;
            float perpY = dirX;

            float lifeT = MathUtils.clamp(a.age / a.lifetime, 0f, 1f);
            float fade = MathUtils.sin(lifeT * MathUtils.PI);
            float alpha = fade * MathUtils.lerp(0.26f, 0.62f, harshness);
            if (alpha <= 0.01f) continue;

            tempFlowColor.set(FLOW_CALM_COLOR).lerp(FLOW_HARSH_COLOR, harshness);
            tempFlowColor.a = alpha;
            shapes.setColor(tempFlowColor);

            float len = MathUtils.lerp(20f, 36f, harshness) * a.lengthScale;
            float thickness = MathUtils.lerp(2.0f, 3.8f, harshness);
            float headLen = MathUtils.lerp(6.5f, 11.0f, harshness);
            float headHalfW = headLen * 0.62f;

            float startX = a.worldX - dirX * (len * 0.5f);
            float startY = a.worldY - dirY * (len * 0.5f);
            float shaftEndX = startX + dirX * (len - headLen);
            float shaftEndY = startY + dirY * (len - headLen);
            float tipX = startX + dirX * len;
            float tipY = startY + dirY * len;

            shapes.rectLine(startX, startY, shaftEndX, shaftEndY, thickness);
            shapes.triangle(
                    tipX, tipY,
                    shaftEndX + perpX * headHalfW, shaftEndY + perpY * headHalfW,
                    shaftEndX - perpX * headHalfW, shaftEndY - perpY * headHalfW
            );
        }

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawLightningFlash() {
        float flashAlpha = game.getAudio().getLightningFlashAlpha();
        if (flashAlpha <= 0f) return;

        shapes.setProjectionMatrix(hudCamera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(1f, 1f, 1f, flashAlpha);
        shapes.rect(0f, 0f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawWorldProgressBars() {
        boolean showRescue = rescue.getRescuingTarget() != null;
        boolean showTraffic = (missionTwo || missionThree) && traffic != null && traffic.getActiveObstacle() != null;
        if (!showRescue && !showTraffic && cleaningTarget == null) return;

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        if (showRescue) {
            Civilian target = rescue.getRescuingTarget();
            drawProgressBar(target.getPosition().x, target.getPosition().y + 34f,
                    rescue.getRescueProgressRatio(), Color.GOLD);
        }

        if (showTraffic) {
            Rectangle b = traffic.getActiveObstacle().getBounds();
            drawProgressBar(b.x + b.width * 0.5f, b.y + b.height + 16f,
                    traffic.getClearingProgressRatio(), ORANGE_WARN);
        }

        if (cleaningTarget != null) {
            float needed = cleaningTarget instanceof Drainage
                    ? ((Drainage) cleaningTarget).getCleaningTime() : 2.2f;
            drawProgressBar(cleaningTarget.getPosition().x,
                    cleaningTarget.getPosition().y + 40f,
                    MathUtils.clamp(cleaningProgress / needed, 0f, 1f), LIGHT_GREEN);
        }

        shapes.end();
    }

    private void drawProgressBar(float cx, float cy, float ratio, Color fill) {
        float w = 48f;
        float h = 8f;
        shapes.setColor(Color.WHITE);
        shapes.rect(cx - w * 0.5f - 1.5f, cy - 1.5f, w + 3f, h + 3f);
        shapes.setColor(Color.BLACK);
        shapes.rect(cx - w * 0.5f, cy, w, h);
        shapes.setColor(fill);
        shapes.rect(cx - w * 0.5f, cy, w * ratio, h);
    }

    private void drawVelocityArrow() {
        Vector2 activeVel = drivingBoat ? boat.getVelocity() : playerVelocity;
        float speed = activeVel.len();
        if (speed < 8f) return;

        float maxExpectedSpeed = drivingBoat
                ? boat.getSpeed() * moraleBoost.getSpeedMultiplier() + 45f
                : SPEED;
        float speedRatio = MathUtils.clamp(speed / Math.max(1f, maxExpectedSpeed), 0f, 1.35f);

        float totalLen = MathUtils.lerp(16f, 44f, speedRatio);
        float thickness = MathUtils.lerp(2.4f, 5.6f, speedRatio);
        float headLen = MathUtils.lerp(6.5f, 13.0f, speedRatio);
        float headHalfW = headLen * 0.68f;

        arrowDir.set(activeVel).nor();
        float perpX = -arrowDir.y;
        float perpY = arrowDir.x;

        float startX = drivingBoat ? boat.getPosition().x + boat.getShakeOffsetX() : centerX();
        float startY = drivingBoat
                ? boat.getPosition().y + boat.getShakeOffsetY() - (GameSprites.BOAT_SIZE * 0.42f)
                : centerY() - (GameSprites.PLAYER_HEIGHT * 0.38f);

        float shaftEndX = startX + arrowDir.x * (totalLen - headLen);
        float shaftEndY = startY + arrowDir.y * (totalLen - headLen);
        float tipX = startX + arrowDir.x * totalLen;
        float tipY = startY + arrowDir.y * totalLen;

        if (drivingBoat && moraleBoost.isActive()) {
            arrowColor.set(1.0f, 0.92f, 0.45f, 0.95f);
        } else {
            arrowColor.set(0.86f, 0.96f, 1.0f, 0.94f);
        }

        if (arrowCurrent.len2() > 1f) {
            arrowWaterDir.set(arrowCurrent).nor();
            Vector2 heading = activeInputDir.len2() > 0.01f ? activeInputDir : arrowDir;
            float alignment = heading.dot(arrowWaterDir);
            if (alignment < 0f) {
                float againstFactor = MathUtils.clamp(-alignment, 0f, 1f);
                arrowColor.lerp(0.05f, 0.24f, 1.0f, 1.0f, againstFactor);
            }
        }

        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(arrowColor);
        shapes.rectLine(startX, startY, shaftEndX, shaftEndY, thickness);
        shapes.triangle(
                tipX, tipY,
                shaftEndX + perpX * headHalfW, shaftEndY + perpY * headHalfW,
                shaftEndX - perpX * headHalfW, shaftEndY - perpY * headHalfW
        );
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // Tracks active objective targets only (civilians, M2 traffic obstacles, M3 supplies and zones).
    private void computeOffscreenMarkers() {
        offscreenMarkers.clear();

        float viewHalfW = (camera.viewportWidth * camera.zoom) * 0.5f;
        float viewHalfH = (camera.viewportHeight * camera.zoom) * 0.5f;
        float camX = camera.position.x;
        float camY = camera.position.y;

        float screenLeft = viewport.getScreenX();
        float screenBottom = viewport.getScreenY();
        float screenW = viewport.getScreenWidth();
        float screenH = viewport.getScreenHeight();
        if (screenW <= 0f || screenH <= 0f) return;

        float pixelsPerWorldUnit = screenW / (camera.viewportWidth * camera.zoom);
        float maxShrinkDistance = Math.max(mapWidth, mapHeight) * 0.65f;

        // 1. Waiting civilians
        for (int i = 0; i < rescue.getCivilians().size; i++) {
            Civilian civilian = rescue.getCivilians().get(i);
            if (!civilian.isWaiting()) continue;
            addOffscreenMarker(
                    MarkerType.CIVILIAN, civilian.getId(), false,
                    civilian.getPosition().x, civilian.getPosition().y,
                    GameSprites.CIVILIAN_WIDTH, GameSprites.CIVILIAN_HEIGHT, 0.35f,
                    camX, camY, viewHalfW, viewHalfH,
                    screenLeft, screenBottom, screenW, screenH,
                    pixelsPerWorldUnit, maxShrinkDistance
            );
        }

        // 2. Mission 2 uncleared traffic obstacles
        if ((missionTwo || missionThree) && traffic != null) {
            int idx = 0;
            for (TrafficObstacle obstacle : traffic.getObstacles()) {
                idx++;
                if (obstacle.isCleared()) continue;
                Rectangle area = obstacle.getBounds();
                addOffscreenMarker(
                        MarkerType.TRAFFIC, "traffic_" + idx, false,
                        area.x + area.width * 0.5f, area.y + area.height * 0.5f,
                        42f, 32f, 0.5f,
                        camX, camY, viewHalfW, viewHalfH,
                        screenLeft, screenBottom, screenW, screenH,
                        pixelsPerWorldUnit, maxShrinkDistance
                );
            }
        }

        // 3. Mission 3 supply stations and unfinished emergency zones
        if (missionThree && resources != null) {
            int sIdx = 0;
            if (resources.canCarryMore()) {
                for (ResourceController.SupplyStation station : resources.getStations()) {
                    sIdx++;
                    if (station.stock <= 0) continue;
                    addOffscreenMarker(
                            MarkerType.SUPPLY, "supply_" + sIdx, false,
                            station.position.x, station.position.y,
                            36f, 36f, 0.5f,
                            camX, camY, viewHalfW, viewHalfH,
                            screenLeft, screenBottom, screenW, screenH,
                            pixelsPerWorldUnit, maxShrinkDistance
                    );
                }
            }
            int zIdx = 0;
            for (ResourceController.EmergencyZone zone : resources.getZones()) {
                zIdx++;
                if (zone.finished()) continue;
                addOffscreenMarker(
                        MarkerType.ZONE, "zone_" + zIdx, zone.priority == 1,
                        zone.position.x, zone.position.y,
                        38f, 38f, 0.5f,
                        camX, camY, viewHalfW, viewHalfH,
                        screenLeft, screenBottom, screenW, screenH,
                        pixelsPerWorldUnit, maxShrinkDistance
                );
            }
        }
    }

    private void addOffscreenMarker(
            MarkerType type, String id, boolean priorityOne,
            float cx, float cy, float worldW, float worldH, float bottomFraction,
            float camX, float camY, float viewHalfW, float viewHalfH,
            float screenLeft, float screenBottom, float screenW, float screenH,
            float pixelsPerWorldUnit, float maxShrinkDistance) {

        float viewLeft = camX - viewHalfW;
        float viewRight = camX + viewHalfW;
        float viewBottom = camY - viewHalfH;
        float viewTop = camY + viewHalfH;

        float objLeft = cx - worldW * 0.5f;
        float objRight = cx + worldW * 0.5f;
        float objBottom = cy - worldH * bottomFraction;
        float objTop = cy + worldH * (1f - bottomFraction);

        boolean inSight = objRight >= viewLeft && objLeft <= viewRight
                && objTop >= viewBottom && objBottom <= viewTop;
        if (inSight) return;

        float dx = cx - camX;
        float dy = cy - camY;
        float totalDist = (float) Math.hypot(dx, dy);
        if (totalDist < 0.001f) return;

        float worldScaleX = Math.abs(dx) > 0.0001f ? viewHalfW / Math.abs(dx) : Float.MAX_VALUE;
        float worldScaleY = Math.abs(dy) > 0.0001f ? viewHalfH / Math.abs(dy) : Float.MAX_VALUE;
        float edgeRatio = Math.min(worldScaleX, worldScaleY);
        float distBeyondEdge = Math.max(0f, totalDist * (1f - edgeRatio));

        float shrinkT = MathUtils.clamp(distBeyondEdge / Math.max(1f, maxShrinkDistance), 0f, 1f);
        float sizeScale = MathUtils.lerp(1.0f, 0.38f, shrinkT);

        float iconW = worldW * pixelsPerWorldUnit * sizeScale;
        float iconH = worldH * pixelsPerWorldUnit * sizeScale;
        float circleRadius = Math.max(iconW, iconH) * 0.56f;

        float arrowReach = circleRadius * 1.48f;
        float pad = arrowReach + 10f;
        float hudHalfW = Math.max(1f, screenW * 0.5f - pad);
        float hudHalfH = Math.max(1f, screenH * 0.5f - pad);

        float hudScaleX = Math.abs(dx) > 0.0001f ? hudHalfW / Math.abs(dx) : Float.MAX_VALUE;
        float hudScaleY = Math.abs(dy) > 0.0001f ? hudHalfH / Math.abs(dy) : Float.MAX_VALUE;
        float hudT = Math.min(hudScaleX, hudScaleY);

        int hash = id != null ? id.hashCode() : 0;
        float hover = MathUtils.sin(spriteTime * 4.5f + (hash & 7)) * 3.5f;
        float screenCenterX = screenLeft + screenW * 0.5f;
        float screenCenterY = screenBottom + screenH * 0.5f;

        OffscreenMarker m = new OffscreenMarker();
        m.type = type;
        m.id = id;
        m.priorityOne = priorityOne;
        m.iconW = iconW;
        m.iconH = iconH;
        m.circleRadius = circleRadius;
        m.dirX = dx / totalDist;
        m.dirY = dy / totalDist;
        m.iconX = MathUtils.clamp(screenCenterX + dx * hudT,
                screenLeft + pad, screenLeft + screenW - pad);
        m.iconY = MathUtils.clamp(screenCenterY + dy * hudT + hover,
                screenBottom + pad, screenBottom + screenH - pad);
        offscreenMarkers.add(m);
    }

    private boolean isMoraleAvailable() {
        return drivingBoat && (moraleBoost.isActive() || moraleBoost.getCooldown() <= 0f);
    }

    private void drawHudShapes() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();

        shapes.setProjectionMatrix(hudCamera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // 1. Off screen white circles with rotating arrowheads for active mission targets
        for (int i = 0; i < offscreenMarkers.size; i++) {
            OffscreenMarker m = offscreenMarkers.get(i);
            float perpX = -m.dirY;
            float perpY = m.dirX;
            float tipDist = m.circleRadius * 1.48f;
            float baseHalf = m.circleRadius * 0.58f;

            shapes.setColor(Color.WHITE);
            shapes.triangle(
                    m.iconX + m.dirX * tipDist, m.iconY + m.dirY * tipDist,
                    m.iconX + perpX * baseHalf, m.iconY + perpY * baseHalf,
                    m.iconX - perpX * baseHalf, m.iconY - perpY * baseHalf
            );

            shapes.setColor(0.10f, 0.14f, 0.20f, 0.78f);
            shapes.circle(m.iconX, m.iconY, m.circleRadius - 2f, 28);

            shapes.setColor(Color.WHITE);
            drawCircleOutline(m.iconX, m.iconY, m.circleRadius, 3.2f, 28);
        }

        // 2. Bottom left Boat Health Bar (shown only while in boat mode)
        float barX = 24f;
        float barY = 30f;
        float barW = 244f;
        float barH = 30f;
        if (drivingBoat) {
            float hpRatio = MathUtils.clamp(boat.getHealth() / Math.max(1f, boat.getMaxHealth()), 0f, 1f);
            shapes.setColor(Color.WHITE);
            shapes.rect(barX, barY, barW, barH);
            shapes.setColor(Color.BLACK);
            shapes.rect(barX + 3f, barY + 3f, barW - 6f, barH - 6f);
            shapes.setColor(LIGHT_RED);
            shapes.rect(barX + 3f, barY + 3f, (barW - 6f) * hpRatio, barH - 6f);
        }

        // 3. Ability circles right of health bar (all gray out when unavailable or on cooldown)
        float abilityRadius = 26f;
        float abilityCenterY = barY + 26f;
        float firstAbilityX = barX + barW + 54f;
        float abilitySpacing = 104f;

        Color moraleCircleColor = (drivingBoat && moraleBoost.isActive()) ? Color.GOLD
                : isMoraleAvailable() ? Color.WHITE : DISABLED_GRAY;
        shapes.setColor(moraleCircleColor);
        drawCircleOutline(firstAbilityX, abilityCenterY, abilityRadius, 3.2f, 32);

        // 4. Button Context Prompt white/grey/hurt key circle outline
        if (promptAlpha > 0.01f && !promptLabel.isEmpty()) {
            Vector2 promptPos = computePromptScreenPos();
            glyph.setText(promptFont, promptLabel);
            float circleR = 14f;
            float gap = 10f;
            float totalW = glyph.width + gap + circleR * 2f;
            float circleX = promptPos.x + promptShakeX - totalW * 0.5f + glyph.width + gap + circleR;
            float circleY = promptPos.y + promptShakeY;

            shapes.setColor(0f, 0f, 0f, 0.45f * promptAlpha);
            shapes.circle(circleX, circleY, circleR, 24);
            Color outlineCol = promptHurtTimer > 0f ? LIGHT_RED : promptDisabled ? DISABLED_GRAY : Color.WHITE;
            shapes.setColor(outlineCol.r, outlineCol.g, outlineCol.b, promptAlpha);
            drawCircleOutline(circleX, circleY, circleR, 2.4f, 24);
        }

        // 5. Debug HUD backdrop panel when F2 debug mode is toggled on
        if (debugHud) {
            shapes.setColor(0f, 0f, 0f, 0.62f);
            shapes.rect(screenW - 510f, screenH - 275f, 498f, 263f);
        }

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawCircleOutline(float cx, float cy, float radius, float thickness, int segments) {
        float step = MathUtils.PI2 / segments;
        float prevX = cx + radius;
        float prevY = cy;
        for (int i = 1; i <= segments; i++) {
            float angle = i * step;
            float nextX = cx + MathUtils.cos(angle) * radius;
            float nextY = cy + MathUtils.sin(angle) * radius;
            shapes.rectLine(prevX, prevY, nextX, nextY, thickness);
            prevX = nextX;
            prevY = nextY;
        }
    }

    private Vector2 computePromptScreenPos() {
        float midX = (activeTargetX() + promptTargetX) * 0.5f;
        float midY = (activeTargetY() + promptTargetY) * 0.5f;
        if (Vector2.dst2(activeTargetX(), activeTargetY(), promptTargetX, promptTargetY) < 400f) {
            midY += 34f;
        }
        projVec.set(midX, midY, 0f);
        viewport.project(projVec);
        float maxW = Math.max(120f, Gdx.graphics.getWidth() - 120f);
        float maxH = Math.max(110f, Gdx.graphics.getHeight() - 110f);
        promptScreenPos.set(
                MathUtils.clamp(projVec.x, 120f, maxW),
                MathUtils.clamp(projVec.y, 110f, maxH)
        );
        return promptScreenPos;
    }

    private void drawHudSpritesAndText() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();

        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();

        // 1. Off screen civilian icons inside their white circles
        batch.setColor(Color.WHITE);
        for (int i = 0; i < offscreenMarkers.size; i++) {
            OffscreenMarker m = offscreenMarkers.get(i);
            if (m.type == MarkerType.CIVILIAN) {
                sprites.civilianIcon(batch, m.iconX, m.iconY, m.id, m.iconW, m.iconH, spriteTime);
            } else if (m.type == MarkerType.TRAFFIC) {
                props.trafficIcon(batch, m.iconX, m.iconY, 0, m.circleRadius * 1.65f);
            } else {
                Texture icon = m.type == MarkerType.SUPPLY ? hudSupplyIcon : hudZoneIcon;
                float size = m.circleRadius * 1.40f;
                batch.draw(icon, m.iconX - size / 2f, m.iconY - size / 2f, size, size);
            }
        }

        // 2. Top left big bold Objective Checklist
        float objY = screenH - 22f;
        for (MissionObjective objective : mission.getObjectives()) {
            objectiveFont.setColor(objective.isDone() ? LIGHT_GREEN : Color.WHITE);
            String prefix = objective.isDone() ? "[DONE] " : "[ ] ";
            objectiveFont.draw(batch, prefix + objective.getText(), 22f, objY);
            objY -= 28f;
        }
        if (tutorial) {
            objectiveFont.setColor(Color.YELLOW);
            objectiveFont.draw(batch, tutorialInstruction(), 22f, objY - 8f);
        }
        objectiveFont.setColor(Color.WHITE);

        // 3. Top center Mission Timer (or TRAINING label in tutorial) and Flash Flood alert
        if (tutorial) {
            String titleStr = "TRAINING";
            timerFont.setColor(Color.GOLD);
            glyph.setText(timerFont, titleStr);
            timerFont.draw(batch, titleStr, screenW * 0.5f - glyph.width * 0.5f, screenH - 16f);
        } else {
            int remainingSec = MathUtils.ceil(mission.getTimeRemaining());
            String timerStr = String.format("%02d:%02d", remainingSec / 60, remainingSec % 60);
            timerFont.setColor(remainingSec <= 30 ? LIGHT_RED : Color.WHITE);
            glyph.setText(timerFont, timerStr);
            timerFont.draw(batch, timerStr, screenW * 0.5f - glyph.width * 0.5f, screenH - 16f);
        }

        if (flashFlood.isActive()) {
            float pulse = 0.78f + 0.22f * MathUtils.sin(spriteTime * 8f);
            announcementFont.setColor(1f, 0.24f, 0.22f, pulse);
            String alertText = "Flash Flood!!!";
            glyph.setText(announcementFont, alertText);
            announcementFont.draw(batch, alertText, screenW * 0.5f - glyph.width * 0.5f, screenH - 66f);
            announcementFont.setColor(Color.WHITE);
        }

        // 4. Bottom left Boat Health, Boat Capacity, Mission 3 Loaded Supply, and Repair count
        float barX = 24f;
        float barY = 30f;
        float barW = 244f;
        float barH = 30f;

        if (drivingBoat) {
            int curHpInt = Math.round(boat.getHealth());
            int maxHpInt = Math.round(boat.getMaxHealth());
            String hpText = curHpInt + "/" + maxHpInt;

            healthFont.setColor(Color.WHITE);
            glyph.setText(healthFont, hpText);
            healthFont.draw(batch, hpText,
                    barX + (barW - glyph.width) * 0.5f,
                    barY + (barH + glyph.height) * 0.5f);

            String capacityText = "Boat Capacity: " + boat.getPassengerCount() + "/" + boat.getCapacity();
            abilityLabelFont.setColor(boat.hasRoom() ? Color.WHITE : LIGHT_RED);
            abilityLabelFont.draw(batch, capacityText, barX, barY + barH + 18f);

            String repairText = "Repair [F]: " + repairKits;
            abilityLabelFont.setColor(canRepairBoat() ? Color.WHITE : DISABLED_GRAY);
            glyph.setText(abilityLabelFont, repairText);
            abilityLabelFont.draw(batch, repairText, barX + barW - glyph.width, barY + barH + 18f);

            if (missionThree && resources != null && resources.getCarrying() > 0) {
                abilityLabelFont.setColor(Color.GOLD);
                abilityLabelFont.draw(batch, "Relief supplies: " + resources.getCarrying() + "/2", barX, barY + barH + 38f);
                abilityLabelFont.setColor(Color.LIGHT_GRAY);
                abilityLabelFont.draw(batch, "BOAT HP", barX, barY + barH + 56f);
            } else {
                abilityLabelFont.setColor(Color.LIGHT_GRAY);
                abilityLabelFont.draw(batch, "BOAT HP", barX, barY + barH + 36f);
            }
        }


        // 5. Abilities to the right of the health bar (grayed out when unavailable or on cooldown)
        float abilityRadius = 26f;
        float abilityCenterY = barY + 26f;
        float firstAbilityX = barX + barW + 54f;
        float abilitySpacing = 104f;

        boolean moraleReady = isMoraleAvailable();
        String boostTitle = moraleBoost.isActive() ? "Boost ACTIVE"
                : moraleBoost.getCooldown() > 0f ? "Morale (" + MathUtils.ceil(moraleBoost.getCooldown()) + "s)"
                : "Morale Boost";
        drawAbilityLabels(firstAbilityX, abilityCenterY, abilityRadius,
                boostTitle, "SHIFT", Color.GOLD, moraleReady);


        // 6. Button Context Prompt text + key letter inside circle (greyed out when full; red shake on try)
        if (promptAlpha > 0.01f && !promptLabel.isEmpty()) {
            Vector2 promptPos = computePromptScreenPos();
            glyph.setText(promptFont, promptLabel);
            float circleR = 14f;
            float gap = 10f;
            float totalW = glyph.width + gap + circleR * 2f;
            float textX = promptPos.x + promptShakeX - totalW * 0.5f;
            float textY = promptPos.y + promptShakeY + glyph.height * 0.5f;

            Color pCol = promptHurtTimer > 0f ? LIGHT_RED : promptDisabled ? DISABLED_GRAY : Color.WHITE;
            promptFont.setColor(pCol.r, pCol.g, pCol.b, promptAlpha);
            promptFont.draw(batch, promptLabel, textX, textY);

            float circleX = textX + glyph.width + gap + circleR;
            glyph.setText(promptFont, promptKey);
            promptFont.draw(batch, promptKey,
                    circleX - glyph.width * 0.5f,
                    promptPos.y + promptShakeY + glyph.height * 0.5f);
            promptFont.setColor(Color.WHITE);
        }

        // 7. Red context helper text (for example "Too far from a drain!")
        if (redHelperTimer > 0f && !redHelperText.isEmpty()) {
            float alpha = MathUtils.clamp(redHelperTimer / 0.4f, 0f, 1f);
            projVec.set(activeTargetX(), activeTargetY() + 44f, 0f);
            viewport.project(projVec);
            promptFont.setColor(LIGHT_RED.r, LIGHT_RED.g, LIGHT_RED.b, alpha);
            glyph.setText(promptFont, redHelperText);
            promptFont.draw(batch, redHelperText,
                    projVec.x + redHelperShakeX - glyph.width * 0.5f,
                    projVec.y + redHelperShakeY + glyph.height * 0.5f);
            promptFont.setColor(Color.WHITE);
        }

        // 8. Contextual floating pop up texts
        for (int i = 0; i < popups.size; i++) {
            FloatingPopup p = popups.get(i);
            float a = p.alpha();
            if (a <= 0.01f) continue;
            projVec.set(p.worldX, p.worldY, 0f);
            viewport.project(projVec);
            promptFont.setColor(p.color.r, p.color.g, p.color.b, a);
            glyph.setText(promptFont, p.text);
            promptFont.draw(batch, p.text,
                    projVec.x - glyph.width * 0.5f,
                    projVec.y + glyph.height * 0.5f);
        }
        promptFont.setColor(Color.WHITE);

        // 9. Toggleable Debug HUD (press F2)
        if (debugHud) {
            drawDebugHud(screenW, screenH);
        }

        batch.end();
    }

    private void drawAbilityLabels(float cx, float cy, float radius, String title,
                                   String keyText, Color keyColor, boolean available) {
        abilityKeyFont.setColor(available ? keyColor : DISABLED_GRAY);
        glyph.setText(abilityKeyFont, keyText);
        abilityKeyFont.draw(batch, keyText, cx + radius * 0.52f, cy + radius + 6f);

        abilityLabelFont.setColor(available ? Color.WHITE : DISABLED_GRAY);
        glyph.setText(abilityLabelFont, title);
        abilityLabelFont.draw(batch, title, cx - glyph.width * 0.5f, cy - radius - 6f);
    }

    private void drawDebugHud(float screenW, float screenH) {
        float x = screenW - 498f;
        float y = screenH - 20f;
        debugFont.setColor(Color.YELLOW);
        debugFont.draw(batch, "[DEBUG HUD | F2 Toggle | F3 Collisions | F4 Flood]", x, y);
        debugFont.setColor(Color.WHITE);
        debugFont.draw(batch, "Keys: E Rescue / Traffic | C Cleanup | J/K Relief | Shift Boost | F Repair", x, y - 22f);
        debugFont.draw(batch, "Evacuated: " + rescue.getEvacuatedCount() + "/" + rescue.getCivilianCount()
                + " | " + rescue.getMessage(), x, y - 44f);
        debugFont.draw(batch, "Boat HP: " + (int) boat.getHealth() + "/" + (int) boat.getMaxHealth()
                + " | Capacity: " + boat.getPassengerCount() + "/" + boat.getCapacity()
                + " | Mode: " + (drivingBoat ? "BOAT" : "FOOT"), x, y - 66f);
        debugFont.draw(batch, "Player HP: " + playerHealth + "/" + PLAYER_MAX_HEALTH
                + " | Kits: " + repairKits, x, y - 88f);
        debugFont.draw(batch, "Flood: " + (int) (flood.getDepth() * 100f) + "% | Blocked Drains Cleared: "
                + flood.getFinishedTasks() + "/" + flood.getTotalTasks(), x, y - 110f);
        debugFont.draw(batch, flood.getMessage(), x, y - 132f);
        debugFont.draw(batch, boatMessage, x, y - 176f);
        debugFont.draw(batch, healthMessage + " | " + abilityMessage, x, y - 198f);
        if (missionTwo || missionThree) {
            debugFont.draw(batch, "Traffic: " + traffic.getClearedCount() + "/" + traffic.getTotalCount()
                    + " | " + traffic.getMessage(), x, y - 242f);
        }
        if (missionThree) {
            debugFont.draw(batch, "M3 Supplies: " + resources.getCarrying() + "/2 | Sectors: "
                    + resources.getCompleted() + "/" + resources.getTotal(), x, y - 265f);
        }
    }

    private String tutorialInstruction() {
        if (!tutorialWalked) return "STEP 1: Use WASD to walk down to the marked docking zone.";
        if (!tutorialLaunched) return "STEP 2: Stand in the green launch zone and press E to board the boat.";
        if (!tutorialRepaired) return "STEP 3: Your boat took 50 damage! Press F to use your repair kit.";
        if (!rescue.isComplete()) return "STEP 4: Hold E to rescue civilians, then press E in the green dock zone to unload and get free repairs!";
        if (!flood.isGarbageCleared()) return "STEP 5: Hold C near the marked garbage to collect it.";
        if (!flood.isCleanupComplete()) return "STEP 6: Hold C near the storm drain to clear the blockage.";
        return "TRAINING COMPLETE!";
    }

    private void drawResourceMarkers() {
        // Icon sprites identify supply depots and delivery zones, without changing map objects.
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (ResourceController.SupplyStation station : resources.getStations()) {
            if (station.stock <= 0) continue;
            batch.draw(hudSupplyIcon, station.position.x - 30f, station.position.y - 30f, 60f, 60f);
        }
        for (ResourceController.EmergencyZone zone : resources.getZones()) {
            if (zone.finished()) continue;
            batch.draw(hudZoneIcon, zone.position.x - 30f, zone.position.y - 30f, 60f, 60f);
        }
        batch.end();
    }

    private void drawTrafficMarkers() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        int index = 0;
        for (TrafficObstacle obstacle : traffic.getObstacles()) {
            if (!obstacle.isCleared()) {
                Rectangle area = obstacle.getBounds();
                props.traffic(batch, area.x + area.width * 0.5f,
                        area.y + area.height * 0.5f, index);
            }
            index++;
        }
        batch.end();
    }

    private void drawDockAndLaunchZones() {
        Rectangle activeZone = drivingBoat ? unloadZone : evacuationGate;
        float pulse = 0.72f + 0.28f * MathUtils.sin(spriteTime * 4f);

        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Subtle green tint inside the active docking or launch zone
        shapes.setColor(0.28f, 0.95f, 0.45f, 0.14f * pulse);
        shapes.rect(activeZone.x, activeZone.y, activeZone.width, activeZone.height);

        // Thick bright green outline around the active zone
        shapes.setColor(0.32f, 1.0f, 0.50f, 0.90f * pulse);
        float x1 = activeZone.x;
        float y1 = activeZone.y;
        float x2 = activeZone.x + activeZone.width;
        float y2 = activeZone.y + activeZone.height;
        float t = 3.5f;
        shapes.rectLine(x1, y1, x2, y1, t);
        shapes.rectLine(x2, y1, x2, y2, t);
        shapes.rectLine(x2, y2, x1, y2, t);
        shapes.rectLine(x1, y2, x1, y1, t);

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // Highlight cleanup targets against wet roads while keeping original sprites.
    private void drawCleanupTargets() {
        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        float pulse = 0.72f + 0.22f * MathUtils.sin(spriteTime * 5f);
        shapes.setColor(1f, 0.83f, 0.22f, pulse);
        for (GarbagePile pile : flood.getGarbage()) {
            if (!pile.isCleared()) shapes.circle(pile.getPosition().x, pile.getPosition().y, 32f, 24);
        }
        shapes.setColor(0.30f, 0.98f, 0.94f, pulse);
        for (Drainage drain : flood.getDrains()) {
            if (!drain.isCleared()) shapes.circle(drain.getPosition().x, drain.getPosition().y, 27f, 24);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        int index = 0;
        for (GarbagePile pile : flood.getGarbage()) {
            if (!pile.isCleared()) props.garbage(batch, pile.getPosition().x, pile.getPosition().y, index);
            index++;
        }
        for (Drainage drain : flood.getDrains()) {
            props.drain(batch, drain.getPosition().x, drain.getPosition().y);
        }
        batch.end();
    }

    private void drawActors() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (Civilian civilian : rescue.getCivilians()) {
            if (civilian.isEvacuated() || civilian.getState() == Civilian.State.BOARDED) continue;
            sprites.civilian(batch, civilian.getPosition().x, civilian.getPosition().y,
                    civilian.getId(), civilian.getState() == Civilian.State.ESCORTED, spriteTime);
        }
        if (boatSummoned) {
            sprites.boat(batch,
                    boat.getPosition().x + boat.getShakeOffsetX(),
                    boat.getPosition().y + boat.getShakeOffsetY(),
                    boatFacing,
                    drivingBoat && boatMoving,
                    spriteTime,
                    boat.getDamageFlashRatio(),
                    drivingBoat && moraleBoost.isActive());
        }
        if (!drivingBoat) {
            sprites.player(batch, centerX(), centerY(),
                    playerFacing, playerWalking, spriteTime);
        }
        batch.end();
    }

    private void drawCivilianStruggleEffects() {
        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (Civilian civilian : rescue.getCivilians()) {
            if (!civilian.isWaiting()) continue;
            float x = civilian.getPosition().x;
            float y = civilian.getPosition().y;
            if (!flood.isWet(x, y)) continue;
            float wave = (float) Math.sin(spriteTime * 6f + (civilian.getId().hashCode() & 7));
            shapes.setColor(0.55f, 0.90f, 1f, 0.72f);
            shapes.arc(x, y - 5f, 18f + wave * 2f, 195f, 150f, 14);
            shapes.arc(x, y - 5f, 20f - wave * 2f, 15f, 150f, 14);
            shapes.line(x - 16f, y + 2f + wave * 2f, x - 22f, y + 7f + wave * 2f);
            shapes.line(x + 16f, y + 2f - wave * 2f, x + 22f, y + 7f - wave * 2f);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawFlood() {
        if (flood.getDepth() <= 0.005f) return;
        final float tile = 48f;
        float halfW = (camera.viewportWidth * camera.zoom) * 0.5f;
        float halfH = (camera.viewportHeight * camera.zoom) * 0.5f;
        float startX = Math.max(0f, (float) Math.floor((camera.position.x - halfW) / tile) * tile);
        float endX = Math.min(mapWidth, camera.position.x + halfW + tile);
        float startY = Math.max(0f, (float) Math.floor((camera.position.y - halfH) / tile) * tile);
        float endY = Math.min(mapHeight, camera.position.y + halfH + tile);

        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (float y = startY; y < endY; y += tile) {
            for (float x = startX; x < endX; x += tile) {
                float cx = x + Math.min(tile, mapWidth - x) * 0.5f;
                float cy = y + Math.min(tile, mapHeight - y) * 0.5f;
                float water = flood.getVisualLocalDepth(cx, cy);
                if (water <= 0.015f) continue;
                float ripple = (float) Math.sin(spriteTime * 2.6f + x * 0.014f + y * 0.021f);
                shapes.setColor(0.08f, 0.43f + 0.035f * ripple, 0.74f,
                        Math.min(0.47f, water * (0.18f + 0.09f * ripple)));
                shapes.rect(x, y, Math.min(tile, mapWidth - x), Math.min(tile, mapHeight - y));
            }
        }
        shapes.end();

        // Ripple rings indicate clogged drains.
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (int i = 0; i < flood.getDrains().size; i++) {
            Drainage drain = flood.getDrains().get(i);
            if (drain.isCleared()) continue;
            float pulseRadius = ((spriteTime * 46f + i * 37f) % 90f) + 22f;
            float alpha = (1f - (pulseRadius - 22f) / 90f) * 0.34f;
            shapes.setColor(0.24f, 0.62f, 1.0f, alpha);
            shapes.circle(drain.getPosition().x, drain.getPosition().y, pulseRadius, 28);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void updatePlayer(float delta) {
        if (playerKnockbackCooldown > 0f) {
            playerKnockbackCooldown = Math.max(0f, playerKnockbackCooldown - delta);
        }

        input.set(0f, 0f);
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) input.x--;
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) input.x++;
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) input.y++;
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) input.y--;
        playerWalking = input.len2() > 0f;
        playerFacing = GameSprites.direction(input.x, input.y, playerFacing);
        activeInputDir.set(input);
        if (activeInputDir.len2() > 0f) activeInputDir.nor();

        float walkingSpeed = flood.isWet(centerX(), centerY())
                ? SPEED * (flood.getLocalDepth(centerX(), centerY()) >= 1.1f ? 0.45f : 0.65f)
                : SPEED;
        if (input.len2() > 0) input.nor().scl(walkingSpeed);

        float prevX = player.x;
        float prevY = player.y;

        boolean hitX = moveAxis((input.x + playerKnockback.x) * delta, true);
        boolean hitY = moveAxis((input.y + playerKnockback.y) * delta, false);

        if (hitX && playerKnockbackCooldown <= 0f && Math.abs(input.x) > 1f) {
            playerKnockback.x = -Math.signum(input.x) * FOOT_KNOCKBACK_SPEED;
            playerKnockbackCooldown = 0.22f;
        }
        if (hitY && playerKnockbackCooldown <= 0f && Math.abs(input.y) > 1f) {
            playerKnockback.y = -Math.signum(input.y) * FOOT_KNOCKBACK_SPEED;
            playerKnockbackCooldown = 0.22f;
        }

        float damping = (float) Math.exp(-FOOT_KNOCKBACK_DRAG * delta);
        playerKnockback.scl(damping);
        if (playerKnockback.len2() < 9f) playerKnockback.setZero();

        if (delta > 0f) {
            float actualVx = (player.x - prevX) / delta;
            float actualVy = (player.y - prevY) / delta;
            float velAlpha = 1f - (float) Math.exp(-14f * delta);
            playerVelocity.x = MathUtils.lerp(playerVelocity.x, actualVx, velAlpha);
            playerVelocity.y = MathUtils.lerp(playerVelocity.y, actualVy, velAlpha);
            if (playerVelocity.len2() < 9f && input.isZero()) playerVelocity.setZero();
        }
    }

    private boolean isInsideSafeYard(float x, float y) {
        if (rescue.isInEvacuationZone(x, y) || evacuationGate.contains(x, y)) return true;
        if (tutorial) {
            if (x >= tutorialCheckpoint.x - 10f && x <= tutorialCheckpoint.x + tutorialCheckpoint.width + 10f
                    && y >= tutorialCheckpoint.y - 10f && y <= tutorialCheckpoint.y + tutorialCheckpoint.height + 10f) {
                return true;
            }
            for (int i = 0; i < rescue.getEvacuationZones().size; i++) {
                Rectangle r = rescue.getEvacuationZones().get(i);
                if (x >= r.x - 6f && x <= r.x + r.width + 6f
                        && y >= r.y - 10f && y <= r.y + r.height + 10f) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean moveAxis(float amount, boolean xAxis) {
        if (amount == 0f) return false;
        float oldX = player.x;
        float oldY = player.y;
        boolean collided = false;
        boolean wasInside = isInsideSafeYard(centerX(), centerY());
        if (xAxis) {
            float unclamped = player.x + amount;
            player.x = MathUtils.clamp(unclamped, 0f, mapWidth - player.width);
            if (player.x != unclamped) collided = true;
        } else {
            float unclamped = player.y + amount;
            player.y = MathUtils.clamp(unclamped, 0f, mapHeight - player.height);
            if (player.y != unclamped) collided = true;
        }
        boolean isInside = isInsideSafeYard(centerX(), centerY());
        if (wasInside && !isInside) {
            player.setPosition(oldX, oldY);
            return true;
        }
        for (Rectangle wall : walls) {
            if (player.overlaps(wall)) {
                if (xAxis) player.x = amount > 0 ? wall.x - player.width : wall.x + wall.width;
                else player.y = amount > 0 ? wall.y - player.height : wall.y + wall.height;
                collided = true;
            }
        }
        return collided;
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        viewport.update(width, height, false);
        configureCameraZoom();
        clampCameraToMap();
        camera.update();
        hudViewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        sprites.dispose();
        props.dispose();
        if (captainPortrait != null) captainPortrait.dispose();
        hudSupplyIcon.dispose();
        hudZoneIcon.dispose();
        debugFont.dispose();
        objectiveFont.dispose();
        timerFont.dispose();
        announcementFont.dispose();
        promptFont.dispose();
        healthFont.dispose();
        abilityKeyFont.dispose();
        abilityLabelFont.dispose();
        bannerTitleFont.dispose();
        bannerSubFont.dispose();
        batch.dispose();
        shapes.dispose();
        mapRenderer.dispose();
        map.dispose();
    }
}