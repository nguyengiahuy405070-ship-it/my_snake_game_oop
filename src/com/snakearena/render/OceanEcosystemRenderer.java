package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.AISnake;
import com.snakearena.entity.OceanEcosystem;
import com.snakearena.entity.PlayerSnake;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

/**
 * Vẽ các sinh vật đặc trưng Map 2 (Sứa Điện, Cá Nóc Gai, Rùa Biển Giáp San Hô).
 */
public final class OceanEcosystemRenderer {
    private static final Color JELLY_BELL_OUTER = new Color(56, 189, 248, 175);
    private static final Color JELLY_BELL_CORE  = new Color(186, 230, 253, 215);
    private static final Color JELLY_CHARGE_COL = new Color(250, 204, 21, 200);
    private static final Color JELLY_SHOCK_FILL = new Color(56, 189, 248, 55);
    private static final Color JELLY_SHOCK_RING = new Color(250, 204, 21, 225);

    private static final Color TURTLE_AURA_FILL = new Color(52, 211, 153, 38);
    private static final Color TURTLE_AURA_RING = new Color(110, 231, 183, 145);
    private static final Stroke RING_STROKE = new BasicStroke(2.0f);

    private OceanEcosystemRenderer() {}

    public static void render(Graphics2D g, Camera camera, OceanEcosystem eco, PlayerSnake player, double time) {
        if (eco == null || camera == null) return;
        Stroke oldStroke = g.getStroke();

        // 1. Rùa Biển Giáp San Hô (vẽ trước để aura nằm dưới các sinh vật khác)
        for (OceanEcosystem.ReefTurtle t : eco.getTurtles()) {
            if (!camera.isVisible(t.getX(), t.getY(), 100)) continue;
            drawReefTurtle(g, camera, t, time);
        }

        // 2. Cá Nóc Gai
        for (OceanEcosystem.Pufferfish pf : eco.getPufferfishes()) {
            if (!pf.isAlive() || !camera.isVisible(pf.getX(), pf.getY(), 50)) continue;
            drawPufferfish(g, camera, pf);
        }

        // 3. Sứa Điện Biển Sâu
        for (OceanEcosystem.ElectricJellyfish j : eco.getJellyfishes()) {
            if (!j.isAlive() || !camera.isVisible(j.getX(), j.getY(), 80)) continue;
            drawJellyfish(g, camera, j, time);
        }

        g.setStroke(oldStroke);
    }

    private static void drawReefTurtle(Graphics2D g, Camera camera, OceanEcosystem.ReefTurtle t, double time) {
        Point2D.Double pos = camera.worldToScreen(t.getX(), t.getY());
        int cx = (int) Math.round(pos.x);
        int cy = (int) Math.round(pos.y);

        int auraR = (int) Math.round(Config.OceanCreatures.TURTLE_AURA_RADIUS);
        g.setColor(TURTLE_AURA_FILL);
        g.fillOval(cx - auraR, cy - auraR, auraR * 2, auraR * 2);
        g.setColor(TURTLE_AURA_RING);
        g.setStroke(RING_STROKE);
        g.drawOval(cx - auraR, cy - auraR, auraR * 2, auraR * 2);

        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(t.getAngle());

        double paddle = Math.sin(t.getAnimTimer() * 3.0) * 4.0;
        // 4 vây chèo
        g.setColor(new Color(21, 128, 61));
        g.fillOval(4, (int) (-22 - paddle * 0.4), 12, 10);
        g.fillOval(4, (int) (12 + paddle * 0.4), 12, 10);
        g.fillOval(-18, -17, 10, 8);
        g.fillOval(-18, 9, 10, 8);

        // Đầu rùa
        g.setColor(new Color(34, 197, 94));
        g.fillOval(14, -7, 14, 14);
        g.setColor(Color.BLACK);
        g.fillRect(22, -4, 2, 2);
        g.fillRect(22, 2, 2, 2);

        // Mai rùa & cụm san hô nhỏ mọc trên mai
        g.setColor(new Color(15, 118, 110));
        g.fillOval(-20, -16, 38, 32);
        g.setColor(new Color(20, 184, 166));
        g.fillOval(-16, -12, 30, 24);
        g.setColor(new Color(244, 114, 182));
        g.fillOval(-8, -7, 8, 8);
        g.setColor(new Color(250, 204, 21));
        g.fillOval(2, -3, 7, 7);
        g.setColor(new Color(56, 189, 248));
        g.fillOval(-4, 3, 6, 6);

        g.setTransform(old);

        if (t.isPlayerInAura()) {
            LayeredRenderer.drawOutlinedPixelString(
                    g, "✦ MAI SAN HÔ (+10 MP/s | -25% HẢI ÂU | -50% DÒNG)", cx - 108, cy - auraR - 6,
                    new Color(134, 239, 172), LayeredRenderer.HUD_TEXT_OUTLINE,
                    LayeredRenderer.FONT_PIXEL_SMALL, LayeredRenderer.FONT_SMALL_BOLD);
        }
    }

