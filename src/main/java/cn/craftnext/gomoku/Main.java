package cn.craftnext.gomoku;

import cn.craftnext.gomoku.command.admin.AdminCommand;
import cn.craftnext.gomoku.entity.*;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.EntityManager;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerInteractEntityEvent;
import cn.nukkit.plugin.PluginBase;
import lombok.Getter;

/**
 * @author LT_Name
 */
public class Main extends PluginBase implements Listener {

    @Getter
    private static Main instance;

    @Override
    public void onLoad() {
        instance = this;

        this.registerEntities();
    }

    private void registerEntities() {
        EntityManager entityManager = EntityManager.get();
        entityManager.registerDefinition(GomokuPlacePointEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuBlackPieceEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuWhitePieceEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuStoneBasketEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuChessboardEntity.ENTITY_DEFINITION);
    }

    @Override
    public void onEnable() {
        this.getServer().getCommandMap().register("gomokuadmin", new AdminCommand("GomokuAdmin", "五子棋管理命令"));

        this.getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {

    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof GomokuBasePieceEntity piece) {
            GomokuChessboardEntity chessboardEntity = piece.getParent();
            if (chessboardEntity == null) {
                return;
            }
            if (!piece.isPlace()) {
                if (piece.getChose() == event.getPlayer()) {
                    piece.placePiece();
                } else if (piece.getChose() == null && chessboardEntity.getCurrentPlayerType() == piece.getType()) {
                    piece.setChose(event.getPlayer());
                }
            }
        }
    }

}