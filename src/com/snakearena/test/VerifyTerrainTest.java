package com.snakearena.test;

import com.snakearena.core.Config;
import com.snakearena.core.EnvironmentHazards;
import com.snakearena.entity.AISnake;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.Snake;
import com.snakearena.world.Chunk;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.CoralReef;
import com.snakearena.world.CurrentField;
import com.snakearena.world.CurrentZone;
import com.snakearena.world.WorldProp;
import java.awt.Color;

/**
 * Kiểm tra Địa hình & Môi trường (Map 1, 2, 3):
 * 1. COVER_BUSH ẩn thân được và không gây va chạm cứng.
 * 2. CurrentZone có speedMultiplier hợp lệ, không đè lõi san hô (cả chunk lân cận), và hướng chảy đa dạng.
 * 3. VOLCANIC_ROCK gây va chạm cứng, isSafeGround() trả về false, và rắn trượt theo cạnh khi va chạm.
 * 4. Điểm spawn (0, 0) trên Map 3 an toàn, findSafeSpawnPoint() luôn trả về điểm an toàn.
 * 5. applyLavaHazard / takeEnvironmentalDamage trừ đúng HP theo chu kỳ và KHÔNG kích hoạt miễn nhiễm 1.2s.
 * 6. AISnake đang ở trong dung nham tự tìm đường thoát.
 */
