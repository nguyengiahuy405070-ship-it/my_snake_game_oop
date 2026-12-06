package com.snakearena.render;

import com.snakearena.entity.Boss;
import com.snakearena.stage.Stage;
import com.snakearena.stage.StageRegistry;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;
import java.util.Set;

/**
 * Hiển thị HUD mục tiêu Boss và thông tin tiến trình Boss trên màn hình Victory/Defeat
 * đọc động từ StageRegistry (hỗ trợ đầy đủ Màn 1, Màn 2, Màn 3 và các màn mở rộng).
 */
public final class StageObjectivesRenderer {
    private static final float OBJECTIVE_BASE_ALPHA = 0.50f;
    private static final float OBJECTIVE_IDLE_ALPHA = 0.30f;
    private static final double OBJECTIVE_FADE_DELAY = 4.0;

    private static int lastBossesKilled = -1;
    private static double fadeTimer = OBJECTIVE_FADE_DELAY;
    private static float alpha = OBJECTIVE_BASE_ALPHA;

    private StageObjectivesRenderer() {}

    public static void renderHUD(Graphics2D g, int currentStage, Set<Boss.Type> defeatedBosses, List<Boss> bosses) {
        Stage stage = StageRegistry.get(currentStage);
        Boss.Type[] stageBosses = stage.getBosses();
        int totalBosses = Math.max(1, stage.getTotalBossCount());
        int bossesKilled = stage.getDefeatedBossCount(defeatedBosses);

        if (bossesKilled != lastBossesKilled) {
            lastBossesKilled = bossesKilled;
            fadeTimer = OBJECTIVE_FADE_DELAY;
            alpha = 0.88f;
        } else if (fadeTimer > 0) {
            fadeTimer -= 0.016;
            alpha = OBJECTIVE_BASE_ALPHA;
        } else {
            alpha = (float) Math.max(OBJECTIVE_IDLE_ALPHA, alpha - 0.005);
        }

        int boxW = 222;
        int boxH = Math.max(50, 34 + stageBosses.length * 14);
        int bx = 14;
        int by = 64;

        int bgAlpha = Math.max(40, (int) (alpha * 255));
        g.setColor(new Color(15, 23, 42, bgAlpha));
        g.fillRoundRect(bx, by, boxW, boxH, 6, 6);

        Color borderAccent = stage.getAccentColor();
        int borderAlpha = Math.min(255, (int) (alpha * 1.6f * 255));
        g.setColor(new Color(borderAccent.getRed(), borderAccent.getGreen(), borderAccent.getBlue(), borderAlpha));
        g.drawRoundRect(bx, by, boxW, boxH, 6, 6);

        String headerTitle = "★ MỤC TIÊU: [" + bossesKilled + "/" + totalBosses + "] BOSS";
        LayeredRenderer.drawOutlinedPixelString(g, headerTitle, bx + 8, by + 13, borderAccent,
                LayeredRenderer.HUD_TEXT_OUTLINE, LayeredRenderer.FONT_PIXEL_LABEL, LayeredRenderer.FONT_BADGE);

        for (int i = 0; i < stageBosses.length; i++) {
            Boss.Type bt = stageBosses[i];
            boolean defeated = defeatedBosses != null && defeatedBosses.contains(bt);
            boolean alive = false;
            if (bosses != null) {
                for (Boss b : bosses) {
                    if (b.isAlive() && b.getType() == bt) {
                        alive = true;
                        break;
                    }
                }
            }

            String shortName = getShortBossName(bt);
            int unlockLv = (stage.getBossForLevel(2) == bt) ? 2 : 3;
            String line;
            Color col;
            if (defeated) {
                line = "✓ [" + shortName + "]: ĐÃ HẠ GỤC";
                col = new Color(74, 222, 128);
            } else if (alive) {
                line = "⚔ [" + shortName + "]: GIAO TRANH!";
                col = new Color(239, 68, 68);
            } else {
                line = "○ [" + shortName + "]: (Chờ Lv." + unlockLv + ")";
                col = new Color(148, 163, 184);
            }
            LayeredRenderer.drawOutlinedPixelString(g, line, bx + 8, by + 27 + i * 14, col,
                    LayeredRenderer.HUD_TEXT_OUTLINE, LayeredRenderer.FONT_PIXEL_SMALL, LayeredRenderer.FONT_SMALL_BOLD);
        }

        double bossRatio = Math.min(1.0, (double) bossesKilled / totalBosses);
        int pBarX = bx + 8;
        int pBarY = by + boxH - 14;
        int pBarW = boxW - 16;
        int pBarH = 6;
        g.setColor(LayeredRenderer.HUD_BAR_BG);
        g.fillRoundRect(pBarX, pBarY, pBarW, pBarH, 4, 4);
        g.setColor(borderAccent);
        g.fillRoundRect(pBarX, pBarY, (int) Math.round(pBarW * bossRatio), pBarH, 4, 4);
        g.setColor(LayeredRenderer.HUD_BAR_BORDER);
        g.drawRoundRect(pBarX, pBarY, pBarW, pBarH, 4, 4);
    }

