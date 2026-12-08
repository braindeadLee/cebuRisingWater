package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.controller.TrafficController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

// Mission 2 adds road access targets to the familiar flood-response tasks.
public final class BaniladColonMission extends Mission {
    private final TrafficController traffic;
    private final MissionObjective rescueGoal, routeGoal, trashGoal, drainGoal, waterGoal;

    public BaniladColonMission(RescueController rescue, FloodSystem flood, TrafficController traffic) {
        super("When the Roads Disappear - Banilad / Colon");
        this.traffic = traffic;
        rescueGoal = new MissionObjective("Evacuate civilians", rescue.getCivilianCount());
        routeGoal = new MissionObjective("Reopen emergency routes", traffic.getTotalCount());
        trashGoal = new MissionObjective("Remove road garbage", flood.getGarbage().size);
        drainGoal = new MissionObjective("Clear drainage", flood.getDrains().size);
        waterGoal = new MissionObjective("Flood receded", 1);
        objectives.add(rescueGoal); objectives.add(routeGoal); objectives.add(trashGoal);
        objectives.add(drainGoal); objectives.add(waterGoal);
    }

    @Override
    public void update(float delta, RescueController rescue, FloodSystem flood, RescueBoat boat, int playerHealth) {
        if (isFinished()) return;
        tick(delta);
        rescueGoal.setProgress(rescue.getEvacuatedCount());
        routeGoal.setProgress(traffic.getClearedCount());
        int trash = 0, drains = 0;
        for (GarbagePile g : flood.getGarbage()) if (g.isCleared()) trash++;
        for (Drainage d : flood.getDrains()) if (d.isCleared()) drains++;
        trashGoal.setProgress(trash); drainGoal.setProgress(drains);
        waterGoal.setProgress(flood.getDepth() <= 0.01f ? 1 : 0);
        if (playerHealth <= 0) fail("The responder ran out of health in floodwater.");
        else if (!boat.canMove()) fail("The rescue boat was destroyed.");
        else if (rescueGoal.isDone() && routeGoal.isDone() && trashGoal.isDone()
                && drainGoal.isDone() && waterGoal.isDone()) succeed();
        else if (isTimeUp()) fail("Time ran out before all roads and civilians were secured.");
    }

    @Override
    public MissionResult makeResult(RescueController rescue, FloodSystem flood, RescueBoat boat,
            int playerHealth, int repairKits, int startingKits, int startingCleaners) {
        if (!isFinished()) throw new IllegalStateException("Mission still active");
        int barriers = 0;
        for (FloodBarrier b : flood.getBarriers()) if (b.isPlaced()) barriers++;
        int reward = getStatus() == Status.SUCCESS
                ? 750 + routeGoal.getProgress() * 90 + Math.round(boat.getHealth()) * 2
                    + Math.max(0, playerHealth) * 75 + repairKits * 30 : 0;
        String reason = getStatus() == Status.SUCCESS
                ? "Evacuation complete and all emergency routes reopened." : getFailureReason();
        return new MissionResult(getStatus() == Status.SUCCESS, reason,
                rescueGoal.getProgress(), rescueGoal.getTarget(),
                trashGoal.getProgress(), trashGoal.getTarget(),
                drainGoal.getProgress(), drainGoal.getTarget(),
                barriers, Math.max(0, startingKits - repairKits),
                Math.max(0, startingCleaners - flood.getCleaners()), playerHealth,
                Math.round(boat.getHealth()), getElapsed(), reward);
    }
}