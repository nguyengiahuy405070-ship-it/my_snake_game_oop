package com.snakearena.render;

import com.snakearena.core.Config;
import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * PreyAnimations nạp và tiền xử lý sprite sheets cho con mồi nhỏ (Thỏ, Chuột, Bướm).
 * Thực hiện:
 * 1. Thu nhỏ trước (pre-scale) bằng Image.SCALE_AREA_AVERAGING tại thời điểm nạp.
 * 2. Tạo sẵn phiên bản lật ngang (facing right và facing left) với điểm neo (anchor) căn chỉnh đúng chân/bóng.
 * 3. Tính sẵn 6 mức co cánh (scaleX từ 0.45 đến 1.0) cho 7 biến thể bướm x 2 hướng nhìn.
 * Lúc render chỉ vẽ 1:1, không tạo đối tượng mới (Zero-GC).
 */
public class PreyAnimations {
    private static boolean initialized = false;

    // Rabbit frames [frame: 0..5]
    private static BufferedImage[] rabbitFramesRight;
    private static BufferedImage[] rabbitFramesLeft;
    private static int rabbitAnchorX;
    private static int rabbitAnchorLeftX;
    private static int rabbitAnchorY;
    private static int rabbitWidth;
    private static int rabbitHeight;

    // Mouse frames [frame: 0..5]
    private static BufferedImage[] mouseFramesRight;
    private static BufferedImage[] mouseFramesLeft;
    private static int mouseAnchorX;
    private static int mouseAnchorLeftX;
    private static int mouseAnchorY;
    private static int mouseWidth;
    private static int mouseHeight;

    // Butterfly frames [variant: 0..6][level: 0..5]
    private static BufferedImage[][] butterflyFramesRight;
    private static BufferedImage[][] butterflyFramesLeft;
    private static int butterflyAnchorX;
    private static int butterflyAnchorLeftX;
    private static int butterflyAnchorY;
    private static int butterflyWidth;
    private static int butterflyHeight;

