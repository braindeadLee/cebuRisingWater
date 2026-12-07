package com.risingwaters.model;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

// Volunteers walk to a real job before cleaning it.
public final class Volunteer {
    public enum State { STANDBY, MOVING, CLEANING }
    private final String name;
    private final Vector2 position = new Vector2();
    private final Array<Vector2> route = new Array<>();
    private CleanupTarget task;
    private State state = State.STANDBY;
    private float timeLeft;
    private int nextWaypoint;
    private int facing;

    public Volunteer(String name) { this.name = name; }
    public String getName() { return name; }
    public Vector2 getPosition() { return position; }
    public CleanupTarget getTask() { return task; }
    public State getState() { return state; }
    public int getFacing() { return facing; }
    public boolean isBusy() { return task != null; }
    public void setSpawn(float x, float y) { position.set(x, y); }

    public void assign(CleanupTarget target, float duration, Array<Vector2> path) {
        task = target;
        timeLeft = duration;
        route.clear();
        route.addAll(path);
        nextWaypoint = 0;
        state = State.MOVING;
    }

    public boolean update(float delta) {
        if (task == null) return false;
        if (state == State.MOVING) {
            float remaining = 90f * Math.max(0f, delta);
            while (remaining > 0f && nextWaypoint < route.size) {
                Vector2 waypoint = route.get(nextWaypoint);
                float dx = waypoint.x - position.x;
                float dy = waypoint.y - position.y;
                float distance = (float)Math.sqrt(dx*dx + dy*dy);
                if (Math.abs(dx) > Math.abs(dy)) facing = dx < 0f ? 1 : 2;
                else if (Math.abs(dy) > 0.01f) facing = dy < 0f ? 0 : 3;
                if (distance <= remaining + 0.001f) {
                    position.set(waypoint);
                    remaining -= distance;
                    nextWaypoint++;
                } else {
                    position.mulAdd(new Vector2(dx, dy), remaining / distance);
                    remaining = 0f;
                }
            }
            if (nextWaypoint >= route.size) state = State.CLEANING;
            return false;
        }
        timeLeft = Math.max(0f, timeLeft - delta);
        return timeLeft <= 0f;
    }

    public void finish() {
        task = null;
        route.clear();
        nextWaypoint = 0;
        state = State.STANDBY;
    }
}
