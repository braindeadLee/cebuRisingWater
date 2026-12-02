package com.risingwaters.model;

import com.badlogic.gdx.math.Rectangle;

// A roadblock that can be removed to reopen an emergency route.
public final class TrafficObstacle {
    private final String id;
    private final String label;
    private final Rectangle bounds;
    private final float clearingTime;
    private boolean cleared;

    public TrafficObstacle(String id, String label, Rectangle bounds, float clearingTime) {
        this.id = id;
        this.label = label;
        this.bounds = new Rectangle(bounds);
        this.clearingTime = Math.max(0.5f, clearingTime);
    }
    public String getId() { return id; }
    public String getLabel() { return label; }
    public Rectangle getBounds() { return bounds; }
    public float getClearingTime() { return clearingTime; }
    public boolean isCleared() { return cleared; }
    public void clear() { cleared = true; }
}
