package com.snakearena.stage;

import com.snakearena.core.Config;
import com.snakearena.entity.Boss;
import com.snakearena.render.atmosphere.AtmosphereEffect;
import com.snakearena.render.atmosphere.ForestAtmosphere;
import java.awt.Color;

/** Màn 1: Thảo Nguyên / Rừng. */
public class ForestStage extends Stage {

    @Override public int getId() { return 1; }
    @Override
    public String getBackgroundMusicPath() {
        return "/audio/forest.wav";
    }
    @Override public String getName() { return "Thảo Nguyên"; }
    @Override public String getDescription() {
        return "Rừng xanh rộng lớn với hồ cá sấu và đại bàng săn mồi từ trên cao.";
    }
    @Override public String getDifficultyLabel() { return "Dễ"; }
    @Override public int getDifficultyStars() { return 1; }
    @Override public String getObjectiveSummary() {
        return "Tiến hóa & hạ Gấu (Lv2) + Trăn Khổng Lồ (Lv3)";
    }

    @Override public Boss.BiomeType getBiome() { return Boss.BiomeType.FOREST; }
    @Override public Color getBackgroundColor() { return new Color(47, 98, 62); }
    @Override public Color getAccentColor() { return new Color(250, 204, 21); }
    @Override public boolean isWaterWorld() { return false; }
    @Override public AtmosphereEffect createAtmosphere() { return new ForestAtmosphere(); }
    @Override public boolean hasLakes() { return true; }
    @Override public boolean hasMeadowVegetation() { return true; }
    @Override public boolean hasCoverBushes() { return true; }

    @Override public int getInitialCrocodiles() { return Config.Ecosystem.TARGET_CROCODILES; }
    @Override public int getTargetCrocodiles() { return Config.Ecosystem.TARGET_CROCODILES; }

    @Override public String getAerialWarning() { return "⚠ ĐẠI BÀNG ĐANG KHÓA TỌA ĐỘ VỒ MỒI!"; }
    @Override public Color getAerialWarningColor() { return new Color(239, 68, 68); }

    @Override public Boss.Type[] getBosses() {
        return new Boss.Type[] { Boss.Type.BEAR, Boss.Type.GIANT_PYTHON };
    }

    @Override public Boss.Type getBossForLevel(int level) {
        if (level == 2) return Boss.Type.BEAR;
        if (level >= 3) return Boss.Type.GIANT_PYTHON;
        return null;
    }

    @Override public String getVictoryMessage() {
        return "★ CHIẾN THẮNG MÀN 1! BÁ CHỦ THẢO NGUYÊN! ★";
    }
}