    private static void drawPufferfish(Graphics2D g, Camera camera, OceanEcosystem.Pufferfish pf) {
        Point2D.Double pos = camera.worldToScreen(pf.getX(), pf.getY());
        int cx = (int) Math.round(pos.x);
        int cy = (int) Math.round(pos.y);

        boolean puffed = pf.getState() == OceanEcosystem.Pufferfish.State.PUFFED;
        boolean puffing = pf.getState() == OceanEcosystem.Pufferfish.State.PUFFING;
        double scale = puffed ? 1.65 : (puffing ? 1.25 : 1.0);
        int r = (int) Math.round(12.0 * scale);

        if (puffing || puffed) {
            g.setColor(puffed ? new Color(239, 68, 68, 185) : new Color(250, 204, 21, 185));
            g.setStroke(RING_STROKE);
            g.drawOval(cx - r - 5, cy - r - 5, (r + 5) * 2, (r + 5) * 2);
        }

        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(pf.getAngle());

        if (puffed || puffing) {
            g.setColor(new Color(254, 240, 138));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI * 0.25;
                int sx = (int) Math.round(Math.cos(a) * (r + 5));
                int sy = (int) Math.round(Math.sin(a) * (r + 5));
                g.drawLine(0, 0, sx, sy);
            }
        }

        // Thân cá nóc
        g.setColor(new Color(161, 98, 7));
        g.fillOval(-r - 1, -r + 1, r * 2 + 2, r * 2 - 2);
        g.setColor(puffed ? new Color(251, 191, 36) : new Color(250, 204, 21));
        g.fillOval(-r, -r + 2, r * 2, r * 2 - 4);
        g.setColor(new Color(254, 249, 195));
        g.fillOval(-r + 3, 1, r * 2 - 6, r - 3);

        // Đuôi & mắt
        g.setColor(new Color(234, 179, 8));
        g.fillPolygon(new int[]{ -r, -r - 7, -r - 7 }, new int[]{ 0, -5, 5 }, 3);
        g.setColor(Color.BLACK);
        g.fillOval(r - 7, -5, 4, 4);
        g.fillOval(r - 7, 1, 4, 4);

