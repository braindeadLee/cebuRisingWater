package com.risingwaters.system;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.model.CleanupTarget;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.model.GarbagePile;

// Handles universal flood flow, blocked drain surges, barrier dampening, and volunteer unclogging.
public final class FloodSystem {
    public static final float BOAT_DEPTH = 0.18f;
    public static final float WALKABLE_DEPTH = 0.20f;

    public static final float UNIVERSAL_FLOW_SPEED = 30f;
    public static final float DRAIN_FLOW_RADIUS = 290f;
    public static final float DRAIN_PRESSURE_SPEED = 112f;
    public static final float BARRIER_CALM_RADIUS = 175f;
    public static final float BARRIER_MIN_SPACING = 46f;
    private static final float BARRIER_MIN_MULTIPLIER = 0.22f;

    private final Array<Rectangle> heavyZones = new Array<>();
    private float surgeBonus;
    private final float mapWidth;
    private final float mapHeight;
    private final Rectangle evacuation;
    private final Array<Rectangle> extraEvacuationAreas = new Array<>();
    private final Array<Drainage> drains = new Array<>();
    private final Array<GarbagePile> garbage = new Array<>();
    private final Array<FloodBarrier> barriers = new Array<>();
    private int barrierSupplies;
    private String barrierMessage = "B: deploy a barrier in floodwater to calm strong currents.";
    private float depth = 1f;
    private float targetDepth = 1f;
    private String message = "Press V near a blocked drain to send a volunteer.";

    public FloodSystem(float mapWidth, float mapHeight, Rectangle evacuation) {
        this(mapWidth, mapHeight, evacuation, 0, 3);
    }

    public FloodSystem(float mapWidth, float mapHeight, Rectangle evacuation,
            int startingCleaners, int startingBarriers) {
        barrierSupplies = Math.max(0, startingBarriers);
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.evacuation = new Rectangle(evacuation);
    }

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
    public void enablePortableBarriers() { /* Barriers are always active as current blockers. */ }
    public void setBarrierMessage(String text) { barrierMessage = text; }

    public boolean isDrainProtected(Drainage drain) {
        return isProtected(drain.getPosition().x, drain.getPosition().y);
    }

    public boolean isInDryWorkArea(float x, float y) { return false; }
    public boolean isNearDryWorkArea(float x, float y) { return false; }

    public float getVisualLocalDepth(float x, float y) {
        return getLocalDepth(x, y);
    }

    private float heavyBonus(float x, float y) {
        for (int i = 0; i < heavyZones.size; i++) {
            if (heavyZones.get(i).contains(x, y)) return 0.25f;
        }
        return 0f;
    }

    public boolean hasPortableBarriers() { return true; }
    public void addBarrierSupplies(int quantity) { barrierSupplies += Math.max(0, quantity); }
    public void setSurgeBonus(float bonus) { surgeBonus = Math.max(0f, bonus); }

    public float getLocalDepth(float x, float y) {
        if (!insideMap(x, y) || inEvacuationArea(x, y)) return 0f;
        return Math.min(1.35f, depth * (1f + surgeBonus + heavyBonus(x, y)));
    }

    public void addDrain(Drainage drain) { drains.add(drain); }

    // Loose garbage objects are consolidated into blocked drains and no longer spawned separately.
    public void addGarbage(GarbagePile pile) { garbage.add(pile); }

    public void addBarrier(FloodBarrier barrier) { barriers.add(barrier); }
    public Array<FloodBarrier> getBarriers() { return barriers; }
    public int getBarrierSupplies() { return barrierSupplies; }
    public String getBarrierMessage() { return barrierMessage; }

