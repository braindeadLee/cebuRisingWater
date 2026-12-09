package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.controller.ResourceController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

// Mission 3 requires saving at least half the civilians and supplying all emergency sectors.
public final class FortunaMission extends Mission {
    private final ResourceController resources;
    private final MissionObjective rescueGoal;
    private final MissionObjective sectorGoal;

    public FortunaMission(RescueController rescue, FloodSystem flood, ResourceController resources) {
        super("Rising Pressure: A.S. Fortuna");
        this.resources = resources;
        rescueGoal = new MissionObjective("Rescue as many civilians as possible",
                rescue.getCivilianCount());
        sectorGoal = new MissionObjective("Deliver relief supplies", resources.getTotal());
        objectives.add(rescueGoal);
        objectives.add(sectorGoal);
    }

    @Override
    public void update(float delta, RescueController rescue, FloodSystem flood,
            RescueBoat boat, int playerHealth) {
        if (isFinished()) return;
        tick(delta);
        rescueGoal.setProgress(rescue.getEvacuatedCount());
        sectorGoal.setProgress(resources.getCompleted());

        int total = rescue.getCivilianCount();
        int saved = rescue.getEvacuatedCount();

        if (playerHealth <= 0) {
            fail("The responder did not survive the floodwaters...");
        } else if (!boat.canMove()) {
            fail("Your rescue boat was destroyed...");
        } else if (rescue.isComplete() && sectorGoal.isDone()) {
            succeed();
        } else if (isTimeUp()) {
            boolean savedEnough = total > 0 && saved * 2 >= total;
            boolean sectorsDone = sectorGoal.isDone();
            if (savedEnough && sectorsDone) {
                succeed();
            } else if (!sectorsDone && !savedEnough) {
                fail("The relief supplies were not delivered and too few people were saved...");
            } else if (!sectorsDone) {
                fail("The relief supplies were not delivered to all emergency sectors...");
            } else {
                fail("You failed to save enough people...");
            }
        }
    }

    @Override
    public MissionResult makeResult(RescueController rescue, FloodSystem flood, RescueBoat boat,
            int playerHealth, int repairKits, int startingKits, int startingCleaners) {
        if (!isFinished()) throw new IllegalStateException("Mission still active");
        int drainsCleared = 0;
        for (Drainage d : flood.getDrains()) if (d.isCleared()) drainsCleared++;
        int barriers = 0;
        for (FloodBarrier b : flood.getBarriers()) if (b.isPlaced()) barriers++;
        boolean won = getStatus() == Status.SUCCESS;
        int reward = won
                ? 700 + rescueGoal.getProgress() * 80 + resources.getCompleted() * 140
                    + resources.getBonus() + drainsCleared * 45 + Math.round(boat.getHealth()) * 2
                    + Math.max(0, playerHealth) * 70 + repairKits * 25
                : 0;
        String reason = won
                ? "You saved " + rescueGoal.getProgress() + " people and delivered all relief supplies!"
                : getFailureReason();
        return new MissionResult(won, reason,
                rescueGoal.getProgress(), rescueGoal.getTarget(),
                0, 0,
                drainsCleared, flood.getDrains().size,
                barriers, Math.max(0, startingKits - repairKits),
                0, playerHealth,
                Math.round(boat.getHealth()), getElapsed(), reward);
    }
}