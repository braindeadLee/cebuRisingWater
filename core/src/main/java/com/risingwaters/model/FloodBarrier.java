package com.risingwaters.model;

import com.badlogic.gdx.math.Vector2;

public final class FloodBarrier {
    public static final float DURATION = 5.0f;

    private final String id;
    private final Vector2 position;
    private boolean placed;
    private final String drainId;
    private float timeRemaining = DURATION;

    public FloodBarrier(String id, float x, float y) {
        this(id, x, y, null);
    }

    public FloodBarrier(String id, float x, float y, String drainId) {
        this.id = id;
        this.drainId = drainId;
        position = new Vector2(x, y);
    }

    public String getId() { return id; }
    public Vector2 getPosition() { return position; }
    public boolean isPlaced() { return placed; }
    public String getDrainId() { return drainId; }
    public float getTimeRemaining() { return timeRemaining; }
    public boolean isExpired() { return placed && timeRemaining <= 0f; }

    public void place() {
        placed = true;
        timeRemaining = DURATION;
    }

    public void update(float delta) {
        if (!placed) return;
        timeRemaining = Math.max(0f, timeRemaining - Math.max(0f, delta));
    }
}