package com.risingwaters.controller;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.risingwaters.model.CleanupTarget;
import com.risingwaters.model.Drainage;
import com.risingwaters.model.GarbagePile;
import com.risingwaters.model.Volunteer;
import com.risingwaters.system.FloodSystem;
import java.util.ArrayDeque;
import java.util.Arrays;

// Recruited helpers wait at the response point and automatically clean after rescues.
public final class VolunteerController {
    private static final float GRID = 32f;
    private final Array<Volunteer> volunteers = new Array<>();
    private final Array<Rectangle> walls;
    private final FloodSystem flood;
    private final float mapWidth, mapHeight;
    private String message = "Volunteers on standby until every civilian is safe.";
    private float assignmentDelay;
    private boolean deployed;
    private final float spawnX, spawnY;

    public VolunteerController(int recruited, FloodSystem flood, Array<Rectangle> walls,
                               float mapWidth, float mapHeight, float spawnX, float spawnY) {
        this.flood = flood;
        this.walls = walls;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        for (int i = 0; i < recruited; i++) {
            volunteers.add(new Volunteer("Volunteer " + (i + 1)));
        }
    }

    public Array<Volunteer> getVolunteers() { return volunteers; }
    public boolean isDeployed() { return deployed; }

    // Keep helpers off-screen until everyone has reached evacuation.
    private void deployVolunteers() {
        deployed = true;
        for (int i = 0; i < volunteers.size; i++) {
            boolean found = false;
            for (int ring = 0; ring <= 8 && !found; ring++) {
                int positions = ring == 0 ? 1 : 16;
                for (int k = 0; k < positions; k++) {
                    double angle = 2d * Math.PI * k / positions;
                    float x = spawnX + (float)Math.cos(angle) * ring * 48f;
                    float y = spawnY + (float)Math.sin(angle) * ring * 48f;
                    if (x < 24f || y < 24f || x > mapWidth - 24f || y > mapHeight - 24f) continue;
                    Rectangle body = new Rectangle(x - 10f, y - 10f, 20f, 20f);
                    boolean blocked = false;
                    for (int w = 0; w < walls.size; w++) {
                        if (body.overlaps(walls.get(w))) { blocked = true; break; }
                    }
                    for (int v = 0; v < i && !blocked; v++) {
                        if (volunteers.get(v).getPosition().dst2(x, y) < 44f * 44f) blocked = true;
                    }
                    if (!blocked) {
                        volunteers.get(i).setSpawn(x, y);
                        found = true;
                        break;
                    }
                }
            }
            if (!found) volunteers.get(i).setSpawn(spawnX + i * 48f, spawnY);
        }
        message = volunteers.size == 0 ? "No recruited volunteers available."
                : "Rescues complete! Volunteers deploying for cleanup.";
        assignmentDelay = 0.65f;
    }
    public String getMessage() { return message; }

    // V is now a status shortcut; the volunteers assign themselves.
    public void assign(float x, float y, boolean rescueFinished) {
        if (volunteers.size == 0) message = "Recruit volunteers in the shop first.";
        else if (!rescueFinished) message = "Volunteers are waiting for civilian rescues.";
        else message = "Volunteers automatically travel to ready cleanup tasks.";
    }

    private boolean isAssigned(CleanupTarget target) {
        for (int i=0;i<volunteers.size;i++)
            if (volunteers.get(i).getTask() == target) return true;
        return false;
    }

