package com.snakearena.core;

import com.snakearena.entity.Snake;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import java.awt.Color;

/**
 * Xử lý các mối nguy môi trường (dung nham, ...) tách khỏi GamePanel theo luật Vùng Đỏ.
 */
public final class EnvironmentHazards {

    private static final Color LAVA_TEXT_COLOR = new Color(249, 115, 22);

    private EnvironmentHazards() {}

    /**
     * Xử lý sát thương theo thời gian (DoT) khi đầu rắn đi vào vũng dung nham ở Map 3 (VolcanoStage).
     * Dùng takeEnvironmentalDamage() để không kích hoạt miễn nhiễm 1.2s.
     */
    public static void applyLavaHazard(
            Snake snake, double dt, boolean isPlayer,
            ChunkManager world, ParticleSystem particles, FloatingTextManager texts) {
        if (snake == null || !snake.isAlive() || world == null) return;
        if (world.isOnLava(snake.getX(), snake.getY())) {
            snake.triggerBurnFlash();
            double acc = snake.getLavaTickTimer() + dt;
            if (acc >= Config.Terrain.LAVA_TICK_INTERVAL) {
                acc -= Config.Terrain.LAVA_TICK_INTERVAL;
                if (snake.takeEnvironmentalDamage(Config.Terrain.LAVA_DAMAGE)) {
                    if (particles != null) {
                        particles.spawnTrapSparks(snake.getX(), snake.getY());
                    }
                    if (isPlayer && texts != null) {
                        texts.spawn(snake.getX(), snake.getY() - 32,
                                "🔥 BỎNG DUNG NHAM (-" + Config.Terrain.LAVA_DAMAGE + " HP)!",
                                LAVA_TEXT_COLOR, 1.4, 15);
                    }
                }
            }
            snake.setLavaTickTimer(acc);
        } else {
            snake.setLavaTickTimer(0.0);
        }
    }

    /**
     * Tìm tọa độ sinh vật an toàn (không va chạm vật cản cứng và không nằm trên dung nham).
     */
    public static double[] findSafeSpawnPoint(
            ChunkManager world, double anchorX, double anchorY,
            double minDist, double maxDist, double radius) {
        double fallbackX = anchorX + minDist;
        double fallbackY = anchorY;
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = Math.random() * Math.PI * 2.0;
            double dist = minDist + Math.random() * Math.max(0.0, maxDist - minDist);
            double cx = anchorX + Math.cos(angle) * dist;
            double cy = anchorY + Math.sin(angle) * dist;
            if (attempt == 0) {
                fallbackX = cx;
                fallbackY = cy;
            }
            int chunkX = (int) Math.floor(cx / Config.World.CHUNK_SIZE);
            int chunkY = (int) Math.floor(cy / Config.World.CHUNK_SIZE);
            world.getOrCreateChunk(chunkX, chunkY);
            if (world.isSafeGround(cx, cy, radius)) {
                return new double[]{ cx, cy };
            }
        }
        return new double[]{ fallbackX, fallbackY };
    }
}
