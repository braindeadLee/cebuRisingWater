package com.risingwaters.mission;

import com.risingwaters.controller.RescueController;
import com.risingwaters.controller.ResourceController;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.FloodBarrier;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.RescueBoat;
import com.risingwaters.system.FloodSystem;

// Rescue everyone, secure relief sectors, then complete flood cleanup.
public final class FortunaMission extends Mission {
    private final ResourceController resources;
    private final MissionObjective rescueGoal, sectorGoal, garbageGoal, drainGoal, waterGoal;

    public FortunaMission(RescueController rescue, FloodSystem flood, ResourceController resources) {
        super("Rising Pressure - A.S. Fortuna");
        this.resources = resources;
        rescueGoal = new MissionObjective("Evacuate civilians", rescue.getCivilianCount());
        sectorGoal = new MissionObjective("Supply emergency sectors", resources.getTotal());
        garbageGoal = new MissionObjective("Remove drainage garbage", flood.getGarbage().size);
        drainGoal = new MissionObjective("Unclog protected drains", flood.getDrains().size);
        waterGoal = new MissionObjective("Flood receded", 1);
        objectives.add(rescueGoal); objectives.add(sectorGoal); objectives.add(garbageGoal);
        objectives.add(drainGoal); objectives.add(waterGoal);
    }

    @Override
    public void update(float delta, RescueController rescue, FloodSystem flood, RescueBoat boat, int playerHealth) {
        if (isFinished()) return;
        tick(delta);
        rescueGoal.setProgress(rescue.getEvacuatedCount());
        sectorGoal.setProgress(resources.getCompleted());
        int trash = 0, drains = 0;
        for (GarbagePile g : flood.getGarbage()) if (g.isCleared()) trash++;
        for (Drainage d : flood.getDrains()) if (d.isCleared()) drains++;
        garbageGoal.setProgress(trash);
        drainGoal.setProgress(drains);
        waterGoal.setProgress(flood.getDepth() <= 0.01f ? 1 : 0);
        if (playerHealth <= 0) fail("The responder ran out of health in the flooded district.");
        else if (!boat.canMove()) fail("The rescue boat was destroyed.");
        else if (rescueGoal.isDone() && sectorGoal.isDone() && garbageGoal.isDone()
                && drainGoal.isDone() && waterGoal.isDone()) succeed();
        else if (isTimeUp()) fail("Time ran out before A.S. Fortuna was stabilized.");
    }

    @Override
    public MissionResult makeResult(RescueController rescue, FloodSystem flood, RescueBoat boat,
            int playerHealth, int repairKits, int startingKits, int startingCleaners) {
        if (!isFinished()) throw new IllegalStateException("Mission still active");
        int barriers = 0;
        for (FloodBarrier b : flood.getBarriers()) if (b.isPlaced()) barriers++;
        int reward = getStatus() == Status.SUCCESS ? 1000 + resources.getTotal() * 160
                + resources.getBonus() + Math.round(boat.getHealth()) * 2
                + Math.max(0, playerHealth) * 80 : 0;
        String reason = getStatus() == Status.SUCCESS
                ? "All civilians safe; supplies delivered and drainage restored." : getFailureReason();
        return new MissionResult(getStatus() == Status.SUCCESS, reason,
                rescueGoal.getProgress(), rescueGoal.getTarget(),
                garbageGoal.getProgress(), garbageGoal.getTarget(),
                drainGoal.getProgress(), drainGoal.getTarget(), barriers,
                Math.max(0, startingKits - repairKits),
                Math.max(0, startingCleaners - flood.getCleaners()), playerHealth,
                Math.round(boat.getHealth()), getElapsed(), reward);
    }
}