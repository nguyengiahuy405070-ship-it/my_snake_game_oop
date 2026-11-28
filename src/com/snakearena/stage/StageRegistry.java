package com.snakearena.stage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Danh sách tất cả các màn chơi của game.
 * Màn chọn map đọc từ đây; muốn thêm map mới chỉ cần thêm một dòng vào ALL.
 */
public final class StageRegistry {

    private static final List<Stage> ALL = List.of(
            new ForestStage(),
            new OceanStage(),
            new VolcanoStage()
    );

    private StageRegistry() {}

    /** Lấy màn theo số thứ tự. Số không hợp lệ thì trả về màn 1 (giống hành vi cũ). */
    public static Stage get(int id) {
        for (Stage s : ALL) {
            if (s.getId() == id) {
                return s;
            }
        }
        return ALL.get(0);
    }

    /** Tất cả các màn đã đăng ký. */
    public static List<Stage> getAll() {
        return ALL;
    }

    /** Chỉ các màn đã chơi được (dùng cho màn chọn map). */
    public static List<Stage> getPlayable() {
        List<Stage> result = new ArrayList<>();
        for (Stage s : ALL) {
            if (s.isPlayable()) {
                result.add(s);
            }
        }
        return Collections.unmodifiableList(result);
    }
}
