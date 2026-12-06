package com.snakearena.world;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.Snake;
import com.snakearena.entity.SnakeSegment;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.stage.Stage;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Quản lý chu kỳ rơi thiên thạch trên bản đồ Núi Lửa (VolcanoStage):
 * 1. WARNING (~1.3s): vòng cảnh báo đỏ-cam thu nhỏ + bóng thiên thạch lớn dần tại tâm.
 * 2. FALLING (~0.28s): thiên thạch lao chéo xuống tâm, nổ AOE khi chạm đất.
 * 3. CRATER (~3.0s): để lại hố dung nham âm ỉ tàn lửa rồi mờ dần.
 */
public class MeteorManager {
    private static final Color METEOR_HIT_COLOR = new Color(249, 115, 22);

    public static class Meteor {
        public enum Phase {
            WARNING,
            FALLING,
            CRATER
        }

        private final double targetX;
        private final double targetY;
        private double x;
        private double y;
        private final double radius;
        private Phase phase = Phase.WARNING;
        private double timer = 0.0;
        private double phaseDuration = Config.Meteor.WARNING_DURATION;
        private boolean impacted = false;
        private boolean scarabsSpawned = false;

        public Meteor(double targetX, double targetY, double radius) {
            this.targetX = targetX;
            this.targetY = targetY;
            this.x = targetX + Config.Meteor.FALL_OFFSET_X;
            this.y = targetY + Config.Meteor.FALL_OFFSET_Y;
            this.radius = radius;
        }

        public Phase getPhase() { return phase; }
        public double getTargetX() { return targetX; }
        public double getTargetY() { return targetY; }
        public double getX() { return x; }
        public double getY() { return y; }
        public double getRadius() { return radius; }
        public boolean isImpacted() { return impacted; }
        public boolean isScarabsSpawned() { return scarabsSpawned; }
        public void setScarabsSpawned(boolean scarabsSpawned) { this.scarabsSpawned = scarabsSpawned; }

        public double getProgress() {
            if (phaseDuration <= 0.0) return 1.0;
            return Math.max(0.0, Math.min(1.0, timer / phaseDuration));
        }

        public float getCraterAlpha() {
            if (phase != Phase.CRATER) return 0.0f;
            double p = getProgress();
            if (p < 0.55) return 1.0f;
            return (float) Math.max(0.0, 1.0 - (p - 0.55) / 0.45);
        }
    }

    private final List<Meteor> meteors = new ArrayList<>();
    private double spawnTimer = 2.0;
    private double warningTextCooldown = 0.0;

