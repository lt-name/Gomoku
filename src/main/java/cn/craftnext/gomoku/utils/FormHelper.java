package cn.craftnext.gomoku.utils;

import cn.craftnext.gomoku.ai.AIManager;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowCustom;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowSimple;
import cn.nukkit.Player;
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
        AdvancedFormWindowSimple simple = new AdvancedFormWindowSimple("五子棋设置");

        simple.addButton("重置棋盘", c -> {
            chessboardEntity.clear();
            c.sendMessage("已重置棋盘");
        });
        simple.addButton("玩家对战", c -> {
            chessboardEntity.setGameMode(0);
            c.sendMessage("已切换为玩家对战模式");
        });
        simple.addButton("人机对战", c -> {
            showChessboardAIConfig(c, chessboardEntity);
        });

        simple.showToPlayer(player);
    }

    public static void showChessboardAIConfig(Player player, GomokuChessboardEntity chessboardEntity) {
        AdvancedFormWindowCustom custom = new AdvancedFormWindowCustom("五子棋人机设置");

        List<String> aiList = AIManager.getAIList();
        String c = chessboardEntity.getAiType();
        int i = 0;
        if (c != null) {
            i = aiList.indexOf(c);
            if (i == -1) {
                i = 0;
            }
        }
        custom.addElement(new ElementStepSlider("人机模式AI难度", aiList, i)); // 0

        custom.onResponded((response, cp) -> {
            chessboardEntity.setGameMode(1);
            String ai = response.getStepSliderResponse(0).getElementContent();
            chessboardEntity.setAiType(ai);
            cp.sendMessage("已保存配置");
        });

        custom.showToPlayer(player);
    }
}
