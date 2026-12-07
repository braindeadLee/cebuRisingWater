package com.risingwaters.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.objects.*;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.risingwaters.model.Civilian;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.system.FloodSystem;
import com.badlogic.gdx.graphics.GL20;
import com.risingwaters.controller.RescueController;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.risingwaters.CebuRisingWatersGame;
import com.risingwaters.shop.Shop;
import com.risingwaters.mission.Mission;
import com.risingwaters.mission.MissionObjective;
import com.risingwaters.mission.MissionResult;
import com.risingwaters.mission.TalambanMission;
import com.risingwaters.ability.MoraleBoost;
import com.risingwaters.event.FlashFloodEvent;
import com.risingwaters.controller.VolunteerController;
import com.risingwaters.model.Volunteer;
import com.risingwaters.model.TrafficObstacle;
import com.risingwaters.controller.TrafficController;
import com.risingwaters.mission.BaniladColonMission;
import com.risingwaters.mission.FortunaMission;
import com.risingwaters.controller.ResourceController;
import com.risingwaters.view.render.GameSprites;

// Shared rescue gameplay screen for the tutorial and the first three missions.
public class TalambanGameScreen extends ScreenAdapter {
    private static final String MAP_PATH = "maps/mission1/Talamban.tmx";
    private static final String TUTORIAL_MAP_PATH = "maps/tutorial/tutorial_training.tmx";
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
    private static final float VIEW_WIDTH = 960f;
    private static final float VIEW_HEIGHT = 540f;
    private static final float SPEED = 215f;
    private static final float PLAYER_SIZE = 27f;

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
    private BitmapFont font;
    private float mapWidth;
    private float mapHeight;
    private float safeSpawnX;
    private float safeSpawnY;
    private final Rectangle player = new Rectangle();
    private final Array<Rectangle> walls = new Array<>();
    private final Rectangle evacuationGate = new Rectangle();
    private final Rectangle unloadZone = new Rectangle();
    private final Vector2 input = new Vector2();
    private boolean collisionDebug = false;
    private boolean floodDebug = false;
    private RescueController rescue;
    private OrthographicCamera hudCamera;
    private ScreenViewport hudViewport;
    private static final float CIVILIAN_RADIUS = 14f;
    private static final float DOCK_RANGE = 112f;
    private static final float PLAYER_WATER_DAMAGE_INTERVAL = 2.0f;
    private RescueBoat boat;
    private FloodSystem flood;
    private final Vector2 current = new Vector2();
    private float collisionCooldown;
    private int playerHealth = 3;
    private float deepWaterTime;
    private int repairKits;
    private String healthMessage = "Stay in the boat when the water is deep.";
    private boolean drivingBoat;
    private boolean boatSummoned;
    private Mission mission;
    private final MoraleBoost moraleBoost = new MoraleBoost();
    private final FlashFloodEvent flashFlood = new FlashFloodEvent();
    private VolunteerController volunteers;
    private String abilityMessage = "M: Morale Boost (boat) | Volunteers auto-clean after rescues (V: status).";
    private boolean cleaningLockedMessageShown;
    private float waterDamageCooldown;
    private String boatMessage = "Press B at the evacuation gate to launch your rescue boat.";


    public TalambanGameScreen(CebuRisingWatersGame game) {
        this(game, false);
    }

    // The training mission reuses all of Talamban's actual mechanics.
    public TalambanGameScreen(CebuRisingWatersGame game, boolean tutorial) {
        this(game, tutorial ? 0 : 1);
    }

