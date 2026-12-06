package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.VolcanoEcosystem;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

/**
 * Vẽ các sinh vật đặc trưng Map 3 (Sâu Dung Nham, Cua Đá Hắc Diện, Bọ Cánh Cứng Lửa).
 */
public final class VolcanoEcosystemRenderer {
    private static final Stroke RING_STROKE = new BasicStroke(2.2f);
    private static final Color WORM_TELEGRAPH_COL = new Color(251, 146, 60, 195);
    private static final Color CRAB_GUARD_RING = new Color(168, 85, 247, 210);
    private static final Color CRAB_FLIP_RING  = new Color(250, 204, 21, 210);

    private VolcanoEcosystemRenderer() {}

    public static void render(Graphics2D g, Camera camera, VolcanoEcosystem eco, PlayerSnake player, double time) {
        if (eco == null || camera == null) return;
        Stroke oldStroke = g.getStroke();

        for (VolcanoEcosystem.EmberScarab s : eco.getScarabs()) {
            if (!s.isAlive() || !camera.isVisible(s.getX(), s.getY(), 30)) continue;
            drawScarab(g, camera, s);
        }

        for (VolcanoEcosystem.MagmaWorm w : eco.getWorms()) {
            if (!w.isAlive() || !camera.isVisible(w.getX(), w.getY(), 60)) continue;
            drawWorm(g, camera, w, time);
        }

        for (VolcanoEcosystem.ObsidianCrab c : eco.getCrabs()) {
            if (!c.isAlive() || !camera.isVisible(c.getX(), c.getY(), 60)) continue;
            drawCrab(g, camera, c, time);
        }

        g.setStroke(oldStroke);
    }

    private static void drawScarab(Graphics2D g, Camera camera, VolcanoEcosystem.EmberScarab s) {
        Point2D.Double pos = camera.worldToScreen(s.getX(), s.getY());
        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(s.getAngle());

        g.setColor(new Color(249, 115, 22, 110));
        g.fillOval(-11, -9, 22, 18);
        g.setColor(new Color(124, 45, 18));
        g.fillOval(-7, -5, 14, 10);
        g.setColor(new Color(250, 204, 21));
        g.fillOval(-5, -4, 10, 8);
        g.setColor(new Color(254, 249, 195));
        g.fillOval(0, -2, 4, 4);

        g.setTransform(old);
    }

    private static void drawWorm(Graphics2D g, Camera camera, VolcanoEcosystem.MagmaWorm w, double time) {
        if (w.getPhase() == VolcanoEcosystem.MagmaWorm.Phase.HIDDEN
                || w.getPhase() == VolcanoEcosystem.MagmaWorm.Phase.COOLDOWN) {
            return;
        }
        Point2D.Double pos = camera.worldToScreen(w.getX(), w.getY());
        int cx = (int) Math.round(pos.x);
        int cy = (int) Math.round(pos.y);

        if (w.getPhase() == VolcanoEcosystem.MagmaWorm.Phase.TELEGRAPH) {
            int r = 16 + (int) Math.round(Math.sin(time * 14.0) * 5.0);
            g.setColor(new Color(249, 115, 22, 95));
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            g.setColor(WORM_TELEGRAPH_COL);
            g.setStroke(RING_STROKE);
            g.drawOval(cx - r, cy - r, r * 2, r * 2);
            return;
        }

        // EXPOSED: Sâu dung nham trồi lên
        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(w.getAngle());

        g.setColor(new Color(69, 10, 10));
        g.fillOval(-18, -15, 36, 30);
        g.setColor(new Color(234, 88, 12));
        g.fillOval(-15, -12, 30, 24);
        g.setColor(new Color(253, 224, 71));
        g.fillOval(-7, -7, 16, 14);
        g.setColor(Color.WHITE);
        g.fillRect(6, -6, 3, 3);
        g.fillRect(6, 3, 3, 3);

        g.setTransform(old);

        if (w.getHealth() < w.getMaxHealth()) {
            drawMiniBar(g, cx, cy - 22, w.getHealth(), w.getMaxHealth(), new Color(249, 115, 22));
        }
    }

    private static void drawCrab(Graphics2D g, Camera camera, VolcanoEcosystem.ObsidianCrab c, double time) {
        Point2D.Double pos = camera.worldToScreen(c.getX(), c.getY());
        int cx = (int) Math.round(pos.x);
        int cy = (int) Math.round(pos.y);

        if (c.isGuarding()) {
            g.setColor(new Color(168, 85, 247, 50));
            g.fillOval(cx - 28, cy - 28, 56, 56);
            g.setColor(CRAB_GUARD_RING);
            g.setStroke(RING_STROKE);
            g.drawOval(cx - 28, cy - 28, 56, 56);
        } else if (c.isFlipped()) {
            g.setColor(CRAB_FLIP_RING);
            g.setStroke(RING_STROKE);
            g.drawOval(cx - 26, cy - 26, 52, 52);
        }

        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(c.getAngle());

        // Chân cua 2 bên
        double wiggle = c.isFlipped() ? Math.sin(time * 16.0) * 4.0 : Math.sin(c.getAnimTimer() * 8.0) * 2.5;
        g.setColor(new Color(41, 37, 42));
        for (int i = -1; i <= 1; i++) {
            g.drawLine(-4 + i * 7, -14, -6 + i * 8, (int) (-24 + wiggle));
            g.drawLine(-4 + i * 7, 14, -6 + i * 8, (int) (24 - wiggle));
        }

        // Hai càng trước rực lửa
        g.setColor(new Color(234, 88, 12));
        g.fillOval(12, -19, 14, 10);
        g.fillOval(12, 9, 14, 10);

        // Mai đá hắc diện
        g.setColor(new Color(24, 24, 27));
        g.fillOval(-18, -16, 34, 32);
        g.setColor(c.isFlipped() ? new Color(113, 63, 18) : new Color(59, 7, 100));
        g.fillOval(-15, -13, 28, 26);

        // Vết nứt dung nham & giáp trước
        g.setColor(new Color(249, 115, 22));
        g.drawLine(-6, -8, 4, 0);
        g.drawLine(-6, 8, 4, 0);
        if (!c.isFlipped()) {
            g.setColor(new Color(192, 132, 252));
            g.drawArc(2, -13, 14, 26, -70, 140);
        }

        g.setTransform(old);

        drawMiniBar(g, cx, cy - 26, c.getHealth(), c.getMaxHealth(), new Color(168, 85, 247));
    }

    private static void drawMiniBar(Graphics2D g, int cx, int by, int hp, int maxHp, Color fill) {
        int barW = 36;
        int bx = cx - barW / 2;
        g.setColor(new Color(15, 23, 42, 200));
        g.fillRect(bx - 1, by - 1, barW + 2, 5);
        double ratio = Math.max(0.0, Math.min(1.0, (double) hp / Math.max(1, maxHp)));
        g.setColor(fill);
        g.fillRect(bx, by, (int) Math.round(barW * ratio), 3);
    }
}
