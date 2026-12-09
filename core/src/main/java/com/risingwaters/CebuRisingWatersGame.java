package com.risingwaters;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.risingwaters.audio.AudioManager;
import com.risingwaters.shop.Shop;
import com.risingwaters.view.screen.BaniladColonGameScreen;
import com.risingwaters.view.screen.FortunaGameScreen;
import com.risingwaters.view.screen.MainMenuScreen;
import com.risingwaters.view.screen.TalambanGameScreen;

public class CebuRisingWatersGame extends Game {
    public static final int TOTAL_MISSIONS = 3;

    private Preferences save;
    private Shop shop;
    private int funds;
    private boolean hasSave;
    private int checkpointMission;
    private boolean tutorialCompleted;
    private boolean talambanRewardClaimed;
    private boolean mission2Completed;
    private boolean mission3Completed;

    private AudioManager audio;

    @Override
    public void create() {
        audio = new AudioManager();
        save = Gdx.app.getPreferences("cebu-rising-waters-progress");
        funds = save.getInteger("funds", 0);
        talambanRewardClaimed = save.getBoolean("talambanRewardClaimed", false);
        tutorialCompleted = save.getBoolean("tutorialCompleted", false);
        mission2Completed = save.getBoolean("mission2Completed", false);
        mission3Completed = save.getBoolean("mission3Completed", false);

        int storedCheckpoint = save.getInteger("checkpointMission", 0);
        if (storedCheckpoint <= 0) {
            if (mission2Completed) storedCheckpoint = 3;
            else if (talambanRewardClaimed) storedCheckpoint = 2;
            else storedCheckpoint = 1;
        }
        checkpointMission = Math.max(1, Math.min(TOTAL_MISSIONS, storedCheckpoint));
        hasSave = save.getBoolean("hasSave", false)
                || save.getInteger("checkpointMission", 0) > 0
                || talambanRewardClaimed
                || mission2Completed
                || mission3Completed;

        shop = new Shop(save);
        setScreen(new MainMenuScreen(this));
    }

    public AudioManager getAudio() {
        return audio;
    }

    @Override
    public void render() {
        audio.update(Gdx.graphics.getDeltaTime());
        super.render();
    }

    public boolean hasSave() {
        return hasSave;
    }

    public int getCheckpointMission() {
        return checkpointMission;
    }

    public int getNextMissionAfter(int missionNumber) {
        if (missionNumber >= 1 && missionNumber < TOTAL_MISSIONS) {
            return missionNumber + 1;
        }
        return 0;
    }

    public void startNewGame() {
        funds = 0;
        hasSave = true;
        checkpointMission = 1;
        talambanRewardClaimed = false;
        mission2Completed = false;
        mission3Completed = false;
        tutorialCompleted = false;
        shop.reset();

        save.putInteger("funds", 0);
        save.putBoolean("hasSave", true);
        save.putInteger("checkpointMission", 1);
        save.putBoolean("talambanRewardClaimed", false);
        save.putBoolean("mission2Completed", false);
        save.putBoolean("mission3Completed", false);
        save.putBoolean("tutorialCompleted", false);
        save.flush();

        setScreen(createMissionScreen(1));
    }

    public void continueFromLastSave() {
        if (!hasSave) return;
        setScreen(createMissionScreen(checkpointMission));
    }

    public Screen createMissionScreen(int missionNumber) {
        if (missionNumber == 2) return new BaniladColonGameScreen(this);
        if (missionNumber == 3) return new FortunaGameScreen(this);
        return new TalambanGameScreen(this);
    }

    public boolean isTutorialCompleted() { return tutorialCompleted; }

    public void completeTutorial() {
        if (tutorialCompleted) return;
        tutorialCompleted = true;
        save.putBoolean("tutorialCompleted", true);
        save.flush();
    }

    public int getFunds() { return funds; }
    public Shop getShop() { return shop; }

    public boolean isMissionUnlocked(int mission) {
        return mission == 1 || (mission == 2 && talambanRewardClaimed)
                || (mission == 3 && mission2Completed);
    }

    public boolean isMission3Completed() { return mission3Completed; }

    public boolean buyUpgrade(int type) {
        int cost = shop.getCost(type);
        if (!shop.buy(type, funds)) return false;
        funds -= cost;
        hasSave = true;
        save.putInteger("funds", funds);
        save.putBoolean("hasSave", true);
        save.flush();
        return true;
    }

    public void awardTalambanCompletion(int amount) {
        if (!talambanRewardClaimed) funds += Math.max(0, amount);
        talambanRewardClaimed = true;
        hasSave = true;
        checkpointMission = Math.max(checkpointMission, 2);

        save.putInteger("funds", funds);
        save.putBoolean("hasSave", true);
        save.putInteger("checkpointMission", checkpointMission);
        save.putBoolean("talambanRewardClaimed", true);
        save.flush();
    }

    public void awardMission2Completion(int amount) {
        if (!mission2Completed) funds += Math.max(0, amount);
        mission2Completed = true;
        hasSave = true;
        checkpointMission = Math.max(checkpointMission, 3);

        save.putInteger("funds", funds);
        save.putBoolean("hasSave", true);
        save.putInteger("checkpointMission", checkpointMission);
        save.putBoolean("mission2Completed", true);
        save.flush();
    }

    public void awardMission3Completion(int amount) {
        if (!mission3Completed) funds += Math.max(0, amount);
        mission3Completed = true;
        hasSave = true;
        checkpointMission = TOTAL_MISSIONS;

        save.putInteger("funds", funds);
        save.putBoolean("hasSave", true);
        save.putInteger("checkpointMission", checkpointMission);
        save.putBoolean("mission3Completed", true);
        save.flush();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        if (audio != null) audio.dispose();
        super.dispose();
    }
}