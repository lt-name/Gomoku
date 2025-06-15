package cn.craftnext.gomoku.command.admin.sub;

import cn.craftnext.gomoku.command.BaseSubCommand;
import cn.craftnext.gomoku.entity.GomokuBlackPieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.craftnext.gomoku.entity.GomokuStoneBasketEntity;
import cn.nukkit.Player;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.entity.Entity;
import cn.nukkit.nbt.tag.CompoundTag;

/**
 * @author LT_Name
 */
public class PlaceChessboardSubCommand extends BaseSubCommand {

    public PlaceChessboardSubCommand(String name) {
        super(name);
    }

    @Override
    public boolean canUser(CommandSender sender) {
        return sender.isOp();
    }

    @Override
    public String[] getAliases() {
        return new String[0];
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        Player player = (Player) sender;
        if (args.length > 1) {
            switch (args[1]) {
                case "bp":
                    GomokuBlackPieceEntity entity = new GomokuBlackPieceEntity(player.getChunk(), Entity.getDefaultNBT(player.getPosition()));
                    entity.spawnToAll();
                    return true;
                case "sb":
                    int type = 0;
                    if (args.length > 2) {
                        type = Integer.parseInt(args[2]);
                    }
                    CompoundTag defaultNBT = Entity.getDefaultNBT(player.getPosition());
                    defaultNBT.putInt("type", type);
                    GomokuStoneBasketEntity basketEntity = new GomokuStoneBasketEntity(player.getChunk(), defaultNBT);
                    basketEntity.spawnToAll();
                    return true;
            }
        }
        GomokuChessboardEntity entity = new GomokuChessboardEntity(player.getChunk(), Entity.getDefaultNBT(player.getPosition()));
        entity.spawnToAll();
        return true;
    }

    @Override
    public CommandParameter[] getParameters() {
        return new CommandParameter[0];
    }

}
