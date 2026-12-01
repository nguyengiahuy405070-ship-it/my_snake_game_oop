package com.snakearena.world;

import com.snakearena.core.Config;
import com.snakearena.core.FastNoise;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Logic địa hình & dung nham cho Map 3 (VolcanoStage).
 * Tách khỏi Chunk.java theo luật Vùng Đỏ:
 * - Thế năng dung nham có vùng chuyển tiếp mượt quanh điểm spawn (tránh cắt cung tròn cứng).
 * - Snap tọa độ 8px để va chạm khớp tuyệt đối với hình vẽ LavaTileRun.
 * - Gộp ô dung nham theo cả chiều ngang và chiều dọc thành các hình chữ nhật tối ưu.
 */
public final class LavaField {

    private LavaField() {}

    /**
     * Thế năng dung nham liên tục cho Map 3 (VolcanoStage).
     * Giá trị > 0: Vũng/dải dung nham. Giảm dần mượt trong vùng đệm ngoài bán kính an toàn.
     */
    public static double getLavaPotential(double wx, double wy, FastNoise worldNoise) {
        double dist = Math.hypot(wx - Config.Terrain.SPAWN_X, wy - Config.Terrain.SPAWN_Y);
        double safeR = Config.Terrain.LAVA_SPAWN_SAFE_RADIUS;
        if (dist <= safeR) {
            return -1.0;
        }
        double nBiome = worldNoise.noise2D(wx * 0.0020 + 37.0, wy * 0.0020 - 19.0);
        double nDetail = worldNoise.noise2D(wx * 0.014, wy * 0.014);
        double potential = Math.min((nBiome - Config.Terrain.LAVA_THRESHOLD) * 4.0, (nDetail - 0.42) * 3.0);

        double fadeR = Config.Terrain.LAVA_SAFE_FADE_RADIUS;
        if (dist < safeR + fadeR) {
            double t = (dist - safeR) / fadeR;
            return -1.0 + (potential + 1.0) * t;
        }
        return potential;
    }

    public static boolean isLavaAt(double wx, double wy, FastNoise worldNoise) {
        return getLavaPotential(wx, wy, worldNoise) > 0.0;
    }

    /**
     * Snap tọa độ (wx, wy) về tâm ô TILE_SIZE (8px) để logic sát thương khớp tuyệt đối với hình vẽ.
     */
    public static boolean isLavaAtSnapped(double wx, double wy, FastNoise worldNoise) {
        double sx = Math.floor(wx / Chunk.TILE_SIZE) * Chunk.TILE_SIZE + Chunk.TILE_SIZE * 0.5;
        double sy = Math.floor(wy / Chunk.TILE_SIZE) * Chunk.TILE_SIZE + Chunk.TILE_SIZE * 0.5;
        return isLavaAt(sx, sy, worldNoise);
    }

    /**
     * Tính và gộp các dải ô dung nham (theo hàng ngang rồi gộp các hàng giống nhau theo chiều dọc).
     */
    public static void computeLavaRuns(
            double worldX, double worldY, int tilesPerChunk,
            FastNoise worldNoise, List<Chunk.LavaTileRun> outRuns) {
        boolean[][] grid = new boolean[tilesPerChunk][tilesPerChunk];
        for (int tx = 0; tx < tilesPerChunk; tx++) {
            double wx = worldX + (tx + 0.5) * Chunk.TILE_SIZE;
            for (int ty = 0; ty < tilesPerChunk; ty++) {
                double wy = worldY + (ty + 0.5) * Chunk.TILE_SIZE;
                grid[tx][ty] = isLavaAt(wx, wy, worldNoise);
            }
        }

        // Gộp hình chữ nhật cực đại (greedy 2D rectangle merging) để giảm số draw calls
        for (int ty = 0; ty < tilesPerChunk; ty++) {
            for (int tx = 0; tx < tilesPerChunk; tx++) {
                if (!grid[tx][ty]) continue;

                int w = 1;
                while (tx + w < tilesPerChunk && grid[tx + w][ty]) {
                    w++;
                }
                int h = 1;
                outerH:
                while (ty + h < tilesPerChunk) {
                    for (int k = 0; k < w; k++) {
                        if (!grid[tx + k][ty + h]) {
                            break outerH;
                        }
                    }
                    h++;
                }
                for (int dy = 0; dy < h; dy++) {
                    for (int dx = 0; dx < w; dx++) {
                        grid[tx + dx][ty + dy] = false;
                    }
                }
                outRuns.add(new Chunk.LavaTileRun(
                        tx * Chunk.TILE_SIZE,
                        ty * Chunk.TILE_SIZE,
                        w * Chunk.TILE_SIZE,
                        h * Chunk.TILE_SIZE));
            }
        }
    }