        g.setTransform(old);
    }

    private static void drawJellyfish(Graphics2D g, Camera camera, OceanEcosystem.ElectricJellyfish j, double time) {
        Point2D.Double pos = camera.worldToScreen(j.getX(), j.getY());
        int cx = (int) Math.round(pos.x);
        int cy = (int) Math.round(pos.y);

        if (j.isWeakened()) {
            g.setColor(new Color(168, 85, 247, 170));
            g.setStroke(RING_STROKE);
            g.drawOval(cx - 20, cy - 20, 40, 40);
        } else if (j.getPhase() == OceanEcosystem.ElectricJellyfish.Phase.SHOCKING) {
            int sr = (int) Math.round(Config.OceanCreatures.JELLYFISH_SHOCK_RADIUS);
            g.setColor(JELLY_SHOCK_FILL);
            g.fillOval(cx - sr, cy - sr, sr * 2, sr * 2);
            g.setColor(JELLY_SHOCK_RING);
            g.setStroke(RING_STROKE);
            g.drawOval(cx - sr, cy - sr, sr * 2, sr * 2);
        } else if (j.getPhase() == OceanEcosystem.ElectricJellyfish.Phase.CHARGING) {
            int cr = 26 + (int) Math.round(Math.sin(time * 18.0) * 4.0);
            g.setColor(JELLY_CHARGE_COL);
            g.setStroke(RING_STROKE);
            g.drawOval(cx - cr, cy - cr, cr * 2, cr * 2);
        }

        double pulse = Math.sin(j.getAnimTimer() * 3.2);
        int bw = (int) Math.round(28 + pulse * 3);
        int bh = (int) Math.round(20 - pulse * 2);

        // Xúc tu phát sáng phía dưới
        g.setColor(j.isShieldActive() ? JELLY_CHARGE_COL : JELLY_BELL_OUTER);
        for (int i = -2; i <= 2; i++) {
            int tx = cx + i * 5;
            int sway = (int) Math.round(Math.sin(time * 4.5 + i) * 3.0);
            g.drawLine(tx, cy + 4, tx + sway, cy + 19);
        }

        // Dù sứa trong suốt
        g.setColor(JELLY_BELL_OUTER);
        g.fillArc(cx - bw / 2, cy - bh / 2, bw, bh, 0, 180);
        g.setColor(j.isShieldActive() ? new Color(254, 240, 138, 220) : JELLY_BELL_CORE);
        g.fillArc(cx - bw / 2 + 4, cy - bh / 2 + 3, bw - 8, bh - 5, 0, 180);

        // Thanh máu nhỏ nếu bị thương
        if (j.getHealth() < j.getMaxHealth()) {
            int barW = 32;
            int bx = cx - barW / 2;
            int by = cy - bh / 2 - 8;
            g.setColor(new Color(15, 23, 42, 200));
            g.fillRect(bx - 1, by - 1, barW + 2, 5);
            double ratio = Math.max(0.0, Math.min(1.0, (double) j.getHealth() / j.getMaxHealth()));
            g.setColor(new Color(56, 189, 248));
            g.fillRect(bx, by, (int) Math.round(barW * ratio), 3);
        }
    }

    /**
     * Vẽ Cá Mập Map 2 với thân uốn sóng sin theo tốc độ bơi, vệt sóng chữ V phía sau,
     * và cảnh báo đỏ mờ khi lấy đà chuẩn bị lao cắn (LUNGE windup).
     */
    public static void drawShark(Graphics2D g, Camera camera, AISnake shark) {
        if (shark == null || camera == null) return;
        Point2D.Double pos = camera.worldToScreen(shark.getX(), shark.getY());
        AffineTransform old = g.getTransform();
        Stroke oldStroke = g.getStroke();
        g.translate(pos.x, pos.y);
        g.rotate(shark.getAngle());

        double phase = shark.getSwimPhase();
        boolean windup = shark.isSharkLungeWindup();
        boolean dashing = shark.isSharkLungeDashing();
        double amp = dashing ? 1.55 : (windup ? 0.55 : 1.0);

        // Độ lệch sóng sin dọc theo thân cá mập (đầu lắc nhẹ -> thân giữa -> cuống đuôi -> vây đuôi)
        double headOff = Math.sin(phase) * 2.0 * amp;
        double midOff = Math.sin(phase - 1.1) * 4.5 * amp;
        double pedOff = Math.sin(phase - 2.1) * 8.5 * amp;
        double tailTipOff = Math.sin(phase - 3.0) * 14.0 * amp;

        // 1. Cảnh báo chuẩn bị lao cắn (LUNGE windup): đường chỉ hướng mờ + nháy đỏ ở mũi
        if (windup) {
            double pulse = 0.5 + 0.5 * Math.sin(shark.getSlitherTime() * 24.0);
            g.setColor(new Color(239, 68, 68, (int) (75 + pulse * 85)));
            g.setStroke(RING_STROKE);
            g.drawLine(36, (int) headOff, 145, 0);
            g.fillOval(30, (int) headOff - 7, 14, 14);
        }

        // 2. Vệt sóng trắng chữ V & bọt nước phía sau đuôi khi bơi nhanh / lao táp
        if (shark.getSpeed() > 88.0 || dashing) {
            int wakeAlpha = dashing ? 175 : 110;
            g.setColor(new Color(224, 242, 254, wakeAlpha));
            g.setStroke(RING_STROKE);
            g.drawLine(-28, (int) (pedOff - 6), -66 - (dashing ? 18 : 0), (int) (tailTipOff - 22));
            g.drawLine(-28, (int) (pedOff + 6), -66 - (dashing ? 18 : 0), (int) (tailTipOff + 22));
            g.drawArc(-62, (int) (-14 + tailTipOff * 0.7), 38, 28, 130, 100);
        }

        // 3. Vây đuôi cá mập (Caudal Fin) quẫy nhịp nhàng theo sóng sin
        g.setColor(new Color(30, 41, 59));
        int[] tailX = { -26, -54, -44, -52 };
        int[] tailY = { (int) pedOff, (int) (-18 + tailTipOff), (int) tailTipOff, (int) (15 + tailTipOff) };
        g.fillPolygon(tailX, tailY, 4);
        g.setColor(new Color(51, 65, 85));
        int[] tailInX = { -26, -51, -43, -49 };
        int[] tailInY = { (int) pedOff, (int) (-15 + tailTipOff), (int) tailTipOff, (int) (12 + tailTipOff) };
        g.fillPolygon(tailInX, tailInY, 4);

        // 4. Hai vây ngực (Pectoral Fins) xòe rộng theo nhịp bơi
        int finFlex = (int) Math.round(Math.sin(phase - 0.5) * 3.0 * amp);
        g.setColor(new Color(51, 65, 85));
        g.fillPolygon(new int[]{ -2, -18, 8 }, new int[]{ (int) (-10 + midOff * 0.5), -28 - finFlex, (int) (-10 + midOff * 0.5) }, 3);
        g.fillPolygon(new int[]{ -2, -18, 8 }, new int[]{ (int) (10 + midOff * 0.5), 28 + finFlex, (int) (10 + midOff * 0.5) }, 3);
        g.setColor(new Color(30, 41, 59));
        g.drawPolygon(new int[]{ -2, -18, 8 }, new int[]{ (int) (-10 + midOff * 0.5), -28 - finFlex, (int) (-10 + midOff * 0.5) }, 3);
        g.drawPolygon(new int[]{ -2, -18, 8 }, new int[]{ (int) (10 + midOff * 0.5), 28 + finFlex, (int) (10 + midOff * 0.5) }, 3);

        // 5. Thân cá mập chia khớp uốn lượn mượt (đuôi sau -> thân giữa -> đầu)
        // Khớp cuống đuôi
        g.setColor(new Color(15, 23, 42));
        g.fillOval(-36, (int) (pedOff - 9), 26, 18);
        g.setColor(new Color(51, 65, 85));
        g.fillOval(-34, (int) (pedOff - 8), 24, 16);

        // Khớp thân giữa
        g.setColor(new Color(15, 23, 42));
        g.fillOval(-20, (int) (midOff - 14), 40, 28);
        g.setColor(new Color(51, 65, 85));
        g.fillOval(-18, (int) (midOff - 13), 38, 26);

        // Khớp đầu + mõm nhọn
        g.setColor(new Color(15, 23, 42));
        g.fillOval(4, (int) (headOff - 14), 38, 28);
        g.setColor(new Color(51, 65, 85));
        g.fillOval(6, (int) (headOff - 13), 35, 26);

        // Bụng sáng màu bạc (Countershading)
        g.setColor(new Color(226, 232, 240));
        g.fillOval(-16, (int) (midOff - 3), 48, 11);

        // 6. Vây lưng cá mập (Dorsal Fin)
        g.setColor(new Color(30, 41, 59));
        g.fillPolygon(new int[]{ -4, -15, 9 }, new int[]{ (int) midOff, (int) (-19 + midOff * 0.6), (int) midOff }, 3);
        g.setColor(new Color(71, 85, 105));
        g.fillPolygon(new int[]{ -3, -13, 8 }, new int[]{ (int) midOff, (int) (-17 + midOff * 0.6), (int) midOff }, 3);

        // 7. 3 khe mang & hàm răng mở rộng khi lao táp
        g.setColor(new Color(15, 23, 42));
        for (int i = 0; i < 3; i++) {
            g.drawLine(4 + i * 4, (int) (headOff - 8), 2 + i * 4, (int) (headOff - 2));
            g.drawLine(4 + i * 4, (int) (headOff + 8), 2 + i * 4, (int) (headOff + 2));
        }
        int jawSpread = dashing ? 6 : (windup ? 4 : 3);
        g.setColor(Color.WHITE);
        for (int i = 0; i < 4; i++) {
            g.drawLine(24 + i * 3, (int) (headOff - jawSpread), 26 + i * 3, (int) (headOff - 1));
            g.drawLine(24 + i * 3, (int) (headOff + jawSpread), 26 + i * 3, (int) (headOff + 1));
        }

        // 8. Đôi mắt săn mồi
        g.setColor(new Color(15, 23, 42));
        g.fillOval(19, (int) (headOff - 10), 6, 5);
        g.fillOval(19, (int) (headOff + 5), 6, 5);
        g.setColor((windup || dashing) ? new Color(251, 146, 60) : new Color(239, 68, 68));
        g.fillOval(20, (int) (headOff - 9), 4, 3);
        g.fillOval(20, (int) (headOff + 6), 4, 3);

        Composite oldComp = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, LayeredRenderer.TINT_ALPHA_CREATURE));
        g.setColor(LayeredRenderer.COLOR_UNDERWATER_TINT);
        g.fillOval(-38, (int) (midOff - 18), 82, 36);
        g.setComposite(oldComp);

        g.setStroke(oldStroke);
        g.setTransform(old);
    }
}
