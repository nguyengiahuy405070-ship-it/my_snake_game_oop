package com.snakearena.stage;

import com.snakearena.core.Camera;
import com.snakearena.entity.Boss;
import com.snakearena.entity.OceanEcosystem;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.PoisonBolt;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.OceanEcosystemRenderer;
import com.snakearena.render.ParticleSystem;
import com.snakearena.render.atmosphere.AtmosphereEffect;
import com.snakearena.render.atmosphere.OceanAtmosphere;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.MeteorManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** Màn 2: Đại Dương / Rạn San Hô. */
public class OceanStage extends Stage {
    private final OceanEcosystem ecosystem = new OceanEcosystem();

    public OceanEcosystem getEcosystem() { return ecosystem; }

    @Override public int getId() { return 2; }
    @Override
    public String getBackgroundMusicPath() {
        return "/audio/ocean.wav";
    }
    @Override public String getName() { return "Đại Dương"; }
    @Override public String getDescription() {
        return "Thế giới nước sâu đầy hiểm nguy với hải âu vồ mồi và thủy quái.";
    }
    @Override public String getDifficultyLabel() { return "Trung bình"; }
    @Override public int getDifficultyStars() { return 2; }
    @Override public String getObjectiveSummary() {
        return "Tiến hóa & hạ Bạch Tuộc (Lv2) + Hải Long Cự Thần (Lv3)";
    }

    @Override public Boss.BiomeType getBiome() { return Boss.BiomeType.OCEAN; }
    @Override public Color getBackgroundColor() { return new Color(2, 132, 199); }
    @Override public Color getAccentColor() { return new Color(56, 189, 248); }
    @Override public boolean isWaterWorld() { return true; }
    @Override public AtmosphereEffect createAtmosphere() { return new OceanAtmosphere(); }
    @Override public boolean hasCurrentZones() { return true; }

    @Override public int getInitialCrocodiles() { return 8; }
    @Override public int getTargetCrocodiles() { return 9; }

    @Override public String getAerialWarning() { return "⚠ HẢI ÂU ĐANG KHÓA TỌA ĐỘ VỒ MỒI!"; }
    @Override public Color getAerialWarningColor() { return new Color(56, 189, 248); }

    @Override public Boss.Type[] getBosses() {
        return new Boss.Type[] { Boss.Type.OCTOPUS, Boss.Type.SWAMP_KING };
    }

    @Override public Boss.Type getBossForLevel(int level) {
        if (level == 2) return Boss.Type.OCTOPUS;
        if (level >= 3) return Boss.Type.SWAMP_KING;
        return null;
    }

    @Override public String getVictoryMessage() {
        return "★ CHIẾN THẮNG MÀN 2! BÁ CHỦ ĐẠI DƯƠNG XANH THẲM! ★";
    }

    @Override public void resetEcosystem() {
        ecosystem.reset();
    }

    @Override public int updateEcosystem(double dt, PlayerSnake player, ChunkManager world,
                                         List<PoisonBolt> projectiles, MeteorManager meteorManager,
                                         Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        return ecosystem.update(dt, player, world, projectiles, camera, particles, texts);
    }

    @Override public void renderEcosystem(Graphics2D g, Camera camera, PlayerSnake player, double time) {
        OceanEcosystemRenderer.render(g, camera, ecosystem, player, time);
    }

    @Override public void onPlayerRattleTail(PlayerSnake player, double originX, double originY, double radius,
                                             ParticleSystem particles, FloatingTextManager texts) {
        ecosystem.onRattleTail(player, originX, originY, radius, particles, texts);
    }

    @Override public double getAerialDamageMultiplier(PlayerSnake player) {
        return ecosystem.getAerialDamageMultiplier(player);
    }
}