package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class PreviewBearSlamSprites {
    public static void main(String[] args) throws Exception {
        File dir = new File("C:/Users/Gia Huy/.gemini/antigravity/scratch/snake_arena_ecosystem/src/assets/bear/slam");
        String[] names = {
            "bear_roar_0.png", "bear_roar_1.png",
            "bear_charge_0.png", "bear_charge_1.png",
            "bear_leap_0.png", "bear_leap_1.png",
            "bear_slam_0.png", "bear_slam_impact.png",
            "bear_shockwave_fx.png", "bear_slam_recover.png"
        };
        String[] labels = {
            "1. Target Lock (Roar 1)", "1. Target Lock (Roar 2)",
            "2. The Charge (Dash 1)", "2. The Charge (Sprint)",
            "3. The Slam (Leap Prep)", "3. The Slam (Leap Air)",
            "4. Slam (Ground Impact)", "4. Slam (Quake)",
            "AoE Shockwave FX", "5. Recovery (Exhausted)"
        };

        int cellW = 190;
        int cellH = 170;
        int cols = 5;
        int rows = 2;
        int w = cols * cellW + 40;
        int h = rows * cellH + 80;

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Dark forest arena background
        g.setColor(new Color(24, 32, 28));
        g.fillRect(0, 0, w, h);

        // Title
        g.setColor(new Color(250, 204, 21));
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("BOSS BEAR SPECIAL SKILL: GROUND SLAM (LAO LẠI ĐẬP ĐẤT)", 30, 36);

        g.setColor(new Color(156, 163, 175));
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.drawString("Target Lock -> High-speed Charge -> Leaping Slam -> AoE Shockwave & Knockback -> Recovery", 30, 58);

        for (int i = 0; i < names.length; i++) {
            int c = i % cols;
            int r = i / cols;
            int bx = 20 + c * cellW;
            int by = 75 + r * cellH;

            // Frame card
            g.setColor(new Color(38, 48, 42));
            g.fillRoundRect(bx, by, cellW - 10, cellH - 10, 10, 10);
            g.setColor(new Color(60, 75, 65));
            g.drawRoundRect(bx, by, cellW - 10, cellH - 10, 10, 10);

            File f = new File(dir, names[i]);
            if (f.exists()) {
                BufferedImage sprite = ImageIO.read(f);
                int sw = sprite.getWidth();
                int sh = sprite.getHeight();
                double scale = Math.min(1.0, Math.min((cellW - 30.0) / sw, (cellH - 45.0) / sh));
                int dw = (int) Math.round(sw * scale);
                int dh = (int) Math.round(sh * scale);
                int dx = bx + (cellW - 10 - dw) / 2;
                int dy = by + 8 + (cellH - 35 - dh) / 2;

                g.drawImage(sprite, dx, dy, dw, dh, null);
            }

            // Label
            g.setColor(new Color(229, 231, 235));
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            FontMetrics fm = g.getFontMetrics();
            int strW = fm.stringWidth(labels[i]);
            g.drawString(labels[i], bx + (cellW - 10 - strW) / 2, by + cellH - 18);
        }

        g.dispose();

        File artifactFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/boss_bear_ground_slam_preview.png");
        ImageIO.write(out, "PNG", artifactFile);
        System.out.println("Saved preview artifact to: " + artifactFile.getAbsolutePath());
    }
}