    protected TalambanGameScreen(CebuRisingWatersGame game, int missionNumber) {
        this.game = game;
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
        viewport = new FitViewport(mapWidth, mapHeight, camera);
        shapes = new ShapeRenderer();
        sprites = new GameSprites();
        batch = new SpriteBatch();
        font = new BitmapFont();

        loadBuildingCollisions();
        loadGateAreas();
        loadPlayerSpawn();
        if (tutorial) tutorialCheckpoint = readZone("TutorialCheckpoint");
        loadRescueObjects();
        loadBoat();
        loadFloodCleanup();
        if (missionTwo) traffic = new TrafficController(map, walls);
        if (missionThree) resources = new ResourceController(map);
        // The same portable flood-control equipment is used in every mission.
        flood.enablePortableBarriers();
        mission = missionTwo ? new BaniladColonMission(rescue, flood, traffic)
                : missionThree ? new FortunaMission(rescue, flood, resources)
                : new TalambanMission(rescue, flood);
        // Helpers wait near the launch road instead of inside the fenced evacuation yard.
        Vector2 volunteerStart = getVolunteerStart();
        volunteers = new VolunteerController(game.getShop().getLevel(Shop.VOLUNTEERS), flood,
                walls, mapWidth, mapHeight, volunteerStart.x, volunteerStart.y);
        // Start at the safe playground so the boat is available right away.
        movePlayerToSafeStart();
        hudCamera = new OrthographicCamera();
        hudViewport = new ScreenViewport(hudCamera);

        viewport.update(
            Gdx.graphics.getWidth(),
            Gdx.graphics.getHeight(),
            true
        );

        centerCameraOnMap();
        hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private void loadBuildingCollisions() {
        MapLayer layer = map.getLayers().get("BuildingCollisions");
        if (layer == null) {
            Gdx.app.error("Talamban", "BuildingCollisions layer missing");
            return;
        }
        for (MapObject object : layer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                Rectangle r = ((RectangleMapObject) object).getRectangle();
                walls.add(new Rectangle(r));
            }
        }
    }

