package com.risingwaters.model;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.system.FloodSystem;

public class RescueBoat {
    private static final float HITBOX_HALF = 18f;
    private static final float KNOCKBACK_SPEED = 235f;
    private static final float KNOCKBACK_DRAG = 9.5f;
    private static final float KNOCKBACK_COOLDOWN = 0.22f;
    private static final float DAMAGE_FLASH_DURATION = 0.28f;
    private static final float SHAKE_DURATION = 0.25f;
    private static final float SHAKE_INTENSITY = 5.0f;

    private final Vector2 position;
    private final Vector2 velocity = new Vector2();
    private final Vector2 knockbackVelocity = new Vector2();
    private final Array<Civilian> passengers = new Array<>();
    private final int capacity;
    private final float speed;
    private final float maxHealth;
    private float health;
    private boolean parked;

    private float knockbackCooldown;
    private float damageFlashTimer;
    private float shakeTimer;
    private float shakeOffsetX;
    private float shakeOffsetY;

    public RescueBoat(float x, float y, int capacity, float speed, float maxHealth) {
        position = new Vector2(x, y);
        this.capacity = capacity;
        this.speed = speed;
        this.maxHealth = maxHealth;
        health = maxHealth;
    }

    public Vector2 getPosition() { return position; }
    public Vector2 getVelocity() { return velocity; }
    public int getCapacity() { return capacity; }
    public int getPassengerCount() { return passengers.size; }
    public float getHealth() { return health; }
    public float getMaxHealth() { return maxHealth; }
    public float getSpeed() { return speed; }
    public boolean hasRoom() { return passengers.size < capacity; }
    public boolean canMove() { return health > 0; }
    public boolean isParked() { return parked; }
    public void setParked(boolean parked) { this.parked = parked; }

    public float getDamageFlashRatio() {
        return damageFlashTimer > 0f ? MathUtils.clamp(damageFlashTimer / DAMAGE_FLASH_DURATION, 0f, 1f) : 0f;
    }

    public float getShakeOffsetX() { return shakeOffsetX; }
    public float getShakeOffsetY() { return shakeOffsetY; }

    public void clearMotion() {
        velocity.setZero();
        knockbackVelocity.setZero();
        knockbackCooldown = 0f;
    }

    public void updateVisuals(float delta) {
        if (knockbackCooldown > 0f) {
            knockbackCooldown = Math.max(0f, knockbackCooldown - delta);
        }
        if (damageFlashTimer > 0f) {
            damageFlashTimer = Math.max(0f, damageFlashTimer - delta);
        }
        if (shakeTimer > 0f) {
            shakeTimer = Math.max(0f, shakeTimer - delta);
            float strength = (shakeTimer / SHAKE_DURATION) * SHAKE_INTENSITY;
            shakeOffsetX = MathUtils.random(-strength, strength);
            shakeOffsetY = MathUtils.random(-strength, strength);
        } else {
            shakeOffsetX = 0f;
            shakeOffsetY = 0f;
        }
    }

    public void move(float dx, float dy, Rectangle water, Array<Rectangle> walls) {
        if (!canMove() || parked) return;
        float newX = position.x + dx;
        float newY = position.y + dy;
        Rectangle hitbox = new Rectangle(newX - HITBOX_HALF, newY - HITBOX_HALF, HITBOX_HALF * 2f, HITBOX_HALF * 2f);
        if (!water.contains(hitbox)) return;
        for (Rectangle wall : walls) if (wall.overlaps(hitbox)) return;
        position.set(newX, newY);
    }

    // Kept for compatibility with any caller using raw frame deltas.
    public boolean sail(float dx, float dy, FloodSystem flood, Array<Rectangle> walls) {
        if (!canMove() || parked) return false;
        float nextX = position.x + dx;
        float nextY = position.y + dy;
        if (!canMoveTo(nextX, nextY, flood, walls)) return true;
        position.set(nextX, nextY);
        return false;
    }

    // Moves axis-by-axis, applies a slight knockback on terrain collision, and tracks smoothed velocity.
    public boolean sailWithVelocity(float vx, float vy, float delta, FloodSystem flood, Array<Rectangle> walls) {
        if (!canMove() || parked) {
            clearMotion();
            return false;
        }
        if (delta <= 0f) return false;

        float prevX = position.x;
        float prevY = position.y;
        float totalVx = vx + knockbackVelocity.x;
        float totalVy = vy + knockbackVelocity.y;
        boolean hit = false;

        // Resolve X axis
        float nextX = position.x + totalVx * delta;
        if (canMoveTo(nextX, position.y, flood, walls)) {
            position.x = nextX;
        } else {
            hit = true;
            if (knockbackCooldown <= 0f && Math.abs(totalVx) > 1f) {
                knockbackVelocity.x = -Math.signum(totalVx) * KNOCKBACK_SPEED;
            }
        }

        // Resolve Y axis
        float nextY = position.y + totalVy * delta;
        if (canMoveTo(position.x, nextY, flood, walls)) {
            position.y = nextY;
        } else {
            hit = true;
            if (knockbackCooldown <= 0f && Math.abs(totalVy) > 1f) {
                knockbackVelocity.y = -Math.signum(totalVy) * KNOCKBACK_SPEED;
            }
        }

        if (hit && knockbackCooldown <= 0f) {
            knockbackCooldown = KNOCKBACK_COOLDOWN;
        }

        // Exponential damping for smooth, framerate-independent knockback decay
        float damping = (float) Math.exp(-KNOCKBACK_DRAG * delta);
        knockbackVelocity.scl(damping);
        if (knockbackVelocity.len2() < 9f) knockbackVelocity.setZero();

        // Smoothed actual velocity for the velocity arrow
        float actualVx = (position.x - prevX) / delta;
        float actualVy = (position.y - prevY) / delta;
        float velAlpha = 1f - (float) Math.exp(-12f * delta);
        velocity.x = MathUtils.lerp(velocity.x, actualVx, velAlpha);
        velocity.y = MathUtils.lerp(velocity.y, actualVy, velAlpha);
        if (velocity.len2() < 9f && Math.abs(vx) < 1f && Math.abs(vy) < 1f) {
            velocity.setZero();
        }

        return hit;
    }

    private boolean canMoveTo(float x, float y, FloodSystem flood, Array<Rectangle> walls) {
        if (!flood.canBoatOccupy(x, y, HITBOX_HALF)) return false;
        Rectangle hitbox = new Rectangle(x - HITBOX_HALF, y - HITBOX_HALF, HITBOX_HALF * 2f, HITBOX_HALF * 2f);
        for (int i = 0; i < walls.size; i++) {
            if (walls.get(i).overlaps(hitbox)) return false;
        }
        return true;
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
        float applied = Math.max(0f, amount);
        if (applied <= 0f) return;
        health = Math.max(0f, health - applied);
        damageFlashTimer = DAMAGE_FLASH_DURATION;
        shakeTimer = SHAKE_DURATION;
    }
}