package com.aramirezochoa.nyamnyam.screen.game.status;

import com.badlogic.gdx.utils.Array;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.ScreenManager;
import com.aramirezochoa.nyamnyam.screen.game.GameState;

/**
 * Created by boheme on 14/01/15.
 */
public class GameStatus {

    private volatile GameState gameState = GameState.IN_GAME;
    private final int level;
    private volatile int lives = 3;
    private final int score;

    private final Array<GameStatusListener> listeners = new Array<GameStatusListener>(2);

    // These values are persisted for the store and character profiles.
    private int movementBoost, fireLapseBoost, fireDistanceBoost, fireVelocityBoost;

    public GameStatus(int level, int lives, int score) {
        this.level = level;
        this.lives = lives;
        this.score = score;
    }

    public synchronized int getLives() {
        return lives;
    }

    public synchronized int getScore() {
        return score;
    }

    public synchronized void increaseLive() {
        lives++;
        ScreenManager.INSTANCE.getCurrentScreen().getMediaManager().playSound(MediaManager.SOUND_LIVE);
    }

    public void addListener(GameStatusListener listener) {
        listeners.add(listener);
    }

    public void removeListener(GameStatusListener listener) {
        listeners.removeValue(listener, true);
    }

    public synchronized GameState getGameState() {
        return gameState;
    }

    public synchronized void setGameState(GameState gameState) {
        this.gameState = gameState;
        for (GameStatusListener listener : listeners) {
            listener.notifyState(gameState);
        }
    }

    public boolean isPaused() {
        return gameState.isPaused();
    }

    public int getLevel() {
        return level;
    }
    public void enableMovementBoost() {
        setMovementBoost(Constant.MAIN_AVATAR_BOOST_LIVES);
    }

    public void setMovementBoost(int movementBoost) {
        this.movementBoost = movementBoost;
    }

    public void enableFireLapseBoost() {
        setFireLapseBoost(Constant.MAIN_AVATAR_BOOST_LIVES);
    }

    public void setFireLapseBoost(int fireLapseBoost) {
        this.fireLapseBoost = fireLapseBoost;
    }

    public void enableFireDistanceBoost() {
        setFireDistanceBoost(Constant.MAIN_AVATAR_BOOST_LIVES);
    }

    public void setFireDistanceBoost(int fireDistanceBoost) {
        this.fireDistanceBoost = fireDistanceBoost;
    }

    public void enableFireVelocityBoost() {
        setFireVelocityBoost(Constant.MAIN_AVATAR_BOOST_LIVES);
    }

    public void setFireVelocityBoost(int fireVelocityBoost) {
        this.fireVelocityBoost = fireVelocityBoost;
    }

    public int getMovementBoost() {
        return movementBoost;
    }

    public int getFireDistanceBoost() {
        return fireDistanceBoost;
    }

    public int getFireLapseBoost() {
        return fireLapseBoost;
    }

    public int getFireVelocityBoost() {
        return fireVelocityBoost;
    }
}
