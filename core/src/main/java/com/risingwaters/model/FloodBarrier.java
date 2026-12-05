package com.risingwaters.model;

import com.badlogic.gdx.math.Vector2;

public final class FloodBarrier {
    private final String id;
    private final Vector2 position;
    private boolean placed;
    private final String drainId;

    public FloodBarrier(String id, float x, float y) {
        this(id, x, y, null);
    }

    // A portable barrier belongs to the inlet it was deployed to protect.
    public FloodBarrier(String id, float x, float y, String drainId) {
        this.id = id;
        this.drainId = drainId;
        position = new Vector2(x, y);
    }

    public String getId() { return id; }
    public Vector2 getPosition() { return position; }
    public boolean isPlaced() { return placed; }
    public String getDrainId() { return drainId; }
    public void place() { placed = true; }
}
