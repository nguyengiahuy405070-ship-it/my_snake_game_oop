package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.CurrentZone;
import java.awt.Color;

/**
 * Sứa Điện Phát Quang (Bioluminescent Electric Jellyfish - Map 2):
 * - Trôi dạt theo dòng chảy biển.
 * - Có HP (40 HP): có thể hạ bằng cách Dash, tăng tốc (Sprint) húc cắn, hoặc bắn đạn độc.
 * - Nếu chạm vào khi đang bơi chậm (không Dash/Sprint) sẽ bị giật điện nhẹ.
 */
public class Jellyfish {
    private double x;
    private double y;
    private double driftAngle;
    private double pulsePhase;
    private double shockCooldown = 0.0;
    private double biteCooldown = 0.0;
    private final int maxHealth = 40;
    private int health = maxHealth;
    private boolean alive = true;

    public Jellyfish(double x, double y) {
        this.x = x;
        this.y = y;
        this.driftAngle = Math.random() * Math.PI * 2.0;
        this.pulsePhase = Math.random() * Math.PI * 2.0;
    }

    public void update(double dt, ChunkManager world, PlayerSnake player,
                       Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        if (!alive) return;
        pulsePhase += dt * 3.4;
        if (shockCooldown > 0) shockCooldown -= dt;
        if (biteCooldown > 0) biteCooldown -= dt;

        double pushX = Math.cos(driftAngle) * 22.0 * dt;
        double pushY = Math.sin(driftAngle) * 22.0 * dt;
        CurrentZone zone = world.getCurrentZoneAt(x, y);
        if (zone != null) {
            pushX += zone.getDx() * zone.getPushSpeed() * 0.65 * dt;
            pushY += zone.getDy() * zone.getPushSpeed() * 0.65 * dt;
        }

        double nx = x + pushX;
        double ny = y + pushY;
        if (world.isInWater(nx, ny) && !world.checkCollision(nx, ny, 16.0).collided) {
            x = nx;
            y = ny;
        } else {
            driftAngle += Math.PI * 0.75 + (Math.random() - 0.5) * 0.6;
        }

        if (player != null && player.isAlive()) {
            double dist = Math.hypot(player.getX() - x, player.getY() - y);
            if (dist < 34.0) {
                if (player.isDashing() || player.isSprinting()) {
                    if (biteCooldown <= 0) {
                        biteCooldown = 0.35;
                        int dmg = player.isDashing() ? maxHealth : 20;
                        if (takeDamage(dmg, particles, texts)) {
                            player.addExp(Config.Terrain.JELLYFISH_EXP, 30, particles, texts);
                            player.restoreMana(18.0);
                            if (texts != null) {
                                texts.spawn(x, y - 28, "⚡ SỨA ĐIỆN (+8 EXP | +18 MP)",
                                        new Color(167, 139, 250), 1.8, 15);
                            }
                            if (particles != null) particles.spawnEvolutionAura(x, y, new Color(167, 139, 250));
                            SoundManager.playEat();
                        } else {
                            SoundManager.playHit();
                        }
                    }
                } else if (dist < 26.0 && shockCooldown <= 0) {
                    shockCooldown = 1.5;
                    if (player.takeDamage(Config.Terrain.JELLYFISH_DAMAGE, camera)) {
                        player.stun(Config.Terrain.JELLYFISH_STUN_DURATION);
                        if (texts != null) {
                            texts.spawn(player.getX(), player.getY() - 32,
                                    "⚡ GIẬT ĐIỆN SỨA (-" + Config.Terrain.JELLYFISH_DAMAGE + " HP)!",
                                    new Color(192, 132, 252), 1.8, 15);
                        }
                        if (particles != null) particles.spawnTrapSparks(x, y);
                        SoundManager.playHit();
                    }
                }
            }
        }
    }

    public boolean takeDamage(int dmg, ParticleSystem particles, FloatingTextManager texts) {
        if (!alive) return false;
        health = Math.max(0, health - dmg);
        if (texts != null) {
            texts.spawn(x, y - 20, "-" + dmg + " HP", new Color(216, 180, 254), 1.0, 13);
        }
        if (particles != null) particles.spawnWaterBubble(x, y);
        if (health <= 0) {
            alive = false;
            return true;
        }
        return false;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getPulsePhase() { return pulsePhase; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public boolean isAlive() { return alive; }
}