    private void assignTasks() {
        for (int v=0;v<volunteers.size;v++) {
            Volunteer helper = volunteers.get(v);
            if (helper.isBusy()) continue;
            CleanupTarget bestTarget = null;
            Array<Vector2> bestRoute = null;
            float bestDistance = Float.MAX_VALUE;
            // Select only tasks allowed by the barrier, garbage, and drain dependencies.
            for (int type=0;type<2;type++) {
                int count = type==0 ? flood.getGarbage().size : flood.getDrains().size;
                for (int i=0;i<count;i++) {
                    CleanupTarget target = type==0 ? flood.getGarbage().get(i) : flood.getDrains().get(i);
                    if (target.isCleared() || isAssigned(target) || !flood.canCleanTarget(target)) continue;
                    Array<Vector2> path = routeTo(helper.getPosition(), target.getPosition());
                    if (path == null) continue;
                    float distance = path.size * GRID;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestTarget = target;
                        bestRoute = path;
                    }
                }
            }
            if (bestTarget != null) {
                helper.assign(bestTarget, bestTarget instanceof Drainage ? 6f : 4f, bestRoute);
                message = helper.getName() + " heading to " + bestTarget.getId();
            }
        }
    }

    // Grid BFS is calculated on assignment, not on every rendering frame.
    private Array<Vector2> routeTo(Vector2 from, Vector2 to) {
        int cols = (int)Math.ceil(mapWidth / GRID);
        int rows = (int)Math.ceil(mapHeight / GRID);
        if (cols <= 0 || rows <= 0) return null;
        int count = cols * rows;
        boolean[] blocked = new boolean[count];
        for (int y=0;y<rows;y++) for (int x=0;x<cols;x++) {
            float cx=(x+0.5f)*GRID, cy=(y+0.5f)*GRID;
            Rectangle footprint = new Rectangle(cx-8f, cy-8f, 16f, 16f);
            for (int i=0;i<walls.size;i++) {
                if (footprint.overlaps(walls.get(i))) { blocked[y*cols+x]=true; break; }
            }
        }
        int sx=Math.max(0,Math.min(cols-1,(int)(from.x/GRID)));
        int sy=Math.max(0,Math.min(rows-1,(int)(from.y/GRID)));
        int start=sy*cols+sx;
        // The exact spawn can lie beside a fence or another art collision.
        blocked[start]=false;
        int[] parent = new int[count];
        Arrays.fill(parent,-1);
        boolean[] seen = new boolean[count];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start); seen[start]=true;
        int closest=-1;
        float closestDistance=Float.MAX_VALUE;
        while (!queue.isEmpty()) {
            int at=queue.removeFirst(), x=at%cols,y=at/cols;
            float cx=(x+0.5f)*GRID, cy=(y+0.5f)*GRID;
            float dist=(cx-to.x)*(cx-to.x)+(cy-to.y)*(cy-to.y);
            if (dist <= 70f*70f && dist < closestDistance) {
                closest=at;
                closestDistance=dist;
                if (dist <= 20f*20f) break;
            }
            final int[] dx={1,-1,0,0},dy={0,0,1,-1};
            for(int d=0;d<4;d++) {
                int nx=x+dx[d],ny=y+dy[d];
                if(nx<0||ny<0||nx>=cols||ny>=rows)continue;
                int next=ny*cols+nx;
                if(seen[next]||blocked[next])continue;
                seen[next]=true;parent[next]=at;queue.addLast(next);
            }
        }
        if(closest<0)return null;
        Array<Vector2> reverse=new Array<>();
        for(int at=closest;at!=start;at=parent[at]) {
            int x=at%cols,y=at/cols;
            reverse.add(new Vector2((x+0.5f)*GRID,(y+0.5f)*GRID));
        }
        Array<Vector2> path=new Array<>();
        for(int i=reverse.size-1;i>=0;i--)path.add(reverse.get(i));
        return path;
    }

    public void update(float delta, boolean rescueFinished) {
        if (!rescueFinished) return;
        if (!deployed) deployVolunteers();
        assignmentDelay -= delta;
        if (assignmentDelay <= 0f) {
            assignmentDelay=0.9f;
            assignTasks();
        }
        for (int i=0;i<volunteers.size;i++) {
            Volunteer helper=volunteers.get(i);
            if (!helper.isBusy()) continue;
            CleanupTarget target=helper.getTask();
            if(target.isCleared()) { helper.finish(); continue; }
            if (helper.getState()==Volunteer.State.CLEANING && !flood.canCleanTarget(target)) {
                helper.finish(); continue;
            }
            if(helper.update(delta) && flood.canCleanTarget(target)) {
                flood.finishVolunteerCleanup(target);
                message=helper.getName()+" finished "+target.getId();
                helper.finish();
                assignmentDelay=0f;
            }
        }
    }
}
