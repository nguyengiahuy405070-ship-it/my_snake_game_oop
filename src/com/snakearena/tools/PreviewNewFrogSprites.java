package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

public class PreviewNewFrogSprites {
    public static void main(String[] args) throws Exception {
        int w = 1000;
        int h = 480;
        BufferedImage preview = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preview.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Nền cỏ rừng / đầm nước (Grassland dark background)
        g.setColor(new Color(20, 35, 25));
        g.fillRect(0, 0, w, h);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(250, 204, 21));
        g.drawString("SPRITE SHEET ẾCH THÁM HIỂM MỚI (EXPLORER BACKPACK FROG)", 30, 36);

        // Row 1: TRÊN CẠN (LAND HOP CYCLE)
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(new Color(134, 239, 172));
        g.drawString("1. CHU KỲ TRÊN CẠN (ON LAND): Ngồi nghỉ -> Bật đà -> Đỉnh cao -> Hạ độ cao -> Tiếp đất", 30, 75);

        String[] landTitles = {
                "0. Ngồi nghỉ (Idle)",
                "1. Bật nhảy (Launch)",
                "2. Đỉnh cao (Peak)",
                "3. Hạ xuống (Descend)",
                "4. Tiếp đất (Squash)"
        };

        for (int i = 0; i < 5; i++) {
            File f = new File("src/assets/frog/frog_land_" + i + ".png");
            if (f.exists()) {
                BufferedImage img = ImageIO.read(f);
                int cx = 80 + i * 190;
                int cy = 180;

                // Scale down slightly for preview display
                double scale = 0.45;
                int dw = (int) Math.round(img.getWidth() * scale);
                int dh = (int) Math.round(img.getHeight() * scale);

                // Bóng chân
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval(cx - 25, cy + 10, 50, 14);

                g.drawImage(img, cx - dw / 2, cy - dh, dw, dh, null);

                g.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g.setColor(new Color(241, 245, 249));
                g.drawString(landTitles[i], cx - 50, cy + 34);

                g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g.setColor(new Color(148, 163, 184));
                g.drawString(img.getWidth() + "x" + img.getHeight() + " px", cx - 25, cy + 48);
            }
        }

        // Row 2: DƯỚI NƯỚC (WATER CYCLE)
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(new Color(56, 189, 248));
        g.drawString("2. CHU KỲ DƯỚI NƯỚC (IN WATER): Ngồi nước -> Đạp té nước -> Bay lướt -> Rơi tõm -> Ngâm mình", 30, 275);

        String[] waterTitles = {
                "0. Nổi gợn sóng (Rest)",
                "1. Đạp té nước (Splash)",
                "2. Lướt qua nước (Air)",
                "3. Rơi tõm (Impact)",
                "4. Thả lỏng ngâm (Float)"
        };

        for (int i = 0; i < 5; i++) {
            File f = new File("src/assets/frog/frog_swim_" + i + ".png");
            if (f.exists()) {
                BufferedImage img = ImageIO.read(f);
                int cx = 80 + i * 190;
                int cy = 390;

                double scale = 0.45;
                int dw = (int) Math.round(img.getWidth() * scale);
                int dh = (int) Math.round(img.getHeight() * scale);

                // Vòng sóng nước
                g.setColor(new Color(6, 182, 212, 60));
                g.fillOval(cx - 28, cy + 5, 56, 16);

                g.drawImage(img, cx - dw / 2, cy - dh, dw, dh, null);

                g.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g.setColor(new Color(241, 245, 249));
                g.drawString(waterTitles[i], cx - 50, cy + 30);

                g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g.setColor(new Color(148, 163, 184));
                g.drawString(img.getWidth() + "x" + img.getHeight() + " px", cx - 25, cy + 44);
            }
        }

        g.dispose();

        File out = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/new_frog_sprites_preview.png");
        ImageIO.write(preview, "png", out);
        System.out.println("Preview saved: " + out.getAbsolutePath());
    }
}