    private Rectangle readZone(String layerName) {
        MapLayer layer = map.getLayers().get(layerName);
        if (layer == null) throw new IllegalStateException(layerName + " layer missing");
        for (MapObject object : layer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                return new Rectangle(((RectangleMapObject)object).getRectangle());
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
                walls.add(new Rectangle(((RectangleMapObject)object).getRectangle()));
            }
        }
    }

    private void loadPlayerSpawn() {
        // LibGDX already flips Tiled's Y coordinates when loading the map.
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
            if (object instanceof RectangleMapObject) {
                evacuation = ((RectangleMapObject) object).getRectangle();
                break;
            }
        }
        if (evacuation == null) throw new IllegalStateException("No rectangle in EvacuationZone");
        rescue = new RescueController(civilianModels, evacuation);
        Gdx.app.log("Talamban", "Loaded " + civilianModels.size + " civilians and evacuation zone");
    }

    private Vector2 getVolunteerStart() {
        MapLayer layer = map.getLayers().get("BoatSpawn");
        if (layer != null && layer.getObjects().getCount() > 0) {
            MapObject spawn = layer.getObjects().get(0);
            Object x = spawn.getProperties().get("x");
            Object y = spawn.getProperties().get("y");
            if (x instanceof Number && y instanceof Number) {
                return new Vector2(((Number)x).floatValue(), ((Number)y).floatValue());
            }
        }
        return new Vector2(centerX(), centerY());
    }

    private void loadBoat() {
        // The player carries the boat. It appears after pressing B.
        boat = new RescueBoat(0f, 0f,
                2 + game.getShop().getLevel(Shop.BOAT_CAPACITY),
                175f * (1f + 0.15f * game.getShop().getLevel(Shop.BOAT_SPEED)),
                100f + 25f * game.getShop().getLevel(Shop.BOAT_HEALTH));
        repairKits = 2 + game.getShop().getLevel(Shop.REPAIR_SUPPLIES);
        boatSummoned = false;
    }

    private void movePlayerToSafeStart() {
        // Use the spawn we placed in Tiled.
        player.setPosition(safeSpawnX, safeSpawnY);
    }

    private boolean closeToDock(float x, float y) {
        // Passengers can only be unloaded at the gate.
        return unloadZone.contains(x, y);
    }

    private boolean findBoatLaunch() {
        // Try the shoreline spawn from Tiled first.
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
        // Pick a shoreline spot without any building collisions.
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
        // These are the places with deeper water.
        MapLayer heavyLayer = map.getLayers().get("HeavyFloodZones");
        if (heavyLayer != null) {
            for (MapObject obj : heavyLayer.getObjects()) {
                if (obj instanceof RectangleMapObject) {
                    flood.addHeavyZone(((RectangleMapObject) obj).getRectangle());
                }
            }
        }
        // Barriers are carried equipment, not pre-positioned map objects.
        // Give every level enough for two placements per drainage work area.
        flood.addBarrierSupplies(Math.max(0, flood.getDrains().size * 2
                - flood.getBarrierSupplies()));
    }

    private float number(MapObject obj, String key, float fallback) {
        Object value = obj.getProperties().get(key);
        return value instanceof Number ? ((Number)value).floatValue() : fallback;
    }

    private float centerX() { return player.x + player.width / 2f; }
    private float centerY() { return player.y + player.height / 2f; }

    private boolean nearBoat() {
        return boatSummoned && boat.getPosition().dst2(centerX(), centerY()) <= DOCK_RANGE * DOCK_RANGE;
    }

    // Put the responder on real dry ground beside the boat, without moving the boat.
    private boolean placePlayerOnDryGround(float bx, float by) {
        for (int radius = 24; radius <= 96; radius += 12) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8d;
                float x = bx + (float)Math.cos(angle) * radius;
                float y = by + (float)Math.sin(angle) * radius;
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

    private void toggleBoat() {
        if (drivingBoat) {
            float bx = boat.getPosition().x, by = boat.getPosition().y;
            if (rescue.isComplete() && flood.isNearDryWorkArea(bx, by)
                    && placePlayerOnDryGround(bx, by)) {
                // The boat stays anchored at the edge while the player cleans on foot.
                drivingBoat = false;
                boat.setParked(true);
                boatMoving = false;
                boatMessage = "Boat parked. Walk into the dry zone, hold C to clear trash then the drain.";
                return;
            }
            if (!closeToDock(bx, by)) {
                boatMessage = "Dock at the gate or enter a dry protected work area to disembark.";
                return;
            }
            drivingBoat = false;
            boat.setParked(false);
            boatSummoned = false;
            movePlayerToSafeStart();
            boatMessage = "Boat stored. Press B to launch it again.";
            return;
        }
        if (boatSummoned && boat.isParked() && nearBoat()) {
            // Reboard the same anchored boat, even after its drain is cleared.
            if (!boat.canMove()) { boatMessage = "Repair the boat first (H)."; return; }
            boat.setParked(false);
            drivingBoat = true;
            player.setPosition(boat.getPosition().x - PLAYER_SIZE / 2f,
                    boat.getPosition().y - PLAYER_SIZE / 2f);
            boatMessage = "Back aboard. Steer out of the protected work area.";
            return;
        }
        if (!evacuationGate.contains(centerX(), centerY())) {
            boatMessage = "Go to the evacuation gate to launch the boat.";
            return;
        }
        if (rescue.isEscorting()) {
            boatMessage = "Finish your escort first.";
            return;
        }
        if (!boat.canMove()) {
            boatMessage = "Repair your boat first.";
            return;
        }
        if (flood.getDepth() <= FloodSystem.BOAT_DEPTH) {
            boatMessage = "The water is too shallow for the boat.";
            return;
        }
        if (!findBoatLaunch()) {
            boatMessage = "No clear launch space outside the gate.";
            return;
        }
        boatSummoned = true;
        boat.setParked(false);
        drivingBoat = true;
        if (tutorial) {
            tutorialLaunched = true;
            if (!tutorialBoatDamaged) {
                boat.takeDamage(25f); // A small repair exercise for training.
                tutorialBoatDamaged = true;
            }
        }
        player.setPosition(boat.getPosition().x - PLAYER_SIZE/2f, boat.getPosition().y - PLAYER_SIZE/2f);
        boatMessage = "Boat launched. Pick up civilians with E, unload at the gate with U.";
    }

    private void handleBoatControls(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) toggleBoat();
        if (drivingBoat) {
            deepWaterTime = 0f;
            input.set(0, 0);
            if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) input.x--;
            if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) input.x++;
            if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) input.y++;
            if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) input.y--;
            boatMoving = input.len2() > 0f;
            boatFacing = GameSprites.direction(input.x, input.y, boatFacing);
            if (input.len2() > 0) input.nor().scl(boat.getSpeed() * moraleBoost.getSpeedMultiplier());
            flood.currentAt(boat.getPosition().x, boat.getPosition().y, current);
            // The current is weaker near the evacuation gate.
            if (closeToDock(boat.getPosition().x, boat.getPosition().y)) current.scl(0.18f);
            if (Gdx.input.isKeyPressed(Input.Keys.C)) current.scl(0.10f);
            if (moraleBoost.isActive()) current.scl(0.75f);
            boolean hit = boat.sail((input.x + current.x) * delta,
                    (input.y + current.y) * delta, flood, walls);
            if (hit && current.len() >= 30f
                    && !closeToDock(boat.getPosition().x, boat.getPosition().y)
                    && !flood.isProtected(boat.getPosition().x, boat.getPosition().y)
                    && collisionCooldown <= 0f) {
                boat.takeDamage(10f);
                collisionCooldown = 1.2f;
                boatMessage = "Strong current collision! -10 boat HP";
            }
            if (!boat.canMove()) {
                drivingBoat = false;
                boatMessage = "Boat destroyed. Press R to retry.";
            }
            player.setPosition(boat.getPosition().x - PLAYER_SIZE/2f, boat.getPosition().y - PLAYER_SIZE/2f);
        } else {
            updatePlayer(delta);
            if (flood.isWet(centerX(), centerY())) {
                // Walking in floodwater costs health right away and while staying there.
                waterDamageCooldown -= delta;
                if (waterDamageCooldown <= 0f) {
                    playerHealth--;
                    waterDamageCooldown = PLAYER_WATER_DAMAGE_INTERVAL;
                    healthMessage = "Deep water! Lost 1 HP. Get back to the playground.";
                }
            } else {
                waterDamageCooldown = 0f;
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            if (drivingBoat) rescue.pickUpByBoat(boat);
            else rescue.interact(centerX(), centerY());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.U)) {
            if (!drivingBoat) {
                boatMessage = "Board the rescue boat first (B).";
            } else if (!closeToDock(boat.getPosition().x, boat.getPosition().y)) {
                boatMessage = "Dock at the evacuation gate to unload passengers.";
            } else if (boat.getPassengerCount() == 0) {
                boatMessage = "There are no passengers to unload.";
            } else {
                int delivered = rescue.evacuateBoatPassengers(boat);
                boatMessage = delivered + " civilians evacuated at the center!";
            }
        }
        if (!drivingBoat) rescue.update(centerX(), centerY());

        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
            if (!rescue.isComplete()) {
                flood.setBarrierMessage("Rescue every civilian before deploying flood barriers.");
            } else {
                float x = drivingBoat ? boat.getPosition().x : centerX();
                float y = drivingBoat ? boat.getPosition().y : centerY();
                flood.placeBarrier(x, y);
                if (tutorial) {
                    for (Drainage drain : flood.getDrains())
                        if (flood.isDrainProtected(drain)) tutorialBarrier = true;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.H) && repairKits > 0
                && boat.getHealth() < boat.getMaxHealth() && (drivingBoat || nearBoat()
                || rescue.isInEvacuationZone(centerX(), centerY()))) {
            boat.repair(35f);
            repairKits--;
            if (tutorial) tutorialRepaired = true;
            healthMessage = "Boat repaired (+35 HP).";
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            if (!drivingBoat) abilityMessage = "Board the boat before using Morale Boost.";
            else if (moraleBoost.activate()) abilityMessage = "Morale Boost activated!";
            else abilityMessage = "Morale Boost recharging.";
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.V)) {
            float x = drivingBoat ? boat.getPosition().x : centerX();
            float y = drivingBoat ? boat.getPosition().y : centerY();
            volunteers.assign(x, y, rescue.isComplete());
        }

        // Finish all rescues before the drains and garbage can be cleaned.
        boolean cleaning = Gdx.input.isKeyPressed(Input.Keys.C);
        if (rescue.isComplete()) {
            if (drivingBoat) {
                flood.cancelCleaning();
                if (Gdx.input.isKeyJustPressed(Input.Keys.C))
                    flood.cleanLooseGarbageFromBoat(boat.getPosition().x, boat.getPosition().y);
            } else {
                flood.clean(centerX(), centerY(), delta, cleaning,
                        Gdx.input.isKeyJustPressed(Input.Keys.C));
            }
        } else {
            flood.cancelCleaning();
            if (Gdx.input.isKeyJustPressed(Input.Keys.C)) {
                flood.setMessage("Rescue all civilians first (" + rescue.getEvacuatedCount()
                        + "/" + rescue.getCivilianCount() + ").");
            }
        }
        if (missionThree) {
            float x = drivingBoat ? boat.getPosition().x : centerX();
            float y = drivingBoat ? boat.getPosition().y : centerY();
            if (Gdx.input.isKeyJustPressed(Input.Keys.J) && resources.collect(x, y)) {
                // Every supply collection carries flood-barrier equipment too.
                flood.addBarrierSupplies(2);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.K)) resources.deliver(x, y);
        }
        if (missionTwo) traffic.update(delta,
                drivingBoat ? boat.getPosition().x : centerX(),
                drivingBoat ? boat.getPosition().y : centerY(),
                Gdx.input.isKeyPressed(Input.Keys.T));
        volunteers.update(delta, rescue.isComplete());
        moraleBoost.update(delta);
        flood.update(delta);
        rescue.setAllowWalkingForAll(flood.getDepth() <= FloodSystem.WALKABLE_DEPTH);
        collisionCooldown = Math.max(0f, collisionCooldown - delta);

        if (flood.getDepth() <= FloodSystem.BOAT_DEPTH && drivingBoat) {
            drivingBoat = false;
            boat.setParked(false);
            boatSummoned = false;
            movePlayerToSafeStart();
            boatMessage = "Flood cleared. Boat stored.";
        }
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            // Start the mission again from the beginning.
            game.setScreen(missionTwo ? new BaniladColonGameScreen(game)
                    : missionThree ? new FortunaGameScreen(game)
                    : new TalambanGameScreen(game, tutorial));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.setScreen(new MainMenuScreen(game));
            dispose();
            return;
        }
        float step = Math.min(delta, 1f / 30f);
        // The surge changes water behavior but does not reset cleanup progress.
        flashFlood.update(step, !tutorial && !rescue.isComplete() && flood.getDepth() > 0.4f);
        flood.setSurgeBonus(flashFlood.getSurgeAmount());
        if (!mission.isFinished()) handleBoatControls(step);
        if (tutorial && !tutorialWalked && tutorialCheckpoint.contains(centerX(), centerY())) {
            tutorialWalked = true;
        }
        // Finish both equipment exercises before ending the tutorial.
        boolean equipmentDone = !tutorial || (tutorialWalked && tutorialLaunched
                && tutorialBarrier && tutorialRepaired);
        if (equipmentDone || playerHealth <= 0 || !boat.canMove()) {
            mission.update(step, rescue, flood, boat, playerHealth);
        }
        if (mission.isFinished()) {
            MissionResult result = mission.makeResult(rescue, flood, boat, playerHealth, repairKits,
                    2 + game.getShop().getLevel(Shop.REPAIR_SUPPLIES),
                    4 + game.getShop().getLevel(Shop.CLEANUP_TOOLS));
            if (tutorial) {
                if (result.isSuccess()) game.completeTutorial();
                game.setScreen(new TutorialCompleteScreen(game, result.isSuccess()));
            } else {
                if (result.isSuccess()) {
                    if (missionTwo) game.awardMission2Completion(result.getReward());
                    else if (missionThree) game.awardMission3Completion(result.getReward());
                    else game.awardTalambanCompletion(result.getReward());
                }
                game.setScreen(new MissionResultScreen(game, result, missionThree ? 3 : missionTwo ? 2 : 1,
                        missionTwo ? traffic.getClearedCount() : missionThree ? resources.getCompleted() : 0,
                        missionTwo ? traffic.getTotalCount() : missionThree ? resources.getTotal() : 0));
            }
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) collisionDebug = !collisionDebug;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) floodDebug = !floodDebug;

        spriteTime += Math.min(delta, 0.05f);
        viewport.apply();
        ScreenUtils.clear(0.10f, 0.12f, 0.14f, 1f);
        mapRenderer.setView(camera);
        mapRenderer.render();
        drawFlood();
        if (missionTwo) drawTrafficMarkers();
        if (missionThree) drawResourceMarkers();

        // Only draw equipment that the player has actually placed.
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
        drawCivilianStruggleEffects();
        if (tutorial && !tutorialWalked) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(Color.YELLOW);
            shapes.rect(tutorialCheckpoint.x, tutorialCheckpoint.y,
                    tutorialCheckpoint.width, tutorialCheckpoint.height);
            shapes.end();
        }

        if (floodDebug) {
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
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(Color.RED);
            for (Rectangle wall : walls) shapes.rect(wall.x, wall.y, wall.width, wall.height);
            shapes.setColor(Color.YELLOW);
            shapes.rect(player.x, player.y, player.width, player.height);
            shapes.end();
        }
        // Draw the text after the map so it stays on screen.
        hudViewport.apply();
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        float top = Gdx.graphics.getHeight() - 18f;
        font.draw(batch, tutorial
                ? "TUTORIAL | WASD Move | B Boat | E Rescue | U Unload | C Clean | P Barrier | H Repair | R Retry"
                : missionTwo ? "MISSION 2: BANILAD / COLON | T Clear road | B Boat | E Rescue | U Unload | C Clean | R Retry"
                : missionThree ? "MISSION 3: A.S. FORTUNA | J Pick Supplies | K Deliver | P Portable Barrier | C Clean | R Retry"
                : "MISSION 1: TALAMBAN | B Boat | E Rescue | U Unload | C Clean | P Barrier | H Repair | R Retry | ESC Menu", 14f, top);
        if (tutorial) {
            font.setColor(Color.YELLOW);
            font.draw(batch, tutorialInstruction(), 14f, top - 245f);
            font.setColor(Color.WHITE);
        }
        font.draw(batch, "Evacuated: " + rescue.getEvacuatedCount() + "/" + rescue.getCivilianCount()
            + "  |  " + (rescue.isComplete() ? "All civilians safe!" : rescue.getMessage()), 14f, top - 22f);
        font.draw(batch, "Boat HP " + (int)boat.getHealth() + "/" + (int)boat.getMaxHealth()
                + "  |  Passengers " + boat.getPassengerCount() + "/" + boat.getCapacity()
                + "  |  " + (drivingBoat ? "IN BOAT" : "ON FOOT"), 14f, top - 44f);
        font.draw(batch, "Player HP: " + playerHealth + "/3 | Repair kits: " + repairKits
                + " | Barriers: " + flood.getBarrierSupplies() + " | " + healthMessage, 14f, top - 66f);
        font.draw(batch, "Stage: " + (rescue.isComplete() ? "CLEANUP" : "RESCUE FIRST")
                + " | Flood: " + (int)(flood.getDepth() * 100f) + "% | Cleanup: "
                + flood.getFinishedTasks() + "/" + flood.getTotalTasks()
                + " | Garbage cleaners: " + flood.getCleaners(), 14f, top - 88f);
        font.draw(batch, missionTwo
                ? traffic.getMessage() + " | Routes: " + traffic.getClearedCount() + "/" + traffic.getTotalCount()
                : missionThree ? "Supplies " + resources.getCarrying() + "/2 | Sectors "
                    + resources.getCompleted() + "/" + resources.getTotal() + " | " + resources.getMessage()
                : flood.getMessage() + "  |  Cyan grates = drains, orange circles = garbage", 14f, top - 110f);
        font.draw(batch, flood.getBarrierMessage(), 14f, top - 132f);
        if (missionThree) {
            font.setColor(Color.YELLOW);
            font.draw(batch, "RESCUE > 2 UPSTREAM BARRIERS PER DRAIN > CLEAR BLOCKAGE > UNCLOG", 14f, top - 224f);
            font.setColor(Color.WHITE);
        }
        font.draw(batch, boatMessage, 14f, top - 154f);
        font.setColor(flashFlood.isActive() ? Color.SCARLET : Color.WHITE);
        font.draw(batch, flashFlood.getMessage() + " | " + abilityMessage, 14f, top - 176f);
        font.setColor(Color.WHITE);
        font.draw(batch, "Boost: " + (moraleBoost.isActive() ? "ACTIVE" : (int)moraleBoost.getCooldown() + "s cooldown")
                + " | Volunteers: " + volunteers.getVolunteers().size + " | " + volunteers.getMessage(), 14f, top - 198f);
        if (flood.allClean() && flood.getDepth() <= 0.01f) {
            font.draw(batch, "All drains and garbage cleared! Flood gone.", 14f, top - 220f);
        }
        if (drivingBoat && boat.getPassengerCount() > 0) {
            font.draw(batch, "Passengers aboard: dock at the evacuation gate, then press U.", 14f, top - 240f);
        }
        // Mission progress stays visible while playing.
        float objectiveY = top - 280f;
        for (MissionObjective objective : mission.getObjectives()) {
            font.setColor(objective.isDone() ? Color.GREEN : Color.WHITE);
            String prefix = objective.isDone() ? "[DONE] " : "[ ] ";
            font.draw(batch, prefix + objective.getText(), 14f, objectiveY);
            objectiveY -= 20f;
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    private String tutorialInstruction() {
        if (!tutorialWalked) return "STEP 1: Use WASD to reach the marked training checkpoint inside the yard.";
        if (!tutorialLaunched) return "STEP 2: Stand at the evacuation gate and press B to launch the boat.";
        if (!rescue.isComplete()) return "STEP 3: Sail to both civilians, press E, return to dock, then press U.";
        if (!tutorialBarrier) return "STEP 4: Place two spaced barriers UPSTREAM of the drain (P).";
        if (!tutorialRepaired) return "STEP 5: Press H to repair the practice boat.";
        if (!flood.allClean()) return "STEP 6: Press B in the dry pocket; clear trash, then unclog drainage (C).";
        return "TRAINING COMPLETE: Wait for the floodwater to recede.";
    }

    private void drawResourceMarkers() {
        // Yellow depots give limited supplies; colored circles show relief sectors.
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
        // Amber barriers block boats until T clears the route.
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
                    shapes.rect(area.x + 8 + i*19, area.y + 4f, 9f, area.height - 8f);
            }
        }
        shapes.end();
    }

    private void drawCleanupMarkers() {
        // Draw the cleanup spots so they are easy to find.
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < flood.getDrains().size; i++) {
            Drainage drain = flood.getDrains().get(i);
            float x = drain.getPosition().x;
            float y = drain.getPosition().y;
            // Teal means barriers have dried the work area; cyan still has current.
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
        // All actors share the same pixel scale; the model controls their positions.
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
        if (boatSummoned) sprites.boat(batch, boat.getPosition().x, boat.getPosition().y,
                boatFacing, drivingBoat && boatMoving, spriteTime);
        if (!drivingBoat) sprites.player(batch, centerX(), centerY(),
                playerFacing, playerWalking, spriteTime);
        batch.end();
    }

    private void drawCivilianStruggleEffects() {
        // Small water splashes distinguish stranded civilians from walking civilians.
        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (Civilian civilian : rescue.getCivilians()) {
            if (!civilian.isWaiting()) continue;
            float x = civilian.getPosition().x;
            float y = civilian.getPosition().y;
            if (!flood.isWet(x, y)) continue;
            float wave = (float)Math.sin(spriteTime * 6f + (civilian.getId().hashCode() & 7));
            shapes.setColor(0.55f, 0.90f, 1f, 0.72f);
            shapes.arc(x, y - 5f, 18f + wave * 2f, 195f, 150f, 14);
            shapes.arc(x, y - 5f, 20f - wave * 2f, 15f, 150f, 14);
            // Bubbles and splashes animate while the civilian waits for rescue.
            shapes.line(x - 16f, y + 2f + wave * 2f, x - 22f, y + 7f + wave * 2f);
            shapes.line(x + 16f, y + 2f - wave * 2f, x + 22f, y + 7f - wave * 2f);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawFlood() {
        if (flood.getDepth() <= 0.005f) return;
        // Coarse pixel-sized patches avoid thousands of tiny overlays every frame.
        final float tile = 48f;
        shapes.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (float y = 0f; y < mapHeight; y += tile) {
            for (float x = 0f; x < mapWidth; x += tile) {
                float cx = x + Math.min(tile, mapWidth - x) * 0.5f;
                float cy = y + Math.min(tile, mapHeight - y) * 0.5f;
                float water = flood.getVisualLocalDepth(cx, cy);
                if (water <= 0.015f) continue;
                float ripple = (float)Math.sin(spriteTime * 2.6f + x * 0.014f + y * 0.021f);
                shapes.setColor(0.08f, 0.43f + 0.035f * ripple, 0.74f,
                        Math.min(0.47f, water * (0.18f + 0.09f * ripple)));
                shapes.rect(x, y, Math.min(tile, mapWidth - x), Math.min(tile, mapHeight - y));
            }
        }
        shapes.end();
        // Short moving ripples show current direction without oversized flood arrows.
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (float y = 24f; y < mapHeight; y += 96f) {
            for (float x = 24f; x < mapWidth; x += 96f) {
                float water = flood.getVisualLocalDepth(x, y);
                if (water <= 0.22f) continue;
                float wave = (float)Math.sin(spriteTime * 3.1f + x * 0.023f + y * 0.016f);
                shapes.setColor(0.69f, 0.90f, 1f, 0.09f * Math.min(water, 1f));
                shapes.line(x - 12f + 5f * wave, y + 2f, x + 7f + 5f * wave, y + 2f);
            }
        }
        // A narrow border marks each work area while the water visually recedes.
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
        input.set(0f, 0f);
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) input.x--;
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) input.x++;
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) input.y++;
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) input.y--;
        playerWalking = input.len2() > 0f;
        playerFacing = GameSprites.direction(input.x, input.y, playerFacing);
        // Walking in deep water is slower than on dry ground.
        float walkingSpeed = flood.isWet(centerX(), centerY()) ? SPEED * (flood.getLocalDepth(centerX(), centerY()) >= 1.1f ? 0.45f : 0.65f) : SPEED;
        if (input.len2() > 0) input.nor().scl(walkingSpeed * delta);
        moveAxis(input.x, true);
        moveAxis(input.y, false);
    }

    private void moveAxis(float amount, boolean xAxis) {
        if (amount == 0f) return;
        float oldX = player.x;
        float oldY = player.y;
        boolean wasInside = rescue.isInEvacuationZone(centerX(), centerY());
        if (xAxis) player.x = MathUtils.clamp(player.x + amount, 0f, mapWidth - player.width);
        else player.y = MathUtils.clamp(player.y + amount, 0f, mapHeight - player.height);
        boolean isInside = rescue.isInEvacuationZone(centerX(), centerY());
        if (wasInside != isInside && !evacuationGate.contains(centerX(), centerY())
                && !evacuationGate.contains(oldX + player.width / 2f, oldY + player.height / 2f)) {
            player.setPosition(oldX, oldY);
            return;
        }
        for (Rectangle wall : walls) {
            if (player.overlaps(wall)) {
                if (xAxis) player.x = amount > 0 ? wall.x - player.width : wall.x + wall.width;
                else player.y = amount > 0 ? wall.y - player.height : wall.y + wall.height;
            }
        }
    }

    private void centerCameraOnMap() {
        camera.position.set(
            mapWidth / 2f,
            mapHeight / 2f,
            0f
        );

        camera.update();
    }


    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        centerCameraOnMap();
        hudViewport.update(width, height, true);
    }

    @Override public void dispose() { sprites.dispose(); font.dispose(); batch.dispose(); shapes.dispose(); mapRenderer.dispose(); map.dispose(); }
}
