package cn.craftnext.gomoku.command.admin.sub;

import cn.craftnext.gomoku.command.BaseSubCommand;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.craftnext.gomoku.utils.FormHelper;
import cn.craftnext.gomoku.utils.I18n;
import cn.nukkit.Player;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.entity.Entity;

/**
 * @author LT_Name
 */
public class ConfigChessboardSubCommand extends BaseSubCommand {

    public ConfigChessboardSubCommand(String name) {
        super(name);
    }

    @Override
    public boolean canUser(CommandSender sender) {
        return sender.isPlayer() && sender.isOp();
    }

    @Override
    public String[] getAliases() {
        return new String[0];
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        Player player = (Player) sender;
        for (Entity entity : player.getLevel().getEntities()) {
            if (entity instanceof GomokuChessboardEntity) {
                if (entity.distance(player) < 2) {
                    FormHelper.showChessboardAdmin(player, (GomokuChessboardEntity) entity);
                    return true;
                }
            }
        }
        sender.sendMessage(I18n.tr(sender, "gomoku.command.chessboard_not_found"));
        return true;
    }

    @Override
    public CommandParameter[] getParameters() {
        return new CommandParameter[0];
    }
}
