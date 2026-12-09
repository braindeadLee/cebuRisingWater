package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.controller.ResourceController;
import com.risingwaters.controller.TrafficController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

// Mission 3 requires saving at least half the civilians and supplying all emergency sectors.
public final class FortunaMission extends Mission {
    private final ResourceController resources;
    private final TrafficController traffic;
    private final MissionObjective trafficGoal;
    private final MissionObjective rescueGoal;
    private final MissionObjective garbageObjective;
    private final MissionObjective drainageObjective;
    private final MissionObjective sectorGoal;

    public FortunaMission(RescueController rescue, FloodSystem flood, ResourceController resources, TrafficController traffic) {
        super("Rising Pressure: A.S. Fortuna", 540f);
        this.resources = resources;
        this.traffic = traffic;
        trafficGoal = new MissionObjective("Clear blocked traffic", traffic.getTotalCount());
        rescueGoal = new MissionObjective("Rescue as many civilians as possible",
                rescue.getCivilianCount());
        sectorGoal = new MissionObjective("Deliver relief supplies", resources.getTotal());
        objectives.add(rescueGoal);
        garbageObjective = new MissionObjective("Remove garbage", flood.getGarbage().size);
        drainageObjective = new MissionObjective("Unclog drainage", flood.getDrains().size);
        objectives.add(garbageObjective);
        objectives.add(drainageObjective);
        objectives.add(sectorGoal);
        objectives.add(trafficGoal);
    }

    @Override
    public void update(float delta, RescueController rescue, FloodSystem flood,
            RescueBoat boat, int playerHealth) {
        if (isFinished()) return;
        tick(delta);
        rescueGoal.setProgress(rescue.getEvacuatedCount());
        garbageObjective.setProgress(flood.getGarbageClearedCount());
        drainageObjective.setProgress(flood.getDrainsClearedCount());
        sectorGoal.setProgress(resources.getCompleted());
        trafficGoal.setProgress(traffic.getClearedCount());

        int total = rescue.getCivilianCount();
        int saved = rescue.getEvacuatedCount();

        if (playerHealth <= 0) {
            fail("The responder did not survive the floodwaters...");
        } else if (!boat.canMove()) {
            fail("Your rescue boat was destroyed...");
        } else if (rescue.isComplete() && sectorGoal.isDone() && trafficGoal.isDone() && flood.isCleanupComplete()) {
            succeed();
        } else if (isTimeUp()) {
            boolean savedEnough = total > 0 && saved * 2 >= total;
            boolean sectorsDone = sectorGoal.isDone();
            if (savedEnough && sectorsDone && trafficGoal.isDone() && flood.isCleanupComplete()) {
                succeed();
            } else if (!flood.isCleanupComplete()) {
                fail("Garbage and drainage cleanup was not completed...");
            } else if (!trafficGoal.isDone()) {
                fail("Clear the traffic obstacles to reopen emergency routes...");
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
        boolean won = getStatus() == Status.SUCCESS;
        int reward = won
                ? 700 + rescueGoal.getProgress() * 80 + resources.getCompleted() * 140 + trafficGoal.getProgress() * 90
                    + resources.getBonus() + drainsCleared * 45 + Math.round(boat.getHealth()) * 2
                    + Math.max(0, playerHealth) * 70 + repairKits * 25
                : 0;
        String reason = won
                ? "You saved " + rescueGoal.getProgress() + " people and reopened the roads!"
                : getFailureReason();
        return new MissionResult(won, reason,
                rescueGoal.getProgress(), rescueGoal.getTarget(),
                flood.getGarbageClearedCount(), flood.getGarbage().size,
                drainsCleared, flood.getDrains().size,
                0, Math.max(0, startingKits - repairKits),
                0, playerHealth,
                Math.round(boat.getHealth()), getElapsed(), reward);
    }
}