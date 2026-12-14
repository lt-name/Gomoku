package cn.craftnext.gomoku.command.admin;

import cn.craftnext.gomoku.command.BaseCommand;
import cn.craftnext.gomoku.command.admin.sub.ClearChessboardSubCommand;
import cn.craftnext.gomoku.command.admin.sub.ConfigChessboardSubCommand;
import cn.craftnext.gomoku.command.admin.sub.PlaceChessboardSubCommand;
import cn.craftnext.gomoku.utils.I18n;
import cn.nukkit.Player;
import cn.nukkit.command.CommandSender;

/**
 * @author LT_Name
 */
public class AdminCommand extends BaseCommand {

    public AdminCommand(String name, String description) {
        super(name, description);

        this.setPermission("gomoku.admin");

        this.addSubCommand(new PlaceChessboardSubCommand("PlaceChessboard"));
        this.addSubCommand(new ConfigChessboardSubCommand("ConfigChessboard"));
        this.addSubCommand(new ClearChessboardSubCommand("ClearChessboard"));
    }

    @Override
    public void sendHelp(CommandSender sender) {
        sender.sendMessage("/" + this.getName() + " PlaceChessboard " + I18n.tr(sender, "gomoku.command.admin.help_place_chessboard"));

    }

    @Override
    public void sendGUI(Player player) {

    }
}
