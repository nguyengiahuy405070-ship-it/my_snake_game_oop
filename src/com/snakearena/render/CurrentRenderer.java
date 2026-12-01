package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.world.Chunk;
import com.snakearena.world.CurrentZone;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * Bộ vẽ hiệu ứng dòng nước & xoáy nước (CurrentZone) cho Map 2 (OceanStage), tách khỏi LayeredRenderer theo luật Vùng Đỏ.
 * Đồng bộ tốc độ hoạt ảnh với CurrentZone.getPushSpeed().
 */
public final class CurrentRenderer {

    private static final Color FAST_STREAM_SOFT = new Color(125, 211, 252, 72);
    private static final Color FAST_STREAM_CREST = new Color(224, 242, 254, 125);
    private static final Color SLOW_STREAM_SOFT = new Color(94, 234, 212, 58);
    private static final Color SLOW_STREAM_CREST = new Color(204, 251, 241, 100);

    private static final Color WHIRLPOOL_OUTER_HALO = new Color(14, 116, 144, 42);
    private static final Color WHIRLPOOL_MID_HALO = new Color(8, 145, 178, 58);
    private static final Color WHIRLPOOL_CORE_EYE = new Color(7, 48, 74, 88);
    private static final Color WHIRLPOOL_ARM_SOFT = new Color(125, 211, 252, 85);
    private static final Color WHIRLPOOL_ARM_BRIGHT = new Color(224, 242, 254, 135);
    private static final Color WHIRLPOOL_FOAM = new Color(240, 249, 255, 145);

    private static final BasicStroke STREAM_STROKE_SOFT = new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke STREAM_STROKE_CREST = new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke WHIRL_STROKE_OUTER = new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke WHIRL_STROKE_INNER = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private CurrentRenderer() {}

    public static void renderCurrentZones(Graphics2D g, Camera camera, List<Chunk> chunks, double time) {
        Composite oldComp = g.getComposite();
        Stroke oldStroke = g.getStroke();
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (Chunk c : chunks) {
            for (CurrentZone zone : c.getCurrentZones()) {
                double cx = zone.getX() + zone.getWidth() * 0.5;
                double cy = zone.getY() + zone.getHeight() * 0.5;
                if (!camera.isVisible(cx, cy, zone.getWidth())) continue;

                if (zone.isWhirlpool()) {
                    renderWhirlpool(g, camera, cx, cy, time);
                    continue;
                }

                renderWaterStream(g, camera, zone, cx, cy, time);
            }
        }

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
        g.setStroke(oldStroke);
        g.setComposite(oldComp);

        OceanRenderer.renderBubbleVents(g, camera, chunks, time);
    }

    private static void renderWaterStream(Graphics2D g, Camera camera, CurrentZone zone,
                                          double cx, double cy, double time) {
        boolean isFast = zone.getSpeedMultiplier() >= 1.0f;
        Color softColor = isFast ? FAST_STREAM_SOFT : SLOW_STREAM_SOFT;
        Color crestColor = isFast ? FAST_STREAM_CREST : SLOW_STREAM_CREST;

        double dx = zone.getDx();
        double dy = zone.getDy();
        double perpX = -dy;
        double perpY = dx;
        double flowSpeed = zone.getPushSpeed();

        final int ribbonCount = 3;
        final int steps = 6;

        for (int i = 0; i < ribbonCount; i++) {
            double laneOffset = (i - 1.0) * 32.0;
            double phase = ((time * flowSpeed + i * 34.0) % 92.0) - 46.0;
            double baseX = cx + dx * phase + perpX * laneOffset;
            double baseY = cy + dy * phase + perpY * laneOffset;

            int prevX = 0;
            int prevY = 0;
            int headStartX = 0;
            int headStartY = 0;
            int headEndX = 0;
            int headEndY = 0;

            g.setStroke(STREAM_STROKE_SOFT);
            g.setColor(softColor);

            for (int s = 0; s <= steps; s++) {
                double t = (double) s / steps; // 0 (đuôi) -> 1 (đầu dải nước)
                double u = (t - 0.5) * 40.0;
                double wave = Math.sin(u * 0.16 - time * (isFast ? 4.5 : 2.5) + i * 2.1) * 4.2;
                double wx = baseX + dx * u + perpX * wave;
                double wy = baseY + dy * u + perpY * wave;

                Point2D.Double scr = camera.worldToScreen(wx, wy);
                int sx = (int) Math.round(scr.x);
                int sy = (int) Math.round(scr.y);

                if (s > 0) {
                    g.drawLine(prevX, prevY, sx, sy);
                }
                if (s == steps - 2) {
                    headStartX = sx;
                    headStartY = sy;
                } else if (s == steps) {
                    headEndX = sx;
                    headEndY = sy;
                }
                prevX = sx;
                prevY = sy;
            }

            // Vệt bọt sáng nhẹ ở phần đầu dải sóng giúp nhận biết chiều chảy tự nhiên
            g.setStroke(STREAM_STROKE_CREST);
            g.setColor(crestColor);
            g.drawLine(headStartX, headStartY, headEndX, headEndY);
        }
    }

