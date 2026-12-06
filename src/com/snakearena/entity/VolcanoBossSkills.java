package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.MeteorManager;
import java.awt.Color;

/**
 * Kỹ năng đặc trưng hệ Núi Lửa / Hư Không của Boss cuối VOID_DRAGON:
 * Triệu hồi mưa thiên thạch tạo thế gọng kìm quanh mục tiêu.
 */
public final class VolcanoBossSkills {
    private static final Color COLOR_VOID_METEOR_TEXT = new Color(249, 115, 22);
    private static final Color COLOR_WING_GUST_TEXT = new Color(251, 146, 60);

    public static class State {
        public double wingGustCooldown = 0.0;
    }

    private VolcanoBossSkills() {}

    /**
     * Đòn chống áp sát Wing Gust Knockback cho VOID_DRAGON khi người chơi tiến vào < 115px.
     */
    public static boolean tryCastWingGust(Boss boss, PlayerSnake player, State state, double dt,
                                          boolean enraged, Camera camera, ParticleSystem particles,
                                          FloatingTextManager texts) {
        if (state == null) return false;
        if (state.wingGustCooldown > 0.0) {
            state.wingGustCooldown = Math.max(0.0, state.wingGustCooldown - dt);
        }
        if (boss == null || player == null || !player.isAlive() || player.isHidden()) {
            return false;
        }
        double dist = Math.hypot(player.getX() - boss.getX(), player.getY() - boss.getY());
        if (state.wingGustCooldown <= 0.0 && dist < 115.0) {
            state.wingGustCooldown = enraged ? 3.5 : 4.8;
            double pushAngle = Math.atan2(player.getY() - boss.getY(), player.getX() - boss.getX());
            player.knockback(Math.cos(pushAngle) * 140.0, Math.sin(pushAngle) * 140.0);
            if (player.takeDamageAt(22, boss.getX(), boss.getY(), camera)) {
                if (texts != null) {
                    texts.spawn(player.getX(), player.getY() - 34,
                            "CUỒNG PHONG THẦN LONG (-22 HP)!", COLOR_WING_GUST_TEXT, 1.6, 15);
                }
            }
            if (particles != null) particles.spawnShockwaveRing(boss.getX(), boss.getY());
            if (camera != null) camera.shake(10.0);
            SoundManager.playDash();
            return true;
        }
        return false;
    }

    public static void castMeteorRain(Boss boss, PlayerSnake player, MeteorManager meteorManager,
                                      boolean enraged, Camera camera, ParticleSystem particles,
                                      FloatingTextManager texts) {
        if (boss == null || player == null) return;

        if (meteorManager != null) {
            int count = enraged
                    ? Config.CreatureBalance.VOID_METEOR_COUNT_ENRAGED
                    : Config.CreatureBalance.VOID_METEOR_COUNT_NORMAL;

            // Thiên thạch thứ nhất đón đầu hướng di chuyển của người chơi
            double leadX = player.getX() + Math.cos(player.getAngle()) * 70.0;
            double leadY = player.getY() + Math.sin(player.getAngle()) * 70.0;
            meteorManager.spawnMeteorAt(leadX, leadY);

            // Các thiên thạch còn lại bố trí vòng quanh để tạo khe né hợp lý
            int ringCount = Math.max(0, count - 1);
            double baseAngle = Math.random() * Math.PI * 2.0;
            double spread = Config.CreatureBalance.VOID_METEOR_SPREAD_RADIUS;
            for (int i = 0; i < ringCount; i++) {
                double ang = baseAngle + i * (Math.PI * 2.0 / Math.max(1, ringCount));
                double tx = player.getX() + Math.cos(ang) * spread;
                double ty = player.getY() + Math.sin(ang) * spread;
                meteorManager.spawnMeteorAt(tx, ty);
            }
        }

        if (particles != null) {
            particles.spawnEvolutionAura(boss.getX(), boss.getY(), COLOR_VOID_METEOR_TEXT);
        }
        if (texts != null) {
            texts.spawn(boss.getX(), boss.getY() - 82,
                    "THẦN LONG TRIỆU HỒI THIÊN THẠCH!", COLOR_VOID_METEOR_TEXT, 1.6, 16);
        }
        if (camera != null) {
            camera.shake(10.0);
        }
        SoundManager.playEagle();
    }
}
