package com.snakearena.render;

import com.snakearena.entity.Boss;
import com.snakearena.stage.Stage;
import com.snakearena.stage.StageRegistry;
import java.awt.*;
import java.awt.geom.Point2D;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import static com.snakearena.render.LayeredRenderer.*;

/**
 * Bộ vẽ toàn bộ giao diện Menu, Chọn Màn, Hướng Dẫn, Thăng Cấp, Victory, Defeat và Pause Menu.
 * Tách khỏi LayeredRenderer theo luật Vùng Đỏ.
 */
public final class MenuRenderer {
    private MenuRenderer() {}

    public static int getHoveredCardOption(int viewW, int viewH, Point mousePos) {
        if (mousePos == null) return 0;
        int cardW = 220;
        int cardH = 270;
        int gap = 24;
        int totalW = cardW * 3 + gap * 2;
        int startX = (viewW - totalW) / 2;
        int startY = (viewH - cardH) / 2 + 20;
        for (int i = 0; i < 3; i++) {
            int cx = startX + i * (cardW + gap);
            Rectangle r = new Rectangle(cx, startY, cardW, cardH);
            if (r.contains(mousePos)) return i + 1;
        }
        return 0;
    }
    public static void renderLevelUpModal(Graphics2D g, int viewW, int viewH, Point mousePos) {
        // 1. Phủ màn đen mờ toàn màn hình
        g.setColor(new Color(10, 15, 26, 220));
        g.fillRect(0, 0, viewW, viewH);

        // 2. Banner tiêu đề phía trên
        g.setFont(FONT_TITLE_MODAL);
        String title = "★ THĂNG CẤP TIẾN HÓA! CHỌN 1 THUỘC TÍNH NÂNG CẤP ★";
        int tw = g.getFontMetrics().stringWidth(title);
        g.setColor(new Color(0, 0, 0, 180));
        g.drawString(title, (viewW - tw) / 2 + 2, (viewH / 2) - 158);
        g.setColor(new Color(250, 204, 21));
        g.drawString(title, (viewW - tw) / 2, (viewH / 2) - 160);

        g.setFont(FONT_HUD_LABEL);
        g.setColor(new Color(203, 213, 225));
        String sub = "Nhấn phím [1], [2], [3] hoặc CLICK CHUỘT vào thẻ bài để xác nhận lựa chọn";
        int sw = g.getFontMetrics().stringWidth(sub);
        g.drawString(sub, (viewW - sw) / 2, (viewH / 2) - 130);

        // 3. Ba Thẻ Thuộc Tính Nâng Cấp
        int cardW = 220;
        int cardH = 270;
        int gap = 24;
        int totalW = cardW * 3 + gap * 2;
        int startX = (viewW - totalW) / 2;
        int startY = (viewH - cardH) / 2 + 20;

        int hoveredOption = getHoveredCardOption(viewW, viewH, mousePos);

        // Card 1: Tăng Tốc Độ Chạy Cơ Bản
        drawUpgradeCard(g, startX, startY, cardW, cardH, 1,
                "⚡ TỐC ĐỘ DI CHUYỂN",
                "TĂNG TỐC CHẠY CƠ BẢN",
                new String[]{
                        "• +25 px/s Tốc độ cơ bản",
                        "• +35 px/s Tốc độ bơi & sprint",
                        "• Uốn lượn thần tốc, né đòn",
                        "• Dễ dàng rượt đuổi con mồi"
                },
                new Color(56, 189, 248),
                hoveredOption == 1
        );

        // Card 2: Tăng Dame Cơ Bản Cho Chiêu
        drawUpgradeCard(g, startX + cardW + gap, startY, cardW, cardH, 2,
                "⚔ UY LỰC ĐỘC TỐ",
                "TĂNG DAME CHIÊU THỨC",
                new String[]{
                        "• +15 Sát thương Phun Độc",
                        "• +4 Sát thương DoT rút độc",
                        "• +20 Sát thương Rung Đuôi",
                        "• Bào mòn và hạ Boss cực nhanh"
                },
                new Color(192, 132, 252),
                hoveredOption == 2
        );

        // Card 3: Tăng Máu Cơ Bản
        drawUpgradeCard(g, startX + (cardW + gap) * 2, startY, cardW, cardH, 3,
                "♥ THỂ CHẤT BỀN BỈ",
                "TĂNG MÁU CƠ BẢN",
                new String[]{
                        "• +60 Máu tối đa (Max HP)",
                        "• Hồi phục +35 Máu tức thì",
                        "• Hồi phục +40 Mana khẩn cấp",
                        "• Trở thành pháo đài sinh tồn"
                },
                new Color(74, 222, 128),
                hoveredOption == 3
        );
    }

    private static void drawUpgradeCard(Graphics2D g, int cx, int cy, int cw, int ch, int option,
                                String category, String name, String[] perks, Color accent, boolean hovered) {
        int drawY = hovered ? cy - 8 : cy;

        // Đổ bóng thẻ
        g.setColor(new Color(0, 0, 0, hovered ? 160 : 100));
        g.fillRoundRect(cx + 4, drawY + 8, cw, ch, 14, 14);

        // Nền thẻ
        g.setColor(hovered ? new Color(30, 41, 59, 245) : new Color(15, 23, 42, 235));
        g.fillRoundRect(cx, drawY, cw, ch, 14, 14);

        // Viền thẻ
        g.setColor(hovered ? accent : new Color(71, 85, 105));
        g.setStroke(new BasicStroke(hovered ? 3.0f : 1.5f));
        g.drawRoundRect(cx, drawY, cw, ch, 14, 14);

        // Badge Phím Tắt
        g.setColor(hovered ? accent : new Color(51, 65, 85));
        g.fillRoundRect(cx + 12, drawY + 12, 54, 22, 6, 6);
        g.setFont(FONT_HUD_BOLD);
        g.setColor(hovered ? Color.BLACK : Color.WHITE);
        g.drawString("[" + option + "]", cx + 27, drawY + 27);

        // Nhãn danh mục
        g.setFont(FONT_BADGE);
        g.setColor(accent);
        g.drawString(category, cx + 72, drawY + 27);

        // Tên thuộc tính
        g.setFont(FONT_TITLE_CARD);
        g.setColor(Color.WHITE);
        g.drawString(name, cx + 14, drawY + 60);

        // Đường gạch ngang phân tách
        g.setColor(new Color(51, 65, 85));
        g.drawLine(cx + 14, drawY + 70, cx + cw - 14, drawY + 70);

        // Các dòng chi tiết
        g.setFont(FONT_BODY);
        g.setColor(new Color(226, 232, 240));
        int py = drawY + 95;
        for (String perk : perks) {
            g.drawString(perk, cx + 12, py);
            py += 24;
        }

        // Nút bấm ở đáy thẻ
        int btnW = cw - 28;
        int btnH = 34;
        int btnX = cx + 14;
        int btnY = drawY + ch - 46;

        g.setColor(hovered ? accent : new Color(30, 41, 59));
        g.fillRoundRect(btnX, btnY, btnW, btnH, 8, 8);
        g.setColor(hovered ? Color.WHITE : new Color(148, 163, 184));
        g.drawRoundRect(btnX, btnY, btnW, btnH, 8, 8);

        g.setFont(FONT_BUTTON);
        g.setColor(hovered ? Color.BLACK : Color.WHITE);
        String btnText = hovered ? "▶ CLICK ĐỂ CHỌN ◀" : "Nhấn [" + option + "] để chọn";
        int bw = g.getFontMetrics().stringWidth(btnText);
        g.drawString(btnText, btnX + (btnW - bw) / 2, btnY + 21);
    }

