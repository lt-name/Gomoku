package cn.craftnext.gomoku;

import cn.craftnext.gomoku.ai.*;
import cn.craftnext.gomoku.command.admin.AdminCommand;
import cn.craftnext.gomoku.entity.*;
import cn.craftnext.gomoku.utils.FormHelper;
import cn.craftnext.gomoku.utils.I18n;
import cn.nukkit.Player;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.EntityManager;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerInteractEntityEvent;
import cn.nukkit.plugin.PluginBase;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

/**
 * @author LT_Name
 */
public class Main extends PluginBase implements Listener {

    @Getter
    private static Main instance;

    private final Cache<Player, Boolean> clickCache = CacheBuilder.newBuilder()
            .expireAfterWrite(500, TimeUnit.MILLISECONDS)
            .build();

    @Override
    public void onLoad() {
        instance = this;

        I18n.init(this);

        this.registerEntities();

        this.registerAI();
    }

    private void registerEntities() {
        EntityManager entityManager = EntityManager.get();
        entityManager.registerDefinition(GomokuPlacePointEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuBlackPieceEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuWhitePieceEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuStoneBasketEntity.ENTITY_DEFINITION);
        entityManager.registerDefinition(GomokuChessboardEntity.ENTITY_DEFINITION);
    }

    private void registerAI() {
        // ID 会保存到棋盘数据中，显示文本由语言文件 gomoku.ai.<id> 提供
        AIManager.registerAI("easy", EasyAI.class);
        AIManager.registerAI("medium", MediumAI.class);
        AIManager.registerAI("hard", HardAI.class);
    }

    @Override
    public void onEnable() {
        this.getServer().getCommandMap().register("gomokuadmin",
                new AdminCommand("GomokuAdmin", I18n.tr(I18n.getDefaultLang(), "gomoku.command.admin.description")));

        this.getServer().getPluginManager().registerEvents(this, this);

        this.getLogger().info(" 五子棋插件已加载");
        this.getServer().getScheduler().scheduleDelayedTask(this, () -> {
            this.getLogger().info(" Gomoku 是一款开源的五子棋小游戏插件，我们支持学习、研究等目的的自由获取与修改，但我们抵制利用此插件进行任何商业盈利的行为！");
        }, 20 * 5, true);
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
                Player player = event.getPlayer();
                if (this.clickCache.getIfPresent(player) != null) {
                    return;
                }
                this.clickCache.put(player, true);
                if (piece.getChose() == player) {
                    piece.placePiece();
                } else if (piece.getChose() == null) {
                    if (chessboardEntity.getCurrentPlayerType() == piece.getType()) {
                        if (piece.getType() == 0) {
                            if (chessboardEntity.getWhitePlayer() == null) {
                                chessboardEntity.setWhitePlayer(player);
                            } else if (chessboardEntity.getWhitePlayer() != player) {
                                player.sendTitle("", I18n.tr(player, "gomoku.message.other_player_controlling",
                                        I18n.tr(player, "gomoku.color.white")), 10, 30, 5);
                                return;
                            }
                            for (GomokuBasePieceEntity e : chessboardEntity.getWhiteBasket().getPieces()) {
                                if (e.getChose() == player) {
                                    return;
                                }
                            }
                        } else if (piece.getType() == 1) {
                            if (chessboardEntity.getBlackPlayer() == null) {
                                chessboardEntity.setBlackPlayer(player);
                            } else if (chessboardEntity.getBlackPlayer() != player) {
                                player.sendTitle("", I18n.tr(player, "gomoku.message.other_player_controlling",
                                        I18n.tr(player, "gomoku.color.black")), 10, 30, 5);
                                return;
                            }
                            for (GomokuBasePieceEntity e : chessboardEntity.getBlackBasket().getPieces()) {
                                if (e.getChose() == player) {
                                    return;
                                }
                            }
                        }
                        piece.setChose(player);
                    } else {
                        player.sendTitle("", I18n.tr(player, "gomoku.message.not_your_turn",
                                I18n.tr(player, piece.getType() == 0 ? "gomoku.color.white" : "gomoku.color.black")), 10, 30, 5);
                    }
                }
            }
        } else if (entity instanceof GomokuChessboardEntity chessboardEntity) {
            Player player = event.getPlayer();
            if (player.isSneaking()) {
                if (this.clickCache.getIfPresent(player) != null) {
                    return;
                }
                this.clickCache.put(player, true);
                FormHelper.showChessboardAdmin(player, chessboardEntity);
            }
        }
    }

}