public class VerifyTerrainTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("SAI: " + name);
        }
    }

    public static void main(String[] args) {
        // 1. Map 1: COVER_BUSH -> isInsideBush() == true và không va chạm cứng
        ChunkManager forest = new ChunkManager(1);
        WorldProp foundCoverBush = null;
        outerForest:
        for (int cx = -6; cx <= 6; cx++) {
            for (int cy = -6; cy <= 6; cy++) {
                Chunk c = forest.getOrCreateChunk(cx, cy);
                for (WorldProp p : c.getProps()) {
                    if (p.getType() == WorldProp.Type.COVER_BUSH) {
                        foundCoverBush = p;
                        break outerForest;
                    }
                }
            }
        }
        check("Map 1 tim thay COVER_BUSH", foundCoverBush != null);
        if (foundCoverBush != null) {
            check("COVER_BUSH isInsideBush == true",
                    forest.isInsideBush(foundCoverBush.getX(), foundCoverBush.getY()));
            check("COVER_BUSH khong gay va cham cung",
                    !forest.checkCollision(foundCoverBush.getX(), foundCoverBush.getY(), 10.0).collided);
        }
        forest.clear();

        // 2. Map 2: CurrentZone -> speedMultiplier, không đè lõi san hô lân cận, và hướng chảy đa dạng 360 độ
        ChunkManager ocean = new ChunkManager(2);
        int zoneCount = 0;
        boolean allMultValid = true;
        boolean anyOverlapsCoralCore = false;
        boolean hasEastFlow = false;
        boolean hasWestFlow = false;
        for (int cx = -4; cx <= 4; cx++) {
            for (int cy = -4; cy <= 4; cy++) {
                ocean.getOrCreateChunk(cx, cy);
            }
        }
        for (int cx = -3; cx <= 3; cx++) {
            for (int cy = -3; cy <= 3; cy++) {
                Chunk c = ocean.getOrCreateChunk(cx, cy);
                for (CurrentZone z : c.getCurrentZones()) {
                    zoneCount++;
                    float mult = z.getSpeedMultiplier();
                    if (Math.abs(mult - Config.Terrain.CURRENT_FAST_MULTIPLIER) > 1e-5f
                            && Math.abs(mult - Config.Terrain.CURRENT_SLOW_MULTIPLIER) > 1e-5f) {
                        allMultValid = false;
                    }
                    double zx = z.getX() + z.getWidth() * 0.5;
                    double zy = z.getY() + z.getHeight() * 0.5;
                    CurrentZone sampled = ocean.getCurrentZoneAt(zx, zy);
                    if (sampled != null) {
                        if (sampled.getDx() > 0.3) hasEastFlow = true;
                        if (sampled.getDx() < -0.3) hasWestFlow = true;
                        // Kiểm tra cả rạn san hô trong vùng 3x3 chunk lân cận
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                Chunk nc = ocean.getOrCreateChunk(cx + dx, cy + dy);
                                for (CoralReef reef : nc.getCoralReefs()) {
                                    if (reef.isCollidingWithCore(zx, zy, 24.0)) {
                                        anyOverlapsCoralCore = true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        check("Map 2 sinh duoc CurrentZone", zoneCount > 0);
        check("CurrentZone speedMultiplier hop le", allMultValid);
        check("CurrentZone khong de len loi san ho (ca 3x3 lan can)", !anyOverlapsCoralCore);
        check("CurrentField co huong chay da dang (Dong & Tay)", hasEastFlow && hasWestFlow);
        ocean.clear();

        // 3 & 4. Map 3: VOLCANIC_ROCK, vùng an toàn spawn, độ phủ dung nham, sát thương DoT, AI thoát & trượt cạnh
        ChunkManager volcano = new ChunkManager(3);
        volcano.getOrCreateChunk(0, 0);
        check("Map 3 spawn (0, 0) khong co dung nham", !volcano.isOnLava(0, 0));
        check("Map 3 spawn (0, 0) khong co nuoc", !volcano.isInWater(0, 0));
        check("Map 3 vung an toan LAVA_SPAWN_SAFE_RADIUS",
                !volcano.isOnLava(Config.Terrain.LAVA_SPAWN_SAFE_RADIUS * 0.5, 0)
                        && !volcano.isOnLava(0, -Config.Terrain.LAVA_SPAWN_SAFE_RADIUS * 0.5));
        check("Map 3 isSafeGround(0, 0, 10) == true", volcano.isSafeGround(0, 0, 10.0));

        // Đo độ phủ dung nham và tìm 1 tọa độ dung nham thực tế
        int totalSamples = 0;
        int lavaSamples = 0;
        double lavaX = Double.NaN;
        double lavaY = Double.NaN;
        for (int wx = -4000; wx <= 4000; wx += 64) {
            for (int wy = -4000; wy <= 4000; wy += 64) {
                totalSamples++;
                if (volcano.isOnLava(wx, wy)) {
                    lavaSamples++;
                    if (Double.isNaN(lavaX)) {
                        lavaX = wx;
                        lavaY = wy;
                    }
                }
            }
        }
        double lavaCoverage = (double) lavaSamples / totalSamples;
        System.out.printf("Do phu dung nham Map 3: %.2f%% (%d/%d)%n", lavaCoverage * 100.0, lavaSamples, totalSamples);
        check("Do phu dung nham hop ly (< 15%)", lavaCoverage > 0.01 && lavaCoverage < 0.15);
        check("Tim duoc diem dung nham de test", !Double.isNaN(lavaX));

        // 5. Test applyLavaHazard / takeEnvironmentalDamage (không kích hoạt i-frames 1.2s)
        if (!Double.isNaN(lavaX)) {
            Snake testSnake = new Snake(lavaX, lavaY, true);
            int startHp = testSnake.getHealth();
            EnvironmentHazards.applyLavaHazard(testSnake, Config.Terrain.LAVA_TICK_INTERVAL, true, volcano, null, null);
            check("applyLavaHazard tru dung LAVA_DAMAGE", testSnake.getHealth() == startHp - Config.Terrain.LAVA_DAMAGE);
            check("applyLavaHazard KHONG bat invulnerableTimer", testSnake.getInvulnerableTimer() == 0.0);
            EnvironmentHazards.applyLavaHazard(testSnake, Config.Terrain.LAVA_TICK_INTERVAL, true, volcano, null, null);
            check("applyLavaHazard tru tiep lan 2 khong bi chan boi i-frames",
                    testSnake.getHealth() == startHp - 2 * Config.Terrain.LAVA_DAMAGE);

            // 6. Test AI đang ở trong dung nham tự tìm đường thoát
            AISnake trappedAi = new AISnake(lavaX, lavaY);
            for (int step = 0; step < 25; step++) {
                trappedAi.updateAI(0.05, volcano, java.util.Collections.emptyList(), null, null);
            }
            double escAngle = trappedAi.getAngle();
            check("AISnake trong dung nham chon huong thoat an toan",
                    volcano.isSafeGround(trappedAi.getX() + Math.cos(escAngle) * 40.0,
                            trappedAi.getY() + Math.sin(escAngle) * 40.0, 12.0)
                            || volcano.isSafeGround(trappedAi.getX() + Math.cos(escAngle) * 80.0,
                                    trappedAi.getY() + Math.sin(escAngle) * 80.0, 12.0)
                            || volcano.isSafeGround(trappedAi.getX() + Math.cos(escAngle) * 120.0,
                                    trappedAi.getY() + Math.sin(escAngle) * 120.0, 12.0));
        }

        // Test findSafeSpawnPoint
        boolean allSpawnsSafe = true;
        for (int i = 0; i < 20; i++) {
            double[] pt = EnvironmentHazards.findSafeSpawnPoint(volcano, 0, 0, 400.0, 1200.0, 16.0);
            if (!volcano.isSafeGround(pt[0], pt[1], 16.0)) {
                allSpawnsSafe = false;
                break;
            }
        }
        check("findSafeSpawnPoint luon tra ve diem an toan", allSpawnsSafe);

        // Test VOLCANIC_ROCK & trượt theo cạnh vật cản
        WorldProp foundVolcanicRock = null;
        outerVolcano:
        for (int cx = -5; cx <= 5; cx++) {
            for (int cy = -5; cy <= 5; cy++) {
                Chunk c = volcano.getOrCreateChunk(cx, cy);
                for (WorldProp p : c.getProps()) {
                    if (p.getType() == WorldProp.Type.VOLCANIC_ROCK) {
                        foundVolcanicRock = p;
                        break outerVolcano;
                    }
                }
            }
        }
        check("Map 3 tim thay VOLCANIC_ROCK", foundVolcanicRock != null);
        if (foundVolcanicRock != null) {
            check("VOLCANIC_ROCK checkCollision().collided == true",
                    volcano.checkCollision(foundVolcanicRock.getX(), foundVolcanicRock.getY(), 10.0).collided);
            check("VOLCANIC_ROCK isSafeGround == false",
                    !volcano.isSafeGround(foundVolcanicRock.getX(), foundVolcanicRock.getY(), 10.0));

            // Đặt rắn chếch góc chạm mép đá chắn và đi chéo -> phải trượt được theo 1 trục
            double hitDist = foundVolcanicRock.getRadius() + 10.5;
            double sx = foundVolcanicRock.getX() - hitDist;
            double sy = foundVolcanicRock.getY() + 2.0;
            PlayerSnake slider = new PlayerSnake(sx, sy);
            slider.directTo(foundVolcanicRock.getX(), sy + 60.0);
            double prevX = slider.getX();
            double prevY = slider.getY();
            slider.update(0.05, volcano, null);
            double moved = Math.hypot(slider.getX() - prevX, slider.getY() - prevY);
            check("Ran truot theo canh vat can khi va cham (khong dong bang)", moved > 0.1);
        }

        // 7. Test ThermalVent & TerrainSampler
        com.snakearena.world.ThermalVent foundVent = null;
        outerVent:
        for (int cx = -6; cx <= 6; cx++) {
            for (int cy = -6; cy <= 6; cy++) {
                Chunk c = volcano.getOrCreateChunk(cx, cy);
                if (!c.getThermalVents().isEmpty()) {
                    foundVent = c.getThermalVents().get(0);
                    break outerVent;
                }
            }
        }
        check("Map 3 sinh duoc ThermalVent", foundVent != null);
        if (foundVent != null) {
            // Đẩy pha của vent đến lúc đang phun (>= 4.5s)
            for (int step = 0; step < 60 && !foundVent.isErupting(); step++) {
                foundVent.update(0.1);
            }
            check("ThermalVent chuyen sang trang thai phun", foundVent.isErupting());
            check("isOnActiveThermalVent == true khi dang phun",
                    volcano.isOnActiveThermalVent(foundVent.getX(), foundVent.getY()));
        }
        check("TerrainSampler (0,0) Map 3 la LAND",
                com.snakearena.world.TerrainSampler.sampleTile(volcano, 0, 0)
                        == com.snakearena.world.TerrainSampler.TileKind.LAND);
        if (!Double.isNaN(lavaX)) {
            check("TerrainSampler diem dung nham la LAVA",
                    com.snakearena.world.TerrainSampler.sampleTile(volcano, lavaX, lavaY)
                            == com.snakearena.world.TerrainSampler.TileKind.LAVA);
        }
        volcano.clear();

        System.out.println("Dat: " + passed + "  |  Sai: " + failed);
        System.out.println(failed == 0 ? "TAT CA DAT" : "CO LOI - xem cac dong SAI o tren");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