    private static void renderWhirlpool(Graphics2D g, Camera camera, double cx, double cy, double time) {
        Point2D.Double scr = camera.worldToScreen(cx, cy);
        int sx = (int) Math.round(scr.x);
        int sy = (int) Math.round(scr.y);

        // 1. Vùng nước sâu mờ mềm ở tâm xoáy (3 lớp)
        double breathe = 1.0 + 0.05 * Math.sin(time * 2.4 + cx * 0.01);
        int rOuter = (int) Math.round(52 * breathe);
        int rMid = (int) Math.round(32 * breathe);
        int rEye = (int) Math.round(13 * breathe);

        g.setColor(WHIRLPOOL_OUTER_HALO);
        g.fillOval(sx - rOuter, sy - rOuter, rOuter * 2, rOuter * 2);
        g.setColor(WHIRLPOOL_MID_HALO);
        g.fillOval(sx - rMid, sy - rMid, rMid * 2, rMid * 2);
        g.setColor(WHIRLPOOL_CORE_EYE);
        g.fillOval(sx - rEye, sy - rEye, rEye * 2, rEye * 2);

        // 2. 3 cánh xoáy ốc mượt mà cuộn vào tâm
        double baseAngle = time * 2.4 + (cx + cy) * 0.01;
        final int segments = 12;
        for (int arm = 0; arm < 3; arm++) {
            double armOffset = arm * (Math.PI * 2.0 / 3.0);
            int prevX = 0;
            int prevY = 0;
            for (int s = 0; s <= segments; s++) {
                double t = (double) s / segments;
                double radius = 50.0 * (1.0 - t * 0.78) * breathe;
                double ang = baseAngle + armOffset + t * Math.PI * 1.45;
                int px = sx + (int) Math.round(Math.cos(ang) * radius);
                int py = sy + (int) Math.round(Math.sin(ang) * radius);
                if (s > 0) {
                    if (s < 7) {
                        g.setStroke(WHIRL_STROKE_OUTER);
                        g.setColor(WHIRLPOOL_ARM_SOFT);
                    } else {
                        g.setStroke(WHIRL_STROKE_INNER);
                        g.setColor(WHIRLPOOL_ARM_BRIGHT);
                    }
                    g.drawLine(prevX, prevY, px, py);
                }
                prevX = px;
                prevY = py;
            }
        }

        // 3. Hạt bọt nước nhỏ trôi theo vòng xoáy
        g.setColor(WHIRLPOOL_FOAM);
        for (int i = 0; i < 6; i++) {
            double orbitPhase = (time * 1.15 + i * 0.166) % 1.0;
            double r = 46.0 * (1.0 - orbitPhase * 0.72);
            double ang = baseAngle + i * (Math.PI / 3.0) + orbitPhase * Math.PI * 1.6;
            int fx = sx + (int) Math.round(Math.cos(ang) * r);
            int fy = sy + (int) Math.round(Math.sin(ang) * r);
            int size = (orbitPhase < 0.5) ? 3 : 2;
            g.fillOval(fx - 1, fy - 1, size, size);
        }
    }
}
