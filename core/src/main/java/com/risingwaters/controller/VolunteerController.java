package com.risingwaters.controller;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.model.CleanupTarget;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.Volunteer;
import com.risingwaters.system.FloodSystem;
import java.util.ArrayDeque;
import java.util.Arrays;

// Consumable volunteers spawn directly from the rescue boat when deployed near a blocked drain.
public final class VolunteerController {
    public enum AssignResult {
        ASSIGNED,
        NO_VOLUNTEERS,
        OUT_OF_STOCK,
        TOO_FAR_FROM_DRAIN,
        ALREADY_ASSIGNED
    }

    public static final float ASSIGN_RANGE = 340f;
    private static final float GRID = 32f;

    private final Array<Volunteer> activeVolunteers = new Array<>();
    private final Array<Rectangle> walls;
    private final FloodSystem flood;
    private final float mapWidth;
    private final float mapHeight;
    private final int maxStock;
    private int remainingStock;
    private int spawnCounter;
    private String message;
    private Drainage lastAssignedDrain;

    public VolunteerController(int recruited, FloodSystem flood, Array<Rectangle> walls,
                               float mapWidth, float mapHeight, float spawnX, float spawnY) {
        this.flood = flood;
        this.walls = walls;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.maxStock = Math.max(0, recruited);
        this.remainingStock = this.maxStock;
        this.message = maxStock > 0
                ? remainingStock + " volunteer(s) ready aboard. Press V near a blocked drain."
                : "Upgrade Volunteers in the shop to carry volunteers on missions.";
    }

    public Array<Volunteer> getVolunteers() { return activeVolunteers; }
    public boolean isDeployed() { return activeVolunteers.size > 0; }
    public String getMessage() { return message; }
    public Drainage getLastAssignedDrain() { return lastAssignedDrain; }
    public int getRemainingStock() { return remainingStock; }
    public int getMaxStock() { return maxStock; }
    public int getAvailableCount() { return remainingStock; }
    public boolean hasAvailableVolunteer() { return remainingStock > 0; }