    // Pre-allocated composite for hidden camouflage in bush (alpha 0.6f)
    public static final AlphaComposite COMPOSITE_HIDDEN = AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, Config.PreyAnim.PREY_HIDDEN_ALPHA);

    public static synchronized void init() {
        if (initialized) return;

        loadRabbitFrames();
        loadMouseFrames();
        loadButterflyFrames();

        initialized = true;
    }

    private static BufferedImage loadSheet(String filename) {
        String[] paths = {
                "src/assets/animals/" + filename,
                "assets/animals/" + filename,
                "src/assets/" + filename,
                "assets/" + filename
        };

        for (String p : paths) {
            File f = new File(p);
            if (f.exists()) {
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) return img;
                } catch (Exception ignored) {
                }
            }
        }

        // Thử ClassLoader resource
        String[] resPaths = {
                "/assets/animals/" + filename,
                "/assets/" + filename,
                filename
        };
        for (String rp : resPaths) {
            try (InputStream is = PreyAnimations.class.getResourceAsStream(rp)) {
                if (is != null) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) return img;
                }
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private static void loadRabbitFrames() {
        int nativeFrameW = 93;
        int nativeFrameH = 104;
        int nativeAnchorX = 47;
        int nativeAnchorY = 95;
        int totalFrames = 6;

        double scale = Config.PreyAnim.RABBIT_SCALE;
        rabbitWidth = (int) Math.round(nativeFrameW * scale);
        rabbitHeight = (int) Math.round(nativeFrameH * scale);
        rabbitAnchorX = (int) Math.round(nativeAnchorX * scale);
        rabbitAnchorY = (int) Math.round(nativeAnchorY * scale);
        rabbitAnchorLeftX = rabbitWidth - 1 - rabbitAnchorX;

        rabbitFramesRight = new BufferedImage[totalFrames];
        rabbitFramesLeft = new BufferedImage[totalFrames];

        BufferedImage sheet = loadSheet("rabbit_sheet.png");
        for (int i = 0; i < totalFrames; i++) {
            BufferedImage sub = null;
            if (sheet != null && (i + 1) * nativeFrameW <= sheet.getWidth() && nativeFrameH <= sheet.getHeight()) {
                sub = sheet.getSubimage(i * nativeFrameW, 0, nativeFrameW, nativeFrameH);
            }
            if (sub != null) {
                rabbitFramesRight[i] = scaleImageAreaAveraging(sub, rabbitWidth, rabbitHeight);
            } else {
                rabbitFramesRight[i] = createFallbackFrame(rabbitWidth, rabbitHeight, java.awt.Color.WHITE);
            }
            rabbitFramesLeft[i] = flipHorizontal(rabbitFramesRight[i]);
        }
    }

    private static void loadMouseFrames() {
        int nativeFrameW = 99;
        int nativeFrameH = 83;
        int nativeAnchorX = 49;
        int nativeAnchorY = 75;
        int totalFrames = 6;

        double scale = Config.PreyAnim.MOUSE_SCALE;
        mouseWidth = (int) Math.round(nativeFrameW * scale);
        mouseHeight = (int) Math.round(nativeFrameH * scale);
        mouseAnchorX = (int) Math.round(nativeAnchorX * scale);
        mouseAnchorY = (int) Math.round(nativeAnchorY * scale);
        mouseAnchorLeftX = mouseWidth - 1 - mouseAnchorX;

        mouseFramesRight = new BufferedImage[totalFrames];
        mouseFramesLeft = new BufferedImage[totalFrames];

        BufferedImage sheet = loadSheet("mouse_sheet.png");
        for (int i = 0; i < totalFrames; i++) {
            BufferedImage sub = null;
            if (sheet != null && (i + 1) * nativeFrameW <= sheet.getWidth() && nativeFrameH <= sheet.getHeight()) {
                sub = sheet.getSubimage(i * nativeFrameW, 0, nativeFrameW, nativeFrameH);
            }
            if (sub != null) {
                mouseFramesRight[i] = scaleImageAreaAveraging(sub, mouseWidth, mouseHeight);
            } else {
                mouseFramesRight[i] = createFallbackFrame(mouseWidth, mouseHeight, new java.awt.Color(168, 162, 158));
            }
            mouseFramesLeft[i] = flipHorizontal(mouseFramesRight[i]);
        }
    }

    private static void loadButterflyFrames() {
        int nativeFrameW = 81;
        int nativeFrameH = 71;
        int nativeAnchorX = 40;
        int nativeAnchorY = 70;
        int variants = Config.PreyAnim.BUTTERFLY_VARIANTS;
        int levels = Config.PreyAnim.BUTTERFLY_FLAP_LEVELS;

        double scale = Config.PreyAnim.BUTTERFLY_SCALE;
        butterflyWidth = (int) Math.round(nativeFrameW * scale);
        butterflyHeight = (int) Math.round(nativeFrameH * scale);
        butterflyAnchorX = (int) Math.round(nativeAnchorX * scale);
        butterflyAnchorY = (int) Math.round(nativeAnchorY * scale);
        butterflyAnchorLeftX = butterflyWidth - 1 - butterflyAnchorX;

        butterflyFramesRight = new BufferedImage[variants][levels];
        butterflyFramesLeft = new BufferedImage[variants][levels];

        BufferedImage sheet = loadSheet("butterfly_sheet.png");
        for (int v = 0; v < variants; v++) {
            BufferedImage sub = null;
            if (sheet != null && (v + 1) * nativeFrameW <= sheet.getWidth() && nativeFrameH <= sheet.getHeight()) {
                sub = sheet.getSubimage(v * nativeFrameW, 0, nativeFrameW, nativeFrameH);
            }

            BufferedImage baseScaled;
            if (sub != null) {
                baseScaled = scaleImageAreaAveraging(sub, butterflyWidth, butterflyHeight);
            } else {
                baseScaled = createFallbackFrame(butterflyWidth, butterflyHeight, new java.awt.Color(192, 132, 252));
            }

            for (int lvl = 0; lvl < levels; lvl++) {
                double frac = (levels > 1) ? (lvl / (double) (levels - 1)) : 1.0;
                double scaleX = Config.PreyAnim.BUTTERFLY_MIN_SCALE_X +
                        (Config.PreyAnim.BUTTERFLY_MAX_SCALE_X - Config.PreyAnim.BUTTERFLY_MIN_SCALE_X) * frac;
                int compressedW = Math.max(1, (int) Math.round(butterflyWidth * scaleX));

                // Vẽ vào canvas butterflyWidth x butterflyHeight căn giữa ngang
                BufferedImage frameRight = new BufferedImage(butterflyWidth, butterflyHeight, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = frameRight.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int offX = (butterflyWidth - compressedW) / 2;
                g.drawImage(baseScaled, offX, 0, compressedW, butterflyHeight, null);
                g.dispose();

                butterflyFramesRight[v][lvl] = frameRight;
                butterflyFramesLeft[v][lvl] = flipHorizontal(frameRight);
            }
        }
    }

    private static BufferedImage scaleImageAreaAveraging(BufferedImage src, int targetW, int targetH) {
        if (src == null) return null;
        Image scaled = src.getScaledInstance(targetW, targetH, Image.SCALE_AREA_AVERAGING);
        BufferedImage res = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = res.createGraphics();
        g.drawImage(scaled, 0, 0, null);
        g.dispose();
        return res;
    }

    private static BufferedImage flipHorizontal(BufferedImage src) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage flipped = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = flipped.createGraphics();
        g.drawImage(src, w, 0, 0, h, 0, 0, w, h, null);
        g.dispose();
        return flipped;
    }

    private static BufferedImage createFallbackFrame(int w, int h, java.awt.Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillOval(2, 2, w - 4, h - 4);
        g.dispose();
        return img;
    }

    // Getters for Rabbit
    public static BufferedImage getRabbitFrame(int frame, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.max(0, Math.min(5, frame));
        return facingRight ? rabbitFramesRight[idx] : rabbitFramesLeft[idx];
    }

    public static int getRabbitAnchorX(boolean facingRight) {
        return facingRight ? rabbitAnchorX : rabbitAnchorLeftX;
    }

    public static int getRabbitAnchorY() {
        return rabbitAnchorY;
    }

    public static int getRabbitWidth() {
        return rabbitWidth;
    }

    public static int getRabbitHeight() {
        return rabbitHeight;
    }

    // Getters for Mouse
    public static BufferedImage getMouseFrame(int frame, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.max(0, Math.min(5, frame));
        return facingRight ? mouseFramesRight[idx] : mouseFramesLeft[idx];
    }

    public static int getMouseAnchorX(boolean facingRight) {
        return facingRight ? mouseAnchorX : mouseAnchorLeftX;
    }

    public static int getMouseAnchorY() {
        return mouseAnchorY;
    }

    public static int getMouseWidth() {
        return mouseWidth;
    }

    public static int getMouseHeight() {
        return mouseHeight;
    }

    // Getters for Butterfly
    public static BufferedImage getButterflyFrame(int variant, int level, boolean facingRight) {
        if (!initialized) init();
        int v = Math.max(0, Math.min(Config.PreyAnim.BUTTERFLY_VARIANTS - 1, variant));
        int lvl = Math.max(0, Math.min(Config.PreyAnim.BUTTERFLY_FLAP_LEVELS - 1, level));
        return facingRight ? butterflyFramesRight[v][lvl] : butterflyFramesLeft[v][lvl];
    }

    public static int getButterflyAnchorX(boolean facingRight) {
        return facingRight ? butterflyAnchorX : butterflyAnchorLeftX;
    }

    public static int getButterflyAnchorY() {
        return butterflyAnchorY;
    }

    public static int getButterflyWidth() {
        return butterflyWidth;
    }

    public static int getButterflyHeight() {
        return butterflyHeight;
    }

    /**
     * Hỗ trợ vẽ sprite với hiệu ứng hit-flash và ẩn nấp trong bụi (alpha 0.6f).
     */
    public static void drawSpriteWithHitFlash(Graphics2D g, BufferedImage img, int drawX, int drawY,
                                             boolean hidden, boolean stunned) {
        if (img == null) return;
        Composite oldComp = g.getComposite();
        if (hidden) {
            g.setComposite(COMPOSITE_HIDDEN);
        }
        g.drawImage(img, drawX, drawY, null);
        if (stunned) {
            // Nhấp nháy nhẹ khi bị choáng
            long time = System.currentTimeMillis();
            if ((time / 100) % 2 == 0) {
                g.setColor(new java.awt.Color(254, 240, 138, 120));
                g.fillOval(drawX + img.getWidth() / 2 - 6, drawY + img.getHeight() / 2 - 6, 12, 12);
            }
        }
        if (hidden) {
            g.setComposite(oldComp);
        }
    }
}
