package com.snakearena.test;

import com.snakearena.entity.Boss;
import com.snakearena.stage.Stage;
import com.snakearena.stage.StageRegistry;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * Kiểm tra khung Stage: dữ liệu của Stage phải KHỚP với hành vi cũ của game
 * (các hàm static trong Boss). Chạy bằng cách bấm Run trên hàm main.
 * In ra "TAT CA DAT" nếu mọi thứ đúng.
 */
public class VerifyStageTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("SAI: " + name);
        }
    }

    public static void main(String[] args) {
        // 1. Stage khớp với hàm cũ trong Boss
        for (int id = 1; id <= 3; id++) {
            Stage s = StageRegistry.get(id);
            check("id " + id, s.getId() == id);
            check("biome " + id, s.getBiome() == Boss.getBiomeForStage(id));
            check("bosses " + id, Arrays.equals(s.getBosses(), Boss.getBossesForStage(id)));
            for (int level = 1; level <= 5; level++) {
                check("bossForLevel " + id + "/" + level,
                        s.getBossForLevel(level) == Boss.getBossForStageLevel(id, level));
            }
            for (Boss.Type t : Boss.Type.values()) {
                check("bossAllowed " + id + "/" + t,
                        s.isBossAllowed(t) == Boss.isBossAllowedInStage(t, id));
            }
        }

        // 2. Giá trị riêng của từng màn (đúng như code cũ)
        Stage forest = StageRegistry.get(1);
        Stage ocean = StageRegistry.get(2);
        check("forest khong phai the gioi nuoc", !forest.isWaterWorld());
        check("ocean la the gioi nuoc", ocean.isWaterWorld());
        check("forest ca sau ban dau 6", forest.getInitialCrocodiles() == 6);
        check("ocean ca sau ban dau 8", ocean.getInitialCrocodiles() == 8);
        check("ocean ca sau toi da 9", ocean.getTargetCrocodiles() == 9);

        // 3. Đăng ký
        check("id la khong hop le -> man 1", StageRegistry.get(99).getId() == 1);
        check("so man da dang ky = 3", StageRegistry.getAll().size() == 3);
        check("so man choi duoc = 2", StageRegistry.getPlayable().size() == 2);
        check("man nui lua chua choi duoc", !StageRegistry.get(3).isPlayable());

        // 4. Điều kiện thắng
        Set<Boss.Type> none = EnumSet.noneOf(Boss.Type.class);
        Set<Boss.Type> oneForest = EnumSet.of(Boss.Type.BEAR);
        Set<Boss.Type> allForest = EnumSet.of(Boss.Type.BEAR, Boss.Type.GIANT_PYTHON);
        Set<Boss.Type> allOcean = EnumSet.of(Boss.Type.OCTOPUS, Boss.Type.SWAMP_KING);
        check("forest chua thang khi chua ha boss", !forest.isCleared(none));
        check("forest chua thang khi moi ha 1 boss", !forest.isCleared(oneForest));
        check("forest thang khi ha du 2 boss", forest.isCleared(allForest));
        check("ocean khong thang bang boss rung", !ocean.isCleared(allForest));
        check("ocean thang khi ha du 2 boss", ocean.isCleared(allOcean));

        System.out.println("Dat: " + passed + "  |  Sai: " + failed);
        System.out.println(failed == 0 ? "TAT CA DAT" : "CO LOI - xem cac dong SAI o tren");
    }
}