    public boolean hasAssignableDrainInRange(float x, float y) {
        float maxSq = ASSIGN_RANGE * ASSIGN_RANGE;
        Array<Drainage> drains = flood.getDrains();
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.isCleared() || isAssigned(drain)) continue;
            if (drain.getPosition().dst2(x, y) <= maxSq) return true;
        }
        return false;
    }

    public void assign(float x, float y, boolean rescueFinished) {
        dispatchFromBoat(x, y);
    }

    public AssignResult dispatchFromBoat(float boatX, float boatY) {
        lastAssignedDrain = null;
        if (maxStock <= 0) {
            message = "No volunteers recruited.";
            return AssignResult.NO_VOLUNTEERS;
        }
        if (remainingStock <= 0) {
            message = "No volunteers left for this mission.";
            return AssignResult.OUT_OF_STOCK;
        }

        float maxSq = ASSIGN_RANGE * ASSIGN_RANGE;
        Drainage nearestUnassigned = null;
        float bestDistSq = maxSq;
        boolean anyBlockedInRange = false;

        Array<Drainage> drains = flood.getDrains();
        for (int i = 0; i < drains.size; i++) {
            Drainage drain = drains.get(i);
            if (drain.isCleared()) continue;
            float d2 = drain.getPosition().dst2(boatX, boatY);
            if (d2 > maxSq) continue;
            anyBlockedInRange = true;
            if (!isAssigned(drain) && d2 <= bestDistSq) {
                bestDistSq = d2;
                nearestUnassigned = drain;
            }
        }

        if (!anyBlockedInRange) {
            message = "Too far from a drain!";
            return AssignResult.TOO_FAR_FROM_DRAIN;
        }
        if (nearestUnassigned == null) {
            message = "A volunteer is already heading to that drain.";
            return AssignResult.ALREADY_ASSIGNED;
        }

        remainingStock--;
        Volunteer helper = new Volunteer("Volunteer " + (++spawnCounter));
        helper.setSpawn(boatX, boatY);

        Array<Vector2> path = routeTo(helper.getPosition(), nearestUnassigned.getPosition());
        if (path == null) {
            path = new Array<>();
            path.add(nearestUnassigned.getPosition().cpy());
        }

        float cleanSeconds = Math.max(3.5f, nearestUnassigned.getCleaningTime());
        helper.assign(nearestUnassigned, cleanSeconds, path);
        activeVolunteers.add(helper);
        lastAssignedDrain = nearestUnassigned;
        message = helper.getName() + " deployed from boat to unclog " + nearestUnassigned.getId() + "!";
        return AssignResult.ASSIGNED;
    }

    private boolean isAssigned(CleanupTarget target) {
        for (int i = 0; i < activeVolunteers.size; i++) {
            if (activeVolunteers.get(i).getTask() == target) return true;
        }
        return false;
    }

    private Array<Vector2> routeTo(Vector2 from, Vector2 to) {
        int cols = (int) Math.ceil(mapWidth / GRID);
        int rows = (int) Math.ceil(mapHeight / GRID);
        if (cols <= 0 || rows <= 0) return null;
        int count = cols * rows;
        boolean[] blocked = new boolean[count];
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                float cx = (x + 0.5f) * GRID;
                float cy = (y + 0.5f) * GRID;
                Rectangle footprint = new Rectangle(cx - 8f, cy - 8f, 16f, 16f);
                for (int i = 0; i < walls.size; i++) {
                    if (footprint.overlaps(walls.get(i))) {
                        blocked[y * cols + x] = true;
                        break;
                    }
                }
            }
        }
        int sx = Math.max(0, Math.min(cols - 1, (int) (from.x / GRID)));
        int sy = Math.max(0, Math.min(rows - 1, (int) (from.y / GRID)));
        int start = sy * cols + sx;
        blocked[start] = false;

        int[] parent = new int[count];
        Arrays.fill(parent, -1);
        boolean[] seen = new boolean[count];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        seen[start] = true;

        int closest = -1;
        float closestDistance = Float.MAX_VALUE;
        final int[] dx = {1, -1, 0, 0};
        final int[] dy = {0, 0, 1, -1};

        while (!queue.isEmpty()) {
            int at = queue.removeFirst();
            int x = at % cols;
            int y = at / cols;
            float cx = (x + 0.5f) * GRID;
            float cy = (y + 0.5f) * GRID;
            float dist = (cx - to.x) * (cx - to.x) + (cy - to.y) * (cy - to.y);
            if (dist <= 70f * 70f && dist < closestDistance) {
                closest = at;
                closestDistance = dist;
                if (dist <= 20f * 20f) break;
            }
            for (int d = 0; d < 4; d++) {
                int nx = x + dx[d];
                int ny = y + dy[d];
                if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue;
                int next = ny * cols + nx;
                if (seen[next] || blocked[next]) continue;
                seen[next] = true;
                parent[next] = at;
                queue.addLast(next);
            }
        }
        if (closest < 0) return null;

        Array<Vector2> reverse = new Array<>();
        for (int at = closest; at != start; at = parent[at]) {
            int x = at % cols;
            int y = at / cols;
            reverse.add(new Vector2((x + 0.5f) * GRID, (y + 0.5f) * GRID));
        }
        Array<Vector2> path = new Array<>();
        for (int i = reverse.size - 1; i >= 0; i--) {
            path.add(reverse.get(i));
        }
        return path;
    }

    public void update(float delta, boolean rescueFinished) {
        for (int i = activeVolunteers.size - 1; i >= 0; i--) {
            Volunteer helper = activeVolunteers.get(i);
            CleanupTarget target = helper.getTask();
            if (target == null || target.isCleared()) {
                helper.finish();
                activeVolunteers.removeIndex(i);
                continue;
            }
            if (helper.update(delta)) {
                flood.finishVolunteerCleanup(target);
                message = helper.getName() + " unclogged " + target.getId() + "!";
                helper.finish();
                activeVolunteers.removeIndex(i);
            }
        }
    }
}