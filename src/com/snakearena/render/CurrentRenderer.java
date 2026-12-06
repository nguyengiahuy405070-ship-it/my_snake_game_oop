package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.world.BubbleVent;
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
 * Bộ vẽ hiệu ứng dòng chảy, xoáy nước (CurrentZone) và mạch bong bóng khí (BubbleVent) cho Map 2 (OceanStage),
 * tách khỏi LayeredRenderer theo luật Vùng Đỏ.
 */
public final class CurrentRenderer {

    private static final Color FAST_COLOR = new Color(186, 230, 253, 92);
    private static final Color SLOW_COLOR = new Color(125, 211, 252, 72);
    private static final Color WHIRLPOOL_OUTER_HALO = new Color(14, 116, 144, 42);
    private static final Color WHIRLPOOL_MID_HALO = new Color(8, 145, 178, 58);
    private static final Color WHIRLPOOL_CORE_EYE = new Color(7, 48, 74, 88);
    private static final Color WHIRLPOOL_ARM_SOFT = new Color(125, 211, 252, 85);
    private static final Color WHIRLPOOL_ARM_BRIGHT = new Color(224, 242, 254, 135);
    private static final Color WHIRLPOOL_FOAM = new Color(240, 249, 255, 145);

    private static final Color VENT_HALO = new Color(56, 189, 248, 55);
    private static final Color VENT_CORE = new Color(186, 230, 253, 130);
    private static final Color BUBBLE_FILL = new Color(224, 242, 254, 110);
    private static final Color BUBBLE_RIM = new Color(255, 255, 255, 165);

    private static final BasicStroke STREAM_STROKE = new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke WHIRL_STROKE_OUTER = new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke WHIRL_STROKE_INNER = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke BUBBLE_STROKE = new BasicStroke(1.2f);

    private CurrentRenderer() {}

    public static void renderCurrentZones(Graphics2D g, Camera camera, List<Chunk> chunks, double time) {
        Composite oldComp = g.getComposite();
        Stroke oldStroke = g.getStroke();
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setStroke(STREAM_STROKE);

        for (Chunk c : chunks) {
            for (CurrentZone zone : c.getCurrentZones()) {
                double cx = zone.getX() + zone.getWidth() * 0.5;
                double cy = zone.getY() + zone.getHeight() * 0.5;
                if (!camera.isVisible(cx, cy, zone.getWidth())) continue;

                if (zone.isWhirlpool()) {
                    renderWhirlpool(g, camera, cx, cy, time);
                    g.setStroke(STREAM_STROKE);
                    continue;
                }

                boolean isFast = zone.getSpeedMultiplier() >= 1.0f;
                g.setColor(isFast ? FAST_COLOR : SLOW_COLOR);

                double dx = zone.getDx();
                double dy = zone.getDy();
                double perpX = -dy;
                double perpY = dx;
                double flowSpeed = zone.getPushSpeed();

                for (int i = 0; i < 4; i++) {
                    double seedOffset = (i - 1.5) * 26.0;
                    double phase = ((time * flowSpeed + i * 28.0) % 96.0) - 48.0;
                    double wx = cx + dx * phase + perpX * seedOffset;
                    double wy = cy + dy * phase + perpY * seedOffset;

                    Point2D.Double p1 = camera.worldToScreen(wx - dx * 13.0, wy - dy * 13.0);
                    Point2D.Double p2 = camera.worldToScreen(wx + dx * 13.0, wy + dy * 13.0);
                    g.drawLine((int) p1.x, (int) p1.y, (int) p2.x, (int) p2.y);

                    double tipX = p2.x;
                    double tipY = p2.y;
                    double backX = tipX - dx * 6.0;
                    double backY = tipY - dy * 6.0;
                    g.drawLine((int) tipX, (int) tipY, (int) (backX + perpX * 4.0), (int) (backY + perpY * 4.0));
                    g.drawLine((int) tipX, (int) tipY, (int) (backX - perpX * 4.0), (int) (backY - perpY * 4.0));
                }
            }
        }

        renderBubbleVents(g, camera, chunks, time);

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
        g.setStroke(oldStroke);
        g.setComposite(oldComp);
    }

    private static void renderWhirlpool(Graphics2D g, Camera camera, double cx, double cy, double time) {
        Point2D.Double scr = camera.worldToScreen(cx, cy);
        int sx = (int) Math.round(scr.x);
        int sy = (int) Math.round(scr.y);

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

    private static void renderBubbleVents(Graphics2D g, Camera camera, List<Chunk> chunks, double time) {
        g.setStroke(BUBBLE_STROKE);
        for (int ci = 0; ci < chunks.size(); ci++) {
            Chunk chunk = chunks.get(ci);
            List<BubbleVent> vents = chunk.getBubbleVents();
            for (int vi = 0; vi < vents.size(); vi++) {
                BubbleVent vent = vents.get(vi);
                if (!camera.isVisible(vent.getX(), vent.getY(), vent.getRadius() * 2.0)) continue;

                Point2D.Double scr = camera.worldToScreen(vent.getX(), vent.getY());
                int vx = (int) Math.round(scr.x);
                int vy = (int) Math.round(scr.y);
                int r = (int) Math.round(vent.getRadius());

                g.setColor(VENT_HALO);
                g.fillOval(vx - r, vy - r, r * 2, r * 2);
                g.setColor(VENT_CORE);
                g.fillOval(vx - r / 3, vy - r / 3, (r * 2) / 3, (r * 2) / 3);

                double ph = vent.getPhase();
                for (int b = 0; b < 5; b++) {
                    double p = (ph * 0.45 + b * 0.20) % 1.0;
                    double sway = Math.sin(time * 3.0 + b * 1.7) * 6.0;
                    int bx = vx + (int) Math.round(sway + (b - 2) * 5.0);
                    int by = vy - (int) Math.round(p * 34.0);
                    int br = 3 + (int) Math.round((1.0 - p) * 4.0);
                    g.setColor(BUBBLE_FILL);
                    g.fillOval(bx - br, by - br, br * 2, br * 2);
                    g.setColor(BUBBLE_RIM);
                    g.drawOval(bx - br, by - br, br * 2, br * 2);
                }
            }
        }
    }
}
