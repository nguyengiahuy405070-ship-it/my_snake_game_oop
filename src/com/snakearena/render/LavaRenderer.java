package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.world.Chunk;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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

        // Lớp 3: Mạch nứt phun nhiệt (ThermalVent) trên nền đá khô
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke oldStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int ci = 0; ci < chunks.size(); ci++) {
            Chunk chunk = chunks.get(ci);
            List<com.snakearena.world.ThermalVent> vents = chunk.getThermalVents();
            for (int vi = 0; vi < vents.size(); vi++) {
                com.snakearena.world.ThermalVent vent = vents.get(vi);
                if (!camera.isVisible(vent.getX(), vent.getY(), vent.getRadius() * 2.5)) continue;
                renderThermalVent(g, camera, vent, time);
            }
        }

        g.setStroke(oldStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    private static final Color VENT_SOOT_HALO = new Color(24, 14, 14, 110);
    private static final Color VENT_CRATER_RIM = new Color(56, 40, 38, 220);
    private static final Color VENT_CRATER_INNER = new Color(26, 15, 16, 235);
    private static final Color VENT_WARN_RING = new Color(251, 146, 60, 145);
    private static final Color VENT_WARN_HALO = new Color(249, 115, 22, 55);
    private static final Color VENT_PLUME_OUTER = new Color(239, 68, 68, 95);
    private static final Color VENT_PLUME_MID = new Color(249, 115, 22, 160);
    private static final Color VENT_PLUME_CORE = new Color(254, 240, 138, 210);
    private static final Color VENT_STEAM_PUFF = new Color(253, 186, 116, 115);
    private static final BasicStroke VENT_RING_STROKE = new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke VENT_CRACK_STROKE = new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private static void renderThermalVent(Graphics2D g, Camera camera,
                                          com.snakearena.world.ThermalVent vent, double time) {
        Point2D.Double scr = camera.worldToScreen(vent.getX(), vent.getY());
        int vx = (int) Math.round(scr.x);
        int vy = (int) Math.round(scr.y);
        int r = (int) Math.round(vent.getRadius());

        // 1. Nền miệng núi lửa nhỏ nhiều lớp mềm mại
        int sootR = (int) Math.round(r * 1.15);
        int rimR = (int) Math.round(r * 0.72);
        int innerR = (int) Math.round(r * 0.40);

        g.setColor(VENT_SOOT_HALO);
        g.fillOval(vx - sootR, vy - sootR, sootR * 2, sootR * 2);
        g.setColor(VENT_CRATER_RIM);
        g.fillOval(vx - rimR, vy - rimR, rimR * 2, rimR * 2);
        g.setColor(VENT_CRATER_INNER);
        g.fillOval(vx - innerR, vy - innerR, innerR * 2, innerR * 2);

        // 2. Các nhánh khe nứt dung nham tỏa ra từ tâm
        g.setStroke(VENT_CRACK_STROKE);
        double pulse = 0.5 + 0.5 * Math.sin(time * 4.0 + vent.getX() * 0.05);
        int lutIdx = Math.max(0, Math.min(LUT_SIZE - 1, (int) Math.round(pulse * (LUT_SIZE - 1))));
        g.setColor(vent.isTelegraphing() ? LAVA_CORE_LUT[lutIdx] : ROCK_CRACK);
        g.drawLine(vx, vy, vx - 14, vy - 7);
        g.drawLine(vx, vy, vx + 15, vy - 5);
        g.drawLine(vx, vy, vx - 6, vy + 14);
        g.drawLine(vx, vy, vx + 10, vy + 12);

        // 3. Trạng thái cảnh báo hoặc phun nhiệt
        if (vent.isErupting()) {
            double prog = vent.getPhaseProgress();
            double shimmer = 1.0 + 0.08 * Math.sin(time * 18.0);
            int rOuter = (int) Math.round(r * 1.05 * shimmer);
            int rMid = (int) Math.round(r * 0.72 * shimmer);
            int rCore = (int) Math.round(r * 0.38 * shimmer);

            g.setColor(VENT_PLUME_OUTER);
            g.fillOval(vx - rOuter, vy - rOuter, rOuter * 2, rOuter * 2);
            g.setColor(VENT_PLUME_MID);
            g.fillOval(vx - rMid, vy - rMid, rMid * 2, rMid * 2);
            g.setColor(VENT_PLUME_CORE);
            g.fillOval(vx - rCore, vy - rCore, rCore * 2, rCore * 2);

            // Hạt tàn lửa & hơi nóng bay tỏa lên nhẹ nhàng
            g.setColor(VENT_STEAM_PUFF);
            for (int i = 0; i < 5; i++) {
                double p = (prog * 3.0 + i * 0.2) % 1.0;
                double ang = i * (Math.PI * 2.0 / 5.0) + time * 1.2;
                int px = vx + (int) Math.round(Math.cos(ang) * r * 0.45 * p);
                int py = vy - (int) Math.round(p * 26.0) + (int) Math.round(Math.sin(ang) * r * 0.25 * p);
                int puffR = 4 + (int) Math.round((1.0 - p) * 5.0);
                g.fillOval(px - puffR, py - puffR, puffR * 2, puffR * 2);
            }
        } else if (vent.isTelegraphing()) {
            double warnPulse = 0.5 + 0.5 * Math.sin(time * 14.0);
            int rWarn = (int) Math.round(r * (0.82 + 0.18 * warnPulse));
            g.setColor(VENT_WARN_HALO);
            g.fillOval(vx - r, vy - r, r * 2, r * 2);
            g.setStroke(VENT_RING_STROKE);
            g.setColor(VENT_WARN_RING);
            g.drawOval(vx - rWarn, vy - rWarn, rWarn * 2, rWarn * 2);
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
