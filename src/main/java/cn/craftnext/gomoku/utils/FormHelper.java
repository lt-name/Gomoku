package cn.craftnext.gomoku.utils;

import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowCustom;
import cn.nukkit.Player;
import cn.nukkit.form.element.ElementDropdown;
import cn.nukkit.form.element.ElementLabel;
import cn.nukkit.form.element.ElementStepSlider;

import java.util.List;

/**
 * @author LT_Name
 */
public class FormHelper {

    private FormHelper() {
        throw new UnsupportedOperationException();
    }

    public static void showChessboardAdmin(Player player, GomokuChessboardEntity chessboardEntity) {
        AdvancedFormWindowCustom custom = new AdvancedFormWindowCustom("五子棋设置");

        custom.addElement(new ElementLabel("五子棋设置")); // 0
        custom.addElement(new ElementDropdown("游戏模式", List.of("玩家对战", "人机对战"), chessboardEntity.getGameMode())); // 1
        custom.addElement(new ElementStepSlider("人机模式AI难度", List.of("简单", "中等", "困难(实验性)"), chessboardEntity.getAiLevel())); // 2

        custom.onResponded((response, cp) -> {
            int i = response.getDropdownResponse(1).getElementID();
            chessboardEntity.setGameMode(i);
            int aiLevel = response.getStepSliderResponse(2).getElementID();
            chessboardEntity.setAiLevel(aiLevel);
            cp.sendMessage("已保存配置");
        });

        custom.showToPlayer(player);
    }
}
