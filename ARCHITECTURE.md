# ARCHITECTURE – Snake Arena (đọc trước khi code)

Game viết bằng **Java thuần** (Swing / Graphics2D). KHÔNG dùng thư viện ngoài. JDK 21.

## Luật bắt buộc

1. **Mỗi map là một lớp con của `Stage`** (package `com.snakearena.stage`).
   Các lớp hiện có: `ForestStage` (màn 1), `OceanStage` (màn 2), `VolcanoStage` (màn 3, chưa chơi được).
2. **KHÔNG viết thêm `if (stageId == ...)`** ở bất kỳ đâu.
   Cần khác biệt giữa các map thì thêm một hàm vào `Stage`, rồi mỗi lớp con tự trả giá trị riêng của nó.
   Trong code, lấy màn hiện tại bằng `stage` (GamePanel) hoặc `world.getStage()` (ChunkManager).
3. Thêm map mới = tạo lớp con `Stage` + thêm 1 dòng vào `StageRegistry`.
4. **Chỉ sửa file thuộc tầng của mình** (xem bảng dưới). Cần sửa file của người khác thì nhắn nhóm trước.
5. Sau mỗi thay đổi: chạy game, thử cả map 1 và map 2, chạy `VerifyStageTest`. Chạy ổn mới commit.
6. Làm việc trên nhánh riêng. Chỉ gộp vào `master` bằng pull request.

## Chia tầng và file phụ trách

| Tầng | File chính |
|---|---|
| 1. Lõi Stage và luồng game | `stage/*`, `core/GamePanel.java`, `core/Config.java` |
| 2. Địa hình và va chạm | `world/Chunk.java`, `world/ChunkManager.java`, `core/FastNoise.java` |
| 3. Đồ họa thế giới | phần vẽ thế giới của `render/LayeredRenderer.java`, `render/ParticleSystem.java` |
| 4. Sinh vật | `entity/Boss.java`, `Prey.java`, `Eagle.java`, `Crocodile.java`, `AISnake.java` |
| 5. Giao diện, âm thanh, tài nguyên | phần HUD/menu của `render/LayeredRenderer.java`, `core/SoundManager.java`, `render/AssetManager.java`, `assets/` |

## Những chỗ còn dùng `stageId == ...` (cần chuyển dần sang `Stage`)

Tìm bằng Ctrl + Shift + F, gõ `stageId` hoặc `currentStage`. Mỗi người chỉ xử lý các kết quả nằm trong file của tầng mình.
Quy trình mỗi chỗ: thêm hàm vào `Stage` → ghi giá trị trong `ForestStage` và `OceanStage` giống hệt hành vi cũ → thay `if` bằng lời gọi hàm → chạy lại 2 map kiểm tra.

## Hỏi AI (vibe code) thì nhớ

- Dán file này vào đầu câu lệnh.
- Chỉ dán từng hàm cần sửa, không dán cả file dài (`LayeredRenderer.java` 9.000+ dòng).
- Yêu cầu AI giữ nguyên hành vi cũ và chỉ sửa đúng hàm đó.
- Đọc lại code AI viết, hiểu nó làm gì. Thầy cô có thể hỏi.