    public static int paintGroundPixel(double nMacro, double nDetail) {
        int basaltDark = 0x1C1A1E;
        int basaltMid  = 0x2A262B;
        int ashLight   = 0x3A343A;
        int scorched   = 0x3D1F16;

        int groundCol = lerpRgb(basaltDark, basaltMid, clamp01(nMacro));
        if (nDetail > 0.56) {
            groundCol = lerpRgb(groundCol, ashLight, clamp01((nDetail - 0.56) / 0.25));
        } else if (nDetail < 0.34) {
            groundCol = lerpRgb(groundCol, scorched, clamp01((0.34 - nDetail) / 0.20) * 0.65);
        }
        return groundCol;
    }

    public static void drawDecal(Graphics2D g2d, int idxX, int idxY, double dwx, double dwy,
                                 FastNoise worldNoise, FastNoise.Mulberry32 rng) {
        if (isLavaAt(dwx, dwy, worldNoise)) return;
        if (rng.nextFloat() < 0.72) {
            g2d.setColor(new Color(55, 50, 58));
            g2d.fillRect(idxX, idxY, 3, 2);
            g2d.setColor(new Color(82, 74, 86));
            g2d.fillRect(idxX, idxY, 1, 1);
        } else {
            g2d.setColor(new Color(180, 62, 24));
            g2d.fillRect(idxX, idxY, 2, 2);
        }
    }

    public static void tryPlaceVolcanicRock(
            double px, double py, double localX, double localY, int chunkSize,
            FastNoise worldNoise, FastNoise.Mulberry32 rng,
            List<WorldProp> props) {
        // Giữ khoảng đệm 28px với biên chunk để tránh đá chắn hai chunk sát nhau gây hẹp lối đi
        if (localX < 28.0 || localX > chunkSize - 28.0 || localY < 28.0 || localY > chunkSize - 28.0) {
            return;
        }
        if (Math.hypot(px - Config.Terrain.SPAWN_X, py - Config.Terrain.SPAWN_Y)
                < Config.Terrain.LAVA_SPAWN_SAFE_RADIUS * 0.75) {
            return;
        }
        if (getLavaPotential(px, py, worldNoise) > -0.14) return;

        double roll = rng.nextFloat();
        if (roll < Config.Terrain.VOLCANIC_ROCK_DENSITY * 4.5) {
            for (WorldProp ep : props) {
                if (Math.hypot(ep.getX() - px, ep.getY() - py) < 96.0) {
                    return;
                }
            }
            int rVar = (int) (rng.nextFloat() * 3);
            int rW = 58 + rVar * 6;
            int rH = 50 + rVar * 5;
            props.add(new WorldProp(WorldProp.Type.VOLCANIC_ROCK, px, py,
                    Config.Terrain.PROP_VOLCANIC_ROCK_RADIUS, rW, rH, rVar));
        }
    }

    private static double clamp01(double val) {
        return val < 0.0 ? 0.0 : (val > 1.0 ? 1.0 : val);
    }

    private static int lerpRgb(int c1, int c2, double t) {
        double ct = clamp01(t);
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * ct);
        int g = (int) (g1 + (g2 - g1) * ct);
        int b = (int) (b1 + (b2 - b1) * ct);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Sinh các mạch nứt phun nhiệt (ThermalVent) thưa trên nền đá khô của Map 3.
     */
    public static void populateThermalVents(
            double worldX, double worldY, int chunkSize,
            FastNoise worldNoise, FastNoise.Mulberry32 rng,
            List<WorldProp> props, List<ThermalVent> outVents) {
        for (int attempt = 0; attempt < 3; attempt++) {
            double vx = worldX + 48.0 + rng.nextFloat() * (chunkSize - 96.0);
            double vy = worldY + 48.0 + rng.nextFloat() * (chunkSize - 96.0);
            if (Math.hypot(vx - Config.Terrain.SPAWN_X, vy - Config.Terrain.SPAWN_Y)
                    < Config.Terrain.LAVA_SPAWN_SAFE_RADIUS * 0.85) {
                continue;
            }
            if (getLavaPotential(vx, vy, worldNoise) > -0.18) continue;
            if (rng.nextFloat() > 0.35) continue;

            boolean blocked = false;
            for (WorldProp p : props) {
                if (Math.hypot(p.getX() - vx, p.getY() - vy) < p.getRadius() + Config.Terrain.THERMAL_VENT_RADIUS + 20.0) {
                    blocked = true;
                    break;
                }
            }
            if (blocked) continue;
            for (ThermalVent tv : outVents) {
                if (Math.hypot(tv.getX() - vx, tv.getY() - vy) < 160.0) {
                    blocked = true;
                    break;
                }
            }
            if (!blocked) {
                outVents.add(new ThermalVent(vx, vy, rng.nextFloat() * 6.0));
            }
        }
    }
}
