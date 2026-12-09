package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

public final class TalambanMission extends Mission {
    private final MissionObjective rescueObjective;

    public TalambanMission(RescueController rescue, FloodSystem flood) {
        super("The First Warning: Talamban");
        rescueObjective = new MissionObjective("Rescue as many civilians as possible",
                rescue.getCivilianCount());
        objectives.add(rescueObjective);
    }

    public void syncProgress(RescueController rescue, FloodSystem flood) {
        rescueObjective.setProgress(rescue.getEvacuatedCount());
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
        } else if (rescue.isComplete()) {
            succeed();
        } else if (isTimeUp()) {
            if (total > 0 && saved * 2 >= total) {
                succeed();
            } else {
                fail("You failed to save enough people...");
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
        int barriers = 0;
        for (FloodBarrier b : flood.getBarriers()) if (b.isPlaced()) barriers++;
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
                0, 0,
                drainsCleared, flood.getDrains().size,
                barriers, usedKits, 0, playerHealth,
                Math.round(boat.getHealth()), getElapsed(), reward);
    }
}