    // ==========================================
    // MÀN HÌNH CHÍNH (MAIN MENU)
    // ==========================================
    public static final int MENU_BTN_PLAY = 1;
    public static final int MENU_BTN_STAGE = 2;
    public static final int MENU_BTN_GUIDE = 3;
    public static final int MENU_BTN_EXIT = 4;

    public static int getHoveredMainMenuButton(int viewW, int viewH, Point mousePos) {
        if (mousePos == null) return 0;
        int btnW = 360;
        int btnH = 50;
        int startX = (viewW - btnW) / 2;
        int startY = viewH / 2 - 10;
        int gap = 62;

        for (int i = 0; i < 4; i++) {
            Rectangle r = new Rectangle(startX, startY + i * gap, btnW, btnH);
            if (r.contains(mousePos)) {
                return i + 1;
            }
        }
        return 0;
    }

    public static void renderMainMenu(Graphics2D g, int viewW, int viewH, Point mousePos, double animTime) {
        // Nền chuyển màu Gradient rừng sâu kỳ bí
        GradientPaint bgGrad = new GradientPaint(
                0, 0, new Color(10, 25, 18),
                0, viewH, new Color(15, 23, 42)
        );
        g.setPaint(bgGrad);
        g.fillRect(0, 0, viewW, viewH);

        // Họa tiết trang trí lưới ô mờ & mây trôi
        g.setColor(new Color(34, 197, 94, 25));
        for (int x = 0; x < viewW; x += 40) {
            g.drawLine(x, 0, x, viewH);
        }
        for (int y = 0; y < viewH; y += 40) {
            g.drawLine(0, y, viewW, y);
        }

        // Đom đóm & hạt sinh thái bay lơ lửng
        for (int i = 0; i < 28; i++) {
            double px = ((i * 97 + animTime * 35) % (viewW + 40)) - 20;
            double py = ((i * 139 + Math.sin(animTime * 1.5 + i) * 35) % (viewH + 40)) - 20;
            int r = (i % 3) + 2;
            g.setColor(new Color(250, 204, 21, 90 + (int)(Math.sin(animTime * 2.0 + i) * 60)));
            g.fillOval((int) px, (int) py, r * 2, r * 2);
        }

        // Họa tiết Rắn khổng lồ uốn lượn phong cách Silhouette ở nền
        g.setColor(new Color(34, 197, 94, 30));
        for (int i = 0; i < 24; i++) {
            double sx = viewW * 0.15 + i * 28 + Math.sin(animTime * 2.5 - i * 0.3) * 35;
            double sy = viewH * 0.32 + Math.cos(animTime * 2.0 - i * 0.25) * 45;
            int sr = 38 - i;
            if (sr > 10) g.fillOval((int) sx - sr, (int) sy - sr, sr * 2, sr * 2);
        }

        // BANNER TIÊU ĐỀ CHÍNH (TITLE LOGO)
        int titleY = viewH / 2 - 165;
        g.setFont(FONT_TITLE_HUGE);
        String mainTitle = "SNAKE ARENA: ECOSYSTEM";
        int tw = g.getFontMetrics().stringWidth(mainTitle);

        // Đổ bóng tiêu đề
        g.setColor(new Color(0, 0, 0, 220));
        g.drawString(mainTitle, (viewW - tw) / 2 + 3, titleY + 3);
        // Hào quang vàng kim
        g.setColor(new Color(250, 204, 21, 140));
        g.drawString(mainTitle, (viewW - tw) / 2 - 1, titleY - 1);
        // Chữ chính màu xanh ngọc lục bảo rực sáng
        g.setColor(new Color(74, 222, 128));
        g.drawString(mainTitle, (viewW - tw) / 2, titleY);

        // Phụ đề phong thái sử thi
        g.setFont(FONT_TITLE_SECTION);
        String sub = "CHIẾN BINH SINH TỒN THẢO NGUYÊN & ĐẦM LẦY HOANG DÃ";
        int sw = g.getFontMetrics().stringWidth(sub);
        g.setColor(new Color(226, 232, 240, 220));
        g.drawString(sub, (viewW - sw) / 2, titleY + 36);

        // Đường gạch hoa văn rực rỡ
        int lineW = 420;
        g.setColor(new Color(250, 204, 21, 180));
        g.fillRect((viewW - lineW) / 2, titleY + 46, lineW, 2);

        // 4 NÚT BẤM MENU CHÍNH
        int hovered = getHoveredMainMenuButton(viewW, viewH, mousePos);
        int btnW = 360;
        int btnH = 50;
        int startX = (viewW - btnW) / 2;
        int startY = viewH / 2 - 10;
        int gap = 62;

        drawMenuButton(g, startX, startY, btnW, btnH, "▶  CHƠI MÀN 1 - THẢO NGUYÊN", new Color(34, 197, 94), hovered == MENU_BTN_PLAY);
        drawMenuButton(g, startX, startY + gap, btnW, btnH, "✦  DANH SÁCH MÀN CHƠI", new Color(56, 189, 248), hovered == MENU_BTN_STAGE);
        drawMenuButton(g, startX, startY + gap * 2, btnW, btnH, "?  HƯỚNG DẪN ĐIỀU KHIỂN", new Color(250, 204, 21), hovered == MENU_BTN_GUIDE);
        drawMenuButton(g, startX, startY + gap * 3, btnW, btnH, "✕  THOÁT TRÒ CHƠI", new Color(239, 68, 68), hovered == MENU_BTN_EXIT);

        // Footer phiên bản
        g.setFont(FONT_SMALL_REGULAR);
        g.setColor(new Color(148, 163, 184));
        String ver = "Phiên bản Java SE 21 | Snake Arena Ecosystem v2.5 | 60 FPS Engine";
        g.drawString(ver, (viewW - g.getFontMetrics().stringWidth(ver)) / 2, viewH - 24);
    }

