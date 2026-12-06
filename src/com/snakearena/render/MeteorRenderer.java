package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.world.MeteorManager;
import com.snakearena.world.MeteorManager.Meteor;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Bộ vẽ hiệu ứng Thiên Thạch Rơi (Map 3: VolcanoStage):
 * - Lớp mặt đất: hố cháy âm ỉ (meteor_crater), vòng tròn cảnh báo thu nhỏ và bóng thiên thạch lớn dần.
 * - Lớp trên không: thiên thạch lao chéo xuống tâm (meteor_1 / meteor_2).
 */
public final class MeteorRenderer {
    private static final Color WARN_FILL_LOW = new Color(239, 68, 68, 38);
    private static final Color WARN_FILL_HIGH = new Color(249, 115, 22, 72);
    private static final Color WARN_RING_OUTER = new Color(239, 68, 68, 195);
    private static final Color WARN_RING_INNER = new Color(251, 146, 60, 225);
    private static final Color WARN_RING_CRITICAL = new Color(250, 204, 21, 240);
    private static final Color SHADOW_COLOR = new Color(18, 8, 8, 135);
    private static final Color CRATER_GLOW = new Color(249, 115, 22, 90);
    private static final Color FALLBACK_OUTER = new Color(249, 115, 22, 220);
    private static final Color FALLBACK_CORE = new Color(254, 240, 138, 245);

    private static final Stroke STROKE_OUTER = new BasicStroke(2.0f);
    private static final Stroke STROKE_INNER = new BasicStroke(2.2f);

    private static final int ALPHA_STEPS = 20;
    private static final AlphaComposite[] ALPHA_LUT = new AlphaComposite[ALPHA_STEPS + 1];

    static {
        for (int i = 0; i <= ALPHA_STEPS; i++) {
            float a = Math.max(0.0f, Math.min(1.0f, i / (float) ALPHA_STEPS));
            ALPHA_LUT[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a);
        }
    }

    private MeteorRenderer() {}

