package com.snakearena.render.atmosphere;

import com.snakearena.core.Camera;
import com.snakearena.render.ParticleSystem;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * PHẦN 3 - Map 1 (Rừng / Thảo Nguyên): LÁ RƠI + SƯƠNG MÙ.
 *
 * - Lá rơi: ~40 chiếc lá bay theo gió, lật qua lật lại, rồi "đáp đất" và mờ dần.
 * - Sương mù: vài đám sương lớn trôi chậm; độ dày sương tăng giảm theo chu kỳ ~45 giây.
 */
public class ForestAtmosphere extends AtmosphereEffect {

    // ===== Thông số chỉnh nhanh =====
    private static final int LEAF_COUNT = 40;
    private static final int FOG_COUNT = 7;
    private static final double LEAF_MARGIN = 60;    // vùng đệm ngoài màn hình cho lá
    private static final double FOG_MARGIN = 320;    // vùng đệm cho đám sương (to hơn vì sương lớn)
    private static final double LAND_TIME = 1.2;     // thời gian lá nằm trên đất trước khi biến mất

    // Màu lá: xanh, vàng, cam nâu (tạo sẵn, không new Color mỗi frame)
    private static final Color[] LEAF_FILL = {
        new Color(132, 204, 22), new Color(250, 204, 21), new Color(234, 88, 12), new Color(101, 163, 13)
    };
    private static final Color[] LEAF_VEIN = {
        new Color(63, 98, 18), new Color(161, 98, 7), new Color(124, 45, 18), new Color(54, 83, 20)
    };
    private static final Color HAZE = new Color(214, 228, 220);

    /** Một chiếc lá. Lưu tọa độ THẾ GIỚI nên lá trôi đúng theo bản đồ khi rắn di chuyển. */
    private static class Leaf {
        double x, y, fallSpeed, swayFreq, phase, spin, spinSpeed, size, life, maxLife;
        int color;
    }

    /** Một đám sương mù. */
    private static class FogBank {
        double x, y, w, h, phase, drift;
    }

    private final Leaf[] leaves = new Leaf[LEAF_COUNT];
    private final FogBank[] fog = new FogBank[FOG_COUNT];
    private final int[] px = new int[4];
    private final int[] py = new int[4];
    private BufferedImage fogSprite;
    private boolean initialized;
    private double fogDensity;   // 0..1

    @Override
    protected void onUpdate(double dt, Camera camera, int viewW, int viewH, ParticleSystem particles) {
        double camX = camera.getX(), camY = camera.getY();
        if (!initialized) {
            init(camX, camY, viewW, viewH);
        }

        // Gió thổi theo từng cơn: mạnh/yếu theo hình sin
        double wind = 22 + Math.sin(time * 0.35) * 14 + Math.sin(time * 1.3) * 5;
        fogDensity = 0.55 + 0.45 * Math.sin(time * (2 * Math.PI / 45.0));

        double leafSpanW = viewW + LEAF_MARGIN * 2, leafSpanH = viewH + LEAF_MARGIN * 2;
        for (Leaf l : leaves) {
            l.life -= dt;
            if (l.life <= 0) {
                respawnLeaf(l, camX, camY, viewW, viewH);
                continue;
            }
            boolean landed = l.life < LAND_TIME;
            if (!landed) {
                // Lá lắc qua lại (cos) + bị gió đẩy + rơi xuống
                l.x += (wind + Math.cos(time * l.swayFreq + l.phase) * 28) * dt;
                l.y += (l.fallSpeed + Math.sin(time * l.swayFreq * 1.7 + l.phase) * 10) * dt;
                l.spin += l.spinSpeed * dt;
            }
            l.x = wrap(l.x, camX - leafSpanW / 2, leafSpanW);
            l.y = wrap(l.y, camY - leafSpanH / 2, leafSpanH);
        }

        double fogSpanW = viewW + FOG_MARGIN * 2, fogSpanH = viewH + FOG_MARGIN * 2;
        for (FogBank f : fog) {
            f.x += (wind * 0.35 + f.drift) * dt;
            f.x = wrap(f.x, camX - fogSpanW / 2, fogSpanW);
            f.y = wrap(f.y, camY - fogSpanH / 2, fogSpanH);
        }
    }

