package com.snakearena.stage;

import com.snakearena.entity.Boss;
import com.snakearena.render.atmosphere.AtmosphereEffect;
import com.snakearena.render.atmosphere.OceanAtmosphere;
import java.awt.Color;

/** Màn 2: Đại Dương / Rạn San Hô. */
public class OceanStage extends Stage {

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
        return "Tiến hóa & hạ Bạch Tuộc (Lv2) + Vua Đầm Lầy (Lv3)";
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
}