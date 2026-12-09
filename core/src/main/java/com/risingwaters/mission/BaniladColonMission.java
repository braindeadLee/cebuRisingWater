package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.controller.TrafficController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

// Mission 2 requires saving at least half the civilians and clearing all traffic obstacles.
public final class BaniladColonMission extends Mission {
    private final TrafficController traffic;
    private final MissionObjective rescueGoal;
    private final MissionObjective garbageObjective;
    private final MissionObjective drainageObjective;
    private final MissionObjective routeGoal;

    public BaniladColonMission(RescueController rescue, FloodSystem flood, TrafficController traffic) {
        super("When the Roads Disappear: Banilad / Colon", 360f);
        this.traffic = traffic;
        rescueGoal = new MissionObjective("Rescue as many civilians as possible",
                rescue.getCivilianCount());
        routeGoal = new MissionObjective("Clear traffic obstacles", traffic.getTotalCount());
        objectives.add(rescueGoal);
        garbageObjective = new MissionObjective("Remove garbage", flood.getGarbage().size);
        drainageObjective = new MissionObjective("Unclog drainage", flood.getDrains().size);
        objectives.add(garbageObjective);
        objectives.add(drainageObjective);
        objectives.add(routeGoal);
    }

    @Override
    public void update(float delta, RescueController rescue, FloodSystem flood,
            RescueBoat boat, int playerHealth) {
        if (isFinished()) return;
        tick(delta);
        rescueGoal.setProgress(rescue.getEvacuatedCount());
        garbageObjective.setProgress(flood.getGarbageClearedCount());
        drainageObjective.setProgress(flood.getDrainsClearedCount());
        routeGoal.setProgress(traffic.getClearedCount());

        int total = rescue.getCivilianCount();
        int saved = rescue.getEvacuatedCount();

        if (playerHealth <= 0) {
            fail("The responder did not survive the floodwaters...");
        } else if (!boat.canMove()) {
            fail("Your rescue boat was destroyed...");
        } else if (rescue.isComplete() && routeGoal.isDone() && flood.isCleanupComplete()) {
            succeed();
        } else if (isTimeUp()) {
            boolean savedEnough = total > 0 && saved * 2 >= total;
            boolean routesDone = routeGoal.isDone();
            if (savedEnough && routesDone && flood.isCleanupComplete()) {
                succeed();
            } else if (!flood.isCleanupComplete()) {
                fail("Garbage and drainage cleanup was not completed...");
            } else if (!routesDone && !savedEnough) {
                fail("The traffic obstacles were not cleared and too few people were saved...");
            } else if (!routesDone) {
                fail("The traffic obstacles were not cleared...");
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
                ? 500 + rescueGoal.getProgress() * 80 + routeGoal.getProgress() * 90
                    + drainsCleared * 45 + Math.round(boat.getHealth()) * 2
                    + Math.max(0, playerHealth) * 60 + repairKits * 25
                : 0;
        String reason = won
                ? "You saved " + rescueGoal.getProgress() + " people and cleared the emergency routes!"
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