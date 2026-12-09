package com.risingwaters.controller;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.model.TrafficObstacle;

// Keeps traffic collision and route progress together.
public final class TrafficController {
    private static final float REACH = 110f;
    private static final float MIN_CLEAR_SECONDS = 5f;
    private static final float MAX_CLEAR_SECONDS = 10f;

    private final Array<TrafficObstacle> obstacles = new Array<>();
    private final Array<Rectangle> collisionWalls;
    private TrafficObstacle active;
    private float clearing;
    private String message = "Hold E near a traffic obstacle to clear the emergency route.";

    public TrafficController(TiledMap map, Array<Rectangle> collisionWalls) {
        this.collisionWalls = collisionWalls;
        MapLayer layer = map.getLayers().get("TrafficObstacles");
        if (layer == null) throw new IllegalStateException("TrafficObstacles layer missing");
        for (MapObject object : layer.getObjects()) {
            if (!(object instanceof RectangleMapObject)) continue;
            Rectangle bounds = ((RectangleMapObject) object).getRectangle();
            String name = object.getName();
            Object raw = object.getProperties().get("label");
            String label = raw == null ? name : raw.toString();
            float seconds = MathUtils.random(MIN_CLEAR_SECONDS, MAX_CLEAR_SECONDS);
            TrafficObstacle obstacle = new TrafficObstacle(name, label, bounds, seconds);
            obstacles.add(obstacle);
            collisionWalls.add(obstacle.getBounds());
        }
        if (obstacles.size == 0) throw new IllegalStateException("Mission 2 needs traffic obstacles");
    }

    // Mission 3 roadblocks are placed in Java; no edits to approved TMX objects.
    public static TrafficController forFortuna(Array<Rectangle> collisionWalls) {
        TrafficController controller = new TrafficController(collisionWalls);
        controller.addRoadblock("fortuna_route_a", "Market access road", 1030f, 960f, 46f, 48f, 6f);
        controller.addRoadblock("fortuna_route_b", "Warehouse connector", 1435f, 695f, 46f, 48f, 7f);
        controller.addRoadblock("fortuna_route_c", "Southern flooded road", 660f, 412f, 46f, 48f, 8f);
        return controller;
    }

    private TrafficController(Array<Rectangle> collisionWalls) {
        this.collisionWalls = collisionWalls;
    }

    private void addRoadblock(String id, String title, float centerX, float centerY,
                              float width, float height, float seconds) {
        Rectangle bounds = new Rectangle(centerX - width / 2f, centerY - height / 2f, width, height);
        TrafficObstacle obstacle = new TrafficObstacle(id, title, bounds, seconds);
        obstacles.add(obstacle);
        collisionWalls.add(obstacle.getBounds());
    }

    // Measures distance to the nearest edge of the obstacle rectangle so wide roadblocks stay reachable.
    public TrafficObstacle nearestObstacle(float x, float y) {
        TrafficObstacle nearest = null;
        float best = REACH * REACH;
        for (int i = 0; i < obstacles.size; i++) {
            TrafficObstacle obstacle = obstacles.get(i);
            if (obstacle.isCleared()) continue;
            Rectangle b = obstacle.getBounds();
            float nearestX = MathUtils.clamp(x, b.x, b.x + b.width);
            float nearestY = MathUtils.clamp(y, b.y, b.y + b.height);
            float dx = nearestX - x;
            float dy = nearestY - y;
            float distance = dx * dx + dy * dy;
            if (distance <= best) {
                nearest = obstacle;
                best = distance;
            }
        }
        return nearest;
    }

    public void cancelClearing() {
        active = null;
        clearing = 0f;
    }

    public TrafficObstacle getActiveObstacle() { return active; }

    public float getClearingProgressRatio() {
        if (active == null) return 0f;
        return MathUtils.clamp(clearing / Math.max(0.1f, active.getClearingTime()), 0f, 1f);
    }

    public void update(float delta, float x, float y, boolean held) {
        if (!held) {
            cancelClearing();
            return;
        }
        TrafficObstacle nearest = nearestObstacle(x, y);
        if (nearest == null) {
            cancelClearing();
            message = "Get closer to a traffic obstacle to clear it.";
            return;
        }
        if (active != nearest) {
            active = nearest;
            clearing = 0f;
        }
        clearing += Math.max(0f, delta);
        message = "Clearing " + nearest.getLabel() + ": "
                + (int) Math.min(100f, clearing * 100f / nearest.getClearingTime()) + "%";
        if (clearing >= nearest.getClearingTime()) {
            nearest.clear();
            collisionWalls.removeValue(nearest.getBounds(), true);
            message = nearest.getLabel() + " reopened!";
            cancelClearing();
        }
    }

    public Array<TrafficObstacle> getObstacles() { return obstacles; }

    public int getClearedCount() {
        int count = 0;
        for (TrafficObstacle obstacle : obstacles) if (obstacle.isCleared()) count++;
        return count;
    }

    public int getTotalCount() { return obstacles.size; }
    public boolean allClear() { return getClearedCount() == obstacles.size; }
    public String getMessage() { return message; }
}