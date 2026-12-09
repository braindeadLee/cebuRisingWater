package com.risingwaters.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectMap;

public final class AudioManager implements Disposable {
    public enum CivilianVoice {
        MALE,
        FEMALE,
        OLD
    }

    private static final class FadingLoop {
        final Music track;
        final float fadeInSeconds;
        final float fadeOutSeconds;
        float level;
        float target;

        FadingLoop(Music track, float fadeInSeconds, float fadeOutSeconds) {
            this.track = track;
            this.fadeInSeconds = Math.max(0.05f, fadeInSeconds);
            this.fadeOutSeconds = Math.max(0.05f, fadeOutSeconds);
            if (this.track != null) {
                this.track.setLooping(true);
                this.track.setVolume(0f);
            }
        }

        void setActive(boolean active) {
            target = active ? 1f : 0f;
        }

        void setTargetLevel(float levelTarget) {
            target = MathUtils.clamp(levelTarget, 0f, 1f);
        }

        void stopImmediately() {
            level = 0f;
            target = 0f;
            if (track != null && track.isPlaying()) {
                track.stop();
            }
        }

        void update(float delta, float masterVolume) {
            if (track == null) return;

            if (level < target) {
                level = Math.min(target, level + delta / fadeInSeconds);
            } else if (level > target) {
                level = Math.max(target, level - delta / fadeOutSeconds);
            }

            if (level > 0.001f) {
                if (!track.isPlaying()) {
                    track.play();
                }
                track.setVolume(level * masterVolume);
            } else if (target <= 0.001f && track.isPlaying()) {
                track.stop();
            }
        }

        void dispose() {
            if (track != null) {
                track.stop();
                track.dispose();
            }
        }
    }

    // Master volumes: SFX default 100%, Music default 50%
    private float sfxVolume = 1.0f;
    private float musicVolume = 0.075f;

    // Configurable music fade durations (seconds)
    private float musicFadeInDuration = 1.2f;
    private float musicFadeOutDuration = 1.0f;

    // Configurable Morale Boost loop fade out window before boost ends (seconds)
    private float moraleBoostFadeOutWindow = 0.85f;

    // Music tracks (converted from .m4a to .ogg)
    private final ObjectMap<String, Music> musicTracks = new ObjectMap<>();
    private String currentMusicPath;
    private Music currentMusic;
    private float currentMusicLevel;
    private Music outgoingMusic;
    private float outgoingMusicLevel;

    // Random one shot SFX groups
    private final Array<Sound> barrierSfx = new Array<>();
    private final Array<Sound> boatFullSfx = new Array<>();
    private final Array<Sound> damageSfx = new Array<>();
    private final Array<Sound> femaleRescueSfx = new Array<>();
    private final Array<Sound> maleRescueSfx = new Array<>();
    private final Array<Sound> oldRescueSfx = new Array<>();
    private final Array<Sound> repairSfx = new Array<>();
    private final Array<Sound> volunteerSfx = new Array<>();
    private final Array<Sound> thunderSfx = new Array<>();

    // Single one shot SFX
    private final Sound rescueSfx;
    private final Sound flashFloodAlertSfx;
    private final Sound moraleBoostStartSfx;

    // Looping SFX with smooth fade in and fade out
    private final FadingLoop lightRainLoop;
    private final FadingLoop heavyRainLoop;
    private final FadingLoop boatMotorLoop;
    private final FadingLoop moraleBoostLoop;

    // Storm thunder and white flash state
    private boolean heavyRainActive;
    private float nextThunderTimer;
    private float lightningFlashAlpha;
    private static final float LIGHTNING_FLASH_DECAY = 3.2f;

    public AudioManager() {
        loadGroup(barrierSfx, "sfx/barrier1.wav", "sfx/barrier2.wav", "sfx/barrier3.wav");
        loadGroup(boatFullSfx, "sfx/boatfull1.wav", "sfx/boatfull2.wav", "sfx/boatfull3.wav");
        loadGroup(damageSfx,
                "sfx/damage3.wav", "sfx/damage4.wav", "sfx/damage6.wav",
                "sfx/damage7.wav", "sfx/damage8.wav");
        loadGroup(femaleRescueSfx, "sfx/femalerescue1.wav", "sfx/femalerescue2.wav");
        loadGroup(maleRescueSfx, "sfx/malerescue1.wav", "sfx/malerescue2.wav", "sfx/malerescue3.wav");
        loadGroup(oldRescueSfx, "sfx/oldrescue1.wav", "sfx/oldrescue2.wav");
        loadGroup(repairSfx, "sfx/repair1.wav");
        loadGroup(volunteerSfx, "sfx/volunteers1.wav", "sfx/volunteers2.wav");
        loadGroup(thunderSfx, "sfx/thunder1.wav", "sfx/thunder2.wav", "sfx/thunder3.wav");

        rescueSfx = loadSound("sfx/rescue.wav");
        flashFloodAlertSfx = loadSound("sfx/flashfloodalert.wav");
        moraleBoostStartSfx = loadSound("sfx/moralebooststart.wav");

        lightRainLoop = new FadingLoop(loadStream("sfx/lightrainloop.wav"), 1.5f, 1.2f);
        heavyRainLoop = new FadingLoop(loadStream("sfx/heavyrainloop.wav"), 1.6f, 1.8f);
        boatMotorLoop = new FadingLoop(loadStream("sfx/boatmotorloop.wav"), 0.55f, 0.70f);
        moraleBoostLoop = new FadingLoop(loadStream("sfx/moraleboostloop.wav"), 0.25f, 0.65f);
    }

