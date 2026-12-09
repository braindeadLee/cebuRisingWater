package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

public final class TalambanMission extends Mission {
    private final MissionObjective rescueObjective;
    private final MissionObjective garbageObjective;
    private final MissionObjective drainageObjective;

    public TalambanMission(RescueController rescue, FloodSystem flood) {
        super("The First Warning: Talamban", 300f);
        rescueObjective = new MissionObjective("Rescue as many civilians as possible",
                rescue.getCivilianCount());
        objectives.add(rescueObjective);
        garbageObjective = new MissionObjective("Remove garbage", flood.getGarbage().size);
        drainageObjective = new MissionObjective("Unclog drainage", flood.getDrains().size);
        objectives.add(garbageObjective);
        objectives.add(drainageObjective);
    }

    public void syncProgress(RescueController rescue, FloodSystem flood) {
        rescueObjective.setProgress(rescue.getEvacuatedCount());
        garbageObjective.setProgress(flood.getGarbageClearedCount());
        drainageObjective.setProgress(flood.getDrainsClearedCount());
    }

    @Override
    public void update(float delta, RescueController rescue, FloodSystem flood,
            RescueBoat boat, int playerHealth) {
        if (isFinished()) return;
        tick(delta);
        syncProgress(rescue, flood);

        int total = rescue.getCivilianCount();
        int saved = rescue.getEvacuatedCount();

        if (playerHealth <= 0) {
            fail("The responder did not survive the floodwaters...");
        } else if (!boat.canMove()) {
            fail("Your rescue boat was destroyed...");
        } else if (rescue.isComplete() && flood.isCleanupComplete()) {
            succeed();
        } else if (isTimeUp()) {
            if (total > 0 && saved * 2 >= total && flood.isCleanupComplete()) {
                succeed();
            } else {
                fail(flood.isCleanupComplete() ? "You failed to save enough people..." : "Garbage and drainage cleanup was not completed...");
            }
        }
    }

    public String getPhase() {
        return "RESCUE";
    }

    @Override
    public MissionResult makeResult(RescueController rescue, FloodSystem flood,
            RescueBoat boat, int playerHealth, int repairKits,
            int startingKits, int startingCleaners) {
        if (!isFinished()) throw new IllegalStateException("Mission is still active");
        int drainsCleared = 0;
        for (Drainage drain : flood.getDrains()) if (drain.isCleared()) drainsCleared++;
        int usedKits = Math.max(0, startingKits - repairKits);
        boolean won = getStatus() == Status.SUCCESS;
        int reward = won
                ? 300 + rescueObjective.getProgress() * 80 + drainsCleared * 45
                    + Math.round(boat.getHealth()) * 2 + Math.max(0, playerHealth) * 60
                    + repairKits * 25
                : 0;
        String reason = won
                ? "You saved " + rescueObjective.getProgress() + " people!"
                : getFailureReason();
        return new MissionResult(won, reason,
                rescueObjective.getProgress(), rescueObjective.getTarget(),
                flood.getGarbageClearedCount(), flood.getGarbage().size,
                drainsCleared, flood.getDrains().size,
                0, usedKits, 0, playerHealth,
                Math.round(boat.getHealth()), getElapsed(), reward);
    }
}