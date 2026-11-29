package com.snakearena.test;

import com.snakearena.core.Config;
import com.snakearena.world.Chunk;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.CoralReef;
import com.snakearena.world.CurrentZone;
import com.snakearena.world.WorldProp;

/**
 * Kiểm tra Địa hình & Môi trường (Map 1, 2, 3):
 * 1. COVER_BUSH ẩn thân được và không gây va chạm cứng.
 * 2. CurrentZone có speedMultiplier hợp lệ (1.4f / 0.6f) và không đè lên lõi san hô.
 * 3. VOLCANIC_ROCK gây va chạm cứng và isSafeGround() trả về false.
 * 4. Điểm spawn (0, 0) trên Map 3 luôn an toàn (isOnLava(0, 0) == false).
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

        // 2. Map 2: CurrentZone -> speedMultiplier (1.4f / 0.6f) và không đè lên lõi san hô
        ChunkManager ocean = new ChunkManager(2);
        int zoneCount = 0;
        boolean allMultValid = true;
        boolean anyOverlapsCoralCore = false;
        for (int cx = -4; cx <= 4; cx++) {
            for (int cy = -4; cy <= 4; cy++) {
                Chunk c = ocean.getOrCreateChunk(cx, cy);
                for (CurrentZone z : c.getCurrentZones()) {
                    zoneCount++;
                    float mult = z.getSpeedMultiplier();
                    if (Math.abs(mult - 1.4f) > 1e-5f && Math.abs(mult - 0.6f) > 1e-5f) {
                        allMultValid = false;
                    }
                    double zx = z.getX() + z.getWidth() * 0.5;
                    double zy = z.getY() + z.getHeight() * 0.5;
                    for (CoralReef reef : c.getCoralReefs()) {
                        if (reef.isCollidingWithCore(zx, zy, 24.0)) {
                            anyOverlapsCoralCore = true;
                        }
                    }
                }
            }
        }
        check("Map 2 sinh duoc CurrentZone", zoneCount > 0);
        check("CurrentZone speedMultiplier la 1.4f hoac 0.6f", allMultValid);
        check("CurrentZone khong de len loi san ho", !anyOverlapsCoralCore);
        ocean.clear();

        // 3 & 4. Map 3: VOLCANIC_ROCK va cham cung & diem spawn (0, 0) an toan khoi dung nham
        ChunkManager volcano = new ChunkManager(3);
        volcano.getOrCreateChunk(0, 0);
        check("Map 3 spawn (0, 0) khong co dung nham", !volcano.isOnLava(0, 0));
        check("Map 3 spawn (0, 0) khong co nuoc", !volcano.isInWater(0, 0));
        check("Map 3 vung an toan LAVA_SPAWN_SAFE_RADIUS",
                !volcano.isOnLava(Config.World.LAVA_SPAWN_SAFE_RADIUS * 0.5, 0)
                        && !volcano.isOnLava(0, -Config.World.LAVA_SPAWN_SAFE_RADIUS * 0.5));
        check("Map 3 isSafeGround(0, 0, 10) == true", volcano.isSafeGround(0, 0, 10.0));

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
        }
        volcano.clear();

        System.out.println("Dat: " + passed + "  |  Sai: " + failed);
        System.out.println(failed == 0 ? "TAT CA DAT" : "CO LOI - xem cac dong SAI o tren");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