    // Call once per frame from CebuRisingWatersGame.render()
    public void update(float delta) {
        updateMusicFades(delta);

        lightRainLoop.update(delta, sfxVolume);
        heavyRainLoop.update(delta, sfxVolume);
        boatMotorLoop.update(delta, sfxVolume);
        moraleBoostLoop.update(delta, sfxVolume);

        if (heavyRainActive) {
            nextThunderTimer -= delta;
            if (nextThunderTimer <= 0f) {
                playRandom(thunderSfx);
                lightningFlashAlpha = 0.85f;
                nextThunderTimer = MathUtils.random(10f, 30f);
            }
        }

        if (lightningFlashAlpha > 0f) {
            lightningFlashAlpha = Math.max(0f, lightningFlashAlpha - delta * LIGHTNING_FLASH_DECAY);
        }
    }

    // ================= VOLUME & FADE SETTINGS =================

    public float getSfxVolume() { return sfxVolume; }

    public void setSfxVolume(float volume) {
        sfxVolume = MathUtils.clamp(volume, 0f, 1f);
    }

    public float getMusicVolume() { return musicVolume; }

    public void setMusicVolume(float volume) {
        musicVolume = MathUtils.clamp(volume, 0f, 1f);
        if (currentMusic != null && currentMusic.isPlaying()) {
            currentMusic.setVolume(currentMusicLevel * musicVolume);
        }
    }

    public float getMusicFadeInDuration() { return musicFadeInDuration; }

    public void setMusicFadeInDuration(float seconds) {
        musicFadeInDuration = Math.max(0.05f, seconds);
    }

    public float getMusicFadeOutDuration() { return musicFadeOutDuration; }

    public void setMusicFadeOutDuration(float seconds) {
        musicFadeOutDuration = Math.max(0.05f, seconds);
    }

    // ================= MUSIC CONTROLS =================

    public void playMenuMusic() {
        playMusic("music/menu.ogg", true);
    }

    public void playMissionMusic(int missionNumber) {
        String track = missionNumber == 2 ? "music/mission2.ogg"
                : missionNumber == 3 ? "music/mission3.ogg"
                : "music/mission1.ogg";
        playMusic(track, true);
    }

    public void playVictoryMusic() {
        playMusic("music/victory.ogg", false);
    }

    public void playLossMusic() {
        playMusic("music/loss.ogg", false);
    }

    public void playMusic(String path, boolean looping) {
        if (path.equals(currentMusicPath) && currentMusic != null && currentMusic.isPlaying()) {
            return;
        }

        Music next = getOrLoadMusic(path);
        if (next == null) return;

        if (outgoingMusic != null && outgoingMusic != next) {
            outgoingMusic.stop();
        }
        outgoingMusic = currentMusic;
        outgoingMusicLevel = currentMusicLevel;

        currentMusicPath = path;
        currentMusic = next;
        currentMusic.setLooping(looping);
        currentMusicLevel = 0f;
        currentMusic.setVolume(0f);
        currentMusic.play();
    }

    public void stopMusic() {
        if (currentMusic != null) {
            if (outgoingMusic != null) outgoingMusic.stop();
            outgoingMusic = currentMusic;
            outgoingMusicLevel = currentMusicLevel;
            currentMusic = null;
            currentMusicPath = null;
            currentMusicLevel = 0f;
        }
    }

    private void updateMusicFades(float delta) {
        if (outgoingMusic != null) {
            outgoingMusicLevel = Math.max(0f, outgoingMusicLevel - delta / musicFadeOutDuration);
            outgoingMusic.setVolume(outgoingMusicLevel * musicVolume);
            if (outgoingMusicLevel <= 0.001f) {
                outgoingMusic.stop();
                outgoingMusic = null;
            }
        }

        if (currentMusic != null) {
            if (currentMusicLevel < 1f) {
                currentMusicLevel = Math.min(1f, currentMusicLevel + delta / musicFadeInDuration);
            }
            if (currentMusic.isPlaying()) {
                currentMusic.setVolume(currentMusicLevel * musicVolume);
            }
        }
    }

    // ================= LEVEL AMBIENCE & STORM =================

    public void startLevelAmbience() {
        lightRainLoop.setActive(true);
        heavyRainActive = false;
        heavyRainLoop.setActive(false);
        boatMotorLoop.setActive(false);
        moraleBoostLoop.setActive(false);
        lightningFlashAlpha = 0f;
    }

