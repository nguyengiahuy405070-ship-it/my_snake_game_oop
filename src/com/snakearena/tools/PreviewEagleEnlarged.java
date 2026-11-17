package com.snakearena.tools;

import com.snakearena.entity.Eagle;
import com.snakearena.render.EagleAnimations;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class PreviewEagleEnlarged {
    public static void main(String[] args) throws Exception {
        EagleAnimations.init();

        int w = 960;
        int h = 480;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Sky gradient background
        GradientPaint skyGrad = new GradientPaint(0, 0, new Color(56, 189, 248), 0, h, new Color(186, 230, 253));
        g.setPaint(skyGrad);
        g.fillRect(0, 0, w, h);

        // Header
        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("SO SÁNH & CẬP NHẬT KÍCH THƯỚC ĐẠI BÀNG TRÊN TRỜI (EAGLE SIZE OVERHAUL)", 25, 32);

        // 1. Kích thước cũ (Old Size: 78x41 px)
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(new Color(220, 38, 38));
        g.drawString("KÍCH THƯỚC CŨ (Quá nhỏ: ~78 x 41 px lúc ở trên trời):", 30, 75);

        BufferedImage oldFlap = EagleAnimations.getFlapFrame(0, true);
        int oldW = 78;
        int oldH = 41;
        g.drawImage(oldFlap, 50, 95, oldW, oldH, null);
        g.setColor(new Color(220, 38, 38));
        g.drawRect(50, 95, oldW, oldH);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.drawString("78 x 41 px (Bị nén dẹt và quá nhỏ)", 50, 155);

        // 2. Kích thước mới (New Size: ~141x95 px trên trời, sải cánh uy lực)
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(new Color(22, 101, 52));
        g.drawString("KÍCH THƯỚC MỚI (Phóng to ~141 x 95 px, giữ nguyên tỉ lệ sải cánh oai phong):", 30, 195);

        // 4 tư thế ở kích thước mới
        String[] titles = {
                "1. Vỗ cánh trên trời (Flap 141x95)",
                "2. Lao xuống bổ nhào (Dive 167x88)",
                "3. Giương vuốt chạm đất (Strike 205x98)",
                "4. Vút cánh lên trời (Ascend 141x95)"
        };

        BufferedImage[] frames = {
                EagleAnimations.getFlapFrame(0, true),
                EagleAnimations.getDiveFrame(true),
                EagleAnimations.getStrikeFrame(true),
                EagleAnimations.getAscendFrame(true)
        };

        double[] scales = {1.05, 1.05, 1.30, 1.05};

        for (int i = 0; i < 4; i++) {
            BufferedImage f = frames[i];
            int fw = (int) Math.round(f.getWidth() * scales[i]);
            int fh = (int) Math.round(f.getHeight() * scales[i]);
            int cx = 70 + i * 230;
            int cy = 230;

            g.drawImage(f, cx, cy, fw, fh, null);

            // Khung và nhãn
            g.setColor(new Color(15, 23, 42));
            g.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g.drawString(titles[i], cx, cy + fh + 20);

            // Kích thước đo đạc
            g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            g.setColor(new Color(71, 85, 105));
            g.drawString(fw + " x " + fh + " px", cx, cy + fh + 36);
        }

        // Chú thích
        g.setColor(new Color(30, 41, 59));
        g.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        g.drawString("✓ Sải cánh đại bàng trên trời tăng gần gấp 2 lần chiều rộng và hơn 2.3 lần chiều cao, khắc phục hoàn toàn tình trạng bị nhỏ.", 30, 435);
        g.drawString("✓ Tỉ lệ co giãn khi lao xuống (Dive/Strike) tăng từ 1.05 đến 1.30 mang lại cảm giác đòn bổ nhào chấn động và kịch tính.", 30, 455);

        g.dispose();

        File outFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/eagle_enlarged_preview.png");
        ImageIO.write(img, "png", outFile);
        System.out.println("Enlarged eagle preview saved: " + outFile.getAbsolutePath());
    }
}