    public float getBarrierCurrentMultiplier(float x, float y) {
        float multiplier = 1f;
        float radiusSq = BARRIER_CALM_RADIUS * BARRIER_CALM_RADIUS;
        for (int i = 0; i < barriers.size; i++) {
            FloodBarrier barrier = barriers.get(i);
            if (!barrier.isPlaced()) continue;
            float d2 = barrier.getPosition().dst2(x, y);
            if (d2 >= radiusSq) continue;
            float dist = (float) Math.sqrt(d2);
            float t = dist / BARRIER_CALM_RADIUS;
            float localMult = MathUtils.lerp(BARRIER_MIN_MULTIPLIER, 1f, t * t);
            if (localMult < multiplier) multiplier = localMult;
        }
        return multiplier;
    }

    public boolean isProtected(float x, float y) {
        return getBarrierCurrentMultiplier(x, y) < 0.65f;
    }

    public boolean placeBarrier(float x, float y) {
        if (barrierSupplies <= 0) {
            barrierMessage = "Out of barriers.";
            return false;
        }
        if (!insideMap(x, y) || inEvacuationArea(x, y) || !isWet(x, y)) {
            barrierMessage = "Deploy barriers in flooded water to dampen currents.";
            return false;
        }
        float minSq = BARRIER_MIN_SPACING * BARRIER_MIN_SPACING;
        for (int i = 0; i < barriers.size; i++) {
            FloodBarrier b = barriers.get(i);
            if (b.isPlaced() && b.getPosition().dst2(x, y) < minSq) {
                barrierMessage = "Place the next barrier farther away from existing ones.";
                return false;
            }
        }
        FloodBarrier placed = new FloodBarrier("Barrier-" + (barriers.size + 1), x, y, "");
        placed.place();
        barriers.add(placed);
        barrierSupplies--;
        barrierMessage = "Barrier deployed! Nearby current strength weakened.";
        return true;
    }

    public Array<Drainage> getDrains() { return drains; }
    public Array<GarbagePile> getGarbage() { return garbage; }
    public Rectangle getEvacuation() { return evacuation; }
    public float getDepth() { return depth; }
    public float getTargetDepth() { return targetDepth; }
    public int getCleaners() { return 0; }
    public String getMessage() { return message; }
    public void setMessage(String text) { message = text; }
    public float getCleaningProgress() { return 0f; }
    public Drainage getCleaningDrain() { return null; }

    public int getTotalTasks() { return drains.size; }

    public int getFinishedTasks() {
        int done = 0;
        for (int i = 0; i < drains.size; i++) {
            if (drains.get(i).isCleared()) done++;
        }
        return done;
    }

    public boolean allClean() { return drains.size > 0 && getFinishedTasks() == drains.size; }

    public boolean insideMap(float x, float y) {
        return x >= 0 && y >= 0 && x <= mapWidth && y <= mapHeight;
    }

    public boolean isWet(float x, float y) {
        return getLocalDepth(x, y) > BOAT_DEPTH;
    }

    public boolean canBoatOccupy(float x, float y, float radius) {
        if (getLocalDepth(x, y) <= BOAT_DEPTH) return false;
        Rectangle hitbox = new Rectangle(x - radius, y - radius, radius * 2f, radius * 2f);
        return hitbox.x >= 0 && hitbox.y >= 0
                && hitbox.x + hitbox.width <= mapWidth
                && hitbox.y + hitbox.height <= mapHeight
                && !overlapsEvacuationArea(hitbox);
    }

    // Universal water flow plus stronger outward pressure from blocked drains, calmed by barriers.
    public Vector2 currentAt(float x, float y, Vector2 out) {
        if (!isWet(x, y)) return out.setZero();
        float localDepth = getLocalDepth(x, y);

        // 1. Universal flood current present across the entire flooded street grid
        float univX = -0.94f;
        float univY = -0.34f + MathUtils.sin(x / 320f) * 0.14f;
        float univLen = (float) Math.hypot(univX, univY);
        univX /= univLen;
        univY /= univLen;

        float totalX = univX * UNIVERSAL_FLOW_SPEED * localDepth;
        float totalY = univY * UNIVERSAL_FLOW_SPEED * localDepth;

        // 2. Blocked drains emit stronger outward surges that overpower the universal current
        float radiusSq = DRAIN_FLOW_RADIUS * DRAIN_FLOW_RADIUS;
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.isCleared()) continue;
            float dx = x - drain.getPosition().x;
            float dy = y - drain.getPosition().y;
            float d2 = dx * dx + dy * dy;
            if (d2 >= radiusSq) continue;

