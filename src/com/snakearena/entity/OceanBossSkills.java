package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import java.awt.Color;
import java.util.List;

/**
 * Tách logic kỹ năng báo đòn (telegraph) và bản sắc riêng cho Boss Màn 2:
 * - OCTOPUS: Tụ mực độc -> Phun mực tỏa làm chậm người chơi -> Nghỉ 2.0s hồi Mana.
 * - SWAMP_KING (Hải Long Cự Thần): Dâng sóng tụ lực -> Bắn sóng thủy triều + Lướt xoáy sóng đẩy lùi -> Nghỉ 2.0s.
 */
public final class OceanBossSkills {
    private static final Color COLOR_OCEAN_SKILL_TEXT = new Color(56, 189, 248);
    private static final Color COLOR_OCTO_SKILL_TEXT = new Color(244, 63, 94);

    public enum Phase {
        IDLE,
        WINDUP,
        SURGE
    }

    public static final class State {
        private Phase phase = Phase.IDLE;
        private double timer = 0.0;
        private double duration = 0.0;
        private double dirX = 1.0;
        private double dirY = 0.0;
        private boolean surgeHitPlayer = false;

        public void reset() {
            this.phase = Phase.IDLE;
            this.timer = 0.0;
            this.duration = 0.0;
            this.surgeHitPlayer = false;
        }

        public Phase getPhase() { return phase; }
        public boolean isWindup() { return phase == Phase.WINDUP; }
        public boolean isSurging() { return phase == Phase.SURGE; }
        public double getWindupProgress() {
            if (phase != Phase.WINDUP || duration <= 1e-6) return 0.0;
            return Math.max(0.0, Math.min(1.0, timer / duration));
        }
    }

    private OceanBossSkills() {}

    public static void updateOctopus(Boss boss, State st, double dt, PlayerSnake player, ChunkManager world,
                                     List<PoisonBolt> projectiles, Camera camera, ParticleSystem particles,
                                     FloatingTextManager texts, boolean enraged) {
        if (player == null) return;
        double distToPlayer = Math.hypot(player.getX() - boss.getX(), player.getY() - boss.getY());

        if (st.phase == Phase.WINDUP) {
            if (player.isHidden()) {
                st.reset();
                boss.setCharging(false);
                return;
            }
            boss.setCharging(false);
            st.timer += dt;
            double prog = st.getWindupProgress();
            if (prog < 0.70) {
                double aim = Math.atan2(player.getY() - boss.getY(), player.getX() - boss.getX());
                boss.setAngle(aim);
                st.dirX = Math.cos(aim);
                st.dirY = Math.sin(aim);
            }

            if (st.timer >= st.duration) {
                boss.consumeMana(Config.BossConfig.OCTOPUS_INK_MANA_COST);
                boss.setSkillCooldown(Config.BossConfig.OCTOPUS_SKILL_COOLDOWN);
                double shootAngle = Math.atan2(st.dirY, st.dirX);
                if (projectiles != null) {
                    int bolts = enraged ? 5 : 3;
                    for (int i = 0; i < bolts; i++) {
                        double offset = (i - (bolts - 1) * 0.5) * 0.28;
                        projectiles.add(new PoisonBolt(
                                boss.getX() + Math.cos(shootAngle) * 28.0,
                                boss.getY() + Math.sin(shootAngle) * 28.0,
                                shootAngle + offset, 310.0, true,
                                Config.BossConfig.OCTOPUS_INK_DAMAGE, 3, 1.25,
                                Config.CreatureBalance.OCTOPUS_INK_SLOW_DURATION));
                    }
                }
                if (particles != null) {
                    particles.spawnPoisonSplash(boss.getX(), boss.getY());
                    particles.spawnWaterBubble(boss.getX(), boss.getY());
                }
                if (texts != null) {
                    texts.spawn(boss.getX(), boss.getY() - 42, "BẠCH TUỘC PHUN MỰC ĐỘC!", COLOR_OCTO_SKILL_TEXT, 1.5, 16);
                }
                SoundManager.playVenomSpit();
                st.reset();
                boss.enterRecoveryState();
            }
            return;
        }

        if (player.isHidden()) {
            boss.setCharging(false);
            if (Math.random() < 0.02) {
                boss.setAngle(boss.getAngle() + (Math.random() - 0.5) * 1.5);
            }
            double spd = Config.BossConfig.OCTOPUS_SPEED * 0.6;
            boss.moveWithCollisionPublic(world, Math.cos(boss.getAngle()) * spd * dt,
                    Math.sin(boss.getAngle()) * spd * dt, 26.0);
            return;
        }

        if (distToPlayer < 520.0) {
            double aim = Math.atan2(player.getY() - boss.getY(), player.getX() - boss.getX());
            boss.setAngle(aim);

            if (distToPlayer > 110.0 && distToPlayer < 360.0
                    && boss.getSkillCooldown() <= 0.0
                    && boss.getMana() >= Config.BossConfig.OCTOPUS_INK_MANA_COST) {
                st.phase = Phase.WINDUP;
                st.timer = 0.0;
                st.duration = Config.CreatureBalance.OCTOPUS_WINDUP_TIME;
                st.dirX = Math.cos(aim);
                st.dirY = Math.sin(aim);
                boss.setCharging(false);
                if (texts != null) {
                    texts.spawn(boss.getX(), boss.getY() - 46, "BẠCH TUỘC TỤ MỰC ĐỘC!", COLOR_OCTO_SKILL_TEXT, 0.9, 14);
                }
                return;
            }

            boolean charging = distToPlayer < 260.0;
            boss.setCharging(charging);
            double spd = charging
                    ? (enraged ? Config.BossConfig.OCTOPUS_SPEED * 1.45 : Config.BossConfig.OCTOPUS_SPEED * 1.2)
                    : Config.BossConfig.OCTOPUS_SPEED;
            boss.moveWithCollisionPublic(world, Math.cos(aim) * spd * dt, Math.sin(aim) * spd * dt, 26.0);

            if (distToPlayer < 48.0 && boss.getAttackCooldown() <= 0.0) {
                if (player.takeDamageAt(Config.BossConfig.OCTOPUS_DAMAGE, boss.getX(), boss.getY(), camera)) {
                    boss.setAttackCooldown(1.6);
                    boss.consumeMana(20.0);
                    if (texts != null) {
                        texts.spawn(player.getX(), player.getY() - 36,
                                "BẠCH TUỘC QUẤT XÚC TU (-" + Config.BossConfig.OCTOPUS_DAMAGE + " HP)!",
                                COLOR_OCTO_SKILL_TEXT, 2.2, 17);
                    }
                    if (particles != null) {
                        particles.spawnPoisonSplash(boss.getX(), boss.getY());
                        particles.spawnWaterBubble(boss.getX(), boss.getY());
                    }
                    SoundManager.playHit();
                    if (camera != null) camera.shake(14.0);
                    boss.enterRecoveryState();
                }
            }
        }
    }

