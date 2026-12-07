package com.risingwaters.model;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.system.FloodSystem;

public class RescueBoat {
    private final Vector2 position;
    private final Array<Civilian> passengers = new Array<>();
    private final int capacity;
    private final float speed;
    private final float maxHealth;
    private float health;
    private boolean parked;

    public RescueBoat(float x, float y, int capacity, float speed, float maxHealth) {
        position = new Vector2(x, y);
        this.capacity = capacity;
        this.speed = speed;
        this.maxHealth = maxHealth;
        health = maxHealth;
    }

    public Vector2 getPosition() { return position; }
    public int getCapacity() { return capacity; }
    public int getPassengerCount() { return passengers.size; }
    public float getHealth() { return health; }
    public float getMaxHealth() { return maxHealth; }
    public float getSpeed() { return speed; }
    public boolean hasRoom() { return passengers.size < capacity; }
    public boolean canMove() { return health > 0; }
    public boolean isParked() { return parked; }
    public void setParked(boolean parked) { this.parked = parked; }

    public void move(float dx, float dy, Rectangle water, Array<Rectangle> walls) {
        if (!canMove() || parked) return;
        float newX = position.x + dx;
        float newY = position.y + dy;
        Rectangle hitbox = new Rectangle(newX - 18, newY - 18, 36, 36);
        if (!water.contains(hitbox)) return;
        for (Rectangle wall : walls) if (wall.overlaps(hitbox)) return;
        position.set(newX, newY);
    }

    // Returns true if the boat bumped into something.
    public boolean sail(float dx, float dy, FloodSystem flood, Array<Rectangle> walls) {
        if (!canMove() || parked) return false;
        float nextX = position.x + dx;
        float nextY = position.y + dy;
        Rectangle hitbox = new Rectangle(nextX - 18f, nextY - 18f, 36f, 36f);
        if (!flood.canBoatOccupy(nextX, nextY, 18f)) return true;
        for (Rectangle wall : walls) if (wall.overlaps(hitbox)) return true;
        position.set(nextX, nextY);
        return false;
    }

    public boolean board(Civilian civilian) {
        if (!hasRoom() || !canMove() || !civilian.isWaiting()) return false;
        civilian.beginBoatRide();
        passengers.add(civilian);
        return true;
    }

    public Civilian unloadOne() {
        if (passengers.size == 0) return null;
        Civilian civilian = passengers.removeIndex(0);
        civilian.leaveBoat();
        return civilian;
    }

    public void repair(float amount) {
        health = Math.min(maxHealth, health + Math.max(0f, amount));
    }

    public void takeDamage(float amount) {
        health = Math.max(0f, health - Math.max(0f, amount));
    }
}
