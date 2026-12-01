
package com.snakearena.core;

import com.snakearena.entity.Snake;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;

import java.awt.Color;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Xu ly cac moi nguy moi truong (dung nham, ...)
 * tach khoi GamePanel theo luat Vung Do.
 */
public final class EnvironmentHazards {

    private static final Color LAVA_TEXT_COLOR =
            new Color(249, 115, 22);

    // Thoi gian cho giua hai lan phat am thanh dung nham.
    private static final double LAVA_SOUND_COOLDOWN = 2.0;

    // Luu thoi gian cho rieng cua tung con ran.
    private static final Map<Snake, Double> lavaSoundCooldowns =
            new WeakHashMap<>();

    private EnvironmentHazards() {}

    /**
     * Xu ly sat thuong theo thoi gian khi dau ran
     * di vao vung dung nham o Map 3.
     */
    public static void applyLavaHazard(
            Snake snake, double dt, boolean isPlayer,
            ChunkManager world,
            ParticleSystem particles,
            FloatingTextManager texts) {

        if (snake == null) return;

        if (!snake.isAlive()) {
            lavaSoundCooldowns.remove(snake);
            return;
        }

        if (world == null) return;

        if (world.isOnLava(snake.getX(), snake.getY())) {

            snake.triggerBurnFlash();

            // Phat am thanh cho nguoi choi, khong phat cho AI.
            if (isPlayer) {
                double cooldown =
                        lavaSoundCooldowns.getOrDefault(snake, 0.0);

                if (cooldown <= 0.0) {
                    SoundManager.playLava();

                    lavaSoundCooldowns.put(
                            snake, LAVA_SOUND_COOLDOWN);
                } else {
                    lavaSoundCooldowns.put(
                            snake, Math.max(0.0, cooldown - dt));
                }
            }

            // Xu ly sat thuong dung nham nhu cu.
            double acc = snake.getLavaTickTimer() + dt;

            if (acc >= Config.Terrain.LAVA_TICK_INTERVAL) {
                acc -= Config.Terrain.LAVA_TICK_INTERVAL;

                if (snake.takeEnvironmentalDamage(
                        Config.Terrain.LAVA_DAMAGE)) {

                    if (particles != null) {
                        particles.spawnTrapSparks(
                                snake.getX(), snake.getY());
                    }

                    if (isPlayer && texts != null) {
                        texts.spawn(
                                snake.getX(),
                                snake.getY() - 32,
                                "🔥 BỎNG DUNG NHAM (-"
                                        + Config.Terrain.LAVA_DAMAGE
                                        + " HP)!",
                                LAVA_TEXT_COLOR,
                                1.4,
                                15);
                    }
                }
            }

            snake.setLavaTickTimer(acc);

        } else {

            // Roi khoi dung nham: reset bo dem sat thuong va am thanh.
            snake.setLavaTickTimer(0.0);
            lavaSoundCooldowns.remove(snake);
        }
    }

    /**
     * Tim toa do sinh vat an toan.
     */
    public static double[] findSafeSpawnPoint(
            ChunkManager world,
            double anchorX,
            double anchorY,
            double minDist,
            double maxDist,
            double radius) {

        double fallbackX = anchorX + minDist;
        double fallbackY = anchorY;

        for (int attempt = 0; attempt < 16; attempt++) {

            double angle = Math.random() * Math.PI * 2.0;

            double dist = minDist
                    + Math.random()
                    * Math.max(0.0, maxDist - minDist);

            double cx = anchorX + Math.cos(angle) * dist;
            double cy = anchorY + Math.sin(angle) * dist;

            if (attempt == 0) {
                fallbackX = cx;
                fallbackY = cy;
            }

            int chunkX = (int) Math.floor(
                    cx / Config.World.CHUNK_SIZE);

            int chunkY = (int) Math.floor(
                    cy / Config.World.CHUNK_SIZE);

            world.getOrCreateChunk(chunkX, chunkY);

            if (world.isSafeGround(cx, cy, radius)) {
                return new double[]{cx, cy};
            }
        }

        return new double[]{fallbackX, fallbackY};
    }
}
