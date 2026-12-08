package com.risingwaters.system;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.model.CleanupTarget;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.FloodBarrier;

// Handles water levels, cleanup, and the moving currents.
public final class FloodSystem {
    public static final float BOAT_DEPTH = 0.18f;
    public static final float WALKABLE_DEPTH = 0.20f;
    private static final float CLEANUP_RANGE = 112f;
    private static final float GARBAGE_CLEAN_SECONDS = 1.3f;
    private final Array<Rectangle> heavyZones = new Array<>();
    private float surgeBonus;
    private boolean portableBarriers;
    private final float mapWidth;
    private final float mapHeight;
    private final Rectangle evacuation;
    private final Array<Rectangle> extraEvacuationAreas = new Array<>();
    private final Array<Drainage> drains = new Array<>();
    private final Array<Float> dryVisualProgress = new Array<>();
    private static final float DRY_TRANSITION_SECONDS = 1.8f;
    private final Array<GarbagePile> garbage = new Array<>();
    private final Array<FloodBarrier> barriers = new Array<>();
    private int barrierSupplies;
    private String barrierMessage = "P: place equipment near a clogged drain after rescuing everyone.";
    private float depth = 1f;
    private float targetDepth = 1f;
    private int cleaners;
    private Drainage cleaningDrain;
    private CleanupTarget cleaningTarget;
    private float cleaningProgress;
    private String message = "Hold C on foot near garbage or drainage; roadside trash: press C from boat.";

    public FloodSystem(float mapWidth, float mapHeight, Rectangle evacuation) {
        this(mapWidth, mapHeight, evacuation, 4, 3);
    }

    public FloodSystem(float mapWidth, float mapHeight, Rectangle evacuation,
            int startingCleaners, int startingBarriers) {
        cleaners = Math.max(0, startingCleaners);
        barrierSupplies = Math.max(0, startingBarriers);
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.evacuation = new Rectangle(evacuation);
    }

