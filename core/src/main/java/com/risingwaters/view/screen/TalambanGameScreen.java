package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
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
import com.risingwaters.controller.VolunteerController;
import com.risingwaters.event.FlashFloodEvent;
import com.risingwaters.mission.BaniladColonMission;
import com.risingwaters.mission.FortunaMission;
import com.risingwaters.mission.Mission;
import com.risingwaters.mission.MissionObjective;
import com.risingwaters.mission.MissionResult;
import com.risingwaters.mission.TalambanMission;
import com.risingwaters.model.Civilian;
import com.risingwaters.model.CleanupTarget;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.model.TrafficObstacle;
import com.risingwaters.model.Volunteer;
import com.risingwaters.shop.Shop;
import com.risingwaters.system.FloodSystem;
import com.risingwaters.view.render.GameSprites;

// Shared rescue gameplay screen for the tutorial and the first three missions.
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
    private static final float DOCK_RANGE = 112f;
    private static final float CLEANUP_RANGE = 112f;
    private static final float GARBAGE_CLEAN_SECONDS = 1.3f;
    private static final float PLAYER_WATER_DAMAGE_INTERVAL = 2.0f;
    private static final int PLAYER_MAX_HEALTH = 3;

    // Pop up timing rules: 0.4s fade in, 1.0s hold, 0.6s fade out
    private static final float POPUP_FADE_IN = 0.4f;
    private static final float POPUP_HOLD = 1.0f;
    private static final float POPUP_FADE_OUT = 0.6f;
    private static final float POPUP_TOTAL = POPUP_FADE_IN + POPUP_HOLD + POPUP_FADE_OUT;
    private static final float POPUP_SPEED = 28f;

    private static final Color LIGHT_RED = new Color(1.0f, 0.42f, 0.44f, 1f);
    private static final Color LIGHT_GREEN = new Color(0.48f, 0.96f, 0.56f, 1f);
    private static final Color LIGHT_BLUE = new Color(0.48f, 0.84f, 1.0f, 1f);
    private static final Color ORANGE_WARN = new Color(1.0f, 0.66f, 0.25f, 1f);

    private static final String[] DAMAGE_QUIPS = {"Ouch!", "Arayy!", "Tangina-"};
    private static final String[] DEEP_WATER_QUIPS = {"Too deep!", "Water's too high!", "Arayy!"};
    private static final String[] RESCUE_QUIPS = {"Oh thank you!", "Hay salamat!"};
    private static final String[] UNLOAD_QUIPS = {"Safe and sound!", "Salamat kaayo!", "Nakaabot ra gyud!"};
    private static final String[] BARRIER_QUIPS = {"Placing a Barrier!", "Setting up a barrier!"};
    private static final String[] REPAIR_QUIPS = {"Patching her up!", "Good as new!"};
    private static final String[] VOLUNTEER_QUIPS = {"Volunteers, move out!", "On our way!"};
    private static final String[] FULL_BOAT_QUIPS = {"Boat is full!", "No more room!"};
    private static final String[] TRASH_QUIPS = {"Trash cleared!", "Way's clear!"};
    private static final String[] FLOOD_SURGE_QUIPS = {"Flash flood incoming!", "Hold steady!"};

    private static final boolean SHOW_CLEANUP_MARKERS_ONLY_AFTER_RESCUE = false;

    private enum MarkerType {
        CIVILIAN,
        DRAIN,
        TRASH
    }

    private static final class OffscreenMarker {
        MarkerType type;
        String id;
        boolean protectedDrain;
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

    private final int missionNumber;
    private final boolean tutorial;
    private final boolean missionTwo;
    private final boolean missionThree;
    private ResourceController resources;
    private TrafficController traffic;
    private Rectangle tutorialCheckpoint = new Rectangle();
    private boolean tutorialWalked;
    private boolean tutorialLaunched;
    private boolean tutorialRepaired;
    private boolean tutorialBarrier;
    private boolean tutorialBoatDamaged;

    private final CebuRisingWatersGame game;
    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapes;
    private GameSprites sprites;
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
    private final GlyphLayout glyph = new GlyphLayout();
    private final Vector3 projVec = new Vector3();
    private final Vector2 promptScreenPos = new Vector2();

    private float mapWidth;
    private float mapHeight;
    private float safeSpawnX;
    private float safeSpawnY;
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
    private VolunteerController volunteers;
    private String abilityMessage = "Shift: Morale Boost | B: Barrier | V: Volunteers | F: Repair";
    private float waterDamageCooldown;
    private String boatMessage = "Press E at the evacuation gate to launch your rescue boat.";
    private boolean rescueStageCompletedAnnounced;

    // Announcement state
    private String bannerAnnouncement = "RESCUE ALL CIVILIANS!";
    private float bannerTimer = 3.5f;

    // Button context prompt state
    private String promptLabel = "";
    private String promptKey = "E";
    private float promptTargetX;
    private float promptTargetY;
    private float promptAlpha;

    // Reusable collections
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
        batch = new SpriteBatch();
        initFonts();

        loadBuildingCollisions();
        loadGateAreas();
        loadPlayerSpawn();
        if (tutorial) tutorialCheckpoint = readZone("TutorialCheckpoint");
        loadRescueObjects();
        loadBoat();
        loadFloodCleanup();
        if (missionTwo) traffic = new TrafficController(map, walls);
        if (missionThree) resources = new ResourceController(map);
        flood.enablePortableBarriers();
        mission = missionTwo ? new BaniladColonMission(rescue, flood, traffic)
                : missionThree ? new FortunaMission(rescue, flood, resources)
                : new TalambanMission(rescue, flood);

        Vector2 volunteerStart = getVolunteerStart();
        volunteers = new VolunteerController(game.getShop().getLevel(Shop.VOLUNTEERS), flood,
                walls, mapWidth, mapHeight, volunteerStart.x, volunteerStart.y);
        movePlayerToSafeStart();

        hudCamera = new OrthographicCamera();
        hudViewport = new ScreenViewport(hudCamera);

        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        configureCameraZoom();
        snapCameraToTarget();
        hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override
    public void show() {
        game.getAudio().playMissionMusic(missionNumber);
        game.getAudio().startLevelAmbience();
        if (Gdx.graphics.getWidth() > 0 && Gdx.graphics.getHeight() > 0) {
            viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
            configureCameraZoom();
            clampCameraToMap();
            camera.update();
            hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        }
    }

    // Matches the deterministic sprite variant assignment inside GameSprites.
    // Adjust if civilian_a/b/c correspond to different genders or ages.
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
                announcementFont = buildFont(generator, 24, 2.0f);
                promptFont = buildFont(generator, 18, 1.6f);
                healthFont = buildFont(generator, 16, 1.2f);
                abilityKeyFont = buildFont(generator, 14, 1.5f);
                abilityLabelFont = buildFont(generator, 13, 1.2f);
                return;
            }
        } catch (Exception e) {
            Gdx.app.error("Talamban", "FreeType font init failed, falling back to default font", e);
        } finally {
            if (generator != null) generator.dispose();
        }
        objectiveFont = scaledFallback(1.25f);
        timerFont = scaledFallback(2.0f);
        announcementFont = scaledFallback(1.5f);
        promptFont = scaledFallback(1.2f);
        healthFont = scaledFallback(1.1f);
        abilityKeyFont = scaledFallback(1.0f);
        abilityLabelFont = scaledFallback(0.95f);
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
        float alpha = 1f - (float) Math.exp(-CAMERA_FOLLOW_SPEED * delta);
        camera.position.x = MathUtils.lerp(camera.position.x, activeTargetX(), alpha);
        camera.position.y = MathUtils.lerp(camera.position.y, activeTargetY(), alpha);
        clampCameraToMap();
        camera.update();
    }

    // Stops camera movement cleanly at every border of the map.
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

    private Vector2 getVolunteerStart() {
        MapLayer layer = map.getLayers().get("BoatSpawn");
        if (layer != null && layer.getObjects().getCount() > 0) {
            MapObject spawn = layer.getObjects().get(0);
            Object x = spawn.getProperties().get("x");
            Object y = spawn.getProperties().get("y");
            if (x instanceof Number && y instanceof Number) {
                return new Vector2(((Number) x).floatValue(), ((Number) y).floatValue());
            }
        }
        return new Vector2(centerX(), centerY());
    }

    private void loadBoat() {
        boat = new RescueBoat(0f, 0f,
                2 + game.getShop().getLevel(Shop.BOAT_CAPACITY),
                175f * (1f + 0.15f * game.getShop().getLevel(Shop.BOAT_SPEED)),
                100f + 25f * game.getShop().getLevel(Shop.BOAT_HEALTH));
        repairKits = 2 + game.getShop().getLevel(Shop.REPAIR_SUPPLIES);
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
                4 + game.getShop().getLevel(Shop.CLEANUP_TOOLS),
                3 + game.getShop().getLevel(Shop.BARRIER_SUPPLIES));
        if (tutorial) {
            for (int i = 1; i < rescue.getEvacuationZones().size; i++) {
                flood.addEvacuationArea(rescue.getEvacuationZones().get(i));
            }
        }
        MapLayer drains = map.getLayers().get("Drainage");
        MapLayer garbage = map.getLayers().get("Garbage");
        if (drains == null || garbage == null) {
            throw new IllegalStateException("Missing Drainage or Garbage object layer");
        }
        for (MapObject obj : drains.getObjects()) {
            float x = number(obj, "x", 0f);
            float y = number(obj, "y", 0f);
            boolean clogged = Boolean.TRUE.equals(obj.getProperties().get("clogged"));
            float time = number(obj, "cleaningTime", 5f);
            float reduction = number(obj, "floodReduction", 0.2f);
            float faster = 1f + 0.20f * game.getShop().getLevel(Shop.CLEANUP_TOOLS);
            flood.addDrain(new Drainage(obj.getName(), x, y, clogged, time / faster, reduction));
        }
        for (MapObject obj : garbage.getObjects()) {
            flood.addGarbage(new GarbagePile(obj.getName(), number(obj, "x", 0f), number(obj, "y", 0f)));
        }
        MapLayer heavyLayer = map.getLayers().get("HeavyFloodZones");
        if (heavyLayer != null) {
            for (MapObject obj : heavyLayer.getObjects()) {
                if (obj instanceof RectangleMapObject) {
                    flood.addHeavyZone(((RectangleMapObject) obj).getRectangle());
                }
            }
        }
        flood.addBarrierSupplies(Math.max(0, flood.getDrains().size * 2 - flood.getBarrierSupplies()));
    }

    private float number(MapObject obj, String key, float fallback) {
        Object value = obj.getProperties().get(key);
        return value instanceof Number ? ((Number) value).floatValue() : fallback;
    }

    private float centerX() { return player.x + player.width / 2f; }
    private float centerY() { return player.y + player.height / 2f; }

    private boolean nearBoat() {
        return boatSummoned && boat.getPosition().dst2(centerX(), centerY()) <= DOCK_RANGE * DOCK_RANGE;
    }

    private boolean nearEvacuationGate() {
        float gx = evacuationGate.x + evacuationGate.width * 0.5f;
        float gy = evacuationGate.y + evacuationGate.height * 0.5f;
        return evacuationGate.contains(centerX(), centerY())
                || Vector2.dst2(centerX(), centerY(), gx, gy) <= 84f * 84f;
    }

    private boolean placePlayerOnDryGround(float bx, float by) {
        for (int radius = 24; radius <= 96; radius += 12) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8d;
                float x = bx + (float) Math.cos(angle) * radius;
                float y = by + (float) Math.sin(angle) * radius;
                if (!flood.isInDryWorkArea(x, y)) continue;
                Rectangle position = new Rectangle(x - PLAYER_SIZE / 2f,
                        y - PLAYER_SIZE / 2f, PLAYER_SIZE, PLAYER_SIZE);
                if (position.x < 0f || position.y < 0f || position.x + position.width > mapWidth
                        || position.y + position.height > mapHeight) continue;
                boolean blocked = false;
                for (int i = 0; i < walls.size; i++) {
                    if (position.overlaps(walls.get(i))) { blocked = true; break; }
                }
                if (!blocked) {
                    player.setPosition(position.x, position.y);
                    return true;
                }
            }
        }
        return false;
    }

    private CleanupTarget findNearestCleanupTarget(float x, float y) {
        CleanupTarget nearest = null;
        float best = CLEANUP_RANGE * CLEANUP_RANGE;
        for (int i = 0; i < flood.getGarbage().size; i++) {
            GarbagePile pile = flood.getGarbage().get(i);
            if (pile.isCleared()) continue;
            float d2 = pile.getPosition().dst2(x, y);
            if (d2 <= best) { best = d2; nearest = pile; }
        }
        if (nearest == null) {
            for (int i = 0; i < flood.getDrains().size; i++) {
                Drainage drain = flood.getDrains().get(i);
                if (drain.isCleared()) continue;
                float d2 = drain.getPosition().dst2(x, y);
                if (d2 <= best) { best = d2; nearest = drain; }
            }
        }
        return nearest;
    }

    private GarbagePile findNearestLooseGarbage(float x, float y) {
        GarbagePile nearest = null;
        float best = CLEANUP_RANGE * CLEANUP_RANGE;
        for (int i = 0; i < flood.getGarbage().size; i++) {
            GarbagePile pile = flood.getGarbage().get(i);
            if (pile.isCleared()) continue;
            float d2 = pile.getPosition().dst2(x, y);
            if (d2 > best) continue;
            boolean blocksDrain = false;
            for (int j = 0; j < flood.getDrains().size; j++) {
                Drainage drain = flood.getDrains().get(j);
                if (!drain.isCleared() && pile.getPosition().dst2(drain.getPosition()) < 165f * 165f) {
                    blocksDrain = true;
                    break;
                }
            }
            if (!blocksDrain) {
                best = d2;
                nearest = pile;
            }
        }
        return nearest;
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
    }

    private void toggleBoat() {
        if (drivingBoat) {
            float bx = boat.getPosition().x, by = boat.getPosition().y;
            if (rescue.isComplete() && flood.isNearDryWorkArea(bx, by)
                    && placePlayerOnDryGround(bx, by)) {
                drivingBoat = false;
                boat.setParked(true);
                boat.clearMotion();
                boatMoving = false;
                playerVelocity.setZero();
                playerKnockback.setZero();
                boatMessage = "Boat parked. Walk into the dry zone and hold E to clean.";
                spawnPopup("Anchoring here!", bx, by, Color.WHITE);
                return;
            }
            if (!closeToDock(bx, by)) {
                boatMessage = "Dock at the gate or enter a dry protected work area to disembark.";
                return;
            }
            drivingBoat = false;
            boat.setParked(false);
            boat.clearMotion();
            boatSummoned = false;
            playerVelocity.setZero();
            playerKnockback.setZero();
            movePlayerToSafeStart();
            boatMessage = "Boat stored. Press E at the gate to launch it again.";
            spawnPopup("Boat stored!", centerX(), centerY(), Color.WHITE);
            return;
        }
        if (boatSummoned && boat.isParked() && nearBoat()) {
            if (!boat.canMove()) {
                boatMessage = "Repair the boat first (F).";
                spawnPopup("Repair the boat first!", boat.getPosition().x, boat.getPosition().y, ORANGE_WARN);
                return;
            }
            boat.setParked(false);
            boat.clearMotion();
            drivingBoat = true;
            playerVelocity.setZero();
            playerKnockback.setZero();
            player.setPosition(boat.getPosition().x - PLAYER_SIZE / 2f,
                    boat.getPosition().y - PLAYER_SIZE / 2f);
            boatMessage = "Back aboard. Steer out of the protected work area.";
            spawnPopup("Boat deployed!", boat.getPosition().x, boat.getPosition().y, Color.WHITE);
            return;
        }
        if (!evacuationGate.contains(centerX(), centerY())) {
            boatMessage = "Go to the evacuation gate to launch the boat.";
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
                boat.takeDamage(25f);
                game.getAudio().playDamage();
                tutorialBoatDamaged = true;
                spawnPopup(pick(DAMAGE_QUIPS) + " -25 HP", boat.getPosition().x, boat.getPosition().y, LIGHT_RED);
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
            if (eHeld && rescue.getRescuingTarget() != null) current.scl(0.15f);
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
                boatMessage = "Boat destroyed. Press R to retry.";
            }
            player.setPosition(boat.getPosition().x - PLAYER_SIZE / 2f, boat.getPosition().y - PLAYER_SIZE / 2f);
        } else {
            updatePlayer(delta);
            flood.currentAt(centerX(), centerY(), arrowCurrent);
            if (flood.isWet(centerX(), centerY())) {
                waterDamageCooldown -= delta;
                if (waterDamageCooldown <= 0f) {
                    playerHealth--;
                    game.getAudio().playDamage();
                    waterDamageCooldown = PLAYER_WATER_DAMAGE_INTERVAL;
                    healthMessage = "Deep water! Lost 1 HP. Get back to dry ground.";
                    spawnPopup(pick(DEEP_WATER_QUIPS) + " -1 HP", centerX(), centerY(), LIGHT_RED);
                }
            } else {
                waterDamageCooldown = 0f;
            }
        }

        // Context sensitive E action (Launch/Park/Store boat, Unload, Hold Rescue, Hold Clean)
        handleContextInteractE(delta, eJustPressed, eHeld);

        // Track on foot civilian escort arrival at evacuation zone
        if (!drivingBoat) {
            int prevEvac = rescue.getEvacuatedCount();
            rescue.update(centerX(), centerY());
            if (rescue.getEvacuatedCount() > prevEvac) {
                spawnPopup(pick(UNLOAD_QUIPS), centerX(), centerY(), LIGHT_GREEN);
            }
        }

        // Ability: B deploys portable flood barriers
        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            float x = activeTargetX();
            float y = activeTargetY();
            if (!rescue.isComplete()) {
                flood.setBarrierMessage("Rescue every civilian before deploying flood barriers.");
                spawnPopup("Rescue everyone first!", x, y, ORANGE_WARN);
            } else {
                int before = flood.getBarriers().size;
                flood.placeBarrier(x, y);
                if (flood.getBarriers().size > before) {
                    game.getAudio().playBarrier();
                    spawnPopup(pick(BARRIER_QUIPS), x, y, LIGHT_BLUE);
                    if (tutorial) {
                        for (Drainage drain : flood.getDrains())
                            if (flood.isDrainProtected(drain)) tutorialBarrier = true;
                    }
                } else {
                    String hint = flood.getBarrierSupplies() <= 0 ? "No barriers left!"
                            : flood.getBarrierMessage().contains("upstream") || flood.getBarrierMessage().contains("Current flows")
                            ? "Place barriers upstream!"
                            : flood.getBarrierMessage().contains("46") ? "Space barriers apart!"
                            : "Move near a clogged drain!";
                    spawnPopup(hint, x, y, ORANGE_WARN);
                }
            }
        }

        // Repair boat: F
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) {
            if (repairKits > 0 && boat.getHealth() < boat.getMaxHealth()
                    && (drivingBoat || nearBoat() || rescue.isInEvacuationZone(centerX(), centerY()))) {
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

        // Ability: V commands Volunteers
        if (Gdx.input.isKeyJustPressed(Input.Keys.V)) {
            float x = activeTargetX();
            float y = activeTargetY();
            volunteers.assign(x, y, rescue.isComplete());
            if (volunteers.getVolunteers().size > 0) {
                game.getAudio().playVolunteers();
                spawnPopup(pick(VOLUNTEER_QUIPS), x, y, LIGHT_BLUE);
            } else {
                spawnPopup("No volunteers available!", x, y, ORANGE_WARN);
            }
        }

        // Mission 3 supplies (J / K)
        if (missionThree) {
            float x = activeTargetX();
            float y = activeTargetY();
            if (Gdx.input.isKeyJustPressed(Input.Keys.J) && resources.collect(x, y)) {
                flood.addBarrierSupplies(2);
                spawnPopup("Supplies loaded!", x, y, Color.GOLD);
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

        // Mission 2 traffic clearing (T)
        if (missionTwo) {
            int prevCleared = traffic.getClearedCount();
            traffic.update(delta, activeTargetX(), activeTargetY(), Gdx.input.isKeyPressed(Input.Keys.T));
            if (traffic.getClearedCount() > prevCleared) {
                spawnPopup("Road cleared!", activeTargetX(), activeTargetY(), Color.GOLD);
            }
        }

        volunteers.update(delta, rescue.isComplete());
        moraleBoost.update(delta);
        flood.update(delta);
        rescue.setAllowWalkingForAll(flood.getDepth() <= FloodSystem.WALKABLE_DEPTH);
        collisionCooldown = Math.max(0f, collisionCooldown - delta);

        if (rescue.isComplete() && !rescueStageCompletedAnnounced) {
            rescueStageCompletedAnnounced = true;
            bannerAnnouncement = "ALL CIVILIANS SAFE! CLEAR THE DRAINS!";
            bannerTimer = 3.5f;
        }

        if (flood.getDepth() <= FloodSystem.BOAT_DEPTH && drivingBoat) {
            drivingBoat = false;
            boat.setParked(false);
            boat.clearMotion();
            boatSummoned = false;
            movePlayerToSafeStart();
            boatMessage = "Flood cleared. Boat stored.";
        }
    }

    private void handleContextInteractE(float delta, boolean eJustPressed, boolean eHeld) {
        if (drivingBoat) {
            flood.cancelCleaning();
            float bx = boat.getPosition().x;
            float by = boat.getPosition().y;

            // 1. Unload passengers at dock
            if (eJustPressed && closeToDock(bx, by) && boat.getPassengerCount() > 0) {
                rescue.cancelRescue();
                int delivered = rescue.evacuateBoatPassengers(boat);
                if (delivered > 0) {
                    boatMessage = delivered + " civilians evacuated at the center!";
                    spawnPopup(pick(UNLOAD_QUIPS), bx, by, LIGHT_GREEN);
                }
                return;
            }

            // 2. Hold E to rescue nearby stranded civilian
            Civilian nearCiv = rescue.nearestBoatRescue(bx, by);
            if (nearCiv != null) {
                if (!boat.hasRoom()) {
                    rescue.cancelRescue();
                    if (eJustPressed) {
                        game.getAudio().playBoatFull();
                        spawnPopup(pick(FULL_BOAT_QUIPS), bx, by, Color.YELLOW);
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

            // 3. Clean loose roadside garbage from boat once rescues are complete
            if (rescue.isComplete()) {
                GarbagePile loose = findNearestLooseGarbage(bx, by);
                if (loose != null) {
                    if (eJustPressed) {
                        int before = flood.getFinishedTasks();
                        flood.cleanLooseGarbageFromBoat(bx, by);
                        if (flood.getFinishedTasks() > before) {
                            spawnPopup(pick(TRASH_QUIPS), loose.getPosition().x, loose.getPosition().y, LIGHT_GREEN);
                        } else if (flood.getCleaners() <= 0) {
                            spawnPopup("No garbage cleaners left!", bx, by, ORANGE_WARN);
                        }
                    }
                    return;
                }
            }

            // 4. Park near dry work area or store boat at dock
            if (eJustPressed) {
                if ((rescue.isComplete() && flood.isNearDryWorkArea(bx, by)) || closeToDock(bx, by)) {
                    toggleBoat();
                } else if (!rescue.isComplete() && findNearestCleanupTarget(bx, by) != null) {
                    spawnPopup("Rescue everyone first!", bx, by, ORANGE_WARN);
                } else if (rescue.isComplete() && findNearestCleanupTarget(bx, by) != null) {
                    spawnPopup("Place barriers upstream!", bx, by, ORANGE_WARN);
                }
            }
            return;
        }

        // On foot context sensitive E
        float cx = centerX();
        float cy = centerY();

        // 1. Hold E to rescue walkable civilian
        Civilian walkCiv = rescue.nearestAvailable(cx, cy);
        if (walkCiv != null && !rescue.isEscorting()) {
            flood.cancelCleaning();
            Civilian rescued = rescue.holdWalkRescue(cx, cy, delta, eHeld);
            if (rescued != null) {
                game.getAudio().playCivilianRescue(civilianVoiceFor(rescued.getId()));
                spawnPopup(pick(RESCUE_QUIPS), rescued.getPosition().x, rescued.getPosition().y, Color.WHITE);
            }
            return;
        }
        rescue.cancelRescue();

        // 2. Hold E to clean nearby garbage or drain
        CleanupTarget target = findNearestCleanupTarget(cx, cy);
        if (target != null) {
            if (rescue.isComplete()) {
                boolean wasCleaning = flood.getCleaningProgress() > 0f;
                int prevDone = flood.getFinishedTasks();
                flood.clean(cx, cy, delta, eHeld, eJustPressed);
                if (!wasCleaning && flood.getCleaningProgress() > 0f) {
                    if (target instanceof Drainage) {
                        spawnPopup("Clearing these drains!", target.getPosition().x, target.getPosition().y, LIGHT_BLUE);
                    } else {
                        spawnPopup("Clearing the trash!", target.getPosition().x, target.getPosition().y, LIGHT_BLUE);
                    }
                }
                if (flood.getFinishedTasks() > prevDone) {
                    spawnPopup(target instanceof Drainage ? "Drain cleared!" : pick(TRASH_QUIPS),
                            target.getPosition().x, target.getPosition().y, LIGHT_GREEN);
                } else if (eJustPressed && flood.getCleaningProgress() <= 0f) {
                    String msg = flood.getMessage();
                    String hint = msg.contains("barriers") ? "Place barriers upstream!"
                            : msg.contains("cleaners") ? "No cleaners left!"
                            : "Clear garbage first!";
                    spawnPopup(hint, cx, cy, ORANGE_WARN);
                }
                return;
            } else {
                flood.cancelCleaning();
                if (eJustPressed) {
                    spawnPopup("Rescue everyone first!", cx, cy, ORANGE_WARN);
                    return;
                }
            }
        } else {
            flood.cancelCleaning();
        }

        // 3. Reboard parked boat or launch boat at evacuation gate
        if (eJustPressed && ((boatSummoned && boat.isParked() && nearBoat()) || evacuationGate.contains(cx, cy))) {
            toggleBoat();
        }
    }

    private void updateContextPrompt(float delta) {
        String label = null;
        String key = "E";
        float tx = activeTargetX();
        float ty = activeTargetY();

        if (drivingBoat) {
            float bx = boat.getPosition().x;
            float by = boat.getPosition().y;
            Civilian nearCiv = rescue.nearestBoatRescue(bx, by);
            if (closeToDock(bx, by) && boat.getPassengerCount() > 0) {
                label = "Unload the Passengers";
                tx = unloadZone.x + unloadZone.width * 0.5f;
                ty = unloadZone.y + unloadZone.height * 0.5f;
            } else if (nearCiv != null) {
                label = boat.hasRoom() ? "Rescue Civilian" : "Boat Full";
                tx = nearCiv.getPosition().x;
                ty = nearCiv.getPosition().y;
            } else if (rescue.isComplete() && findNearestLooseGarbage(bx, by) != null) {
                GarbagePile g = findNearestLooseGarbage(bx, by);
                label = "Clean Up Garbage";
                tx = g.getPosition().x;
                ty = g.getPosition().y;
            } else if (rescue.isComplete() && flood.isNearDryWorkArea(bx, by)) {
                label = "Park Evacuation Boat";
                tx = bx;
                ty = by + 24f;
            } else if (closeToDock(bx, by)) {
                label = "Store Evacuation Boat";
                tx = unloadZone.x + unloadZone.width * 0.5f;
                ty = unloadZone.y + unloadZone.height * 0.5f;
            }
        } else {
            float cx = centerX();
            float cy = centerY();
            Civilian walkCiv = rescue.nearestAvailable(cx, cy);
            CleanupTarget target = findNearestCleanupTarget(cx, cy);
            if (walkCiv != null && !rescue.isEscorting()) {
                label = "Rescue Civilian";
                tx = walkCiv.getPosition().x;
                ty = walkCiv.getPosition().y;
            } else if (rescue.isComplete() && target != null) {
                label = target instanceof Drainage ? "Clean Up the Drain" : "Clean Up Garbage";
                tx = target.getPosition().x;
                ty = target.getPosition().y;
            } else if (boatSummoned && boat.isParked() && nearBoat()) {
                label = "Launch Evacuation Boat";
                tx = boat.getPosition().x;
                ty = boat.getPosition().y;
            } else if (nearEvacuationGate()) {
                label = "Launch Evacuation Boat";
                tx = evacuationGate.x + evacuationGate.width * 0.5f;
                ty = evacuationGate.y + evacuationGate.height * 0.5f;
            }
        }

        if (label != null) {
            promptLabel = label;
            promptKey = key;
            promptTargetX = tx;
            promptTargetY = ty;
            promptAlpha = Math.min(1f, promptAlpha + delta / 0.25f);
        } else {
            promptAlpha = Math.max(0f, promptAlpha - delta / 0.30f);
        }
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            game.getAudio().stopLevelAmbience();
            game.setScreen(missionTwo ? new BaniladColonGameScreen(game)
                    : missionThree ? new FortunaGameScreen(game)
                    : new TalambanGameScreen(game, tutorial));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            rescue.cancelRescue();
            flood.cancelCleaning();
            game.getAudio().stopLevelAmbience();
            game.setScreen(new PauseMenuScreen(game, this, tutorial, missionThree ? 3 : missionTwo ? 2 : 1));
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) debugHud = !debugHud;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) collisionDebug = !collisionDebug;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) floodDebug = !floodDebug;

        float step = Math.min(delta, 1f / 30f);
        if (bannerTimer > 0f) bannerTimer = Math.max(0f, bannerTimer - step);

        wasFlashFloodActive = flashFlood.isActive();
        flashFlood.update(step, !tutorial && !rescue.isComplete() && flood.getDepth() > 0.4f);
        game.getAudio().setFlashFloodActive(flashFlood.isActive());
        if (!wasFlashFloodActive && flashFlood.isActive()) {
            spawnPopup(pick(FLOOD_SURGE_QUIPS), activeTargetX(), activeTargetY(), ORANGE_WARN);
        }
        flood.setSurgeBonus(flashFlood.getSurgeAmount());

        if (!mission.isFinished()) handleBoatControls(step);
        if (tutorial && !tutorialWalked && tutorialCheckpoint.contains(centerX(), centerY())) {
            tutorialWalked = true;
        }

        boolean equipmentDone = !tutorial || (tutorialWalked && tutorialLaunched
                && tutorialBarrier && tutorialRepaired);
        if (equipmentDone || playerHealth <= 0 || !boat.canMove() || mission.isTimeUp()) {
            mission.update(step, rescue, flood, boat, playerHealth);
        } else {
            mission.tick(step);
            if (mission instanceof TalambanMission) {
                ((TalambanMission) mission).syncProgress(rescue, flood);
            }
        }

        game.getAudio().setBoatMotorActive(drivingBoat && !mission.isFinished());
        game.getAudio().syncMoraleBoostLoop(drivingBoat && moraleBoost.isActive(), moraleBoost.getRemaining());

        // Finish drawing this exact camera view before showing the result overlay.
        MissionResult finishedResult = null;
        if (mission.isFinished()) {
            game.getAudio().stopLevelAmbience();
            finishedResult = mission.makeResult(rescue, flood, boat, playerHealth, repairKits,
                    2 + game.getShop().getLevel(Shop.REPAIR_SUPPLIES),
                    4 + game.getShop().getLevel(Shop.CLEANUP_TOOLS));
        }

        spriteTime += Math.min(delta, 0.05f);
        updateCamera(step);
        updateContextPrompt(step);
        updatePopups(step);
        computeOffscreenMarkers();

        // World Pass
        viewport.apply();
        ScreenUtils.clear(0.10f, 0.12f, 0.14f, 1f);
        mapRenderer.setView(camera);
        mapRenderer.render();
        drawFlood();
        if (missionTwo) drawTrafficMarkers();
        if (missionThree) drawResourceMarkers();

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (FloodBarrier barrier : flood.getBarriers()) {
            shapes.setColor(Color.valueOf("E8C86C"));
            float x = barrier.getPosition().x;
            float y = barrier.getPosition().y;
            shapes.rect(x - 15f, y - 6f, 30f, 12f);
        }
        shapes.end();

        drawCleanupMarkers();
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

        // HUD Pass
        hudViewport.apply();
        drawHudShapes();
        drawHudSpritesAndText();
        drawLightningFlash();

        if (finishedResult != null) {
            // Capture once after the final world and HUD pass; never during normal play.
            Pixmap lastFrame = null;
            try {
                lastFrame = ScreenUtils.getFrameBufferPixmap(0, 0,
                        Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            } catch (RuntimeException ignored) {
                // The result screen can still use its usual map art fallback.
            }
            try {
                if (tutorial) {
                    if (finishedResult.isSuccess()) game.completeTutorial();
                    game.setScreen(new TutorialCompleteScreen(game, finishedResult.isSuccess(), lastFrame));
                } else {
                    if (finishedResult.isSuccess()) {
                        if (missionTwo) game.awardMission2Completion(finishedResult.getReward());
                        else if (missionThree) game.awardMission3Completion(finishedResult.getReward());
                        else game.awardTalambanCompletion(finishedResult.getReward());
                    }
                    game.setScreen(new MissionResultScreen(game, finishedResult,
                            missionThree ? 3 : missionTwo ? 2 : 1,
                            missionTwo ? traffic.getClearedCount() : missionThree ? resources.getCompleted() : 0,
                            missionTwo ? traffic.getTotalCount() : missionThree ? resources.getTotal() : 0,
                            lastFrame));
                }
            } finally {
                if (lastFrame != null) lastFrame.dispose();
                dispose();
            }
            return;
        }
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
        boolean showClean = flood.getCleaningProgress() > 0f;
        if (!showRescue && !showClean) return;

        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        if (showRescue) {
            Civilian target = rescue.getRescuingTarget();
            drawProgressBar(target.getPosition().x, target.getPosition().y + 34f,
                    rescue.getRescueProgressRatio(), Color.GOLD);
        }

        if (showClean) {
            float barX = activeTargetX();
            float barY = activeTargetY() + 34f;
            float ratio;
            if (flood.getCleaningDrain() != null) {
                Drainage d = flood.getCleaningDrain();
                barX = d.getPosition().x;
                barY = d.getPosition().y + 28f;
                ratio = MathUtils.clamp(flood.getCleaningProgress() / Math.max(0.1f, d.getCleaningTime()), 0f, 1f);
            } else {
                CleanupTarget t = findNearestCleanupTarget(centerX(), centerY());
                if (t != null) {
                    barX = t.getPosition().x;
                    barY = t.getPosition().y + 28f;
                }
                ratio = MathUtils.clamp(flood.getCleaningProgress() / GARBAGE_CLEAN_SECONDS, 0f, 1f);
            }
            drawProgressBar(barX, barY, ratio, LIGHT_BLUE);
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

    // Tail is centered right below the boat/player; head extends outward with velocity.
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

        // Tail anchored directly below the boat or player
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

        // 2. Uncleared drains and garbage piles
        if (!SHOW_CLEANUP_MARKERS_ONLY_AFTER_RESCUE || rescue.isComplete()) {
            for (int i = 0; i < flood.getDrains().size; i++) {
                Drainage drain = flood.getDrains().get(i);
                if (drain.isCleared()) continue;
                addOffscreenMarker(
                        MarkerType.DRAIN, drain.getId(), flood.isDrainProtected(drain),
                        drain.getPosition().x, drain.getPosition().y,
                        44f, 34f, 0.5f,
                        camX, camY, viewHalfW, viewHalfH,
                        screenLeft, screenBottom, screenW, screenH,
                        pixelsPerWorldUnit, maxShrinkDistance
                );
            }

            for (int i = 0; i < flood.getGarbage().size; i++) {
                GarbagePile pile = flood.getGarbage().get(i);
                if (pile.isCleared()) continue;
                addOffscreenMarker(
                        MarkerType.TRASH, pile.getId(), false,
                        pile.getPosition().x, pile.getPosition().y,
                        34f, 34f, 0.5f,
                        camX, camY, viewHalfW, viewHalfH,
                        screenLeft, screenBottom, screenW, screenH,
                        pixelsPerWorldUnit, maxShrinkDistance
                );
            }
        }
    }

    private void addOffscreenMarker(
            MarkerType type, String id, boolean protectedDrain,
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

        float circleRadius;
        if (type == MarkerType.DRAIN) {
            circleRadius = (float) Math.hypot(iconW * 0.5f, iconH * 0.5f) + 3.5f;
        } else if (type == MarkerType.TRASH) {
            circleRadius = iconW * 0.5f + 4.5f;
        } else {
            circleRadius = Math.max(iconW, iconH) * 0.56f;
        }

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
        m.protectedDrain = protectedDrain;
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

    private void drawHudShapes() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();

        shapes.setProjectionMatrix(hudCamera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // 1. Off screen white circles with rotating arrowheads and drain/trash shapes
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

            if (m.type == MarkerType.DRAIN) {
                float s = m.iconW / 44f;
                shapes.setColor(m.protectedDrain ? Color.valueOf("40DBA0") : Color.CYAN);
                shapes.rect(m.iconX - 22f * s, m.iconY - 17f * s, 44f * s, 34f * s);
                shapes.setColor(Color.DARK_GRAY);
                shapes.rect(m.iconX - 17f * s, m.iconY - 12f * s, 34f * s, 24f * s);
                shapes.setColor(Color.LIGHT_GRAY);
                for (int grateOffset = -12; grateOffset <= 12; grateOffset += 8) {
                    shapes.rect(m.iconX + (grateOffset - 2f) * s, m.iconY - 9f * s, 4f * s, 18f * s);
                }
            } else if (m.type == MarkerType.TRASH) {
                float s = m.iconW / 34f;
                shapes.setColor(Color.ORANGE);
                shapes.circle(m.iconX, m.iconY, 17f * s, 20);
                shapes.setColor(Color.DARK_GRAY);
                shapes.rect(m.iconX - 9f * s, m.iconY - 7f * s, 18f * s, 14f * s);
                shapes.setColor(Color.LIGHT_GRAY);
                shapes.rect(m.iconX - 4f * s, m.iconY + 7f * s, 8f * s, 3f * s);
            }

            shapes.setColor(Color.WHITE);
            drawCircleOutline(m.iconX, m.iconY, m.circleRadius, 3.2f, 28);
        }

        // 2. Bottom left swapping Health Bar (white outline, black fill, light red health bar)
        float barX = 24f;
        float barY = 30f;
        float barW = 244f;
        float barH = 30f;
        float curHp = drivingBoat ? boat.getHealth() : playerHealth;
        float maxHp = drivingBoat ? boat.getMaxHealth() : PLAYER_MAX_HEALTH;
        float hpRatio = MathUtils.clamp(curHp / Math.max(1f, maxHp), 0f, 1f);

        shapes.setColor(Color.WHITE);
        shapes.rect(barX, barY, barW, barH);
        shapes.setColor(Color.BLACK);
        shapes.rect(barX + 3f, barY + 3f, barW - 6f, barH - 6f);
        shapes.setColor(LIGHT_RED);
        shapes.rect(barX + 3f, barY + 3f, (barW - 6f) * hpRatio, barH - 6f);

        // 3. Ability hollow white circle outlines to the right of the health bar
        float abilityRadius = 26f;
        float abilityCenterY = barY + 26f;
        float firstAbilityX = barX + barW + 54f;
        float abilitySpacing = 104f;

        shapes.setColor(moraleBoost.isActive() ? Color.GOLD : Color.WHITE);
        drawCircleOutline(firstAbilityX, abilityCenterY, abilityRadius, 3.2f, 32);

        shapes.setColor(flood.getBarrierSupplies() > 0 ? Color.WHITE : Color.GRAY);
        drawCircleOutline(firstAbilityX + abilitySpacing, abilityCenterY, abilityRadius, 3.2f, 32);

        shapes.setColor(volunteers.getVolunteers().size > 0 ? Color.WHITE : Color.GRAY);
        drawCircleOutline(firstAbilityX + abilitySpacing * 2f, abilityCenterY, abilityRadius, 3.2f, 32);

        // 4. Button Context Prompt white key circle outline
        if (promptAlpha > 0.01f && !promptLabel.isEmpty()) {
            Vector2 promptPos = computePromptScreenPos();
            glyph.setText(promptFont, promptLabel);
            float circleR = 14f;
            float gap = 10f;
            float totalW = glyph.width + gap + circleR * 2f;
            float circleX = promptPos.x - totalW * 0.5f + glyph.width + gap + circleR;
            float circleY = promptPos.y;

            shapes.setColor(0f, 0f, 0f, 0.45f * promptAlpha);
            shapes.circle(circleX, circleY, circleR, 24);
            shapes.setColor(1f, 1f, 1f, promptAlpha);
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
            if (m.type != MarkerType.CIVILIAN) continue;
            sprites.civilianIcon(batch, m.iconX, m.iconY, m.id, m.iconW, m.iconH, spriteTime);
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

        // 3. Top center Mission Timer and Flash Flood / Announcement Text
        int remainingSec = MathUtils.ceil(mission.getTimeRemaining());
        String timerStr = String.format("%02d:%02d", remainingSec / 60, remainingSec % 60);
        timerFont.setColor(remainingSec <= 30 ? LIGHT_RED : Color.WHITE);
        glyph.setText(timerFont, timerStr);
        timerFont.draw(batch, timerStr, screenW * 0.5f - glyph.width * 0.5f, screenH - 16f);

        String alertText = null;
        Color alertColor = Color.WHITE;
        if (flashFlood.isActive()) {
            alertText = flashFlood.getMessage();
            alertColor = Color.SCARLET;
        } else if (bannerTimer > 0f && !bannerAnnouncement.isEmpty()) {
            alertText = bannerAnnouncement;
            alertColor = Color.GOLD;
        } else if (flashFlood.getMessage() != null && !flashFlood.getMessage().isEmpty()) {
            alertText = flashFlood.getMessage();
            alertColor = ORANGE_WARN;
        }
        if (alertText != null) {
            announcementFont.setColor(alertColor);
            glyph.setText(announcementFont, alertText);
            announcementFont.draw(batch, alertText, screenW * 0.5f - glyph.width * 0.5f, screenH - 64f);
            announcementFont.setColor(Color.WHITE);
        }

        // 4. Bottom left Health Bar text ("current/max") + swapping mode label
        float barX = 24f;
        float barY = 30f;
        float barW = 244f;
        float barH = 30f;

        int curHpInt = drivingBoat ? Math.round(boat.getHealth()) : playerHealth;
        int maxHpInt = drivingBoat ? Math.round(boat.getMaxHealth()) : PLAYER_MAX_HEALTH;
        String hpText = curHpInt + "/" + maxHpInt;

        healthFont.setColor(Color.WHITE);
        glyph.setText(healthFont, hpText);
        healthFont.draw(batch, hpText,
                barX + (barW - glyph.width) * 0.5f,
                barY + (barH + glyph.height) * 0.5f);

        abilityLabelFont.setColor(Color.LIGHT_GRAY);
        abilityLabelFont.draw(batch, drivingBoat ? "BOAT HP" : "RESPONDER HP", barX, barY + barH + 18f);
        String repairText = "Repair [F]: " + repairKits;
        glyph.setText(abilityLabelFont, repairText);
        abilityLabelFont.draw(batch, repairText, barX + barW - glyph.width, barY + barH + 18f);

        // 5. Abilities to the right of the health bar
        float abilityRadius = 26f;
        float abilityCenterY = barY + 26f;
        float firstAbilityX = barX + barW + 54f;
        float abilitySpacing = 104f;

        String boostTitle = moraleBoost.isActive() ? "Boost ACTIVE"
                : moraleBoost.getCooldown() > 0f ? "Morale (" + MathUtils.ceil(moraleBoost.getCooldown()) + "s)"
                : "Morale Boost";
        drawAbilityLabels(firstAbilityX, abilityCenterY, abilityRadius,
                boostTitle, "SHIFT", Color.GOLD);

        drawAbilityLabels(firstAbilityX + abilitySpacing, abilityCenterY, abilityRadius,
                "Barrier (" + flood.getBarrierSupplies() + ")", "B", LIGHT_BLUE);

        drawAbilityLabels(firstAbilityX + abilitySpacing * 2f, abilityCenterY, abilityRadius,
                "Volunteers (" + volunteers.getVolunteers().size + ")", "V", LIGHT_GREEN);

        // 6. Button Context Prompt text + key letter inside white circle
        if (promptAlpha > 0.01f && !promptLabel.isEmpty()) {
            Vector2 promptPos = computePromptScreenPos();
            glyph.setText(promptFont, promptLabel);
            float circleR = 14f;
            float gap = 10f;
            float totalW = glyph.width + gap + circleR * 2f;
            float textX = promptPos.x - totalW * 0.5f;
            float textY = promptPos.y + glyph.height * 0.5f;

            promptFont.setColor(1f, 1f, 1f, promptAlpha);
            promptFont.draw(batch, promptLabel, textX, textY);

            float circleX = textX + glyph.width + gap + circleR;
            glyph.setText(promptFont, promptKey);
            promptFont.draw(batch, promptKey,
                    circleX - glyph.width * 0.5f,
                    promptPos.y + glyph.height * 0.5f);
            promptFont.setColor(Color.WHITE);
        }

        // 7. Contextual floating pop up texts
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

        // 8. Toggleable Debug HUD (press F2)
        if (debugHud) {
            drawDebugHud(screenW, screenH);
        }

        batch.end();
    }

    private void drawAbilityLabels(float cx, float cy, float radius, String title, String keyText, Color keyColor) {
        abilityKeyFont.setColor(keyColor);
        glyph.setText(abilityKeyFont, keyText);
        abilityKeyFont.draw(batch, keyText, cx + radius * 0.52f, cy + radius + 6f);

        abilityLabelFont.setColor(Color.WHITE);
        glyph.setText(abilityLabelFont, title);
        abilityLabelFont.draw(batch, title, cx - glyph.width * 0.5f, cy - radius - 6f);
    }

    private void drawDebugHud(float screenW, float screenH) {
        float x = screenW - 498f;
        float y = screenH - 20f;
        debugFont.setColor(Color.YELLOW);
        debugFont.draw(batch, "[DEBUG HUD | F2 Toggle | F3 Collisions | F4 Flood]", x, y);
        debugFont.setColor(Color.WHITE);
        debugFont.draw(batch, "Keys: E Interact/Rescue/Unload/Clean | Shift Boost | B Barrier | F Repair | V Vol", x, y - 22f);
        debugFont.draw(batch, "Evacuated: " + rescue.getEvacuatedCount() + "/" + rescue.getCivilianCount()
                + " | " + rescue.getMessage(), x, y - 44f);
        debugFont.draw(batch, "Boat HP: " + (int) boat.getHealth() + "/" + (int) boat.getMaxHealth()
                + " | Passengers: " + boat.getPassengerCount() + "/" + boat.getCapacity()
                + " | Mode: " + (drivingBoat ? "BOAT" : "FOOT"), x, y - 66f);
        debugFont.draw(batch, "Player HP: " + playerHealth + "/" + PLAYER_MAX_HEALTH
                + " | Kits: " + repairKits + " | Barriers: " + flood.getBarrierSupplies(), x, y - 88f);
        debugFont.draw(batch, "Flood: " + (int) (flood.getDepth() * 100f) + "% | Tasks: "
                + flood.getFinishedTasks() + "/" + flood.getTotalTasks()
                + " | Cleaners: " + flood.getCleaners(), x, y - 110f);
        debugFont.draw(batch, flood.getMessage(), x, y - 132f);
        debugFont.draw(batch, flood.getBarrierMessage(), x, y - 154f);
        debugFont.draw(batch, boatMessage, x, y - 176f);
        debugFont.draw(batch, healthMessage + " | " + abilityMessage, x, y - 198f);
        debugFont.draw(batch, volunteers.getMessage(), x, y - 220f);
        if (missionTwo) {
            debugFont.draw(batch, "M2 Traffic: " + traffic.getClearedCount() + "/" + traffic.getTotalCount()
                    + " | " + traffic.getMessage(), x, y - 242f);
        } else if (missionThree) {
            debugFont.draw(batch, "M3 Supplies: " + resources.getCarrying() + "/2 | Sectors: "
                    + resources.getCompleted() + "/" + resources.getTotal(), x, y - 242f);
        }
    }

    private String tutorialInstruction() {
        if (!tutorialWalked) return "STEP 1: Use WASD to reach the marked training checkpoint.";
        if (!tutorialLaunched) return "STEP 2: Stand at the evacuation gate and press E to launch the boat.";
        if (!rescue.isComplete()) return "STEP 3: Sail to both civilians, hold E to rescue, return to dock, press E to unload.";
        if (!tutorialBarrier) return "STEP 4: Place two spaced barriers UPSTREAM of the drain (B).";
        if (!tutorialRepaired) return "STEP 5: Press F to repair the practice boat.";
        if (!flood.allClean()) return "STEP 6: Press E in the dry pocket to park; hold E to clear trash then drainage.";
        return "TRAINING COMPLETE: Wait for the floodwater to recede.";
    }

    private void drawResourceMarkers() {
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (ResourceController.SupplyStation station : resources.getStations()) {
            shapes.setColor(station.stock > 0 ? Color.GOLD : Color.GRAY);
            shapes.rect(station.position.x - 20, station.position.y - 20, 40, 40);
        }
        for (ResourceController.EmergencyZone zone : resources.getZones()) {
            shapes.setColor(zone.finished() ? Color.GREEN
                    : zone.priority == 1 ? Color.SCARLET : Color.CYAN);
            shapes.circle(zone.position.x, zone.position.y, 22);
            shapes.setColor(Color.DARK_GRAY);
            shapes.circle(zone.position.x, zone.position.y, 8);
        }
        shapes.end();
    }

    private void drawTrafficMarkers() {
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (TrafficObstacle obstacle : traffic.getObstacles()) {
            Rectangle area = obstacle.getBounds();
            if (obstacle.isCleared()) {
                shapes.setColor(0.13f, 0.80f, 0.34f, 0.75f);
                shapes.rect(area.x, area.y, area.width, 5f);
            } else {
                shapes.setColor(Color.valueOf("F1A53B"));
                shapes.rect(area.x, area.y, area.width, area.height);
                shapes.setColor(Color.valueOf("26262E"));
                for (int i = 0; i < 3; i++)
                    shapes.rect(area.x + 8 + i * 19, area.y + 4f, 9f, area.height - 8f);
            }
        }
        shapes.end();
    }

    private void drawCleanupMarkers() {
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < flood.getDrains().size; i++) {
            Drainage drain = flood.getDrains().get(i);
            float x = drain.getPosition().x;
            float y = drain.getPosition().y;
            shapes.setColor(drain.isCleared() ? Color.FOREST
                    : flood.isDrainProtected(drain) ? Color.valueOf("40DBA0") : Color.CYAN);
            shapes.rect(x - 22f, y - 17f, 44f, 34f);
            shapes.setColor(Color.DARK_GRAY);
            shapes.rect(x - 17f, y - 12f, 34f, 24f);
            shapes.setColor(drain.isCleared() ? Color.GREEN : Color.LIGHT_GRAY);
            for (int grateOffset = -12; grateOffset <= 12; grateOffset += 8) {
                shapes.rect(x + grateOffset - 2f, y - 9f, 4f, 18f);
            }
        }
        for (GarbagePile pile : flood.getGarbage()) {
            float x = pile.getPosition().x;
            float y = pile.getPosition().y;
            shapes.setColor(pile.isCleared() ? Color.GREEN : Color.ORANGE);
            shapes.circle(x, y, 17f);
            shapes.setColor(Color.DARK_GRAY);
            shapes.rect(x - 9f, y - 7f, 18f, 14f);
            shapes.setColor(pile.isCleared() ? Color.GREEN : Color.LIGHT_GRAY);
            shapes.rect(x - 4f, y + 7f, 8f, 3f);
        }
        shapes.end();
    }

    private void drawActors() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (Civilian civilian : rescue.getCivilians()) {
            if (civilian.isEvacuated() || civilian.getState() == Civilian.State.BOARDED) continue;
            sprites.civilian(batch, civilian.getPosition().x, civilian.getPosition().y,
                    civilian.getId(), civilian.getState() == Civilian.State.ESCORTED, spriteTime);
        }
        if (volunteers.isDeployed()) {
            for (Volunteer helper : volunteers.getVolunteers()) {
                sprites.volunteer(batch, helper.getPosition().x, helper.getPosition().y,
                        helper.getFacing(), helper.getState() == Volunteer.State.MOVING, spriteTime);
            }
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
        shapes.begin(ShapeRenderer.ShapeType.Line);
        float rippleStartX = Math.max(24f, (float) Math.floor((camera.position.x - halfW) / 96f) * 96f + 24f);
        float rippleStartY = Math.max(24f, (float) Math.floor((camera.position.y - halfH) / 96f) * 96f + 24f);
        for (float y = rippleStartY; y < endY; y += 96f) {
            for (float x = rippleStartX; x < endX; x += 96f) {
                float water = flood.getVisualLocalDepth(x, y);
                if (water <= 0.22f) continue;
                float wave = (float) Math.sin(spriteTime * 3.1f + x * 0.023f + y * 0.016f);
                shapes.setColor(0.69f, 0.90f, 1f, 0.09f * Math.min(water, 1f));
                shapes.line(x - 12f + 5f * wave, y + 2f, x + 7f + 5f * wave, y + 2f);
            }
        }
        for (int i = 0; i < flood.getDrains().size; i++) {
            Drainage drain = flood.getDrains().get(i);
            if (!flood.isDrainProtected(drain)) continue;
            float x = drain.getPosition().x;
            float y = drain.getPosition().y;
            shapes.setColor(0.68f, 0.93f, 0.79f, 0.28f);
            shapes.circle(x, y, 184f, 48);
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

    private boolean moveAxis(float amount, boolean xAxis) {
        if (amount == 0f) return false;
        float oldX = player.x;
        float oldY = player.y;
        boolean collided = false;
        boolean wasInside = rescue.isInEvacuationZone(centerX(), centerY());
        if (xAxis) {
            float unclamped = player.x + amount;
            player.x = MathUtils.clamp(unclamped, 0f, mapWidth - player.width);
            if (player.x != unclamped) collided = true;
        } else {
            float unclamped = player.y + amount;
            player.y = MathUtils.clamp(unclamped, 0f, mapHeight - player.height);
            if (player.y != unclamped) collided = true;
        }
        boolean isInside = rescue.isInEvacuationZone(centerX(), centerY());
        if (wasInside != isInside && !evacuationGate.contains(centerX(), centerY())
                && !evacuationGate.contains(oldX + player.width / 2f, oldY + player.height / 2f)) {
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
        debugFont.dispose();
        objectiveFont.dispose();
        timerFont.dispose();
        announcementFont.dispose();
        promptFont.dispose();
        healthFont.dispose();
        abilityKeyFont.dispose();
        abilityLabelFont.dispose();
        batch.dispose();
        shapes.dispose();
        mapRenderer.dispose();
        map.dispose();
    }
}