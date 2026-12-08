package com.risingwaters;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.risingwaters.audio.AudioManager;
import com.risingwaters.shop.Shop;
import com.risingwaters.view.screen.MainMenuScreen;

public class CebuRisingWatersGame extends Game {
    private Preferences save;
    private Shop shop;
    private int funds;
    private boolean talambanRewardClaimed;
    private boolean tutorialCompleted;
    private boolean mission2Completed;
    private boolean mission3Completed;

    private AudioManager audio;

    @Override
    public void create() {
        audio = new AudioManager();
        save = Gdx.app.getPreferences("cebu-rising-waters-progress");
        funds = save.getInteger("funds", 0);
        talambanRewardClaimed = save.getBoolean("talambanRewardClaimed", false);
        // Existing Talamban players keep their unlocked progress.
        tutorialCompleted = save.getBoolean("tutorialCompleted", false) || talambanRewardClaimed;
        mission2Completed = save.getBoolean("mission2Completed", false);
        mission3Completed = save.getBoolean("mission3Completed", false);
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

    public boolean isTutorialCompleted() { return tutorialCompleted; }
    public void completeTutorial() {
        if (tutorialCompleted) return;
        tutorialCompleted = true;
        save.putBoolean("tutorialCompleted", true);
        save.flush();
    }

    public int getFunds() { return funds; }
    public Shop getShop() { return shop; }
    // Only the three implemented missions are selectable in the presentation build.
    public boolean isMissionUnlocked(int mission) {
        return (mission == 1 && tutorialCompleted) || (mission == 2 && talambanRewardClaimed)
                || (mission == 3 && mission2Completed);
    }

    // Retain the saved completion flag for Guadalupe when development resumes.
    public boolean isMission3Completed() { return mission3Completed; }

    public boolean buyUpgrade(int type) {
        int cost = shop.getCost(type);
        if (!shop.buy(type, funds)) return false;
        funds -= cost;
        save.putInteger("funds", funds);
        save.flush();
        return true;
    }


    public void awardTalambanCompletion(int amount) {
        funds += Math.max(0, amount);
        talambanRewardClaimed = true;

        save.putInteger("funds", funds);
        save.putBoolean("talambanRewardClaimed", true);
        save.flush();
    }


    public void awardMission2Completion(int amount) {
        funds += Math.max(0, amount);
        mission2Completed = true;
        save.putInteger("funds", funds);
        save.putBoolean("mission2Completed", true);
        save.flush();
    }

    public void awardMission3Completion(int amount) {
        funds += Math.max(0, amount);
        mission3Completed = true;
        save.putInteger("funds", funds);
        save.putBoolean("mission3Completed", true);
        save.flush();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        super.dispose();
        if (audio != null) audio.dispose();
        super.dispose();
    }
}