    // The tutorial uses three separate safe-training-yard rectangles.
    public void addEvacuationArea(Rectangle area) {
        extraEvacuationAreas.add(new Rectangle(area));
    }
    private boolean inEvacuationArea(float x, float y) {
        if (evacuation.contains(x, y)) return true;
        for (int i = 0; i < extraEvacuationAreas.size; i++) {
            if (extraEvacuationAreas.get(i).contains(x, y)) return true;
        }
        return false;
    }
    private boolean overlapsEvacuationArea(Rectangle box) {
        if (box.overlaps(evacuation)) return true;
        for (int i = 0; i < extraEvacuationAreas.size; i++) {
            if (box.overlaps(extraEvacuationAreas.get(i))) return true;
        }
        return false;
    }
    public void addHeavyZone(Rectangle zone) { heavyZones.add(new Rectangle(zone)); }
    public Array<Rectangle> getHeavyZones() { return heavyZones; }
    public void enablePortableBarriers() { portableBarriers = true; }
    public void setBarrierMessage(String text) { barrierMessage = text; }
    public boolean isDrainProtected(Drainage drain) {
        return protectedDrainAt(drain.getPosition().x, drain.getPosition().y);
    }
    public boolean isInDryWorkArea(float x, float y) {
        return portableBarriers && protectedDrainAt(x, y);
    }
    // A boat can park at the water's edge while the responder enters dry ground.
    public boolean isNearDryWorkArea(float x, float y) {
        if (!portableBarriers) return false;
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drainHasProtection(drain)
                    && drain.getPosition().dst2(x, y) <= 235f * 235f) return true;
        }
        return false;
    }
    // Only the artwork fades out; collision and current use the real water depth.
    public float getVisualLocalDepth(float x, float y) {
        if (!insideMap(x, y) || inEvacuationArea(x, y)) return 0f;
        float visualDepth = Math.min(1.35f, depth * (1f + surgeBonus + heavyBonus(x, y)));
        if (!portableBarriers) return visualDepth;
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.getPosition().dst2(x, y) <= 185f * 185f && drainHasProtection(drain)) {
                return visualDepth * (1f - dryVisualProgress.get(i));
            }
        }
        return visualDepth;
    }
    private float heavyBonus(float x, float y) {
        for (int i = 0; i < heavyZones.size; i++) {
            if (heavyZones.get(i).contains(x, y)) return 0.25f;
        }
        return 0f;
    }
    public boolean hasPortableBarriers() { return portableBarriers; }
    public void addBarrierSupplies(int quantity) { barrierSupplies += Math.max(0, quantity); }
    public void setSurgeBonus(float bonus) { surgeBonus = Math.max(0f, bonus); }
    public float getLocalDepth(float x, float y) {
        if (!insideMap(x, y) || inEvacuationArea(x, y)) return 0f;
        // A pair of barriers around a clogged drain creates a dry cleanup pocket.
        if (portableBarriers && protectedDrainAt(x, y)) return 0f;
        float extra = surgeBonus;
        for (Rectangle zone : heavyZones) {
            if (zone.contains(x, y)) { extra += 0.25f; break; }
        }
        return Math.min(1.35f, depth * (1f + extra));
    }

    public void addDrain(Drainage drain) { drains.add(drain); dryVisualProgress.add(0f); }
    public void addGarbage(GarbagePile pile) { garbage.add(pile); }
    public void addBarrier(FloodBarrier barrier) { barriers.add(barrier); }
    public Array<FloodBarrier> getBarriers() { return barriers; }
    public int getBarrierSupplies() { return barrierSupplies; }
    public String getBarrierMessage() { return barrierMessage; }

    // The x direction follows the existing lane-based flood currents.
    // Westbound current: place barriers east of the inlet; reverse for eastbound.
    private float flowSignAt(float y) {
        int lane = (int)(y / 220f);
        return lane % 2 == 0 ? -1f : 1f;
    }

    private boolean upstreamOf(Drainage drain, float x) {
        return (x - drain.getPosition().x) * flowSignAt(drain.getPosition().y) <= -12f;
    }

    private boolean drainHasProtection(Drainage drain) {
        int count = 0;
        for (int i = 0; i < barriers.size; i++) {
            FloodBarrier barrier = barriers.get(i);
            if (!barrier.isPlaced() || !drain.getId().equals(barrier.getDrainId())) continue;
            if (barrier.getPosition().dst2(drain.getPosition()) > 145f * 145f) continue;
            if (!upstreamOf(drain, barrier.getPosition().x)) continue;
            count++;
        }
        return count >= 2;
    }

    private boolean protectedDrainAt(float x, float y) {
        // Indexed loops avoid nested LibGDX Array iterator crashes during rendering.
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.getPosition().dst2(x, y) <= 185f * 185f && drainHasProtection(drain)) {
                return true;
            }
        }
        return false;
    }

    public String getBarrierHint(Drainage drain) {
        return flowSignAt(drain.getPosition().y) > 0f
                ? "Current flows east: deploy two spaced barriers WEST of the drain."
                : "Current flows west: deploy two spaced barriers EAST of the drain.";
    }

    public boolean isProtected(float x, float y) {
        // A single barrier does not remove a strong current.
        return protectedDrainAt(x, y);
    }

    // Barrier equipment is deployed upstream, not at pre-made map markers.
    public void placeBarrier(float x, float y) {
        if (barrierSupplies <= 0) {
            barrierMessage = "Out of barriers. Check your carried equipment.";
            return;
        }
        Drainage closest = null;
        float best = 155f * 155f;
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.isCleared() || drainHasProtection(drain)) continue;
            float distance = drain.getPosition().dst2(x, y);
            if (distance < best) { closest = drain; best = distance; }
        }
        if (closest == null || inEvacuationArea(x, y)) {
            barrierMessage = "Find an unprotected clogged drain outside the evacuation area.";
            return;
        }
        if (!upstreamOf(closest, x)) {
            barrierMessage = getBarrierHint(closest);
            return;
        }
        for (int i = 0; i < barriers.size; i++) {
            FloodBarrier b = barriers.get(i);
            if (b.isPlaced() && b.getPosition().dst2(x, y) < 46f * 46f) {
                barrierMessage = "Place the next barrier at least 46 units away from the first.";
                return;
            }
        }
        FloodBarrier placed = new FloodBarrier("Portable-" + (barriers.size + 1),
                x, y, closest.getId());
        placed.place();
        barriers.add(placed);
        barrierSupplies--;
        barrierMessage = drainHasProtection(closest)
                ? "Protected! Use B to disembark; clear garbage before drainage (C)."
                : "One barrier set. Place a second spaced barrier upstream of this drain.";
    }
    public Array<Drainage> getDrains() { return drains; }
    public Array<GarbagePile> getGarbage() { return garbage; }
    public Rectangle getEvacuation() { return evacuation; }
    public float getDepth() { return depth; }
    public float getTargetDepth() { return targetDepth; }
    public int getCleaners() { return cleaners; }
    public String getMessage() { return message; }
    public void setMessage(String text) { message = text; }
    public float getCleaningProgress() { return cleaningProgress; }
    public Drainage getCleaningDrain() { return cleaningDrain; }

    public int getTotalTasks() { return drains.size + garbage.size; }
    public int getFinishedTasks() {
        int done = 0;
        for (Drainage d : drains) if (d.isCleared()) done++;
        for (GarbagePile g : garbage) if (g.isCleared()) done++;
        return done;
    }
    public boolean allClean() { return getTotalTasks() > 0 && getFinishedTasks() == getTotalTasks(); }

    public boolean insideMap(float x, float y) {
        return x >= 0 && y >= 0 && x <= mapWidth && y <= mapHeight;
    }

    public boolean isWet(float x, float y) {
        return getLocalDepth(x, y) > BOAT_DEPTH;
    }

    public boolean canBoatOccupy(float x, float y, float radius) {
        if (getLocalDepth(x, y) <= BOAT_DEPTH
                && !(portableBarriers && protectedDrainAt(x, y))) return false;
        Rectangle hitbox = new Rectangle(x-radius, y-radius, radius*2f, radius*2f);
        return hitbox.x >= 0 && hitbox.y >= 0 && hitbox.x + hitbox.width <= mapWidth
            && hitbox.y + hitbox.height <= mapHeight && !overlapsEvacuationArea(hitbox);
    }

    // Water flows in lanes, so different parts of town push different ways.
    public Vector2 currentAt(float x, float y, Vector2 out) {
        if (!isWet(x, y)) return out.setZero();
        int lane = (int)(y / 220f);
        float direction = lane % 2 == 0 ? -1f : 1f;
        float vertical = (float)Math.sin(x / 290f + lane) * 0.32f;
        float strength = isProtected(x, y) ? 0.25f : 1f;
        return out.set(direction, vertical).nor().scl(36f * getLocalDepth(x, y) * strength);
    }

    public void update(float delta) {
        // Water drains slowly after each cleanup.
        depth = MathUtils.lerp(depth, targetDepth, Math.min(1f, delta * 0.55f));
        for (int i = 0; i < drains.size; i++) {
            float target = drainHasProtection(drains.get(i)) ? 1f : 0f;
            dryVisualProgress.set(i, MathUtils.clamp(dryVisualProgress.get(i)
                    + (target > 0.5f ? 1f : -1f) * delta / DRY_TRANSITION_SECONDS, 0f, 1f));
        }
        if (Math.abs(depth-targetDepth) < 0.005f) depth = targetDepth;
    }

    public void cancelCleaning() { cleaningDrain = null; cleaningTarget = null; cleaningProgress = 0f; }

    // Loose trash can be collected from the boat; inlet blockages need a dry work site.
    public void cleanLooseGarbageFromBoat(float x, float y) {
        GarbagePile nearestLoose = null;
        float best = CLEANUP_RANGE * CLEANUP_RANGE;
        boolean blockageInReach = false;
        for (int i = 0; i < garbage.size; i++) {
            GarbagePile pile = garbage.get(i);
            if (pile.isCleared()) continue;
            float distance = pile.getPosition().dst2(x, y);
            if (distance >= CLEANUP_RANGE * CLEANUP_RANGE) continue;
            boolean inletBlockage = false;
            for (int j = 0; j < drains.size; j++) {
                Drainage drain = drains.get(j);
                if (!drain.isCleared() && pile.getPosition().dst2(drain.getPosition()) < 165f * 165f) {
                    inletBlockage = true;
                    break;
                }
            }
            if (inletBlockage) {
                blockageInReach = true;
            } else if (distance < best) {
                nearestLoose = pile;
                best = distance;
            }
        }
        if (nearestLoose == null) {
            message = blockageInReach
                    ? "Drain blockage: place two upstream barriers and clean it on foot."
                    : "No loose roadside trash in range. Sail closer.";
            return;
        }
        if (cleaners <= 0) { message = "No garbage cleaners left."; return; }
        nearestLoose.clear();
        cleaners--;
        message = nearestLoose.getId() + " collected from the rescue boat!";
        updateTarget();
    }

    // Holding C works for both garbage and drains, including when entering range mid-hold.
    public void clean(float x, float y, float delta, boolean held, boolean justPressed) {
        if (!held) { cancelCleaning(); return; }
        CleanupTarget nearest = null;
        float best = CLEANUP_RANGE * CLEANUP_RANGE;
        for (int i = 0; i < garbage.size; i++) {
            GarbagePile pile = garbage.get(i);
            if (pile.isCleared()) continue;
            float dist = pile.getPosition().dst2(x, y);
            if (dist < best) { nearest = pile; best = dist; }
        }
        // Don't switch from a nearby garbage blockage to its drain until garbage is gone.
        if (nearest == null) {
            best = CLEANUP_RANGE * CLEANUP_RANGE;
            for (int i = 0; i < drains.size; i++) {
                Drainage drain = drains.get(i);
                if (drain.isCleared()) continue;
                float dist = drain.getPosition().dst2(x, y);
                if (dist < best) { nearest = drain; best = dist; }
            }
        }
        if (nearest == null) {
            cancelCleaning();
            message = "Move closer to a garbage pile or drainage grate (hold C).";
            return;
        }
        if (!canCleanTarget(nearest)) {
            cancelCleaning();
            message = nearest instanceof Drainage
                    ? "Place two upstream barriers, then clear garbage blocking this drain."
                    : "This drain blockage needs two upstream barriers before cleanup.";
            return;
        }
        if (portableBarriers && !isInDryWorkArea(x, y)) {
            // Roadside litter must be approached by boat. Drain obstructions require dry ground.
            cancelCleaning();
            message = "Unsafe floodwater: park the boat in the protected dry work area.";
            return;
        }
        if (nearest instanceof GarbagePile && cleaners <= 0) {
            cancelCleaning();
            message = "No garbage cleaners left. Use available volunteers for cleanup.";
            return;
        }
        if (nearest != cleaningTarget) {
            cleaningTarget = nearest;
            cleaningDrain = nearest instanceof Drainage ? (Drainage) nearest : null;
            cleaningProgress = 0f;
        }
        float required = nearest instanceof Drainage
                ? ((Drainage) nearest).getCleaningTime() : GARBAGE_CLEAN_SECONDS;
        cleaningProgress += Math.max(0f, delta);
        message = "Cleaning " + nearest.getId() + " (hold C): "
                + (int)(100f * Math.min(1f, cleaningProgress / required)) + "%";
        if (cleaningProgress >= required) {
            nearest.clear();
            if (nearest instanceof GarbagePile) cleaners--;
            message = nearest.getId() + " cleared!";
            cancelCleaning();
            updateTarget();
        }
    }

    public boolean canCleanTarget(CleanupTarget target) {
        if (!portableBarriers) return true;
        if (target instanceof Drainage) {
            Drainage drain = (Drainage) target;
            if (!protectedDrainAt(drain.getPosition().x, drain.getPosition().y)) return false;
            for (GarbagePile pile : garbage)
                if (!pile.isCleared() && pile.getPosition().dst2(drain.getPosition()) < 165f * 165f) return false;
            return true;
        }
        if (target instanceof GarbagePile) {
            for (int i = 0; i < drains.size; i++) {
                Drainage drain = drains.get(i);
                if (drain.getPosition().dst2(target.getPosition()) < 165f * 165f
                        && !protectedDrainAt(drain.getPosition().x, drain.getPosition().y)) return false;
            }
        }
        return true;
    }

    public void finishVolunteerCleanup(CleanupTarget target) {
        if (target.isCleared() || !canCleanTarget(target)) return;
        target.clear();
        message = target.getId() + " cleared by volunteer!";
        updateTarget();
    }

    private void updateTarget() {
        // Every task helps; finishing all of them drains the rest.
        if (allClean()) { targetDepth = 0f; return; }
        float reduction = 0f;
        for (Drainage d : drains) if (d.isCleared()) reduction += d.getFloodReduction();
        for (GarbagePile g : garbage) if (g.isCleared()) reduction += 0.10f;
        targetDepth = Math.max(0.25f, 1f - reduction);
    }
}
