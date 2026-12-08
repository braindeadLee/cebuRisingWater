package com.risingwaters.mission;

import com.badlogic.gdx.utils.Array;

public abstract class Mission {
    public static final float DEFAULT_TIME_LIMIT = 180f; // 3 minutes

    public abstract void update(float delta, com.risingwaters.controller.RescueController rescue,
            com.risingwaters.system.FloodSystem flood, com.risingwaters.model.RescueBoat boat,
            int playerHealth);
    public abstract MissionResult makeResult(com.risingwaters.controller.RescueController rescue,
            com.risingwaters.system.FloodSystem flood, com.risingwaters.model.RescueBoat boat,
            int playerHealth, int repairKits, int startingKits, int startingCleaners);

    public enum Status { ACTIVE, SUCCESS, FAILED }

    private final String name;
    private final float timeLimit;
    protected final Array<MissionObjective> objectives = new Array<>();
    private Status status = Status.ACTIVE;
    private String failureReason = "";
    private float elapsed;

    protected Mission(String name) {
        this(name, DEFAULT_TIME_LIMIT);
    }

    protected Mission(String name, float timeLimit) {
        this.name = name;
        this.timeLimit = Math.max(0f, timeLimit);
    }

    public void tick(float delta) {
        if (status == Status.ACTIVE) elapsed += Math.max(0f, delta);
    }

    protected void succeed() { status = Status.SUCCESS; }
    protected void fail(String reason) {
        status = Status.FAILED;
        failureReason = reason;
    }

    public String getName() { return name; }
    public Status getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public float getElapsed() { return elapsed; }
    public float getTimeLimit() { return timeLimit; }
    public float getTimeRemaining() { return timeLimit > 0f ? Math.max(0f, timeLimit - elapsed) : 0f; }
    public boolean isTimeUp() { return timeLimit > 0f && elapsed >= timeLimit; }
    public Array<MissionObjective> getObjectives() { return objectives; }
    public boolean isFinished() { return status != Status.ACTIVE; }
}