            float dist = (float) Math.sqrt(d2);
            float falloff = 1f - (dist / DRAIN_FLOW_RADIUS);
            float pressure = DRAIN_PRESSURE_SPEED * (0.30f + 0.70f * falloff) * localDepth;

            if (dist > 3f) {
                totalX += (dx / dist) * pressure;
                totalY += (dy / dist) * pressure;
            } else {
                totalX += univX * pressure;
                totalY += univY * pressure;
            }
        }

        // 3. Barriers dampen current strength within their calm radius
        float barrierScale = getBarrierCurrentMultiplier(x, y);
        return out.set(totalX * barrierScale, totalY * barrierScale);
    }

    // Normalized 0..1 harshness ratio used to color water flow arrows bluer under heavy pressure.
    public float getCurrentHarshness(float x, float y, Vector2 reusableCurrent) {
        currentAt(x, y, reusableCurrent);
        float speed = reusableCurrent.len();
        float baseline = UNIVERSAL_FLOW_SPEED * 0.9f;
        float maxHarsh = UNIVERSAL_FLOW_SPEED + DRAIN_PRESSURE_SPEED;
        return MathUtils.clamp((speed - baseline) / Math.max(1f, maxHarsh - baseline), 0f, 1f);
    }

    public Drainage findNearestBlockedDrain(float x, float y, float maxRange) {
        Drainage nearest = null;
        float best = maxRange * maxRange;
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.isCleared()) continue;
            float d2 = drain.getPosition().dst2(x, y);
            if (d2 <= best) {
                best = d2;
                nearest = drain;
            }
        }
        return nearest;
    }

    public void update(float delta) {
        depth = MathUtils.lerp(depth, targetDepth, Math.min(1f, delta * 0.45f));
        if (Math.abs(depth - targetDepth) < 0.005f) depth = targetDepth;

        for (int i = barriers.size - 1; i >= 0; i--) {
            FloodBarrier barrier = barriers.get(i);
            barrier.update(delta);
            if (barrier.isExpired()) {
                barriers.removeIndex(i);
            }
        }
    }

    public void cancelCleaning() { }

    public int getGarbageClearedCount() {
        int count = 0;
        for (GarbagePile pile : garbage) if (pile.isCleared()) count++;
        return count;
    }

    public int getDrainsClearedCount() {
        int count = 0;
        for (Drainage drain : drains) if (drain.isCleared()) count++;
        return count;
    }

    public boolean isGarbageCleared() {
        return getGarbageClearedCount() == garbage.size;
    }

    public boolean isCleanupComplete() {
        return isGarbageCleared() && getDrainsClearedCount() == drains.size;
    }

    // Garbage must be removed before either player or volunteers unclog drains.
    public boolean finishManualCleanup(CleanupTarget target) {
        if (!canCleanTarget(target)) return false;
        target.clear();
        message = target.getId() + " cleared!";
        updateTarget();
        return true;
    }

    public boolean canCleanTarget(CleanupTarget target) {
        return target != null && !target.isCleared()
                && (target instanceof GarbagePile || (target instanceof Drainage && isGarbageCleared()));
    }

    public void finishVolunteerCleanup(CleanupTarget target) {
        if (target == null || target.isCleared() || !canCleanTarget(target)) return;
        target.clear();
        message = target.getId() + " unclogged by volunteer! Pressure eased.";
        updateTarget();
    }

    private void updateTarget() {
        float reduction = 0f;
        for (int i = 0; i < drains.size; i++) {
            Drainage d = drains.get(i);
            if (d.isCleared()) reduction += d.getFloodReduction() * 0.5f;
        }
        targetDepth = Math.max(0.45f, 1f - reduction);
    }
}