    private void init(double camX, double camY, int viewW, int viewH) {
        fogSprite = makeRadialSprite(256, new Color(230, 240, 235, 200), new Color(230, 240, 235, 0));
        for (int i = 0; i < LEAF_COUNT; i++) {
            leaves[i] = new Leaf();
            respawnLeaf(leaves[i], camX, camY, viewW, viewH);
            leaves[i].life = Math.random() * leaves[i].maxLife;   // lệch pha để lá không biến mất cùng lúc
        }
        for (int i = 0; i < FOG_COUNT; i++) {
            FogBank f = new FogBank();
            f.x = camX + random(-viewW / 2.0 - FOG_MARGIN, viewW / 2.0 + FOG_MARGIN);
            f.y = camY + random(-viewH / 2.0 - FOG_MARGIN, viewH / 2.0 + FOG_MARGIN);
            f.w = random(380, 640);
            f.h = random(200, 320);
            f.phase = random(0, Math.PI * 2);
            f.drift = random(-4, 6);
            fog[i] = f;
        }
        initialized = true;
    }

    private void respawnLeaf(Leaf l, double camX, double camY, int viewW, int viewH) {
        l.x = camX + random(-viewW / 2.0 - LEAF_MARGIN, viewW / 2.0 + LEAF_MARGIN);
        l.y = camY + random(-viewH / 2.0 - LEAF_MARGIN, viewH / 2.0 + LEAF_MARGIN);
        l.fallSpeed = random(18, 38);
        l.swayFreq = random(1.2, 2.4);
        l.phase = random(0, Math.PI * 2);
        l.spin = random(0, Math.PI * 2);
        l.spinSpeed = random(-2.5, 2.5);
        l.size = random(6, 10);
        l.maxLife = random(7, 12);
        l.life = l.maxLife;
        l.color = (int) (Math.random() * LEAF_FILL.length);
    }

    @Override
    public void renderWorld(Graphics2D g, Camera camera, int viewW, int viewH) {
        if (!initialized) return;
        Point2D.Double off = screenOffset(camera);

        // 1. Sương mù (vẽ trước để lá nằm trên sương)
        for (FogBank f : fog) {
            double sx = f.x + off.x, sy = f.y + off.y;
            if (sx + f.w / 2 < 0 || sx - f.w / 2 > viewW || sy + f.h / 2 < 0 || sy - f.h / 2 > viewH) continue;
            double breathe = 0.75 + 0.25 * Math.sin(time * 0.6 + f.phase);
            g.setComposite(alpha(0.30 * fogDensity * breathe));
            g.drawImage(fogSprite, (int) (sx - f.w / 2), (int) (sy - f.h / 2), (int) f.w, (int) f.h, null);
        }
        // Lớp hơi nước mỏng phủ toàn màn hình khi sương dày
        g.setComposite(alpha(0.07 * fogDensity));
        g.setColor(HAZE);
        g.fillRect(0, 0, viewW, viewH);

        // 2. Lá rơi
        for (Leaf l : leaves) {
            double sx = l.x + off.x, sy = l.y + off.y;
            if (sx < -10 || sx > viewW + 10 || sy < -10 || sy > viewH + 10) continue;

            double fade = Math.min(1.0, (l.maxLife - l.life) / 0.6);   // hiện dần lúc mới sinh
            if (l.life < LAND_TIME) fade = l.life / LAND_TIME;           // mờ dần khi đã nằm trên đất
            g.setComposite(alpha(fade * 0.95));
            drawLeaf(g, sx, sy, l);
        }
    }

    /** Vẽ chiếc lá hình thoi xoay theo góc spin; "lật" lá bằng cách co bề ngang theo cos. */
    private void drawLeaf(Graphics2D g, double cx, double cy, Leaf l) {
        boolean landed = l.life < LAND_TIME;
        double flip = landed ? 0.8 : Math.abs(Math.cos(l.spin * 1.7)) * 0.85 + 0.15;
        double len = l.size, wid = l.size * 0.45 * flip;
        double c = Math.cos(l.spin), s = Math.sin(l.spin);

        // 4 đỉnh: mũi lá, cạnh phải, cuống lá, cạnh trái
        px[0] = (int) Math.round(cx + c * len);          py[0] = (int) Math.round(cy + s * len);
        px[1] = (int) Math.round(cx - s * wid);          py[1] = (int) Math.round(cy + c * wid);
        px[2] = (int) Math.round(cx - c * len);          py[2] = (int) Math.round(cy - s * len);
        px[3] = (int) Math.round(cx + s * wid);          py[3] = (int) Math.round(cy - c * wid);

        g.setColor(LEAF_FILL[l.color]);
        g.fillPolygon(px, py, 4);
        g.setColor(LEAF_VEIN[l.color]);
        g.drawLine(px[0], py[0], px[2], py[2]);   // gân lá
    }
}