    /**
     * Vẽ hố cháy, vòng tròn cảnh báo thu nhỏ và bóng đổ tại tâm mục tiêu.
     */
    public static void renderGroundLayer(Graphics2D g, Camera camera, MeteorManager manager, double time) {
        if (manager == null) return;
        List<Meteor> meteors = manager.getMeteors();
        if (meteors.isEmpty()) return;

        Composite oldComp = g.getComposite();
        Stroke oldStroke = g.getStroke();

        for (int i = 0; i < meteors.size(); i++) {
            Meteor m = meteors.get(i);
            double tx = m.getTargetX();
            double ty = m.getTargetY();
            if (!camera.isVisible(tx, ty, m.getRadius() + 90.0)) continue;

            Point2D.Double scr = camera.worldToScreen(tx, ty);
            int sx = (int) Math.round(scr.x);
            int sy = (int) Math.round(scr.y);

            if (m.getPhase() == Meteor.Phase.CRATER) {
                float alpha = m.getCraterAlpha();
                if (alpha <= 0.02f) continue;

                int lutIdx = Math.max(0, Math.min(ALPHA_STEPS, Math.round(alpha * ALPHA_STEPS)));
                g.setComposite(ALPHA_LUT[lutIdx]);

                // Ánh đỏ âm ỉ dưới hố thiên thạch khi mới va chạm
                if (m.getProgress() < 0.70) {
                    double glowPulse = 0.88 + 0.12 * Math.sin(time * 8.0 + i);
                    int gw = (int) Math.round(78 * glowPulse);
                    int gh = (int) Math.round(46 * glowPulse);
                    g.setColor(CRATER_GLOW);
                    g.fillOval(sx - gw / 2, sy - gh / 2, gw, gh);
                }

                BufferedImage craterImg = AssetManager.getImage("meteor_crater");
                if (craterImg != null) {
                    AssetManager.drawCentered(g, craterImg, sx, sy, 108, 82);
                } else {
                    g.setColor(new Color(41, 30, 28, 220));
                    g.fillOval(sx - 44, sy - 26, 88, 52);
                    g.setColor(WARN_RING_INNER);
                    g.fillOval(sx - 24, sy - 14, 48, 28);
                }
            } else {
                double p = m.getProgress();
                double r = m.getRadius();
                int ow = (int) Math.round(r * 2.0);
                int oh = (int) Math.round(r * 1.45);

                // Vùng nguy hiểm AOE cố định trên mặt đất
                g.setColor(m.getPhase() == Meteor.Phase.FALLING ? WARN_FILL_HIGH : WARN_FILL_LOW);
                g.fillOval(sx - ow / 2, sy - oh / 2, ow, oh);

                g.setStroke(STROKE_OUTER);
                g.setColor(WARN_RING_OUTER);
                g.drawOval(sx - ow / 2, sy - oh / 2, ow, oh);

                // Pha cảnh báo: vòng tròn đỏ-cam thu nhỏ dần vào tâm + bóng lớn dần
                double shrinkRatio = (m.getPhase() == Meteor.Phase.WARNING) ? Math.max(0.06, 1.0 - p) : 0.06;
                int iw = Math.max(8, (int) Math.round(ow * shrinkRatio));
                int ih = Math.max(6, (int) Math.round(oh * shrinkRatio));
                g.setStroke(STROKE_INNER);
                g.setColor(p > 0.75 || m.getPhase() == Meteor.Phase.FALLING ? WARN_RING_CRITICAL : WARN_RING_INNER);
                g.drawOval(sx - iw / 2, sy - ih / 2, iw, ih);

                // Bóng thiên thạch lớn dần ở tâm
                double shadowProgress = (m.getPhase() == Meteor.Phase.WARNING) ? (0.20 + 0.55 * p) : (0.75 + 0.25 * p);
                int sw = Math.max(10, (int) Math.round(52 * shadowProgress));
                int sh = Math.max(6, (int) Math.round(28 * shadowProgress));
                g.setColor(SHADOW_COLOR);
                g.fillOval(sx - sw / 2, sy - sh / 2, sw, sh);
            }
        }

        g.setStroke(oldStroke);
        g.setComposite(oldComp);
    }

    /**
     * Vẽ thiên thạch đang lao chéo từ trên cao xuống tâm mục tiêu.
     */
    public static void renderAirLayer(Graphics2D g, Camera camera, MeteorManager manager, double time) {
        if (manager == null) return;
        List<Meteor> meteors = manager.getMeteors();
        if (meteors.isEmpty()) return;

        for (int i = 0; i < meteors.size(); i++) {
            Meteor m = meteors.get(i);
            if (m.getPhase() != Meteor.Phase.FALLING) continue;

            double mx = m.getX();
            double my = m.getY();
            if (!camera.isVisible(mx, my, 180.0)) continue;

            Point2D.Double scr = camera.worldToScreen(mx, my);
            double p = m.getProgress();
            BufferedImage img = AssetManager.getImage(p < 0.30 ? "meteor_1" : "meteor_2");

            if (img != null) {
                double scale = (p < 0.30) ? 0.78 : (0.75 + 0.25 * p);
                int drawW = Math.max(24, (int) Math.round(img.getWidth() * scale));
                int drawH = Math.max(24, (int) Math.round(img.getHeight() * scale));
                // Đầu thiên thạch nằm ở góc dưới-trái của sprite (~30% W, ~74% H)
                int drawX = (int) Math.round(scr.x - drawW * 0.30);
                int drawY = (int) Math.round(scr.y - drawH * 0.74);
                g.drawImage(img, drawX, drawY, drawW, drawH, null);
            } else {
                int sx = (int) Math.round(scr.x);
                int sy = (int) Math.round(scr.y);
                g.setColor(FALLBACK_OUTER);
                g.fillOval(sx - 20, sy - 20, 40, 40);
                g.setColor(FALLBACK_CORE);
                g.fillOval(sx - 10, sy - 10, 20, 20);
            }
        }
    }
}
