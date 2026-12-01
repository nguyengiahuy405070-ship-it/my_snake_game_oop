package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.world.Chunk;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Bộ vẽ dung nham và đá chắn núi lửa (Map 3: VolcanoStage), tách khỏi LayeredRenderer theo luật Vùng Đỏ:
 * - Tách 2 vòng lặp (viền mọi chunk trước, lõi mọi chunk sau) để không tạo vạch tối tại biên chunk.
 * - Dùng bảng tra màu (LUT) cấp phát sẵn (ZERO-GC, không new Color mỗi frame).
 */
public final class LavaRenderer {

    private static final int LUT_SIZE = 32;
    private static final Color SCORCHED_RIM = new Color(46, 18, 12, 225);
    private static final Color ROCK_TINT = new Color(24, 16, 20, 115);
    private static final Color ROCK_BASE = new Color(41, 37, 42);
    private static final Color ROCK_HIGHLIGHT = new Color(68, 60, 68);
    private static final Color ROCK_CRACK = new Color(249, 115, 22, 175);
    private static final BasicStroke CRACK_STROKE = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private static final Color[] LAVA_CORE_LUT = new Color[LUT_SIZE];
    private static final Color[] LAVA_BRIGHT_LUT = new Color[LUT_SIZE];

    static {
        for (int i = 0; i < LUT_SIZE; i++) {
            double pulse = (double) i / (LUT_SIZE - 1);
            int green = 58 + (int) Math.round(pulse * 78.0);
            int coreAlpha = 85 + (int) Math.round(pulse * 110.0);
            LAVA_CORE_LUT[i] = new Color(242, green, 16);
            LAVA_BRIGHT_LUT[i] = new Color(253, 224, 71, coreAlpha);
        }
    }

    private LavaRenderer() {}

    public static void renderLavaPools(Graphics2D g, Camera camera, List<Chunk> chunks, double time) {
        // Lớp 1: Viền đá cháy sém cho TẤT CẢ chunk trước (tránh viền chunk sau đè lên lõi chunk trước)
        g.setColor(SCORCHED_RIM);
        for (int ci = 0; ci < chunks.size(); ci++) {
            Chunk chunk = chunks.get(ci);
            if (!chunk.hasLava()) continue;
            double cwx = chunk.getWorldX();
            double cwy = chunk.getWorldY();
            if (!camera.isVisible(cwx + chunk.getSize() * 0.5, cwy + chunk.getSize() * 0.5, chunk.getSize())) {
                continue;
            }
            List<Chunk.LavaTileRun> runs = chunk.getLavaRuns();
            for (int i = 0; i < runs.size(); i++) {
                Chunk.LavaTileRun run = runs.get(i);
                Point2D.Double scr = camera.worldToScreen(cwx + run.rx, cwy + run.ry);
                g.fillRect((int) Math.round(scr.x) - 3, (int) Math.round(scr.y) - 3, run.rw + 6, run.rh + 6);
            }
        }

        // Lớp 2: Lõi dung nham cam-đỏ sôi cho TẤT CẢ chunk sau (ZERO-GC qua LUT)
        for (int ci = 0; ci < chunks.size(); ci++) {
            Chunk chunk = chunks.get(ci);
            if (!chunk.hasLava()) continue;
            double cwx = chunk.getWorldX();
            double cwy = chunk.getWorldY();
            if (!camera.isVisible(cwx + chunk.getSize() * 0.5, cwy + chunk.getSize() * 0.5, chunk.getSize())) {
                continue;
            }
            List<Chunk.LavaTileRun> runs = chunk.getLavaRuns();
            for (int i = 0; i < runs.size(); i++) {
                Chunk.LavaTileRun run = runs.get(i);
                double wx = cwx + run.rx;
                double wy = cwy + run.ry;
                Point2D.Double scr = camera.worldToScreen(wx, wy);
                int sx = (int) Math.round(scr.x);
                int sy = (int) Math.round(scr.y);

                double pulse = 0.5 + 0.5 * Math.sin(time * 3.2 + (wx + wy) * 0.025);
                int lutIdx = Math.max(0, Math.min(LUT_SIZE - 1, (int) Math.round(pulse * (LUT_SIZE - 1))));
                g.setColor(LAVA_CORE_LUT[lutIdx]);
                g.fillRect(sx, sy, run.rw, run.rh);

                if (run.rw >= 16 && run.rh >= 8) {
                    g.setColor(LAVA_BRIGHT_LUT[lutIdx]);
                    g.fillRect(sx + 3, sy + 2, run.rw - 6, Math.max(2, run.rh - 4));
                }
            }
        }
    }

    public static void drawVolcanicRock(Graphics2D g, double cx, double cy, int w, int h, int variant) {
        BufferedImage stoneImg = AssetManager.getImage("stone_block");
        int x0 = (int) Math.round(cx - w * 0.5);
        int y0 = (int) Math.round(cy - h * 0.5);

        if (stoneImg != null) {
            g.drawImage(stoneImg, x0, y0, w, h, null);
            g.setColor(ROCK_TINT);
            g.fillRoundRect(x0 + 2, y0 + 2, w - 4, h - 4, 10, 10);
        } else {
            g.setColor(ROCK_BASE);
            g.fillRoundRect(x0, y0, w, h, 14, 14);
            g.setColor(ROCK_HIGHLIGHT);
            g.fillRoundRect(x0 + 4, y0 + 3, w - 10, h - 10, 10, 10);
        }

        Stroke oldStroke = g.getStroke();
        g.setStroke(CRACK_STROKE);
        g.setColor(ROCK_CRACK);
        int ox = (variant % 2 == 0) ? -4 : 4;
        g.drawLine((int) cx + ox - 8, (int) cy - 4, (int) cx + ox, (int) cy + 2);
        g.drawLine((int) cx + ox, (int) cy + 2, (int) cx + ox + 9, (int) cy + 7);
        g.setStroke(oldStroke);
    }
}
