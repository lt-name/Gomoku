package cn.craftnext.gomoku.utils;

import cn.craftnext.gomoku.ai.AIManager;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.lanink.gamecore.form.element.ResponseElementButton;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowCustom;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowSimple;
import cn.nukkit.Player;
import cn.nukkit.form.element.ElementButtonImageData;
import cn.nukkit.form.element.ElementStepSlider;

import java.util.List;

import static cn.nukkit.form.element.ElementButtonImageData.IMAGE_DATA_TYPE_PATH;

/**
 * @author LT_Name
 */
public class FormHelper {

    private FormHelper() {
        throw new UnsupportedOperationException();
    }

    public static void showChessboardAdmin(Player player, GomokuChessboardEntity chessboardEntity) {
        AdvancedFormWindowSimple simple = new AdvancedFormWindowSimple("五子棋设置");

        ResponseElementButton resetButton = new ResponseElementButton(
                "重置棋盘",
                new ElementButtonImageData(IMAGE_DATA_TYPE_PATH, "textures/ui/reset_chessboard")
        );
        resetButton.onClicked(c -> {
            chessboardEntity.clear();
            c.sendMessage("已重置棋盘");
        });

        ResponseElementButton pvpButton = new ResponseElementButton(
                "玩家对战",
                new ElementButtonImageData(IMAGE_DATA_TYPE_PATH, "textures/ui/pvp_mode")
        );
        pvpButton.onClicked(c -> {
            chessboardEntity.setGameMode(0);
            c.sendMessage("已切换为玩家对战模式");
        });

        ResponseElementButton pveButton = new ResponseElementButton(
                "人机对战",
                new ElementButtonImageData(IMAGE_DATA_TYPE_PATH, "textures/ui/pve_mode")
        );
        pveButton.onClicked(c -> {
            showChessboardAIConfig(c, chessboardEntity);
        });

        simple.addButton(resetButton);
        simple.addButton(pvpButton);
        simple.addButton(pveButton);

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
