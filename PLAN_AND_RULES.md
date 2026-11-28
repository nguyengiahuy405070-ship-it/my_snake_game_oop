# KẾ HOẠCH & LUẬT PHÁT TRIỂN GAME SNAKE ARENA ECOSYSTEM

## 1. Kiến trúc bắt buộc (KHÔNG ĐƯỢC PHÁ)
- Mọi màn chơi (Map/Stage) phải kế thừa từ `com.snakearena.stage.Stage` và đăng ký qua `StageRegistry`.
- Không viết cứng `if (stageId == 1)` rải rác khi có thể lấy dữ liệu đa hình từ `Stage`.
- Giữ nguyên cấu trúc package hiện có (`core`, `entity`, `render`, `stage`, `world`, `test`).

## 2. Những phần ĐÃ HOÀN THÀNH (Baseline ổn định trên `master`)
- Khung `Stage` (`Stage`, `StageRegistry`, `ForestStage`, `OceanStage`, `VolcanoStage`).
- Màn hình chọn màn (`renderStageSelect` trong `LayeredRenderer.java`) đọc động từ `StageRegistry`: hiển thị độ khó (★), mô tả, số Boss, mục tiêu.
- Thanh tiến độ hạ Boss (Boss Progress Bar) trong `renderStageObjectivesHUD`.

## 3. Lộ trình phát triển 5 phần (30/11 - 08/12)
- **Phần 1 (Lõi Stage & Tiến trình - Đã xong bước 1):**
    - Bước 2 (làm sau khi xong map 3): Mở khóa `VolcanoStage` (`isPlayable = true`), cấu hình thông số màn 3 và cân bằng độ khó.
- **Phần 2 (Địa hình & Môi trường):**
    - Map 1 & 2: Thêm bụi rậm che tầm nhìn (Rừng), vùng dòng chảy tăng/giảm tốc (Biển).
    - Map 3 (Núi lửa): Vũng dung nham (gây sát thương theo thời gian) và đá chắn.
- **Phần 3 (Hiệu ứng & Đồ họa):**
    - Map 1 & 2: Lá rơi/sương mù (Rừng), bong bóng/ánh sáng nước (Biển).
    - Map 3: Tro tàn bay, ánh sáng đỏ rực, cảnh báo thiên thạch rơi.
- **Phần 4 (Sinh vật & Boss):**
    - Map 1 & 2: Thêm 1 loại con mồi đặc trưng mỗi map; cân bằng máu & nhịp ra đòn của Gấu & Bạch Tuộc.
    - Map 3: Hoàn thiện Boss Rồng Núi Lửa (`VOID_DRAGON`) và 1-2 sinh vật chịu nhiệt đặc trưng.
- **Phần 5 (UI & Âm thanh):**
    - Map 1 & 2: Nhạc nền riêng cho từng map (`Clip`), làm gọn HUD, thêm Minimap nhỏ.
    - Map 3: Nhạc nền map Núi lửa và âm thanh dung nham/thiên thạch.

## 4. Luật bắt buộc cho AI (Antigravity) khi sửa code
1. Luôn đọc `ARCHITECTURE.md` và `PLAN_AND_RULES.md` trước khi viết code.
2. Chỉ sửa đúng các file nằm trong phạm vi yêu cầu của người dùng. Không tự ý refactor hay xóa code cũ đang chạy ổn.
3. Không tự ý đổi tên class, package hoặc chữ ký hàm (method signature) đang được file khác gọi.
4. Sau khi sửa xong phải đảm bảo project biên dịch không lỗi và giữ nguyên tính năng cũ.