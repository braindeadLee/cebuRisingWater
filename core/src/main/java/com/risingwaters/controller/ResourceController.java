package com.risingwaters.controller;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

// Supplies are limited, so the player chooses which neighborhood to help first.
public final class ResourceController {
    private static final float RANGE = 175f;
    public static final int MAX_CARRY = 2;

    public static final class SupplyStation {
        public final String label;
        public final Vector2 position;
        public int stock;

        SupplyStation(String label, float x, float y, int stock) {
            this.label = label;
            this.position = new Vector2(x, y);
            this.stock = stock;
        }
    }

    public static final class EmergencyZone {
        public final String label;
        public final Vector2 position;
        public final int cost;
        public final int priority;
        public int delivered;

        EmergencyZone(String label, float x, float y, int cost, int priority) {
            this.label = label;
            this.position = new Vector2(x, y);
            this.cost = cost;
            this.priority = priority;
        }

        public boolean finished() { return delivered >= cost; }
    }

    private final Array<SupplyStation> stations = new Array<>();
    private final Array<EmergencyZone> zones = new Array<>();
    private int carrying;
    private int bonus;
    private int completed;
    private String message = "Press J near a supply depot (up to 2), then K near an emergency zone.";

    public ResourceController(TiledMap map) {
        MapLayer depots = map.getLayers().get("SupplyStations");
        MapLayer sectors = map.getLayers().get("EmergencyZones");
        if (depots == null || sectors == null) throw new IllegalStateException("Mission 3 resource layers missing");
        for (MapObject o : depots.getObjects()) {
            stations.add(new SupplyStation(label(o), num(o, "x", 0), num(o, "y", 0),
                    (int) num(o, "stock", 1)));
        }
        for (MapObject o : sectors.getObjects()) {
            zones.add(new EmergencyZone(label(o), num(o, "x", 0), num(o, "y", 0),
                    (int) num(o, "cost", 1), (int) num(o, "priority", 3)));
        }
        if (stations.size == 0 || zones.size == 0) {
            throw new IllegalStateException("Mission 3 requires depots and relief zones");
        }
    }

    private static String label(MapObject o) {
        Object value = o.getProperties().get("label");
        return value == null ? o.getName() : value.toString();
    }

    private static float num(MapObject o, String key, float fallback) {
        Object n = o.getProperties().get(key);
        return n instanceof Number ? ((Number) n).floatValue() : fallback;
    }

    private boolean near(Vector2 position, float x, float y) {
        return position.dst2(x, y) <= RANGE * RANGE;
    }

    public boolean canCarryMore() {
        return carrying < MAX_CARRY;
    }

    public boolean collect(float x, float y) {
        if (carrying >= MAX_CARRY) {
            message = "Carrying 2/2 relief supplies. Deliver with K.";
            return false;
        }
        SupplyStation closest = null;
        float best = RANGE * RANGE;
        for (SupplyStation s : stations) {
            if (s.stock <= 0) continue;
            float distance = s.position.dst2(x, y);
            if (distance <= best) {
                closest = s;
                best = distance;
            }
        }
        if (closest == null) {
            message = "Move closer to a supply depot and press J.";
            return false;
        }
        closest.stock--;
        carrying++;
        message = "Loaded relief supplies " + carrying + "/" + MAX_CARRY + ". Use K to deliver.";
        return true;
    }

    public void deliver(float x, float y) {
        for (EmergencyZone z : zones) {
            if (!near(z.position, x, y) || z.finished()) continue;
            if (carrying == 0) {
                message = "Collect a relief supply from a depot first (J).";
                return;
            }
            carrying--;
            z.delivered++;
            if (z.finished()) {
                completed++;
                bonus += Math.max(0, 4 - z.priority) * Math.max(1, 4 - completed) * 65;
                message = z.label + " secured! " + completed + "/" + zones.size + " sectors supplied.";
            } else {
                message = z.label + ": " + z.delivered + "/" + z.cost + " supplies delivered.";
            }
            return;
        }
        message = "Approach a colored emergency zone and press K to deliver supplies.";
    }

    public Array<SupplyStation> getStations() { return stations; }
    public Array<EmergencyZone> getZones() { return zones; }
    public int getCarrying() { return carrying; }
    public int getCompleted() { return completed; }
    public int getTotal() { return zones.size; }
    public int getBonus() { return bonus; }
    public String getMessage() { return message; }
}