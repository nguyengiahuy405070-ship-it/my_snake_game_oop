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

## 4. Luật bắt buộc cho AI & Thành viên (Chống đè code)
1. **Bắt buộc đọc trước:** Luôn đọc `ARCHITECTURE.md` và `PLAN_AND_RULES.md` trước khi sửa code.
2. **VÙNG ĐỎ (Cấm nhồi code mới):** Các file `LayeredRenderer.java`, `GamePanel.java`, `Chunk.java`, `Boss.java`, `Config.java` đang rất lớn.
  - Mọi tính năng mới **BẮT BUỘC viết thành class/file mới** trong package tương ứng (`world/`, `render/`, `entity/`, `core/`).
  - Trong các file Vùng Đỏ, chỉ được chèn tối đa **1–5 dòng gọi hàm** vào class mới đó.
  - Tuyệt đối không tự ý format lại toàn bộ file (Reformat Code) hay sửa code ngoài phạm vi nhiệm vụ của mình.
3. **Quy tắc thêm hằng số (`Config.java`):** Nếu cần thêm hằng số mới, chỉ thêm vào **cuối file** dưới comment ghi rõ tên phần (ví dụ `// === PHAN 2: DIA HINH ===`) để tránh đè dòng của người khác.
4. **Quy tắc thêm ảnh/âm thanh:** Thống nhất chỉ thêm asset mới vào thư mục `src/assets/<ten_map_hoac_tinh_nang>/`, không copy trùng sang `assets/` ở thư mục gốc.
5. **Kiểm tra trước khi đẩy:** Phải biên dịch không lỗi, chạy thử game không crash và chỉ commit đúng các file thuộc phần việc của mình.