    public void update(double dt, Stage stage, PlayerSnake player, List<? extends Snake> snakes,
                       Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        if (stage == null || !stage.hasMeteors()) {
            return;
        }

        if (warningTextCooldown > 0.0) {
            warningTextCooldown = Math.max(0.0, warningTextCooldown - dt);
        }

        if (player != null && player.isAlive()) {
            spawnTimer -= dt;
            if (spawnTimer <= 0.0) {
                spawnTimer = Config.Meteor.SPAWN_INTERVAL_MIN
                        + Math.random() * (Config.Meteor.SPAWN_INTERVAL_MAX - Config.Meteor.SPAWN_INTERVAL_MIN);
                if (meteors.size() < Config.Meteor.MAX_ACTIVE_METEORS) {
                    double angle = Math.random() * Math.PI * 2.0;
                    double dist = Config.Meteor.SPAWN_MIN_RADIUS
                            + Math.random() * (Config.Meteor.SPAWN_MAX_RADIUS - Config.Meteor.SPAWN_MIN_RADIUS);
                    double tx = player.getX() + Math.cos(angle) * dist;
                    double ty = player.getY() + Math.sin(angle) * dist;
                    spawnMeteorAt(tx, ty);

                    if (texts != null && warningTextCooldown <= 0.0) {
                        texts.spawn(player.getX(), player.getY() - 48,
                                stage.getAerialWarning(), stage.getAerialWarningColor(), 2.2, 15);
                        warningTextCooldown = 5.0;
                    }
                }
            }
        }

        for (Iterator<Meteor> it = meteors.iterator(); it.hasNext(); ) {
            Meteor m = it.next();
            m.timer += dt;

            switch (m.phase) {
                case WARNING -> {
                    if (m.timer >= m.phaseDuration) {
                        m.phase = Meteor.Phase.FALLING;
                        m.timer = 0.0;
                        m.phaseDuration = Config.Meteor.FALL_DURATION;
                        m.x = m.targetX + Config.Meteor.FALL_OFFSET_X;
                        m.y = m.targetY + Config.Meteor.FALL_OFFSET_Y;
                    }
                }
                case FALLING -> {
                    double p = m.getProgress();
                    double accelP = p * p; // Gia tốc rơi xuống ngày càng nhanh
                    m.x = m.targetX + Config.Meteor.FALL_OFFSET_X * (1.0 - accelP);
                    m.y = m.targetY + Config.Meteor.FALL_OFFSET_Y * (1.0 - accelP);

                    if (particles != null && Math.random() < 0.45) {
                        particles.spawnMeteorEmber(m.x, m.y);
                    }

                    if (m.timer >= m.phaseDuration) {
                        triggerImpact(m, snakes, camera, particles, texts);
                        m.phase = Meteor.Phase.CRATER;
                        m.timer = 0.0;
                        m.phaseDuration = Config.Meteor.CRATER_DURATION;
                    }
                }
                case CRATER -> {
                    if (particles != null && m.getProgress() < 0.75 && Math.random() < 0.14) {
                        particles.spawnMeteorEmber(
                                m.targetX + (Math.random() - 0.5) * 44.0,
                                m.targetY + (Math.random() - 0.5) * 26.0);
                    }
                    if (m.timer >= m.phaseDuration) {
                        it.remove();
                    }
                }
            }
        }
    }

    private void triggerImpact(Meteor m, List<? extends Snake> snakes, Camera camera,
                               ParticleSystem particles, FloatingTextManager texts) {
        if (m.impacted) return;
        m.impacted = true;
        m.x = m.targetX;
        m.y = m.targetY;

        if (particles != null) {
            particles.spawnMeteorExplosion(m.targetX, m.targetY);
        }

        if (camera != null && camera.isVisible(m.targetX, m.targetY, 320.0)) {
            camera.shake(Config.Meteor.CAMERA_SHAKE);
        }

        SoundManager.playMeteorExplosion();

        if (snakes == null) return;
        for (int i = 0; i < snakes.size(); i++) {
            Snake snake = snakes.get(i);
            if (snake == null || !snake.isAlive()) continue;

            double minDist = Math.hypot(snake.getX() - m.targetX, snake.getY() - m.targetY);
            List<SnakeSegment> segs = snake.getSegments();
            if (segs != null) {
                for (int s = 0; s < segs.size(); s++) {
                    SnakeSegment seg = segs.get(s);
                    double d = Math.hypot(seg.x - m.targetX, seg.y - m.targetY);
                    if (d < minDist) {
                        minDist = d;
                    }
                }
            }

            if (minDist <= m.radius) {
                if (snake.takeDamageAt(Config.Meteor.DAMAGE, m.targetX, m.targetY, camera) && snake.isPlayer() && texts != null) {
                    texts.spawn(snake.getX(), snake.getY() - 36,
                            "☄ THIÊN THẠCH NỔ (-" + Config.Meteor.DAMAGE + " HP)!",
                            METEOR_HIT_COLOR, 2.0, 16);
                }
            }
        }
    }

    public Meteor spawnMeteorAt(double targetX, double targetY) {
        Meteor m = new Meteor(targetX, targetY, Config.Meteor.EXPLOSION_RADIUS);
        meteors.add(m);
        return m;
    }

    public List<Meteor> getMeteors() {
        return meteors;
    }

    public void clear() {
        meteors.clear();
        spawnTimer = 2.0;
        warningTextCooldown = 0.0;
    }
}
