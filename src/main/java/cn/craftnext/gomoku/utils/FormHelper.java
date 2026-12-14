package cn.craftnext.gomoku.utils;

import cn.craftnext.gomoku.ai.AIManager;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.lanink.gamecore.form.element.ResponseElementButton;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowCustom;
import cn.lanink.gamecore.form.windows.AdvancedFormWindowSimple;
import cn.nukkit.Player;
import cn.nukkit.form.element.ElementButtonImageData;
import cn.nukkit.form.element.ElementStepSlider;

import java.util.ArrayList;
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
        AdvancedFormWindowSimple simple = new AdvancedFormWindowSimple(I18n.tr(player, "gomoku.form.settings.title"));

        ResponseElementButton resetButton = new ResponseElementButton(
                I18n.tr(player, "gomoku.form.settings.reset"),
                new ElementButtonImageData(IMAGE_DATA_TYPE_PATH, "textures/ui/reset_chessboard")
        );
        resetButton.onClicked(c -> {
            chessboardEntity.clear();
            c.sendMessage(I18n.tr(c, "gomoku.form.settings.reset_done"));
        });

        ResponseElementButton pvpButton = new ResponseElementButton(
                I18n.tr(player, "gomoku.form.settings.pvp"),
                new ElementButtonImageData(IMAGE_DATA_TYPE_PATH, "textures/ui/pvp_mode")
        );
        pvpButton.onClicked(c -> {
            chessboardEntity.setGameMode(0);
            c.sendMessage(I18n.tr(c, "gomoku.form.settings.pvp_done"));
        });

        ResponseElementButton pveButton = new ResponseElementButton(
                I18n.tr(player, "gomoku.form.settings.pve"),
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
        AdvancedFormWindowCustom custom = new AdvancedFormWindowCustom(I18n.tr(player, "gomoku.form.ai.title"));

        List<String> aiList = AIManager.getAIList();
        List<String> aiNames = new ArrayList<>(aiList.size());
        for (String ai : aiList) {
            aiNames.add(I18n.tr(player, "gomoku.ai." + ai));
        }
        int i = Math.max(aiList.indexOf(chessboardEntity.getAiType()), 0);
        custom.addElement(new ElementStepSlider(I18n.tr(player, "gomoku.form.ai.difficulty"), aiNames, i)); // 0

        custom.onResponded((response, cp) -> {
            chessboardEntity.setGameMode(1);
            // 选项展示的是翻译文本，通过索引取回稳定的AI ID
            chessboardEntity.setAiType(aiList.get(response.getStepSliderResponse(0).getElementID()));
            cp.sendMessage(I18n.tr(cp, "gomoku.form.ai.saved"));
        });

        custom.showToPlayer(player);
    }
}