    private static void drawMenuButton(Graphics2D g, int x, int y, int w, int h, String text, Color accent, boolean hovered) {
        int drawY = hovered ? y - 3 : y;

        // Đổ bóng nút
        g.setColor(new Color(0, 0, 0, hovered ? 180 : 120));
        g.fillRoundRect(x + 3, drawY + 6, w, h, 12, 12);

        // Nền nút
        g.setColor(hovered ? new Color(30, 41, 59, 250) : new Color(15, 23, 42, 235));
        g.fillRoundRect(x, drawY, w, h, 12, 12);

        // Viền nút rực sáng
        g.setColor(hovered ? accent : new Color(71, 85, 105));
        g.setStroke(new BasicStroke(hovered ? 2.5f : 1.5f));
        g.drawRoundRect(x, drawY, w, h, 12, 12);

        // Chấm tròn báo trạng thái
        g.setColor(accent);
        g.fillOval(x + 18, drawY + (h - 10) / 2, 10, 10);

        // Chữ trên nút
        g.setFont(FONT_BUTTON);
        g.setColor(hovered ? Color.WHITE : new Color(226, 232, 240));
        int tw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, x + (w - tw) / 2 + 8, drawY + h / 2 + 6);
    }

    // ==========================================
    // GIAO DIỆN CHỌN MÀN CHƠI (STAGE SELECT)
    // ==========================================
    public static int getHoveredStageCard(int viewW, int viewH, Point mousePos) {
        if (mousePos == null) return 0;
        int cardW = 270;
        int cardH = 360;
        int gap = 24;
        int totalW = cardW * 3 + gap * 2;
        int startX = (viewW - totalW) / 2;
        int startY = (viewH - cardH) / 2 - 15;

        for (int i = 0; i < 3; i++) {
            Rectangle r = new Rectangle(startX + i * (cardW + gap), startY, cardW, cardH);
            if (r.contains(mousePos)) {
                return i + 1; // 1: Stage 1, 2: Stage 2, 3: Stage 3
            }
        }

        // Nút quay lại menu ở đáy
        Rectangle backBtn = new Rectangle((viewW - 240) / 2, startY + cardH + 28, 240, 44);
        if (backBtn.contains(mousePos)) {
            return 99; // Quay lại Menu
        }
        return 0;
    }

    public static void renderStageSelect(Graphics2D g, int viewW, int viewH, Point mousePos, double animTime) {
        // Nền chuyển màu
        GradientPaint bg = new GradientPaint(0, 0, new Color(15, 23, 42), 0, viewH, new Color(10, 15, 26));
        g.setPaint(bg);
        g.fillRect(0, 0, viewW, viewH);

        // Tiêu đề
        g.setFont(FONT_TITLE_LARGE);
        String title = "★ CHỌN MÀN CHƠI (STAGE SELECT) ★";
        int tw = g.getFontMetrics().stringWidth(title);
        g.setColor(new Color(250, 204, 21));
        g.drawString(title, (viewW - tw) / 2, 60);

        g.setFont(FONT_BODY);
        g.setColor(new Color(203, 213, 225));
        String sub = "Tiêu diệt toàn bộ Boss của màn để giành Chiến Thắng (Victory)";
        g.drawString(sub, (viewW - g.getFontMetrics().stringWidth(sub)) / 2, 88);

        List<Stage> stages = StageRegistry.getAll();
        int cardW = 270;
        int cardH = 360;
        int gap = 24;
        int totalW = cardW * stages.size() + gap * Math.max(0, stages.size() - 1);
        int startX = (viewW - totalW) / 2;
        int startY = (viewH - cardH) / 2 - 15;

        int hovered = getHoveredStageCard(viewW, viewH, mousePos);

        // Vẽ thẻ tự động từ StageRegistry (Đa hình OOP)
        for (int i = 0; i < stages.size(); i++) {
            Stage s = stages.get(i);
            boolean unlocked = s.isPlayable();
            String stars = "★".repeat(Math.max(1, s.getDifficultyStars()));
            String diffLine = "• Độ khó: " + s.getDifficultyLabel() + " (" + stars + ")";
            String bossLine = "• Số Boss cần hạ: " + s.getTotalBossCount() + " Boss";
            String objLine = "• Mục tiêu: " + s.getObjectiveSummary();
            String descLine = "• " + s.getDescription();

            // Tách dòng mô tả ngắn gọn để không tràn khung thẻ
            String[] details = new String[] {
                    diffLine,
                    bossLine,
                    objLine.length() > 36 ? objLine.substring(0, 36) + "..." : objLine,
                    descLine.length() > 36 ? descLine.substring(0, 36) : descLine,
                    descLine.length() > 36 ? "  " + descLine.substring(36, Math.min(descLine.length(), 72)) : ""
            };

            drawStageCard(
                    g,
                    startX + i * (cardW + gap),
                    startY,
                    cardW,
                    cardH,
                    s.getId(),
                    "MÀN " + s.getId() + ": " + s.getName().toUpperCase(),
                    unlocked ? "[SẴN SÀNG]" : "[ĐANG KHÓA]",
                    details,
                    unlocked ? "▶ VÀO TRẬN CHIẾN" : "[CHƯA MỞ]",
                    unlocked ? s.getAccentColor() : new Color(100, 116, 139),
                    unlocked,
                    hovered == s.getId()
            );
        }

        // NÚT QUAY LẠI MENU CHÍNH
        int backW = 240;
        int backH = 44;
        int backX = (viewW - backW) / 2;
        int backY = startY + cardH + 28;
        boolean backHovered = (hovered == 99);

        g.setColor(backHovered ? new Color(51, 65, 85) : new Color(30, 41, 59));
        g.fillRoundRect(backX, backY, backW, backH, 10, 10);
        g.setColor(backHovered ? new Color(250, 204, 21) : new Color(100, 116, 139));
        g.setStroke(new BasicStroke(backHovered ? 2.0f : 1.0f));
        g.drawRoundRect(backX, backY, backW, backH, 10, 10);

        g.setFont(FONT_BUTTON);
        g.setColor(backHovered ? Color.WHITE : new Color(203, 213, 225));
        String backText = "◀  VỀ MENU CHÍNH";
        int bw = g.getFontMetrics().stringWidth(backText);
        g.drawString(backText, backX + (backW - bw) / 2, backY + 27);
    }

        private static void drawStageCard(Graphics2D g, int cx, int cy, int cw, int ch, int stageNum,
        String title, String statusBadge, String[] details,
                String actionText, Color accent, boolean unlocked, boolean hovered) {
            int drawY = (hovered && unlocked) ? cy - 6 : cy;

            // Bóng đổ
            g.setColor(new Color(0, 0, 0, hovered ? 180 : 110));
            g.fillRoundRect(cx + 4, drawY + 6, cw, ch, 14, 14);

            // Nền thẻ
            g.setColor(hovered && unlocked ? new Color(24, 34, 48, 250) : new Color(15, 23, 42, 235));
            g.fillRoundRect(cx, drawY, cw, ch, 14, 14);

            // Viền thẻ
            g.setColor(hovered && unlocked ? accent : (unlocked ? new Color(51, 65, 85) : new Color(30, 41, 59)));
            g.setStroke(new BasicStroke(hovered && unlocked ? 2.5f : 1.5f));
            g.drawRoundRect(cx, drawY, cw, ch, 14, 14);

            // Header huy hiệu màn
            g.setColor(unlocked ? accent : new Color(71, 85, 105));
            g.fillRoundRect(cx + 14, drawY + 14, 76, 22, 6, 6);
            g.setFont(FONT_BADGE);
            g.setColor(unlocked ? Color.BLACK : Color.WHITE);
            g.drawString("MÀN 0" + stageNum, cx + 22, drawY + 29);

            // Trạng thái mở / khóa
            g.setFont(FONT_BADGE);
            g.setColor(accent);
            g.drawString(statusBadge, cx + 100, drawY + 29);

            // Tên màn chơi
            g.setFont(FONT_TITLE_CARD);
            g.setColor(unlocked ? Color.WHITE : new Color(148, 163, 184));
            g.drawString(title, cx + 14, drawY + 64);

            // Đường phân tách
            g.setColor(new Color(51, 65, 85));
            g.drawLine(cx + 14, drawY + 74, cx + cw - 14, drawY + 74);

            // Nội dung chi tiết
            g.setFont(FONT_BODY);
            g.setColor(unlocked ? new Color(226, 232, 240) : new Color(100, 116, 139));
            int py = drawY + 102;
            for (String line : details) {
                g.drawString(line, cx + 14, py);
                py += 24;
            }

            // Nút hành động đáy thẻ
            int btnW = cw - 28;
            int btnH = 38;
            int btnX = cx + 14;
            int btnY = drawY + ch - 52;

            if (unlocked) {
                g.setColor(hovered ? accent : new Color(22, 101, 52));
                g.fillRoundRect(btnX, btnY, btnW, btnH, 8, 8);
                g.setColor(hovered ? Color.WHITE : new Color(74, 222, 128));
                g.drawRoundRect(btnX, btnY, btnW, btnH, 8, 8);

                g.setFont(FONT_BUTTON);
                g.setColor(hovered ? Color.BLACK : Color.WHITE);
                int aw = g.getFontMetrics().stringWidth(actionText);
                g.drawString(actionText, btnX + (btnW - aw) / 2, btnY + 24);
            } else {
                g.setColor(new Color(30, 41, 59));
                g.fillRoundRect(btnX, btnY, btnW, btnH, 8, 8);
                g.setColor(new Color(51, 65, 85));
                g.drawRoundRect(btnX, btnY, btnW, btnH, 8, 8);

                g.setFont(FONT_BUTTON);
                g.setColor(new Color(100, 116, 139));
                int aw = g.getFontMetrics().stringWidth(actionText);
                g.drawString(actionText, btnX + (btnW - aw) / 2, btnY + 24);
            }
        }

        // ==========================================
        // MODAL HƯỚNG DẪN ĐIỀU KHIỂN (HOW TO PLAY)
        // ==========================================
        public static boolean isHoveredHowToPlayClose(int viewW, int viewH, Point mousePos) {
            if (mousePos == null) return false;
            int modalW = 920;
            int modalH = 600;
            int my = (viewH - modalH) / 2;
            int btnW = 260;
            int btnH = 38;
            int bx = (viewW - btnW) / 2;
            int by = my + modalH - 50;
            Rectangle r = new Rectangle(bx, by, btnW, btnH);
            return r.contains(mousePos);
        }

        public static void renderHowToPlayModal(Graphics2D g, int viewW, int viewH, Point mousePos) {
            // Phủ mờ toàn màn hình
            g.setColor(new Color(8, 12, 22, 235));
            g.fillRect(0, 0, viewW, viewH);

            int modalW = 920;
            int modalH = 600;
            int mx = (viewW - modalW) / 2;
            int my = (viewH - modalH) / 2;

            // Đổ bóng hộp
            g.setColor(new Color(0, 0, 0, 220));
            g.fillRoundRect(mx + 4, my + 8, modalW, modalH, 16, 16);

            // Nền khung hướng dẫn
            g.setColor(new Color(15, 23, 42, 252));
            g.fillRoundRect(mx, my, modalW, modalH, 16, 16);
            g.setColor(new Color(250, 204, 21));
            g.setStroke(new BasicStroke(2.0f));
            g.drawRoundRect(mx, my, modalW, modalH, 16, 16);

            // Tiêu đề chính
            g.setFont(FONT_TITLE_MODAL);
            String title = "[ CẨM NANG SINH TỒN & BÍ KÍP ĐIỀU KHIỂN TOÀN TẬP ]";
            int tw = g.getFontMetrics().stringWidth(title);
            g.setColor(new Color(250, 204, 21));
            g.drawString(title, mx + (modalW - tw) / 2, my + 34);

            g.setFont(FONT_BODY);
            g.setColor(new Color(148, 163, 184));
            String sub = "Chi tiết toàn bộ kỹ năng, cơ chế môi trường sinh thái và mục tiêu chiến thắng cả 2 màn chơi";
            int sw = g.getFontMetrics().stringWidth(sub);
            g.drawString(sub, mx + (modalW - sw) / 2, my + 52);

            // Đường gạch ngang phân cách
            g.setColor(new Color(51, 65, 85));
            g.drawLine(mx + 20, my + 64, mx + modalW - 20, my + 64);

            // Đường gạch dọc phân cách 2 cột
            g.drawLine(mx + 456, my + 74, mx + 456, my + modalH - 64);

            // TIÊU ĐỀ 2 CỘT (Sử dụng ký tự chuẩn để tránh lỗi font)
            int col1X = mx + 20;
            int col2X = mx + 474;
            int colW = 426;

            g.setFont(FONT_HUD_BOLD);
            g.setColor(new Color(56, 189, 248));
            g.drawString(">>  KỸ NĂNG CHIẾN ĐẤU & THAO TÁC", col1X + 4, my + 86);

            g.setColor(new Color(250, 204, 21));
            g.drawString("--  HỆ SINH THÁI, TIẾN HÓA & MỤC TIÊU  --", col2X + 4, my + 86);

            // CỘT 1: 5 THẺ KỸ NĂNG VÀ THAO TÁC ĐIỀU KHIỂN
            int c1Y = my + 98;
            int c1H = 66;
            int gap1 = 8;

            drawGuideCard(g, col1X, c1Y, colW, c1H,
                    "[DI CHUYỂN]", "ĐIỀU HƯỚNG ĐẦU RẮN", "Chuột / WASD",
                    new String[]{
                            "• Rê chuột định hướng đầu rắn hoặc dùng phím mũi tên / WASD.",
                            "• Rắn uốn lượn nhịp nhàng theo trỏ chuột, né tránh vật cản và đá."
                    },
                    new Color(56, 189, 248)
            );

            drawGuideCard(g, col1X, c1Y + (c1H + gap1), colW, c1H,
                    "[TĂNG TỐC]", "BƠI NHANH & LƯỚT HÚC", "SHIFT / SPACE",
                    new String[]{
                            "• Giữ CHUỘT TRÁI hoặc SHIFT để bơi/chạy nhanh (tốn thể lực).",
                            "• Bấm SPACE để LƯỚT HÚC (Dash) gây 40+ sát thương và húc văng quái!"
                    },
                    new Color(250, 204, 21)
            );

            drawGuideCard(g, col1X, c1Y + (c1H + gap1) * 2, colW, c1H,
                    "[CHIÊU 1]", "PHUN ĐỘC NỔ LAN (AoE)", "Chuột Phải / Q",
                    new String[]{
                            "• Bắn tia độc phát nổ lan diện rộng (AoE 68px), diệt sạch bầy mồi/đàn cá!",
                            "• Gây sát thương nổ + rút độc DoT cực mạnh cho Boss và Cá sấu."
                    },
                    new Color(192, 132, 252)
            );

            drawGuideCard(g, col1X, c1Y + (c1H + gap1) * 3, colW, c1H,
                    "[CHIÊU 2]", "RUNG ĐUÔI CHẤN ĐỘNG", "Phím [E] / [F]",
                    new String[]{
                            "• Tạo sóng âm chấn động hình vòng tròn làm choáng diện rộng 1.8s.",
                            "• Đẩy lùi mọi kẻ thù ra xa 90px, giải vây khẩn cấp khi bị quây bắt!"
                    },
                    new Color(249, 115, 22)
            );

            drawGuideCard(g, col1X, c1Y + (c1H + gap1) * 4, colW, c1H,
                    "[HỆ THỐNG]", "MENU TẠM DỪNG & TÙY CHỌN", "[P] / [ESC]",
                    new String[]{
                            "• Phím [P] / [ESC] mở Menu: Tiếp tục, Chơi lại [R], Đổi map [M], Thoát [Q].",
                            "• Điều hướng bằng chuột hoặc phím Lên / Xuống (W / S) + [ENTER]."
                    },
                    new Color(148, 163, 184)
            );

            // CỘT 2: 4 THẺ HỆ SINH THÁI, TIẾN HÓA & MỤC TIÊU CHIẾN THẮNG
            int c2Y = my + 98;
            int c2H = 85;
            int gap2 = 8;

            drawGuideCard(g, col2X, c2Y, colW, c2H,
                    "[HỒI PHỤC]", "HỒI MÁU & ẨN NẤP", "Tự nhiên / Cỏ / Diệt quái",
                    new String[]{
                            "• Tự nhiên hồi +1 HP/s. Nấp Bụi cỏ/Hang đá/Rạn san hô tăng lên +4 HP/s.",
                            "• Tiêu diệt mục tiêu để hồi máu: Mồi (+2-3 HP), Rắn AI / Cá sấu (+12-15 HP), Boss (+40 HP).",
                            "• Nấp trong cỏ/san hô còn giúp tránh kẻ săn mồi; chui Hang Đá để dịch chuyển tức thời!"
                    },
                    new Color(74, 222, 128)
            );

            drawGuideCard(g, col2X, c2Y + (c2H + gap2), colW, c2H,
                    "[SĂN MỒI]", "ĐỘNG VẬT NHỎ & ĐIỂM EXP", "3 ~ 12 EXP / Con",
                    new String[]{
                            "• Cá nhỏ, chuột, ếch, bướm: Nhận từ 3 EXP mỗi con khi ăn hoặc bắn hạ.",
                            "• Thỏ & Cá lớn: Nhận 4 EXP. Rắn AI & Cá sấu nhận 10 ~ 12 EXP.",
                            "• Boss khổng lồ thưởng lượng lớn EXP (60-150 EXP) và 500-1800 Điểm!"
                    },
                    new Color(251, 191, 36)
            );

            drawGuideCard(g, col2X, c2Y + (c2H + gap2) * 2, colW, c2H,
                    "[TIẾN HÓA]", "THĂNG CẤP TIẾN HÓA", "Phím 1, 2, 3 / Click",
                    new String[]{
                            "• Đủ EXP lên cấp: Thân dài thêm, mở khóa chiêu và chọn 1 trong 3 thẻ:",
                            "  [1] Tăng tốc chạy (+25px/s) | [2] Tăng dame chiêu (+15 Dame)",
                            "  [3] Tăng Máu tối đa (+60 HP) và hồi phục khẩn cấp +35 Máu tức thì!"
                    },
                    new Color(129, 140, 248)
            );

            drawGuideCard(g, col2X, c2Y + (c2H + gap2) * 3, colW, c2H,
                    "[MỤC TIÊU]", "MỤC TIÊU CHIẾN THẮNG", "Diệt 2 Boss / Màn",
                    new String[]{
                            "• Màn 1 (Thảo Nguyên): Hạ gục Bạch Mao Hùng (Lv2) & Cự Trăn (Lv3).",
                            "• Màn 2 (Đại Dương): Hạ gục Bạch Tuộc Cự Đại (Lv2) & Hải Long (Lv3).",
                            "• Tiêu diệt toàn bộ Boss của màn để đoạt danh hiệu Bá Chủ Sinh Thái!"
                    },
                    new Color(244, 63, 94)
            );

            // NÚT ĐÓNG HƯỚNG DẪN Ở ĐÁY
            int btnW = 260;
            int btnH = 38;
            int bx = (viewW - btnW) / 2;
            int by = my + modalH - 50;
            boolean hov = isHoveredHowToPlayClose(viewW, viewH, mousePos);

            g.setColor(hov ? new Color(239, 68, 68) : new Color(30, 41, 59));
            g.fillRoundRect(bx, by, btnW, btnH, 8, 8);
            g.setColor(hov ? Color.WHITE : new Color(71, 85, 105));
            g.drawRoundRect(bx, by, btnW, btnH, 8, 8);

            g.setFont(FONT_BUTTON);
            g.setColor(hov ? Color.WHITE : new Color(226, 232, 240));
            String closeStr = "X  ĐÓNG HƯỚNG DẪN (ESC)";
            int cw = g.getFontMetrics().stringWidth(closeStr);
            g.drawString(closeStr, bx + (btnW - cw) / 2, by + 24);
        }

        private static void drawGuideCard(Graphics2D g, int x, int y, int w, int h,
        String tag, String title, String hotkey,
                String[] lines, Color accent) {
            // Nền thẻ
            g.setColor(new Color(20, 28, 44, 215));
            g.fillRoundRect(x, y, w, h, 8, 8);
            g.setColor(new Color(51, 65, 85, 200));
            g.setStroke(new BasicStroke(1.0f));
            g.drawRoundRect(x, y, w, h, 8, 8);

            // Vạch màu chỉ định loại kỹ năng bên trái
            g.setColor(accent);
            g.fillRect(x + 2, y + 4, 3, h - 8);

            // Tag danh mục
            g.setFont(FONT_BADGE);
            g.setColor(accent);
            g.drawString(tag, x + 10, y + 18);
            int tagW = g.getFontMetrics().stringWidth(tag);

            // Tên chức năng
            g.setColor(Color.WHITE);
            g.drawString(title, x + 10 + tagW + 6, y + 18);

            // Huy hiệu phím tắt góc phải
            if (hotkey != null && !hotkey.isEmpty()) {
                g.setFont(FONT_SMALL_BOLD);
                int hkw = g.getFontMetrics().stringWidth(hotkey);
                int badgeW = hkw + 10;
                int badgeH = 18;
                int badgeX = x + w - badgeW - 8;
                int badgeY = y + 5;
                g.setColor(new Color(30, 41, 59));
                g.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 4, 4);
                g.setColor(accent);
                g.drawRoundRect(badgeX, badgeY, badgeW, badgeH, 4, 4);
                g.drawString(hotkey, badgeX + 5, badgeY + 13);
            }

            // Các dòng mô tả chi tiết
            g.setFont(FONT_SMALL_REGULAR);
            int textY = y + 34;
            for (int i = 0; i < lines.length; i++) {
                g.setColor(i == 0 ? new Color(226, 232, 240) : new Color(148, 163, 184));
                g.drawString(lines[i], x + 10, textY);
                textY += 15;
            }
        }

        // ==========================================
        // HUD THEO DÕI TIẾN ĐỘ NHIỆM VỤ MÀN 1
        // ==========================================
        public static void renderStage1ObjectivesHUD(Graphics2D g, int viewW, int viewH, int currentStage,
        boolean bearDefeated, boolean pythonDefeated, List<Boss> bosses, int playerLevel) {
            renderStageObjectivesHUD(g, viewW, viewH, currentStage, bearDefeated, pythonDefeated, false, bosses, playerLevel);
        }

        public static void renderStageObjectivesHUD(Graphics2D g, int viewW, int viewH, int currentStage,
        boolean bearDefeated, boolean pythonDefeated, boolean swampKingDefeated,
        List<Boss> bosses, int playerLevel) {
            renderStageObjectivesHUD(g, viewW, viewH, currentStage, bearDefeated, pythonDefeated, false, swampKingDefeated, bosses, playerLevel);
        }

        public static void renderStageObjectivesHUD(Graphics2D g, int viewW, int viewH, int currentStage,
        boolean bearDefeated, boolean pythonDefeated,
        boolean octopusDefeated, boolean swampKingDefeated,
        List<Boss> bosses, int playerLevel) {
            Set<Boss.Type> defeated = EnumSet.noneOf(Boss.Type.class);
            if (bearDefeated) defeated.add(Boss.Type.BEAR);
            if (pythonDefeated) defeated.add(Boss.Type.GIANT_PYTHON);
            if (octopusDefeated) defeated.add(Boss.Type.OCTOPUS);
            if (swampKingDefeated) defeated.add(Boss.Type.SWAMP_KING);
            renderStageObjectivesHUD(g, viewW, viewH, currentStage, defeated, bosses, playerLevel);
        }

        public static void renderStageObjectivesHUD(Graphics2D g, int viewW, int viewH, int currentStage,
        Set<Boss.Type> defeatedBosses, List<Boss> bosses, int playerLevel) {
            StageObjectivesRenderer.renderHUD(g, currentStage, defeatedBosses, bosses);
        }

        // ==========================================
        // MÀN HÌNH VICTORY (CHIẾN THẮNG)
        // ==========================================
        public static int getHoveredVictoryButton(int viewW, int viewH, Point mousePos) {
            if (mousePos == null) return 0;
            int btnW = 160;
            int btnH = 44;
            int gap = 16;
            int totalW = btnW * 3 + gap * 2;
            int startX = (viewW - totalW) / 2;
            int startY = viewH / 2 + 130;

            for (int i = 0; i < 3; i++) {
                Rectangle r = new Rectangle(startX + i * (btnW + gap), startY, btnW, btnH);
                if (r.contains(mousePos)) {
                    return i + 1; // 1: Chơi lại, 2: Chọn màn khác, 3: Menu chính
                }
            }
            return 0;
        }

        public static void renderVictoryScreen(Graphics2D g, int viewW, int viewH, Point mousePos,
        double playTime, int score, int level, int kills, double animTime) {
            renderVictoryScreen(g, viewW, viewH, mousePos, playTime, score, level, kills, animTime, 1);
        }

        public static void renderVictoryScreen(Graphics2D g, int viewW, int viewH, Point mousePos,
        double playTime, int score, int level, int kills, double animTime, int stageId) {
            // Phủ mờ toàn màn hình bằng tông vàng kim sang trọng
            g.setColor(new Color(10, 20, 15, 230));
            g.fillRect(0, 0, viewW, viewH);

            // Hiệu ứng pháo hoa tia sáng chiến thắng
            for (int i = 0; i < 36; i++) {
                double angle = (i * Math.PI * 2.0 / 36) + animTime * 0.5;
                double dist = 140 + Math.sin(animTime * 3.0 + i) * 60;
                int px = (int)(viewW / 2 + Math.cos(angle) * dist);
                int py = (int)(viewH / 2 - 80 + Math.sin(angle) * dist);
                g.setColor(new Color(250, 204, 21, 140));
                g.fillOval(px - 3, py - 3, 6, 6);
            }

            // KHUNG THÔNG BÁO CHIẾN THẮNG
            int boxW = 540;
            int boxH = 410;
            int bx = (viewW - boxW) / 2;
            int by = (viewH - boxH) / 2 - 20;

            // Nền hộp vinh quang
            g.setColor(new Color(15, 23, 42, 245));
            g.fillRoundRect(bx, by, boxW, boxH, 18, 18);
            g.setColor(new Color(250, 204, 21));
            g.setStroke(new BasicStroke(3.0f));
            g.drawRoundRect(bx, by, boxW, boxH, 18, 18);

            // Tiêu đề Hoàng Kim
            g.setFont(FONT_TITLE_LARGE);
            String vicStr = "★ VICTORY ★";
            int vw = g.getFontMetrics().stringWidth(vicStr);
            g.setColor(new Color(250, 204, 21));
            g.drawString(vicStr, (viewW - vw) / 2, by + 55);

            g.setFont(FONT_TITLE_SECTION);
            String sub = StageObjectivesRenderer.getVictoryTitle(stageId);
            int sw = g.getFontMetrics().stringWidth(sub);
            g.setColor(new Color(74, 222, 128));
            g.drawString(sub, (viewW - sw) / 2, by + 90);

            g.setFont(FONT_BODY);
            String sub2 = StageObjectivesRenderer.getVictorySubtitle(stageId);
            int s2w = g.getFontMetrics().stringWidth(sub2);
            g.setColor(new Color(203, 213, 225));
            g.drawString(sub2, (viewW - s2w) / 2, by + 115);

            // Đường gạch ngang
            g.setColor(new Color(51, 65, 85));
            g.drawLine(bx + 25, by + 130, bx + boxW - 25, by + 130);

            // BẢNG THỐNG KÊ CHIẾN TÍCH
            int statY = by + 162;
            int col1 = bx + 45;
            int col2 = bx + 300;

            int minutes = (int)(playTime / 60);
            int seconds = (int)(playTime % 60);
            String timeStr = String.format("%02d:%02d", minutes, seconds);

            drawStatRow(g, col1, statY, "• Thời Gian Vượt Màn:", timeStr, new Color(56, 189, 248));
            drawStatRow(g, col2, statY, "★ Tổng Điểm Ghi Được:", score + " PTS", new Color(250, 204, 21));

            statY += 46;
            drawStatRow(g, col1, statY, "• Cấp Tiến Hóa Đạt:", "Cấp " + level, new Color(74, 222, 128));
            drawStatRow(g, col2, statY, "• Số Kẻ Địch Đã Diệt:", kills + " Kẻ Địch", new Color(244, 63, 94));

            statY += 46;
            Boss.Type[] vicBosses = StageRegistry.get(stageId).getBosses();
            if (vicBosses.length >= 2) {
                drawStatRow(g, col1, statY, "• Boss 1: " + StageObjectivesRenderer.getShortBossName(vicBosses[0]), "ĐÃ HẠ GỤC ✓", new Color(74, 222, 128));
                drawStatRow(g, col2, statY, "• Boss 2: " + StageObjectivesRenderer.getShortBossName(vicBosses[1]), "ĐÃ HẠ GỤC ✓", new Color(74, 222, 128));
            } else if (vicBosses.length == 1) {
                drawStatRow(g, col1, statY, "• Boss Cuối: " + StageObjectivesRenderer.getShortBossName(vicBosses[0]), "ĐÃ HẠ GỤC ✓", new Color(74, 222, 128));
            }

            // 3 NÚT TƯƠNG TÁC
            int hovered = getHoveredVictoryButton(viewW, viewH, mousePos);
            int btnW = 160;
            int btnH = 44;
            int gap = 16;
            int totalW = btnW * 3 + gap * 2;
            int startX = (viewW - totalW) / 2;
            int startY = viewH / 2 + 130;

            String replayStr = "▶  CHƠI LẠI MÀN " + stageId;
            drawActionButton(g, startX, startY, btnW, btnH, replayStr, new Color(34, 197, 94), hovered == 1);
            drawActionButton(g, startX + btnW + gap, startY, btnW, btnH, "✦  CHỌN MÀN KHÁC", new Color(56, 189, 248), hovered == 2);
            drawActionButton(g, startX + (btnW + gap) * 2, startY, btnW, btnH, "◀  MENU CHÍNH", new Color(250, 204, 21), hovered == 3);
        }

        // ==========================================
        // MÀN HÌNH DEFEAT (THẤT BẠI)
        // ==========================================
        public static int getHoveredDefeatButton(int viewW, int viewH, Point mousePos) {
            if (mousePos == null) return 0;
            int btnW = 160;
            int btnH = 44;
            int gap = 16;
            int totalW = btnW * 3 + gap * 2;
            int startX = (viewW - totalW) / 2;
            int startY = viewH / 2 + 130;

            for (int i = 0; i < 3; i++) {
                Rectangle r = new Rectangle(startX + i * (btnW + gap), startY, btnW, btnH);
                if (r.contains(mousePos)) {
                    return i + 1; // 1: Thử lại, 2: Chọn màn khác, 3: Menu chính
                }
            }
            return 0;
        }

        public static void renderDefeatScreen(Graphics2D g, int viewW, int viewH, Point mousePos,
        double playTime, int score, int level, boolean bearDefeated, boolean pythonDefeated, double animTime) {
            renderDefeatScreen(g, viewW, viewH, mousePos, playTime, score, level, bearDefeated, pythonDefeated, false, false, animTime, 1);
        }

        public static void renderDefeatScreen(Graphics2D g, int viewW, int viewH, Point mousePos,
        double playTime, int score, int level, boolean bearDefeated, boolean pythonDefeated,
        boolean swampKingDefeated, double animTime, int stageId) {
            renderDefeatScreen(g, viewW, viewH, mousePos, playTime, score, level, bearDefeated, pythonDefeated, false, swampKingDefeated, animTime, stageId);
        }

        public static void renderDefeatScreen(Graphics2D g, int viewW, int viewH, Point mousePos,
        double playTime, int score, int level, boolean bearDefeated, boolean pythonDefeated,
        boolean octopusDefeated, boolean swampKingDefeated, double animTime, int stageId) {
            Set<Boss.Type> defeated = EnumSet.noneOf(Boss.Type.class);
            if (bearDefeated) defeated.add(Boss.Type.BEAR);
            if (pythonDefeated) defeated.add(Boss.Type.GIANT_PYTHON);
            if (octopusDefeated) defeated.add(Boss.Type.OCTOPUS);
            if (swampKingDefeated) defeated.add(Boss.Type.SWAMP_KING);
            renderDefeatScreen(g, viewW, viewH, mousePos, playTime, score, level, defeated, animTime, stageId);
        }

        public static void renderDefeatScreen(Graphics2D g, int viewW, int viewH, Point mousePos,
        double playTime, int score, int level, Set<Boss.Type> defeatedBosses, double animTime, int stageId) {
            // Phủ mờ nền tông đỏ thẫm bi tráng
            g.setColor(new Color(25, 10, 10, 235));
            g.fillRect(0, 0, viewW, viewH);

            // KHUNG THÔNG BÁO TỬ TRẬN
            int boxW = 540;
            int boxH = 410;
            int bx = (viewW - boxW) / 2;
            int by = (viewH - boxH) / 2 - 20;

            g.setColor(new Color(20, 15, 20, 245));
            g.fillRoundRect(bx, by, boxW, boxH, 18, 18);
            g.setColor(new Color(220, 38, 38));
            g.setStroke(new BasicStroke(3.0f));
            g.drawRoundRect(bx, by, boxW, boxH, 18, 18);

            // Tiêu đề Đỏ Máu
            g.setFont(FONT_TITLE_LARGE);
            String defStr = "☠ DEFEAT ☠";
            int dw = g.getFontMetrics().stringWidth(defStr);
            g.setColor(new Color(239, 68, 68));
            g.drawString(defStr, (viewW - dw) / 2, by + 55);

            g.setFont(FONT_TITLE_SECTION);
            String sub = StageObjectivesRenderer.getDefeatTitle(stageId);
            int sw = g.getFontMetrics().stringWidth(sub);
            g.setColor(new Color(248, 113, 113));
            g.drawString(sub, (viewW - sw) / 2, by + 90);

            g.setFont(FONT_BODY);
            String sub2 = StageObjectivesRenderer.getDefeatSubtitle(stageId);
            int s2w = g.getFontMetrics().stringWidth(sub2);
            g.setColor(new Color(203, 213, 225));
            g.drawString(sub2, (viewW - s2w) / 2, by + 115);

            // Đường gạch ngang
            g.setColor(new Color(51, 65, 85));
            g.drawLine(bx + 25, by + 130, bx + boxW - 25, by + 130);

            // BẢNG THỐNG KÊ TIẾN TRÌNH
            int statY = by + 162;
            int col1 = bx + 45;
            int col2 = bx + 300;

            int minutes = (int)(playTime / 60);
            int seconds = (int)(playTime % 60);
            String timeStr = String.format("%02d:%02d", minutes, seconds);

            drawStatRow(g, col1, statY, "• Thời Gian Sống Sót:", timeStr, new Color(56, 189, 248));
            drawStatRow(g, col2, statY, "★ Điểm Số Đạt Được:", score + " PTS", new Color(250, 204, 21));

            statY += 46;
            drawStatRow(g, col1, statY, "• Cấp Tiến Hóa Cuối:", "Cấp " + level, new Color(74, 222, 128));
            StageObjectivesRenderer.renderDefeatBossSummary(g, stageId, defeatedBosses, col1, col2, statY);

            // 3 NÚT TƯƠNG TÁC
            int hovered = getHoveredDefeatButton(viewW, viewH, mousePos);
            int btnW = 160;
            int btnH = 44;
            int gap = 16;
            int totalW = btnW * 3 + gap * 2;
            int startX = (viewW - totalW) / 2;
            int startY = viewH / 2 + 130;

            String retryStr = "▶  THỬ LẠI MÀN " + stageId;
            drawActionButton(g, startX, startY, btnW, btnH, retryStr, new Color(239, 68, 68), hovered == 1);
            drawActionButton(g, startX + btnW + gap, startY, btnW, btnH, "✦  CHỌN MÀN KHÁC", new Color(56, 189, 248), hovered == 2);
            drawActionButton(g, startX + (btnW + gap) * 2, startY, btnW, btnH, "◀  MENU CHÍNH", new Color(250, 204, 21), hovered == 3);
        }

        private static void drawStatRow(Graphics2D g, int x, int y, String label, String value, Color valColor) {
            g.setFont(FONT_BODY);
            g.setColor(new Color(148, 163, 184));
            g.drawString(label, x, y);

            g.setFont(FONT_TITLE_CARD);
            g.setColor(valColor);
            g.drawString(value, x, y + 18);
        }

        private static void drawActionButton(Graphics2D g, int x, int y, int w, int h, String text, Color accent, boolean hovered) {
            int drawY = hovered ? y - 3 : y;

            g.setColor(new Color(0, 0, 0, hovered ? 180 : 120));
            g.fillRoundRect(x + 2, drawY + 4, w, h, 10, 10);

            g.setColor(hovered ? new Color(30, 41, 59) : new Color(15, 23, 42));
            g.fillRoundRect(x, drawY, w, h, 10, 10);

            g.setColor(hovered ? accent : new Color(71, 85, 105));
            g.setStroke(new BasicStroke(hovered ? 2.5f : 1.5f));
            g.drawRoundRect(x, drawY, w, h, 10, 10);

            g.setFont(FONT_BUTTON);
            g.setColor(hovered ? Color.WHITE : new Color(226, 232, 240));
            int tw = g.getFontMetrics().stringWidth(text);
            g.drawString(text, x + (w - tw) / 2, drawY + h / 2 + 5);
        }

        // ==========================================
        // MENU TẠM DỪNG (PAUSE MENU MODAL)
        // ==========================================
        public static final int PAUSE_BTN_RESUME = 1;
        public static final int PAUSE_BTN_RESTART = 2;
        public static final int PAUSE_BTN_CHANGE_MAP = 3;
        public static final int PAUSE_BTN_EXIT = 4;

        public static int getHoveredPauseButton(int viewW, int viewH, Point mousePos) {
            if (mousePos == null) return 0;
            int boxW = 460;
            int boxH = 430;
            int bx = (viewW - boxW) / 2;
            int by = (viewH - boxH) / 2;

            int btnW = 380;
            int btnH = 48;
            int gap = 14;
            int btnX = bx + (boxW - btnW) / 2;
            int startY = by + 120;

            for (int i = 0; i < 4; i++) {
                Rectangle r = new Rectangle(btnX, startY + i * (btnH + gap), btnW, btnH);
                if (r.contains(mousePos)) {
                    return i + 1; // 1: Resume, 2: Restart, 3: Change Map, 4: Exit
                }
            }
            return 0;
        }

        public static void renderPauseMenu(Graphics2D g, int viewW, int viewH, Point mousePos,
        int selectedIndex, int currentStage, double playTime, int score, int level) {
            // 1. Phủ màn đen mờ toàn màn hình
            g.setColor(new Color(8, 12, 22, 215));
            g.fillRect(0, 0, viewW, viewH);

            // 2. Kích thước hộp hội thoại
            int boxW = 460;
            int boxH = 430;
            int bx = (viewW - boxW) / 2;
            int by = (viewH - boxH) / 2;

            // Đổ bóng hộp
            g.setColor(new Color(0, 0, 0, 210));
            g.fillRoundRect(bx + 4, by + 8, boxW, boxH, 18, 18);

            // Nền hộp Modal
            g.setColor(new Color(15, 23, 42, 250));
            g.fillRoundRect(bx, by, boxW, boxH, 18, 18);

            // Viền phát sáng theo màn (lấy động từ Stage)
            Stage pauseStage = StageRegistry.get(currentStage);
            Color themeColor = pauseStage.getAccentColor();
            g.setColor(themeColor);
            g.setStroke(new BasicStroke(2.5f));
            g.drawRoundRect(bx, by, boxW, boxH, 18, 18);

            // 3. Tiêu đề: Vẽ biểu tượng pause bằng hai vạch pixel vàng kim sắc nét
            g.setFont(FONT_TITLE_MODAL);
            String title = "TRÒ CHƠI TẠM DỪNG";
            int tw = g.getFontMetrics().stringWidth(title);
            int titleTotalW = tw + 26;
            int titleStartX = bx + (boxW - titleTotalW) / 2;

            // Biểu tượng pause pixel-art 2 thanh dọc
            g.setColor(new Color(250, 204, 21));
            g.fillRect(titleStartX, by + 24, 6, 18);
            g.fillRect(titleStartX + 9, by + 24, 6, 18);

            // Chữ tiêu đề
            g.drawString(title, titleStartX + 26, by + 40);

            // Huy hiệu Màn chơi hiện tại
            String stageName = "[ MÀN " + pauseStage.getId() + ": " + pauseStage.getName().toUpperCase() + " ]";
            g.setFont(FONT_HUD_BOLD);
            int snw = g.getFontMetrics().stringWidth(stageName);
            g.setColor(themeColor);
            g.drawString(stageName, bx + (boxW - snw) / 2, by + 64);

            // Dòng thông số ván chơi (Thời gian, Điểm, Cấp)
            int minutes = (int)(playTime / 60);
            int seconds = (int)(playTime % 60);
            String stats = String.format("THỜI GIAN: %02d:%02d  |  ĐIỂM: %d PTS  |  CẤP: %d", minutes, seconds, score, level);
            g.setFont(FONT_BODY);
            int stw = g.getFontMetrics().stringWidth(stats);
            g.setColor(new Color(148, 163, 184));
            g.drawString(stats, bx + (boxW - stw) / 2, by + 88);

            // Đường gạch ngang phân cách
            g.setColor(new Color(51, 65, 85));
            g.drawLine(bx + 24, by + 104, bx + boxW - 24, by + 104);

            // 4. Bốn nút tương tác
            int mouseHovered = getHoveredPauseButton(viewW, viewH, mousePos);
            int btnW = 380;
            int btnH = 48;
            int gap = 14;
            int btnX = bx + (boxW - btnW) / 2;
            int startY = by + 120;

            // Button 1: TIẾP TỤC
            boolean act1 = (mouseHovered == PAUSE_BTN_RESUME) || (mouseHovered == 0 && selectedIndex == 0);
            drawPauseButton(g, btnX, startY, btnW, btnH,
                    "TIẾP TỤC TRẬN ĐẤU", "ESC / P",
                    new Color(34, 197, 94), act1);

            // Button 2: CHƠI LẠI
            boolean act2 = (mouseHovered == PAUSE_BTN_RESTART) || (mouseHovered == 0 && selectedIndex == 1);
            drawPauseButton(g, btnX, startY + (btnH + gap), btnW, btnH,
                    "CHƠI LẠI MÀN NÀY", "R",
                    new Color(245, 158, 11), act2);

            // Button 3: ĐỔI MÀN CHƠI (MAP)
            boolean act3 = (mouseHovered == PAUSE_BTN_CHANGE_MAP) || (mouseHovered == 0 && selectedIndex == 2);
            drawPauseButton(g, btnX, startY + (btnH + gap) * 2, btnW, btnH,
                    "ĐỔI MÀN CHƠI (MAP)", "M",
                    new Color(56, 189, 248), act3);

            // Button 4: THOÁT RA MENU CHÍNH
            boolean act4 = (mouseHovered == PAUSE_BTN_EXIT) || (mouseHovered == 0 && selectedIndex == 3);
            drawPauseButton(g, btnX, startY + (btnH + gap) * 3, btnW, btnH,
                    "THOÁT RA MENU CHÍNH", "Q",
                    new Color(244, 63, 94), act4);

            // 5. Gợi ý điều khiển ở đáy hộp
            g.setFont(FONT_SMALL_REGULAR);
            g.setColor(new Color(100, 116, 139));
            String tip = "Click chuột hoặc dùng phím Lên / Xuống (W / S) + [ENTER] để chọn";
            int tipW = g.getFontMetrics().stringWidth(tip);
            g.drawString(tip, bx + (boxW - tipW) / 2, by + boxH - 18);
        }

        private static void drawPauseButton(Graphics2D g, int x, int y, int w, int h,
        String label, String hotkey, Color accent, boolean isActive) {
            int drawY = isActive ? y - 2 : y;

            // Đổ bóng nút
            g.setColor(new Color(0, 0, 0, isActive ? 190 : 130));
            g.fillRoundRect(x + 2, drawY + 5, w, h, 10, 10);

            // Nền nút
            g.setColor(isActive ? new Color(30, 41, 59, 252) : new Color(15, 23, 42, 235));
            g.fillRoundRect(x, drawY, w, h, 10, 10);

            // Viền nút
            g.setColor(isActive ? accent : new Color(71, 85, 105));
            g.setStroke(new BasicStroke(isActive ? 2.5f : 1.2f));
            g.drawRoundRect(x, drawY, w, h, 10, 10);

            // Chấm tròn hoặc icon mũi tên bên trái
            if (isActive) {
                g.setColor(accent);
                g.fillPolygon(
                        new int[]{x + 14, x + 23, x + 14},
                        new int[]{drawY + h / 2 - 6, drawY + h / 2, drawY + h / 2 + 6},
                        3
                );
            } else {
                g.setColor(new Color(100, 116, 139));
                g.fillOval(x + 15, drawY + h / 2 - 4, 8, 8);
            }

            // Nhãn chính
            g.setFont(FONT_BUTTON);
            g.setColor(isActive ? Color.WHITE : new Color(226, 232, 240));
            g.drawString(label, x + 32, drawY + h / 2 + 5);

            // Huy hiệu phím tắt bên phải
            if (hotkey != null && !hotkey.isEmpty()) {
                g.setFont(FONT_BADGE);
                int hkw = g.getFontMetrics().stringWidth(hotkey);
                int badgeW = hkw + 14;
                int badgeH = 22;
                int badgeX = x + w - badgeW - 12;
                int badgeY = drawY + (h - badgeH) / 2;

                g.setColor(isActive ? accent : new Color(51, 65, 85));
                g.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 6, 6);
                g.setColor(isActive ? Color.BLACK : new Color(203, 213, 225));
                int thw = g.getFontMetrics().stringWidth(hotkey);
                g.drawString(hotkey, badgeX + (badgeW - thw) / 2, badgeY + 15);
            }
        }

        // =========================================================================
        // ĐÀN CÁ NHỎ HẬU CẢNH BIỂN SÂU (MAP 2 AMBIENT FISH SCHOOLS)
        // 3 Đàn cá nhỏ bơi theo đội hình, bóng mờ (alpha ~0.20), không va chạm, 0 GC
}