    public static void updateSwampKing(Boss boss, State st, double dt, PlayerSnake player, ChunkManager world,
                                       List<PoisonBolt> projectiles, Camera camera, ParticleSystem particles,
                                       FloatingTextManager texts, boolean enraged) {
        if (player == null) return;
        double distToPlayer = Math.hypot(player.getX() - boss.getX(), player.getY() - boss.getY());

        if (st.phase == Phase.WINDUP) {
            if (player.isHidden()) {
                st.reset();
                boss.setCharging(false);
                return;
            }
            boss.setCharging(false);
            st.timer += dt;
            double prog = st.getWindupProgress();
            if (prog < 0.70) {
                double aim = Math.atan2(player.getY() - boss.getY(), player.getX() - boss.getX());
                boss.setAngle(aim);
                st.dirX = Math.cos(aim);
                st.dirY = Math.sin(aim);
            }

            if (st.timer >= st.duration) {
                boss.consumeMana(Config.BossConfig.SWAMP_KING_WAVE_MANA_COST);
                boss.setSkillCooldown(Config.BossConfig.SWAMP_KING_SKILL_COOLDOWN);
                double shootAngle = Math.atan2(st.dirY, st.dirX);
                if (projectiles != null) {
                    int count = enraged ? 4 : 3;
                    for (int i = 0; i < count; i++) {
                        double offset = (i - (count - 1) * 0.5) * 0.24;
                        projectiles.add(new PoisonBolt(
                                boss.getX() + Math.cos(shootAngle) * 30.0,
                                boss.getY() + Math.sin(shootAngle) * 30.0,
                                shootAngle + offset, 330.0, true,
                                Config.BossConfig.SWAMP_KING_WAVE_DAMAGE, 4, 1.25));
                    }
                }
                if (particles != null) particles.spawnWaterBubble(boss.getX(), boss.getY());
                if (texts != null) {
                    texts.spawn(boss.getX(), boss.getY() - 42, "HẢI LONG SÓNG TRIỀU!", COLOR_OCEAN_SKILL_TEXT, 1.5, 16);
                }
                SoundManager.playVenomSpit();

                st.phase = Phase.SURGE;
                st.timer = 0.0;
                st.duration = Config.CreatureBalance.SWAMP_KING_SURGE_TIME;
                st.surgeHitPlayer = false;
                boss.setCharging(true);
                SoundManager.playDash();
            }
            return;
        }

        if (st.phase == Phase.SURGE) {
            st.timer += dt;
            boss.setCharging(true);
            double surgeSpd = Config.CreatureBalance.SWAMP_KING_SURGE_SPEED * (enraged ? 1.15 : 1.0);
            boolean moved = boss.moveWithCollisionPublic(world, st.dirX * surgeSpd * dt, st.dirY * surgeSpd * dt, 26.0);
            if (particles != null && Math.random() < 0.45) {
                particles.spawnWaterBubble(boss.getX(), boss.getY());
            }

            if (!player.isHidden() && !st.surgeHitPlayer && distToPlayer < 52.0) {
                st.surgeHitPlayer = true;
                if (player.takeDamageAt(Config.BossConfig.SWAMP_KING_WAVE_DAMAGE, boss.getX(), boss.getY(), camera)) {
                    double pushAng = Math.atan2(player.getY() - boss.getY(), player.getX() - boss.getX());
                    double push = Config.CreatureBalance.SWAMP_KING_SURGE_KNOCKBACK;
                    player.knockback(Math.cos(pushAng) * push, Math.sin(pushAng) * push);
                    if (texts != null) {
                        texts.spawn(player.getX(), player.getY() - 36,
                                "HẢI LONG LƯỚT SÓNG (-" + Config.BossConfig.SWAMP_KING_WAVE_DAMAGE + " HP)!",
                                COLOR_OCEAN_SKILL_TEXT, 1.8, 16);
                    }
                    SoundManager.playHit();
                    if (camera != null) camera.shake(14.0);
                }
            }

            if (!moved || st.timer >= st.duration) {
                st.reset();
                boss.setCharging(false);
                boss.enterRecoveryState();
            }
            return;
        }

        if (player.isHidden()) {
            boss.setCharging(false);
            if (Math.random() < 0.02) {
                boss.setAngle(boss.getAngle() + (Math.random() - 0.5) * 1.5);
            }
            double spd = Config.BossConfig.SWAMP_KING_SPEED * 0.6;
            boss.moveWithCollisionPublic(world, Math.cos(boss.getAngle()) * spd * dt,
                    Math.sin(boss.getAngle()) * spd * dt, 26.0);
            return;
        }

        if (distToPlayer < 480.0) {
            double aim = Math.atan2(player.getY() - boss.getY(), player.getX() - boss.getX());
            boss.setAngle(aim);

            if (distToPlayer > 115.0 && distToPlayer < 380.0
                    && boss.getSkillCooldown() <= 0.0
                    && boss.getMana() >= Config.BossConfig.SWAMP_KING_WAVE_MANA_COST) {
                st.phase = Phase.WINDUP;
                st.timer = 0.0;
                st.duration = Config.CreatureBalance.SWAMP_KING_WINDUP_TIME;
                st.dirX = Math.cos(aim);
                st.dirY = Math.sin(aim);
                boss.setCharging(false);
                if (texts != null) {
                    texts.spawn(boss.getX(), boss.getY() - 46, "HẢI LONG DÂNG SÓNG!", COLOR_OCEAN_SKILL_TEXT, 0.9, 14);
                }
                return;
            }

            boolean charging = distToPlayer < 280.0;
            boss.setCharging(charging);
            double spd = charging
                    ? (enraged ? Config.BossConfig.SWAMP_KING_SPEED * 1.4 : Config.BossConfig.SWAMP_KING_SPEED * 1.15)
                    : Config.BossConfig.SWAMP_KING_SPEED;
            boss.moveWithCollisionPublic(world, Math.cos(aim) * spd * dt, Math.sin(aim) * spd * dt, 26.0);

            if (distToPlayer < 46.0 && boss.getAttackCooldown() <= 0.0) {
                if (player.takeDamageAt(Config.BossConfig.SWAMP_KING_DAMAGE, boss.getX(), boss.getY(), camera)) {
                    boss.setAttackCooldown(1.6);
                    boss.consumeMana(20.0);
                    if (texts != null) {
                        texts.spawn(player.getX(), player.getY() - 36,
                                "HẢI LONG QUÉT SÓNG (-" + Config.BossConfig.SWAMP_KING_DAMAGE + " HP)!",
                                COLOR_OCEAN_SKILL_TEXT, 2.2, 17);
                    }
                    if (particles != null) {
                        particles.spawnWaterBubble(boss.getX(), boss.getY());
                        particles.spawnTrapSparks(boss.getX(), boss.getY());
                    }
                    SoundManager.playHit();
                    if (camera != null) camera.shake(16.0);
                    boss.enterRecoveryState();
                }
            }
        }
    }
}
