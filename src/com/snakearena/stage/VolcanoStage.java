package com.snakearena.stage;

import com.snakearena.core.Camera;
import com.snakearena.entity.Boss;
import com.snakearena.render.atmosphere.AtmosphereEffect;
import com.snakearena.render.atmosphere.VolcanoAtmosphere;
import com.snakearena.entity.Crocodile;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.PoisonBolt;
import com.snakearena.entity.Prey;
import com.snakearena.entity.VolcanoEcosystem;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.render.VolcanoEcosystemRenderer;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.MeteorManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Màn 3: Núi Lửa.
 * Vùng đất dung nham rực lửa với Bọ Cạp Lửa, sinh vật chịu nhiệt, mưa thiên thạch và Boss Rồng Hư Không.
 */
public class VolcanoStage extends Stage {
    private final VolcanoEcosystem ecosystem = new VolcanoEcosystem();

    public VolcanoEcosystem getEcosystem() { return ecosystem; }

    @Override public int getId() { return 3; }
    @Override
    public String getBackgroundMusicPath() {
        return "/audio/volcano.wav";
    }
    @Override public String getName() { return "Núi Lửa"; }
    @Override public String getDescription() {
        return "Vùng đất dung nham rực lửa và sào huyệt của Rồng Hư Không.";
    }
    @Override public String getDifficultyLabel() { return "Khó"; }
    @Override public int getDifficultyStars() { return 3; }
    @Override public String getObjectiveSummary() {
        return "Sống sót qua dung nham & hạ Rồng Hư Không (Lv3)";
    }
    @Override public boolean isPlayable() { return true; }

    @Override public Boss.BiomeType getBiome() { return Boss.BiomeType.VOLCANO; }
    @Override public Color getBackgroundColor() { return new Color(69, 26, 3); }
    @Override public Color getAccentColor() { return new Color(249, 115, 22); }
    @Override public boolean isWaterWorld() { return false; }
    @Override public AtmosphereEffect createAtmosphere() { return new VolcanoAtmosphere(); }
    @Override public boolean hasLava() { return true; }
    @Override public boolean hasMeteors() { return true; }
    @Override public boolean hasVolcanoShelters() { return true; }
    @Override public boolean hasAerialPredator() { return false; }
    @Override public boolean areNativeCreaturesLavaImmune() { return true; }
    @Override public double getPreyExpMultiplier() { return 1.3; }

    @Override public int getInitialCrocodiles() { return 5; }
    @Override public int getTargetCrocodiles() { return 6; }

    @Override public Crocodile.Species getPredatorSpecies() {
        return Crocodile.Species.MAGMA_SCORPION;
    }

    @Override public boolean isPredatorAquatic() {
        return false;
    }

    @Override public Prey.Type[] getPreyTypes() {
        return new Prey.Type[] {
            Prey.Type.FIRE_SALAMANDER,
            Prey.Type.MAGMA_BEETLE,
            Prey.Type.EMBER_WISP
        };
    }

    @Override public Prey createPrey(double x, double y) {
        double roll = Math.random();
        Prey.Type type;
        int foodVal, energyVal;
        double speed, fleeR;

        // Sinh vật Núi Lửa cho EXP cao hơn Map 1 khoảng 1.3x và miễn nhiễm dung nham
        if (roll < 0.40) {
            type = Prey.Type.FIRE_SALAMANDER; foodVal = 18; energyVal = 4; speed = 68.0; fleeR = 155.0;
        } else if (roll < 0.75) {
            type = Prey.Type.MAGMA_BEETLE; foodVal = 22; energyVal = 5; speed = 48.0; fleeR = 125.0;
        } else {
            type = Prey.Type.EMBER_WISP; foodVal = 16; energyVal = 4; speed = 58.0; fleeR = 135.0;
        }

        Prey prey = new Prey(x, y, type, foodVal, energyVal, speed, fleeR);
        prey.setLavaImmune(true);
        return prey;
    }

    @Override public String getAerialWarning() { return "⚠ THIÊN THẠCH ĐANG LAO XUỐNG!"; }
    @Override public Color getAerialWarningColor() { return new Color(239, 68, 68); }

    @Override public Boss.Type[] getBosses() {
        return new Boss.Type[] { Boss.Type.VOID_DRAGON };
    }

    @Override public Boss.Type getBossForLevel(int level) {
        return (level >= 3) ? Boss.Type.VOID_DRAGON : null;
    }

    @Override public String getVictoryMessage() {
        return "★ CHIẾN THẮNG MÀN 3! BÁ CHỦ NÚI LỬA! ★";
    }

    @Override public void resetEcosystem() {
        ecosystem.reset();
    }

    @Override public int updateEcosystem(double dt, PlayerSnake player, ChunkManager world,
                                         List<PoisonBolt> projectiles, MeteorManager meteorManager,
                                         Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        return ecosystem.update(dt, player, world, projectiles, meteorManager, camera, particles, texts);
    }

    @Override public void renderEcosystem(Graphics2D g, Camera camera, PlayerSnake player, double time) {
        VolcanoEcosystemRenderer.render(g, camera, ecosystem, player, time);
    }

    @Override public void onPlayerRattleTail(PlayerSnake player, double originX, double originY, double radius,
                                             ParticleSystem particles, FloatingTextManager texts) {
        ecosystem.onRattleTail(player, originX, originY, radius, particles, texts);
    }

    @Override public boolean blocksHostileProjectile(double x, double y) {
        return ecosystem.blocksHostileProjectile(x, y);
    }
}