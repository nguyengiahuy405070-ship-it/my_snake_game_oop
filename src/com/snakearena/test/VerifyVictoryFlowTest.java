package com.snakearena.test;

import com.snakearena.entity.Boss;
import com.snakearena.render.MenuRenderer;
import com.snakearena.render.StageObjectivesRenderer;
import com.snakearena.stage.Stage;
import com.snakearena.stage.StageRegistry;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.EnumSet;
import java.util.Set;

/**
 * Kiểm tra luồng hạ gục Boss -> cập nhật tiến độ Stage -> điều kiện Victory -> UI Victory & nút điều hướng
 * cho cả 3 màn chơi (Map 1, Map 2, Map 3).
 */
public class VerifyVictoryFlowTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    private static void defeatBoss(Boss boss) {
        boss.takeDamage(boss.getMaxHealth() + 1000, null, null);
    }

    public static void main(String[] args) {
        // 1. Map 1 (ForestStage): 2 Boss (BEAR + GIANT_PYTHON)
        Stage forest = StageRegistry.get(1);
        Set<Boss.Type> defeated1 = EnumSet.noneOf(Boss.Type.class);
        check("Map 1 bat dau 0/2 Boss", forest.getDefeatedBossCount(defeated1) == 0 && !forest.isCleared(defeated1));

        Boss bear = new Boss(Boss.Type.BEAR, 0, 0);
        defeatBoss(bear);
        check("Map 1 Boss BEAR chet khi HP <= 0", !bear.isAlive() && bear.getHealth() == 0);
        defeated1.add(bear.getType());
        check("Map 1 ha BEAR -> 1/2 Boss, chua Victory", forest.getDefeatedBossCount(defeated1) == 1 && !forest.isCleared(defeated1));

        Boss python = new Boss(Boss.Type.GIANT_PYTHON, 0, 0);
        defeatBoss(python);
        check("Map 1 Boss GIANT_PYTHON chet khi HP <= 0", !python.isAlive() && python.getHealth() == 0);
        defeated1.add(python.getType());
        check("Map 1 ha du 2 Boss -> 2/2, isCleared == true", forest.getDefeatedBossCount(defeated1) == 2 && forest.isCleared(defeated1));

        // 2. Map 2 (OceanStage): 2 Boss (OCTOPUS + SWAMP_KING)
        Stage ocean = StageRegistry.get(2);
        Set<Boss.Type> defeated2 = EnumSet.noneOf(Boss.Type.class);
        check("Map 2 bat dau 0/2 Boss", ocean.getDefeatedBossCount(defeated2) == 0 && !ocean.isCleared(defeated2));

        Boss octopus = new Boss(Boss.Type.OCTOPUS, 0, 0);
        defeatBoss(octopus);
        defeated2.add(octopus.getType());
        check("Map 2 ha OCTOPUS -> 1/2 Boss, chua Victory", !octopus.isAlive() && ocean.getDefeatedBossCount(defeated2) == 1 && !ocean.isCleared(defeated2));

        Boss swampKing = new Boss(Boss.Type.SWAMP_KING, 0, 0);
        defeatBoss(swampKing);
        defeated2.add(swampKing.getType());
        check("Map 2 ha du 2 Boss -> 2/2, isCleared == true", !swampKing.isAlive() && ocean.getDefeatedBossCount(defeated2) == 2 && ocean.isCleared(defeated2));

        // 3. Map 3 (VolcanoStage): 1 Boss (VOID_DRAGON)
        Stage volcano = StageRegistry.get(3);
        Set<Boss.Type> defeated3 = EnumSet.noneOf(Boss.Type.class);
        check("Map 3 bat dau 0/1 Boss", volcano.getTotalBossCount() == 1 && volcano.getDefeatedBossCount(defeated3) == 0 && !volcano.isCleared(defeated3));

        Boss dragon = new Boss(Boss.Type.VOID_DRAGON, 0, 0);
        defeatBoss(dragon);
        defeated3.add(dragon.getType());
        check("Map 3 ha VOID_DRAGON -> 1/1, isCleared == true", !dragon.isAlive() && dragon.getHealth() == 0 && volcano.getDefeatedBossCount(defeated3) == 1 && volcano.isCleared(defeated3));

        // 4. Giao dien Victory & 3 nut dieu huong
        int w = 1280, h = 720;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        for (int stageId = 1; stageId <= 3; stageId++) {
            MenuRenderer.renderVictoryScreen(g, w, h, new Point(w / 2, h / 2 + 150), 125.0, 4500, 3, 18, 1.0, stageId);
            check("Victory title/subtitle khac rong cho Map " + stageId,
                    !StageObjectivesRenderer.getVictoryTitle(stageId).isEmpty()
                    && !StageObjectivesRenderer.getVictorySubtitle(stageId).isEmpty());
        }
        g.dispose();

        int btnW = 160, gap = 16;
        int startX = (w - (btnW * 3 + gap * 2)) / 2;
        int btnY = h / 2 + 130 + 22;
        check("Victory nut 1 (Choi lai) hitbox", MenuRenderer.getHoveredVictoryButton(w, h, new Point(startX + 80, btnY)) == 1);
        check("Victory nut 2 (Chon man khac) hitbox", MenuRenderer.getHoveredVictoryButton(w, h, new Point(startX + btnW + gap + 80, btnY)) == 2);
        check("Victory nut 3 (Menu chinh) hitbox", MenuRenderer.getHoveredVictoryButton(w, h, new Point(startX + (btnW + gap) * 2 + 80, btnY)) == 3);
        check("Victory ngoai vung nut -> 0", MenuRenderer.getHoveredVictoryButton(w, h, new Point(10, 10)) == 0);

        System.out.println("TOTAL CHECKS: " + (passed + failed) + ", FAILED: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