    public static String getVictoryTitle(int stageId) {
        return switch (stageId) {
            case 2 -> "BÁ CHỦ MÀN 2: ĐẠI DƯƠNG XANH THẲM!";
            case 3 -> "BÁ CHỦ MÀN 3: CHINH PHỤC NÚI LỬA!";
            default -> "BÁ CHỦ MÀN 1: THẢO NGUYÊN BÁT NGÁT!";
        };
    }

    public static String getVictorySubtitle(int stageId) {
        return switch (stageId) {
            case 2 -> "Đã chinh phục 2 Siêu Boss (Bạch Tuộc Cự Đại & Hải Long Cự Thần)!";
            case 3 -> "Đã hạ gục Hư Không Thần Long giữa biển dung nham & thiên thạch!";
            default -> "Đã quét sạch toàn bộ Siêu Boss (Bạch Mao Hùng & Cự Trăn)";
        };
    }

    public static String getDefeatTitle(int stageId) {
        return switch (stageId) {
            case 2 -> "BẠN ĐÃ BỊ CHÌM VÀO ĐÁY ĐẠI DƯƠNG!";
            case 3 -> "BẠN ĐÃ TAN BIẾN TRONG BIỂN DUNG NHAM!";
            default -> "BẠN ĐÃ TỬ TRẬN TRÊN THẢO NGUYÊN!";
        };
    }

    public static String getDefeatSubtitle(int stageId) {
        return switch (stageId) {
            case 2 -> "Vực thẳm biển sâu luôn chứa đựng hiểm nguy - Hãy thử lại và phục thù!";
            case 3 -> "Núi lửa rực cháy & thiên thạch không khoan nhượng - Hãy thử lại!";
            default -> "Sinh tồn hoang dã luôn tiềm ẩn rủi ro - Hãy thử lại và phục thù!";
        };
    }

    public static void renderDefeatBossSummary(Graphics2D g, int stageId, Set<Boss.Type> defeatedBosses,
                                               int col1, int col2, int statY) {
        Stage stage = StageRegistry.get(stageId);
        Boss.Type[] bosses = stage.getBosses();
        int total = stage.getTotalBossCount();
        int killed = stage.getDefeatedBossCount(defeatedBosses);

        drawStatRow(g, col2, statY, "• Tiến Độ Diệt Boss:", killed + " / " + total + " Boss", new Color(248, 113, 113));

        int rowY = statY + 46;
        for (int i = 0; i < bosses.length; i++) {
            Boss.Type bt = bosses[i];
            boolean ok = defeatedBosses != null && defeatedBosses.contains(bt);
            int xPos = (i % 2 == 0) ? col1 : col2;
            if (i > 0 && i % 2 == 0) {
                rowY += 42;
            }
            drawStatRow(g, xPos, rowY, "• " + getShortBossName(bt) + ":",
                    ok ? "ĐÃ DIỆT ✓" : "CHƯA HẠ ✕",
                    ok ? new Color(74, 222, 128) : new Color(239, 68, 68));
        }
    }

    public static String getShortBossName(Boss.Type type) {
        if (type == null) return "Boss";
        return switch (type) {
            case BEAR -> "Bạch Mao Hùng";
            case GIANT_PYTHON -> "Thái Cổ Cự Trăn";
            case OCTOPUS -> "Bạch Tuộc Cự Đại";
            case SWAMP_KING -> "Hải Long Cự Thần";
            case VOID_DRAGON -> "Hư Không Thần Long";
        };
    }

    private static void drawStatRow(Graphics2D g, int x, int y, String label, String value, Color valColor) {
        g.setFont(LayeredRenderer.FONT_BODY);
        g.setColor(new Color(148, 163, 184));
        g.drawString(label, x, y);

        g.setFont(LayeredRenderer.FONT_TITLE_CARD);
        g.setColor(valColor);
        g.drawString(value, x, y + 18);
    }
}
