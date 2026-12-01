package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import java.awt.Color;
import java.util.List;

/**
 * Bộ kỹ năng chuyên biệt của Boss cuối Hư Không Thần Long (VOID_DRAGON):
 * 1. Fire Breath Cone (telegraph 1.0s -> phun lửa hình nón + thiêu đốt 5 HP/s x 3s)
 * 2. Meteor AoE (telegraph 1.5s -> thiên thạch rơi nổ diện rộng 110px)
 * 3. Wing Gust Knockback (đẩy lùi mạnh khi người chơi áp sát)
 */
public class VoidDragonSkills {
    private enum SkillState { IDLE, BREATH_TELEGRAPH, METEOR_TELEGRAPH }

    private SkillState state = SkillState.IDLE;
    private double stateTimer = 0.0;
    private double cooldown = 2.0;
    private double wingCooldown = 0.0;
    private int cycle = 0;
    private double lockAngle = 0.0;
    private double meteorX = 0.0;
    private double meteorY = 0.0;

    public boolean isBusy() {
        return state != SkillState.IDLE;
    }

    public void update(double dt, double bossX, double bossY, double bossAngle, boolean enraged,
                       PlayerSnake player, List<PoisonBolt> projectiles,
                       Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        if (player == null || !player.isAlive() || player.isHidden()) {
            state = SkillState.IDLE;
            stateTimer = 0.0;
            return;
        }

        if (cooldown > 0) cooldown -= dt;
        if (wingCooldown > 0) wingCooldown -= dt;

        double dist = Math.hypot(player.getX() - bossX, player.getY() - bossY);

        // Wing Gust Knockback khi người chơi áp sát < 115px
        if (state == SkillState.IDLE && wingCooldown <= 0 && dist < 115.0) {
            wingCooldown = enraged ? 3.5 : 4.8;
            double pushAngle = Math.atan2(player.getY() - bossY, player.getX() - bossX);
            player.knockback(Math.cos(pushAngle) * 140.0, Math.sin(pushAngle) * 140.0);
            if (player.takeDamage(32, camera)) {
                if (texts != null) {
                    texts.spawn(player.getX(), player.getY() - 34, "CUONG PHONG THAN LONG (-32 HP)!", new Color(251, 146, 60), 1.6, 15);
                }
            }
            if (particles != null) particles.spawnShockwaveRing(bossX, bossY);
            if (camera != null) camera.shake(10.0);
            SoundManager.playDash();
            return;
        }

        switch (state) {
            case IDLE -> {
                if (cooldown <= 0 && dist < 440.0) {
                    if (cycle % 2 == 0) {
                        state = SkillState.BREATH_TELEGRAPH;
                        stateTimer = 1.0;
                        lockAngle = Math.atan2(player.getY() - bossY, player.getX() - bossX);
                        if (texts != null) {
                            texts.spawn(bossX, bossY - 68, "⚠ THAN LONG TICH LUA (1.0s)!", new Color(249, 115, 22), 1.2, 16);
                        }
                    } else {
                        state = SkillState.METEOR_TELEGRAPH;
                        stateTimer = 1.5;
                        meteorX = player.getX();
                        meteorY = player.getY();
                        if (texts != null) {
                            texts.spawn(meteorX, meteorY - 40, "☄ THIEN THACH SAP ROI (1.5s)!", new Color(239, 68, 68), 1.5, 16);
                        }
                    }
                    cycle++;
                }
            }
            case BREATH_TELEGRAPH -> {
                stateTimer -= dt;
                if (particles != null && Math.random() < 0.45) {
                    particles.spawnTrapSparks(bossX + Math.cos(lockAngle) * 32.0, bossY + Math.sin(lockAngle) * 32.0);
                }
                if (stateTimer <= 0) {
                    state = SkillState.IDLE;
                    cooldown = enraged ? 3.2 : 4.4;
                    if (projectiles != null) {
                        int bolts = enraged ? 6 : 5;
                        for (int i = 0; i < bolts; i++) {
                            double offset = (i - (bolts - 1) * 0.5) * 0.18;
                            projectiles.add(new PoisonBolt(
                                    bossX + Math.cos(lockAngle) * 30.0,
                                    bossY + Math.sin(lockAngle) * 30.0,
                                    lockAngle + offset, 360.0, true, 35, 3, 1.1));
                        }
                    }
                    // Gây thiêu đốt nếu nằm trong vùng nón trước mặt rồng
                    double angleToPlayer = Math.atan2(player.getY() - bossY, player.getX() - bossX);
                    double diff = Math.atan2(Math.sin(angleToPlayer - lockAngle), Math.cos(angleToPlayer - lockAngle));
                    if (dist < 260.0 && Math.abs(diff) < 0.52) {
                        if (player.takeDamage(30, camera)) {
                            player.inflictPoison(3.0, 3);
                            player.triggerBurnFlash();
                            if (texts != null) {
                                texts.spawn(player.getX(), player.getY() - 34, "🔥 LUA RONG THIEU DOT (-30 + BURN)!", new Color(239, 68, 68), 1.8, 16);
                            }
                        }
                    }
                    SoundManager.playVenomSpit();
                    if (camera != null) camera.shake(10.0);
                }
            }
            case METEOR_TELEGRAPH -> {
                stateTimer -= dt;
                if (particles != null && Math.random() < 0.55) {
                    double a = Math.random() * Math.PI * 2.0;
                    particles.spawnTrapSparks(meteorX + Math.cos(a) * 95.0, meteorY + Math.sin(a) * 95.0);
                }
                if (stateTimer <= 0) {
                    state = SkillState.IDLE;
                    cooldown = enraged ? 3.4 : 4.6;
                    if (particles != null) {
                        particles.spawnShockwaveRing(meteorX, meteorY);
                        particles.spawnTrapSparks(meteorX, meteorY);
                    }
                    double dMeteor = Math.hypot(player.getX() - meteorX, player.getY() - meteorY);
                    if (dMeteor < 110.0 && player.takeDamage(55, camera)) {
                        player.inflictPoison(3.0, 3);
                        player.triggerBurnFlash();
                        if (texts != null) {
                            texts.spawn(player.getX(), player.getY() - 36, "☄ TRUNG THIEN THACH (-55 HP)!", new Color(239, 68, 68), 2.0, 17);
                        }
                    }
                    SoundManager.playHit();
                    if (camera != null) camera.shake(16.0);
                }
            }
        }
    }
}
