package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.entity.Jellyfish;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.world.BubbleVent;
import com.snakearena.world.Chunk;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * Bộ vẽ các yếu tố đặc trưng Map 2 (OceanStage), tách khỏi LayeredRenderer theo luật Vùng Đỏ:
 * - Mạch bong bóng khí (BubbleVent)
 * - Rừng tảo bẹ (KELP)
 * - Sứa điện phát quang (Jellyfish)
 * - Tia nắng xuyên nước (Sun Rays)
 */
public final class OceanRenderer {

    private static final Color VENT_HALO = new Color(56, 189, 248, 55);
    private static final Color VENT_CORE = new Color(186, 230, 253, 130);
    private static final Color BUBBLE_FILL = new Color(224, 242, 254, 110);
    private static final Color BUBBLE_RIM = new Color(255, 255, 255, 165);

    private static final Color KELP_DARK = new Color(15, 76, 58, 210);
    private static final Color KELP_MID = new Color(22, 128, 92, 220);
    private static final Color KELP_HIGHLIGHT = new Color(52, 211, 153, 175);
    private static final Color KELP_FADED_DARK = new Color(15, 76, 58, 120);
    private static final Color KELP_FADED_MID = new Color(22, 128, 92, 130);

    private static final Color JELLY_GLOW = new Color(167, 139, 250, 55);
    private static final Color JELLY_BELL = new Color(192, 132, 252, 165);
    private static final Color JELLY_CORE = new Color(243, 232, 255, 210);
    private static final Color JELLY_TENTACLE = new Color(165, 243, 252, 145);
    private static final Color JELLY_HP_BG = new Color(15, 23, 42, 170);
    private static final Color JELLY_HP_FILL = new Color(192, 132, 252);

    private static final Color SUN_RAY_COLOR = new Color(186, 230, 253, 18);

    private static final BasicStroke BUBBLE_STROKE = new BasicStroke(1.2f);
    private static final BasicStroke TENTACLE_STROKE = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke KELP_STROKE = new BasicStroke(5.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private OceanRenderer() {}

    public static void renderBubbleVents(Graphics2D g, Camera camera, List<Chunk> chunks, double time) {
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke oldStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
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

        g.setStroke(oldStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    public static void drawKelp(Graphics2D g, double cx, double cy, int w, int h,
                                double worldX, double worldY, PlayerSnake player, double time) {
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke oldStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(KELP_STROKE);

        boolean playerInside = player != null
                && Math.hypot(player.getX() - worldX, player.getY() - worldY) <= 68.0;

        Color dark = playerInside ? KELP_FADED_DARK : KELP_DARK;
        Color mid = playerInside ? KELP_FADED_MID : KELP_MID;

        double phase = worldX * 0.03 + worldY * 0.04;
        for (int blade = -2; blade <= 2; blade++) {
            double bx = cx + blade * (w * 0.14);
            double by = cy + h * 0.28;
            double bladeH = h * (0.65 + (Math.abs(blade) == 1 ? 0.18 : 0.0));
            double sway = Math.sin(time * 2.1 + phase + blade * 0.8) * 12.0;

            int midX = (int) Math.round(bx + sway * 0.45);
            int midY = (int) Math.round(by - bladeH * 0.5);
            int topX = (int) Math.round(bx + sway);
            int topY = (int) Math.round(by - bladeH);

            g.setColor(blade % 2 == 0 ? mid : dark);
            g.drawLine((int) bx, (int) by, midX, midY);
            g.drawLine(midX, midY, topX, topY);
            if (!playerInside && blade == 0) {
                g.setColor(KELP_HIGHLIGHT);
                g.fillOval(topX - 3, topY - 3, 6, 6);
            }
        }

        g.setStroke(oldStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    public static void renderJellyfishes(Graphics2D g, Camera camera, List<Jellyfish> list, double time) {
        if (list == null || list.isEmpty()) return;
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke oldStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int i = 0; i < list.size(); i++) {
            Jellyfish j = list.get(i);
            if (!j.isAlive() || !camera.isVisible(j.getX(), j.getY(), 50)) continue;
            Point2D.Double scr = camera.worldToScreen(j.getX(), j.getY());
            int sx = (int) Math.round(scr.x);
            int sy = (int) Math.round(scr.y);

            double pulse = 0.5 + 0.5 * Math.sin(j.getPulsePhase());
            int bellW = (int) Math.round(24 + pulse * 6);
            int bellH = (int) Math.round(18 - pulse * 3);

            // Vầng phát quang
            int glowR = (int) Math.round(24 + pulse * 6);
            g.setColor(JELLY_GLOW);
            g.fillOval(sx - glowR, sy - glowR, glowR * 2, glowR * 2);

            // Xúc tu uốn lượn
            g.setStroke(TENTACLE_STROKE);
            g.setColor(JELLY_TENTACLE);
            for (int t = -2; t <= 2; t++) {
                int tx0 = sx + t * 4;
                int ty0 = sy + 2;
                int wave = (int) Math.round(Math.sin(time * 5.0 + t + i) * 5.0);
                g.drawLine(tx0, ty0, tx0 + wave, ty0 + 14);
                g.drawLine(tx0 + wave, ty0 + 14, tx0 - wave / 2, ty0 + 24);
            }

            // Chuông sứa
            g.setColor(JELLY_BELL);
            g.fillArc(sx - bellW / 2, sy - bellH, bellW, bellH * 2, 0, 180);
            g.setColor(JELLY_CORE);
            g.fillOval(sx - 6, sy - bellH / 2 - 2, 12, 7);

            // Thanh HP nhỏ phía trên sứa
            int bw = 28;
            int bx = sx - bw / 2;
            int by = sy - bellH - 10;
            g.setColor(JELLY_HP_BG);
            g.fillRect(bx - 1, by - 1, bw + 2, 5);
            g.setColor(JELLY_HP_FILL);
            int fillW = (int) Math.round(bw * ((double) j.getHealth() / j.getMaxHealth()));
            g.fillRect(bx, by, fillW, 3);
        }

        g.setStroke(oldStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    public static void renderSunRays(Graphics2D g, int viewW, int viewH, double time) {
        g.setColor(SUN_RAY_COLOR);
        for (int i = 0; i < 4; i++) {
            double drift = Math.sin(time * 0.35 + i * 1.6) * 45.0;
            int xTop = (int) Math.round((i + 0.3) * (viewW * 0.25) + drift);
            int[] px = { xTop, xTop + 95, xTop + 260, xTop + 145 };
            int[] py = { 0, 0, viewH, viewH };
            g.fillPolygon(px, py, 4);
        }
    }
}
