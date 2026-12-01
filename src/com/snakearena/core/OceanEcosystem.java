package com.snakearena.core;

import com.snakearena.entity.Jellyfish;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.PoisonBolt;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.OceanRenderer;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Quản lý sinh vật đặc trưng Map 2 (OceanStage): Sứa điện, tách khỏi GamePanel theo luật Vùng Đỏ.
 */
public class OceanEcosystem {
    private final List<Jellyfish> jellyfishes = new ArrayList<>();

    public void reset(ChunkManager world, PlayerSnake player) {
        jellyfishes.clear();
        if (world == null || !world.getStage().isWaterWorld() || player == null) return;
        for (int i = 0; i < Config.Terrain.JELLYFISH_TARGET_COUNT; i++) {
            spawnJellyfish(world, player, true);
        }
    }

    public void update(double dt, ChunkManager world, PlayerSnake player,
                       Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        if (world == null || !world.getStage().isWaterWorld() || player == null) return;

        for (Iterator<Jellyfish> it = jellyfishes.iterator(); it.hasNext(); ) {
            Jellyfish j = it.next();
            double dist = Math.hypot(j.getX() - player.getX(), j.getY() - player.getY());
            if (!j.isAlive() || dist > Config.Ecosystem.DESPAWN_DIST) {
                it.remove();
            } else {
                j.update(dt, world, player, camera, particles, texts);
            }
        }
        while (jellyfishes.size() < Config.Terrain.JELLYFISH_TARGET_COUNT) {
            if (!spawnJellyfish(world, player, false)) break;
        }
    }

    public boolean handlePoisonBoltHit(PoisonBolt bolt, PlayerSnake player,
                                       ParticleSystem particles, FloatingTextManager texts) {
        if (bolt == null || bolt.isHostileToPlayer()) return false;
        for (Jellyfish j : jellyfishes) {
            if (j.isAlive() && Math.hypot(bolt.getX() - j.getX(), bolt.getY() - j.getY()) < 24.0) {
                int dmg = (bolt.getDamage() > 0)
                        ? bolt.getDamage()
                        : (Config.SnakeConfig.VENOM_IMPACT_DMG + player.getSkillDamageBonus());
                if (j.takeDamage(dmg, particles, texts)) {
                    player.addExp(Config.Terrain.JELLYFISH_EXP, 30, particles, texts);
                    player.restoreMana(18.0);
                }
                return true;
            }
        }
        return false;
    }

    public void renderEntities(Graphics2D g, Camera camera, double time) {
        OceanRenderer.renderJellyfishes(g, camera, jellyfishes, time);
    }

    private boolean spawnJellyfish(ChunkManager world, PlayerSnake player, boolean near) {
        for (int attempt = 0; attempt < 15; attempt++) {
            double ang = Math.random() * Math.PI * 2.0;
            double dist = near ? (220.0 + Math.random() * 550.0) : (550.0 + Math.random() * 650.0);
            double x = player.getX() + Math.cos(ang) * dist;
            double y = player.getY() + Math.sin(ang) * dist;
            if (world.isInWater(x, y) && !world.checkCollision(x, y, 20.0).collided) {
                jellyfishes.add(new Jellyfish(x, y));
                return true;
            }
        }
        return false;
    }

    public List<Jellyfish> getJellyfishes() { return jellyfishes; }
}