    public void stopLevelAmbience() {
        lightRainLoop.setActive(false);
        heavyRainActive = false;
        heavyRainLoop.setActive(false);
        boatMotorLoop.setActive(false);
        moraleBoostLoop.setActive(false);
        lightningFlashAlpha = 0f;
    }

    public void setFlashFloodActive(boolean active) {
        if (active && !heavyRainActive) {
            heavyRainActive = true;
            playSound(flashFloodAlertSfx);
            heavyRainLoop.setActive(true);
            nextThunderTimer = MathUtils.random(10f, 30f);
        } else if (!active && heavyRainActive) {
            heavyRainActive = false;
            heavyRainLoop.setActive(false);
        }
    }

    public float getLightningFlashAlpha() {
        return lightningFlashAlpha;
    }

    // ================= BOAT & MORALE BOOST LOOPS =================

    public void setBoatMotorActive(boolean drivingBoat) {
        boatMotorLoop.setActive(drivingBoat);
    }

    public void triggerMoraleBoostStart() {
        playSound(moraleBoostStartSfx);
        moraleBoostLoop.setTargetLevel(1f);
    }

    // Call each frame while in a level with moraleBoost.isActive() and moraleBoost.getRemaining()
    public void syncMoraleBoostLoop(boolean active, float remainingSeconds) {
        if (!active || remainingSeconds <= 0f) {
            moraleBoostLoop.setTargetLevel(0f);
            return;
        }
        if (remainingSeconds <= moraleBoostFadeOutWindow) {
            moraleBoostLoop.setTargetLevel(remainingSeconds / moraleBoostFadeOutWindow);
        } else {
            moraleBoostLoop.setTargetLevel(1f);
        }
    }

    // ================= ACTION ONE SHOT SFX =================

    public void playBarrier() { playRandom(barrierSfx); }
    public void playBoatFull() { playRandom(boatFullSfx); }
    public void playDamage() { playRandom(damageSfx); }
    public void playRepair() { playRandom(repairSfx); }
    public void playVolunteers() { playRandom(volunteerSfx); }

    public void playCivilianRescue(CivilianVoice voice) {
        playSound(rescueSfx);
        if (voice == CivilianVoice.FEMALE) {
            playRandom(femaleRescueSfx);
        } else if (voice == CivilianVoice.OLD) {
            playRandom(oldRescueSfx);
        } else {
            playRandom(maleRescueSfx);
        }
    }

    // ================= INTERNAL HELPERS =================

    private void loadGroup(Array<Sound> target, String... paths) {
        for (String path : paths) {
            Sound s = loadSound(path);
            if (s != null) target.add(s);
        }
    }

    private Sound loadSound(String path) {
        if (!Gdx.files.internal(path).exists()) {
            Gdx.app.error("AudioManager", "Missing SFX file: " + path);
            return null;
        }
        return Gdx.audio.newSound(Gdx.files.internal(path));
    }

    private Music loadStream(String path) {
        if (!Gdx.files.internal(path).exists()) {
            Gdx.app.error("AudioManager", "Missing loop file: " + path);
            return null;
        }
        return Gdx.audio.newMusic(Gdx.files.internal(path));
    }

    private Music getOrLoadMusic(String path) {
        Music cached = musicTracks.get(path);
        if (cached != null) return cached;
        if (!Gdx.files.internal(path).exists()) {
            Gdx.app.error("AudioManager", "Missing music file (convert .m4a to .ogg): " + path);
            return null;
        }
        Music loaded = Gdx.audio.newMusic(Gdx.files.internal(path));
        musicTracks.put(path, loaded);
        return loaded;
    }

    private void playSound(Sound sound) {
        if (sound != null && sfxVolume > 0f) {
            sound.play(sfxVolume);
        }
    }

    private void playRandom(Array<Sound> group) {
        if (group.size == 0 || sfxVolume <= 0f) return;
        Sound pick = group.get(MathUtils.random(group.size - 1));
        pick.play(sfxVolume);
    }

    @Override
    public void dispose() {
        stopMusic();
        for (Music m : musicTracks.values()) m.dispose();
        musicTracks.clear();

        disposeGroup(barrierSfx);
        disposeGroup(boatFullSfx);
        disposeGroup(damageSfx);
        disposeGroup(femaleRescueSfx);
        disposeGroup(maleRescueSfx);
        disposeGroup(oldRescueSfx);
        disposeGroup(repairSfx);
        disposeGroup(volunteerSfx);
        disposeGroup(thunderSfx);

        if (rescueSfx != null) rescueSfx.dispose();
        if (flashFloodAlertSfx != null) flashFloodAlertSfx.dispose();
        if (moraleBoostStartSfx != null) moraleBoostStartSfx.dispose();

        lightRainLoop.dispose();
        heavyRainLoop.dispose();
        boatMotorLoop.dispose();
        moraleBoostLoop.dispose();
    }

    private void disposeGroup(Array<Sound> group) {
        for (int i = 0; i < group.size; i++) {
            group.get(i).dispose();
        }
        group.clear();
    }
}