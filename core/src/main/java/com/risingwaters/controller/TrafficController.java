package com.risingwaters.controller;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.model.TrafficObstacle;

// Keeps traffic collision and route progress together.
public final class TrafficController {
    private static final float REACH = 118f;
    private final Array<TrafficObstacle> obstacles = new Array<>();
    private final Array<Rectangle> collisionWalls;
    private TrafficObstacle active;
    private float clearing;
    private String message = "Hold T near a striped roadblock to clear the emergency route.";

    public TrafficController(TiledMap map, Array<Rectangle> collisionWalls) {
        this.collisionWalls = collisionWalls;
        MapLayer layer = map.getLayers().get("TrafficObstacles");
        if (layer == null) throw new IllegalStateException("TrafficObstacles layer missing");
        for (MapObject object : layer.getObjects()) {
            if (!(object instanceof RectangleMapObject)) continue;
            Rectangle bounds = ((RectangleMapObject)object).getRectangle();
            String name = object.getName();
            Object raw = object.getProperties().get("label");
            String label = raw == null ? name : raw.toString();
            Object time = object.getProperties().get("clearSeconds");
            float seconds = time instanceof Number ? ((Number)time).floatValue() : 2f;
            TrafficObstacle obstacle = new TrafficObstacle(name, label, bounds, seconds);
            obstacles.add(obstacle);
            collisionWalls.add(obstacle.getBounds());
        }
        if (obstacles.size == 0) throw new IllegalStateException("Mission 2 needs traffic obstacles");
    }

    public void update(float delta, float x, float y, boolean held) {
        if (!held) { active = null; clearing = 0f; return; }
        TrafficObstacle nearest = null;
        float best = REACH * REACH;
        for (TrafficObstacle obstacle : obstacles) {
            if (obstacle.isCleared()) continue;
            Rectangle b = obstacle.getBounds();
            float cx = b.x + b.width / 2f, cy = b.y + b.height / 2f;
            float dx = cx - x, dy = cy - y;
            float distance = dx*dx + dy*dy;
            if (distance <= best) { nearest = obstacle; best = distance; }
        }
        if (nearest == null) {
            active = null; clearing = 0f;
            message = "Get closer to a striped roadblock to clear it.";
            return;
        }
        if (active != nearest) { active = nearest; clearing = 0f; }
        clearing += delta;
        message = "Clearing " + nearest.getLabel() + ": "
                + (int)Math.min(100f, clearing * 100f / nearest.getClearingTime()) + "%";
        if (clearing >= nearest.getClearingTime()) {
            nearest.clear();
            collisionWalls.removeValue(nearest.getBounds(), true);
            message = nearest.getLabel() + " reopened!";
            active = null; clearing = 0f;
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
