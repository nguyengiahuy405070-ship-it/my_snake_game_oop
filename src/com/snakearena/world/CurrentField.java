package com.snakearena.world;

import com.snakearena.core.Config;
import com.snakearena.core.FastNoise;
import com.snakearena.stage.Stage;
import java.util.List;

/**
 * Trường vector dòng chảy & xoáy nước liên tục cho Map 2 (OceanStage).
 * - streamMask > CURRENT_FAST_THRESHOLD: dòng chảy thuận tăng tốc.
 * - streamMask < WHIRLPOOL_THRESHOLD: xoáy nước hút xoắn ốc về tâm ô 256px.
 * - WHIRLPOOL_THRESHOLD <= streamMask < CURRENT_SLOW_THRESHOLD: dòng xoáy chậm.
 */
public final class CurrentField {

    private static final double WHIRLPOOL_CELL = 256.0;

    private CurrentField() {}

    /**
     * Lấy mẫu dòng chảy hoặc xoáy nước liên tục tại tọa độ thế giới (x, y).
     * Trả về null nếu nằm trong vùng nước tĩnh.
     */
    public static CurrentZone sampleAt(double x, double y, FastNoise worldNoise) {
        double streamMask = worldNoise.noise2D(x * 0.0025 + 11.3, y * 0.0025 - 7.1);

        if (streamMask < Config.Terrain.WHIRLPOOL_THRESHOLD) {
            double vcx = Math.floor(x / WHIRLPOOL_CELL) * WHIRLPOOL_CELL + WHIRLPOOL_CELL * 0.5;
            double vcy = Math.floor(y / WHIRLPOOL_CELL) * WHIRLPOOL_CELL + WHIRLPOOL_CELL * 0.5;
            double toCenterX = vcx - x;
            double toCenterY = vcy - y;
            double dist = Math.hypot(toCenterX, toCenterY);
            if (dist < 1e-3) {
                return new CurrentZone(vcx - 64.0, vcy - 64.0, 128.0, 128.0,
                        1.0, 0.0, Config.Terrain.CURRENT_SLOW_MULTIPLIER, true);
            }
            double inX = toCenterX / dist;
            double inY = toCenterY / dist;
            // Vector xoáy: tiếp tuyến xoay + lực hút nhẹ vào tâm
            double tanX = -inY;
            double tanY = inX;
            double pullWeight = (dist > 18.0) ? 0.40 : 0.0;
            return new CurrentZone(vcx - 64.0, vcy - 64.0, 128.0, 128.0,
                    tanX + inX * pullWeight, tanY + inY * pullWeight,
                    Config.Terrain.CURRENT_SLOW_MULTIPLIER, true);
        }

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
        return new CurrentZone(x - 64.0, y - 64.0, 128.0, 128.0,
                Math.cos(flowAngle), Math.sin(flowAngle), speedMultiplier, false);
    }

    /**
     * Sinh các ô hiển thị dòng chảy & xoáy nước cho một Chunk (tránh đảo cát và rạn san hô).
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

                if (Chunk.getWaterPotential(cxPos, cyPos, worldNoise, stage) <= 0.08
                        || !Chunk.isWaterAt(rx, ry, worldNoise, stage)
                        || !Chunk.isWaterAt(rx + cellSize, ry, worldNoise, stage)
                        || !Chunk.isWaterAt(rx, ry + cellSize, worldNoise, stage)
                        || !Chunk.isWaterAt(rx + cellSize, ry + cellSize, worldNoise, stage)) {
                    continue;
                }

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
                            sampled.getDx(), sampled.getDy(),
                            sampled.getSpeedMultiplier(), sampled.isWhirlpool()));
                }
            }
        }
    }

    /**
     * Sinh rừng tảo bẹ (KELP) và mạch bong bóng khí (BubbleVent) trên Map 2 (OceanStage).
     */
    public static void populateOceanFeatures(
            double worldX, double worldY, int chunkSize,
            FastNoise worldNoise, FastNoise.Mulberry32 rng,
            Stage stage, List<CoralReef> coralReefs,
            List<WorldProp> props, List<BubbleVent> outVents) {
        if (stage == null || !stage.isWaterWorld()) return;

        // 1. Sinh 0-2 cụm tảo bẹ (KELP) ẩn thân ở vùng nước vừa/sâu
        for (int i = 0; i < 2; i++) {
            if (rng.nextFloat() > 0.45) continue;
            double kx = worldX + 64.0 + rng.nextFloat() * (chunkSize - 128.0);
            double ky = worldY + 64.0 + rng.nextFloat() * (chunkSize - 128.0);
            if (!Chunk.isWaterAt(kx, ky, worldNoise, stage)) continue;
            if (Chunk.getWaterPotential(kx, ky, worldNoise, stage) <= 0.10) continue;

            boolean blocked = false;
            for (CoralReef reef : coralReefs) {
                if (reef.isCollidingWithCore(kx, ky, 48.0)) {
                    blocked = true;
                    break;
                }
            }
            if (!blocked) {
                for (WorldProp p : props) {
                    if (Math.hypot(p.getX() - kx, p.getY() - ky) < 95.0) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (!blocked) {
                props.add(new WorldProp(WorldProp.Type.KELP, kx, ky,
                        Config.Terrain.PROP_KELP_RADIUS, 88, 118, (int) (rng.nextFloat() * 3)));
            }
        }

        // 2. Sinh 0-2 mạch bong bóng khí (BubbleVent) hồi Stamina
        for (int i = 0; i < 2; i++) {
            if (rng.nextFloat() > 0.42) continue;
            double bx = worldX + 56.0 + rng.nextFloat() * (chunkSize - 112.0);
            double by = worldY + 56.0 + rng.nextFloat() * (chunkSize - 112.0);
            if (!Chunk.isWaterAt(bx, by, worldNoise, stage)) continue;
            if (Chunk.getWaterPotential(bx, by, worldNoise, stage) <= 0.08) continue;

            boolean blocked = false;
            for (CoralReef reef : coralReefs) {
                if (reef.isCollidingWithCore(bx, by, 40.0)) {
                    blocked = true;
                    break;
                }
            }
            if (!blocked) {
                outVents.add(new BubbleVent(bx, by, rng.nextFloat() * 6.0));
            }
        }
    }
}
