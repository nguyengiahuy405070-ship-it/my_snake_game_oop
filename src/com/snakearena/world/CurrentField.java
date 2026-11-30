package com.snakearena.world;

import com.snakearena.core.Config;
import com.snakearena.core.FastNoise;
import com.snakearena.stage.Stage;
import java.util.List;

/**
 * Trường vector dòng chảy liên tục cho Map 2 (OceanStage).
 * Dùng atan2 của 2 mẫu noise lệch pha để phủ đều 360 độ và nội suy mượt theo (x, y).
 */
public final class CurrentField {

    private CurrentField() {}

    /**
     * Lấy mẫu dòng chảy liên tục tại tọa độ thế giới (x, y).
     * Trả về null nếu nằm trong vùng nước tĩnh.
     */
    public static CurrentZone sampleAt(double x, double y, FastNoise worldNoise) {
        double streamMask = worldNoise.noise2D(x * 0.0025 + 11.3, y * 0.0025 - 7.1);
        float speedMultiplier;
        if (streamMask > Config.Terrain.CURRENT_FAST_THRESHOLD) {
            speedMultiplier = Config.Terrain.CURRENT_FAST_MULTIPLIER;
        } else if (streamMask < Config.Terrain.CURRENT_SLOW_THRESHOLD) {
            speedMultiplier = Config.Terrain.CURRENT_SLOW_MULTIPLIER;
        } else {
            return null;
        }

        double n1 = worldNoise.noise2D(x * 0.0032 + 17.7, y * 0.0032 - 23.1) - 0.5;
        double n2 = worldNoise.noise2D(x * 0.0032 - 31.4, y * 0.0032 + 41.9) - 0.5;
        double flowAngle = Math.atan2(n1, n2);
        return new CurrentZone(x - 64.0, y - 64.0, 128.0, 128.0, Math.cos(flowAngle), Math.sin(flowAngle), speedMultiplier);
    }

    /**
     * Sinh các ô hiển thị dòng chảy cho một Chunk (tránh đảo cát và rạn san hô).
     */
    public static void generateForChunk(
            double worldX, double worldY, int chunkSize,
            FastNoise worldNoise, Stage stage,
            List<CoralReef> coralReefs, List<CurrentZone> outZones) {
        if (stage == null || !stage.hasCurrentZones()) return;

        final int cellSize = 128;
        final int gridCount = chunkSize / cellSize;

        for (int gx = 0; gx < gridCount; gx++) {
            for (int gy = 0; gy < gridCount; gy++) {
                double rx = worldX + gx * cellSize;
                double ry = worldY + gy * cellSize;
                double cxPos = rx + cellSize * 0.5;
                double cyPos = ry + cellSize * 0.5;

                // Kiểm tra độ sâu nước tại tâm và 4 góc (tránh tràn lên mép đảo cát)
                if (Chunk.getWaterPotential(cxPos, cyPos, worldNoise, stage) <= 0.08
                        || !Chunk.isWaterAt(rx, ry, worldNoise, stage)
                        || !Chunk.isWaterAt(rx + cellSize, ry, worldNoise, stage)
                        || !Chunk.isWaterAt(rx, ry + cellSize, worldNoise, stage)
                        || !Chunk.isWaterAt(rx + cellSize, ry + cellSize, worldNoise, stage)) {
                    continue;
                }

                // Tránh rạn san hô (CoralReef)
                boolean overlapsReef = false;
                for (CoralReef reef : coralReefs) {
                    if (reef.isCollidingWithCore(cxPos, cyPos, 64.0)
                            || reef.isInsideHidingZone(cxPos, cyPos)
                            || reef.isCollidingWithCore(rx, ry, 16.0)
                            || reef.isCollidingWithCore(rx + cellSize, ry, 16.0)
                            || reef.isCollidingWithCore(rx, ry + cellSize, 16.0)
                            || reef.isCollidingWithCore(rx + cellSize, ry + cellSize, 16.0)) {
                        overlapsReef = true;
                        break;
                    }
                }
                if (overlapsReef) continue;

                CurrentZone sampled = sampleAt(cxPos, cyPos, worldNoise);
                if (sampled != null) {
                    outZones.add(new CurrentZone(rx, ry, cellSize, cellSize,
                            sampled.getDx(), sampled.getDy(), sampled.getSpeedMultiplier()));
                }
            }
        }
    }
}
