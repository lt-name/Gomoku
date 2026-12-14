package cn.craftnext.gomoku.entity;

import cn.craftnext.gomoku.Main;
import cn.craftnext.gomoku.ai.*;
import cn.craftnext.gomoku.utils.I18n;
import cn.craftnext.gomoku.utils.Utils;
import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.CustomEntity;
import cn.nukkit.entity.custom.EntityDefinition;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.lang.LangCode;
import cn.nukkit.level.Position;
import cn.nukkit.level.format.FullChunk;
import cn.nukkit.math.Vector3;
import cn.nukkit.nbt.tag.CompoundTag;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 棋盘实体
 *
 * @author LT_Name
 */
public class GomokuChessboardEntity extends Entity implements CustomEntity {

    public static final EntityDefinition ENTITY_DEFINITION = EntityDefinition.builder()
            .identifier("gomoku:gomoku_chessboard")
            .spawnEgg(false)
            .implementation(GomokuChessboardEntity.class)
            .build();

    private static final int WIN_COUNT = 5;
    public static final int[][] DIRECTIONS = {
            {1, 0},  // 水平
            {0, 1},  // 垂直
            {1, 1},  // 主对角线
            {1, -1}  // 副对角线
    };
    public static final float HEIGHT = 0.15f;

    private static final double POINTS_OFFSET = 0.205f;
    @Getter
    private final Vector3[][] points = new Vector3[15][15];

    @Getter
    private List<GomokuBasePieceEntity> pieceEntities = new ArrayList<>();
    @Getter
    private final GomokuStoneBasketEntity whiteBasket;
    @Getter
    private final GomokuStoneBasketEntity blackBasket;

    @Getter
    private GomokuBasePieceEntity[][] pieces = new GomokuBasePieceEntity[15][15];

    private GomokuPlacePointEntity lastPoint = null;

    @Getter
    private int currentPlayerType = 1;
    private int waitTime = 0;

    private int lastOperateTick = 0;
    @Getter
    private int lastX;
    @Getter
    private int lastZ;

    @Getter
    private int gameMode = -1;
    @Setter
    @Getter
    private String aiType;

    @Getter
    private Player blackPlayer = null;
    @Getter
    private Player whitePlayer = null;

    private BaseAI ai = null;

    private int showMessageTick = 0;

    public GomokuChessboardEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);

        this.setScale(1.1f);

        this.gameMode = nbt.getInt("gameMode");
        this.aiType = AIManager.normalizeAIId(nbt.getString("aiType"));

        this.setNameTag("");
        this.setNameTagAlwaysVisible(false);
        this.setNameTagVisible(false);

        //以棋盘中心开始，生成15*15的棋子放置坐标
        Position add = this.getPosition().add(0, HEIGHT, 0);
        Vector3 center = new Vector3(add.getX(), add.getY(), add.getZ()); //避免使用Position
        for (int i = -7; i < 8; i++) {
            for (int j = -7; j < 8; j++) {
                points[i + 7][j + 7] = center.add(
                        POINTS_OFFSET * i,
                        0,
                        POINTS_OFFSET * j
                );
            }
        }

        this.whiteBasket = new GomokuStoneBasketEntity(this.getChunk(), Entity.getDefaultNBT(center.add(1.7, 0, 1.7)));
        this.whiteBasket.setParent(this);
        if (this.gameMode == 1) {
            this.whiteBasket.setAllowSpawnPiece(false);
        }
        this.whiteBasket.spawnToAll();

        this.blackBasket = new GomokuStoneBasketEntity(this.getChunk(), Entity.getDefaultNBT(center.add(-1.7, 0, -1.7)).putInt("type", 1));
        this.blackBasket.setParent(this);
        this.blackBasket.spawnToAll();

        this.setGameMode(this.gameMode);

        //棋盘点位测试
        /*for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) {
                if (points[i][j] != null) {
                    GomokuBlackPieceEntity entity = new GomokuBlackPieceEntity(this.getChunk(), Entity.getDefaultNBT(points[i][j]));
                    entity.setParent(this);
                    entity.spawnToAll();
                    pieces[i][j] = entity;
                }
            }
        }*/
    }

    @Override
    public EntityDefinition getEntityDefinition() {
        return ENTITY_DEFINITION;
    }

    @Override
    public int getNetworkId() {
        return this.getEntityDefinition().getRuntimeId();
    }

    @Override
    public float getHeight() {
        return 0.15f;
    }

    @Override
    public float getWidth() {
        return 3;
    }

    /*@Override
    public float getLength() {
        return 3;
    }*/

    @Override
    public void saveNBT() {
        this.namedTag.putInt("gameMode", this.gameMode);
        this.namedTag.putString("aiType", this.aiType);

        super.saveNBT();
    }

    @Override
    public void close() {
        this.clear();
        this.pieces = null;
        this.pieceEntities = null;

        this.whiteBasket.close();
        this.blackBasket.close();

        if (this.ai != null) {
            this.ai.close();
        }

        super.close();
    }

    public void setBlackPlayer(Player blackPlayer) {
        this.blackPlayer = blackPlayer;

        this.blackBasket.setNameTag(I18n.tr(blackPlayer, "gomoku.board.current_player", blackPlayer.getName()));
        this.blackBasket.setNameTagAlwaysVisible(true);
        this.blackBasket.setNameTagVisible(true);

        if (this.gameMode == 1) {
            this.checkAI();
            this.whiteBasket.setNameTag(I18n.tr(blackPlayer, "gomoku.board.current_player_ai",
                    I18n.tr(blackPlayer, "gomoku.ai." + this.aiType)));
            this.whiteBasket.setNameTagAlwaysVisible(true);
            this.whiteBasket.setNameTagVisible(true);
        }
    }

    public void setWhitePlayer(Player whitePlayer) {
        if (this.gameMode == 1) {
            return;
        }
        this.whitePlayer = whitePlayer;

        this.whiteBasket.setNameTag(I18n.tr(whitePlayer, "gomoku.board.current_player", whitePlayer.getName()));
        this.whiteBasket.setNameTagAlwaysVisible(true);
        this.whiteBasket.setNameTagVisible(true);
    }

    /**
     * 检查并初始化AI类
     */
    public void checkAI() {
        if (this.ai == null || !this.aiType.equals(this.ai.getName())) {
            if (this.ai != null) {
                this.ai.close();
            }

            try {
                Class<? extends BaseAI> aiClass = AIManager.getAIClass(this.aiType);
                this.ai = aiClass.getConstructor(GomokuChessboardEntity.class).newInstance(this);
            } catch (Exception e) {
                this.ai = new EasyAI(this);
                this.aiType = "easy";
                return;
            }
        }
    }

    public void setGameMode(int gameMode) {
        if (gameMode == this.gameMode) {
            return;
        }
        this.gameMode = gameMode;
        this.clear();
        if (gameMode == 1) {
            this.whiteBasket.setAllowSpawnPiece(false);
            this.whiteBasket.getPieces().forEach(GomokuBasePieceEntity::close);
            this.whiteBasket.getPieces().clear();
        } else {
            this.whiteBasket.setAllowSpawnPiece(true);
            if (this.ai != null) {
                this.ai.close();
            }
            this.whiteBasket.setNameTag("");
        }
    }

    public void switchPlayer() {
        if (this.currentPlayerType == -1) { //游戏结束
            return;
        }

        this.currentPlayerType = this.currentPlayerType == 0 ? 1 : 0;
        if (this.currentPlayerType == 0 && this.gameMode == 1) {
            //随机延迟下，避免ai秒走影响玩家体验
            Server.getInstance().getScheduler().scheduleDelayedTask(Main.getInstance(), () -> {
                if (this.currentPlayerType != 0) {
                    return;
                }

                this.checkAI();

                int[] bestMove = this.ai.findBestMove();
                if (bestMove != null) {
                    GomokuWhitePieceEntity entity = new GomokuWhitePieceEntity(this.getChunk(), Entity.getDefaultNBT(this.points[bestMove[0]][bestMove[1]]));
                    entity.setParent(this);
                    entity.spawnToAll();
                    this.placePiece(bestMove[0], bestMove[1], entity);
                } else {
                    this.currentPlayerType = -1;
                    this.waitTime = 8; //TODO 其他提示
                }
            }, ThreadLocalRandom.current().nextInt(10, 50), true);
        }
    }

    public void placePiece(int x, int z, GomokuBasePieceEntity entity) {
        if (this.lastPoint == null) {
            this.lastPoint = new GomokuPlacePointEntity(this.getChunk(), Entity.getDefaultNBT(this.points[x][z]));
            this.lastPoint.spawnToAll();
        }
        this.lastX = x;
        this.lastZ = z;
        Vector3 clone = this.points[x][z].clone();
        clone.setY(this.getY() + HEIGHT);
        this.lastPoint.teleport(clone, null);
        entity.teleport(clone, null);
        entity.setPlace(true);
        this.pieces[x][z] = entity;
        this.checkWin(x, z);
        this.switchPlayer();
    }

    public void checkWin(int x, int z) {
        // 检查四个方向
        this.lastOperateTick = this.getServer().getTick();

        List<int[]> ints = Utils.checkWin(this.pieces, x, z);
        if (ints != null && !ints.isEmpty()) {
            for (int[] pos : ints) {
                this.pieces[pos[0]][pos[1]].setScale(0.35f);
            }

            this.victorySettlement(this.currentPlayerType, true);

            this.currentPlayerType = -1;
            this.waitTime = 8;
        } else {
            //平局检查
            if (this.currentPlayerType >= 0 && this.pieceEntities.size() >= 240) { //15x15 + 10 + 10
                if (Utils.isBoardFull(this.pieces)) {
                    this.currentPlayerType = -1;
                    this.waitTime = 8;
                    this.showMessage(I18n.tr(this.getMessageLang(), "gomoku.game.draw"), 160);
                }
            }
        }
    }

    public void victorySettlement(int player, boolean normal) {
        if (player == 0) {
            this.showMessage(I18n.tr(this.getMessageLang(), "gomoku.game.white_win"), 160);
            if (this.whitePlayer != null) {
                this.whitePlayer.sendTitle(I18n.tr(this.whitePlayer, "gomoku.game.you_win"),
                        normal ? "" : I18n.tr(this.whitePlayer, "gomoku.game.opponent_gave_up"));
            }
            if (this.blackPlayer != null) {
                this.blackPlayer.sendTitle(I18n.tr(this.blackPlayer, "gomoku.game.you_lose"));
            }
        } else if (player == 1) {
            this.showMessage(I18n.tr(this.getMessageLang(), "gomoku.game.black_win"), 160);
            if (this.whitePlayer != null) {
                this.whitePlayer.sendTitle(I18n.tr(this.whitePlayer, "gomoku.game.you_lose"));
            }
            if (this.blackPlayer != null) {
                this.blackPlayer.sendTitle(I18n.tr(this.blackPlayer, "gomoku.game.you_win"),
                        normal ? "" : I18n.tr(this.blackPlayer, "gomoku.game.opponent_gave_up"));
            }
        } else {
            this.showMessage(I18n.tr(this.getMessageLang(), "gomoku.game.draw"), 160);
            if (this.whitePlayer != null) {
                this.whitePlayer.sendTitle(I18n.tr(this.whitePlayer, "gomoku.game.draw"),
                        I18n.tr(this.whitePlayer, "gomoku.game.draw_detail"));
            }
            if (this.blackPlayer != null) {
                this.blackPlayer.sendTitle(I18n.tr(this.blackPlayer, "gomoku.game.draw"),
                        I18n.tr(this.blackPlayer, "gomoku.game.draw_detail"));
            }
        }
    }

    /**
     * 棋盘名称对所有玩家可见，只能使用一个语言，优先使用黑棋玩家的客户端语言
     */
    private LangCode getMessageLang() {
        return I18n.getLangCode(this.blackPlayer != null ? this.blackPlayer : this.whitePlayer);
    }

    /**
     * 清除棋盘上所有棋子
     */
    public void clear() {
        if (this.pieces != null) {
            for (int i = 0; i < 15; i++) {
                for (int j = 0; j < 15; j++) {
                    if (this.pieces[i][j] != null) {
                        this.pieces[i][j].close();
                        this.pieces[i][j] = null;
                    }
                }
            }
        }
        if (this.pieceEntities != null) {
            for (GomokuBasePieceEntity entity : this.pieceEntities) {
                entity.close();
            }
            this.pieceEntities.clear();
        }
        if (this.lastPoint != null) {
            this.lastPoint.close();
            this.lastPoint = null;
        }
        this.currentPlayerType = 1;

        this.blackPlayer = null;
        this.blackBasket.setNameTag("");
        this.blackBasket.setNameTagVisible(false);
        this.blackBasket.setNameTagAlwaysVisible(false);

        this.whitePlayer = null;
        this.whiteBasket.setNameTag("");
        this.whiteBasket.setNameTagVisible(false);
        this.whiteBasket.setNameTagAlwaysVisible(false);
    }

    public void showMessage(String message, int showMessageTick) {
        this.showMessageTick = showMessageTick;

        this.setNameTag(message);
        this.setNameTagVisible(true);
        this.setNameTagAlwaysVisible(true);
    }

    @Override
    public boolean onUpdate(int currentTick) {
        if (this.closed) {
            return false;
        }

        if (currentTick % 20 == 0) {
            if (this.blackPlayer != null) {
                if (!this.blackPlayer.isOnline() || this.blackPlayer.getLevel() != this.getLevel() || this.blackPlayer.distance(this) > 20) {
                    this.victorySettlement(0, false);
                    this.clear();
                }
            }
            if (this.whitePlayer != null) {
                if (!this.whitePlayer.isOnline() || this.whitePlayer.getLevel() != this.getLevel() || this.whitePlayer.distance(this) > 20) {
                    this.victorySettlement(1, false);
                    this.clear();
                }
            }

            if (this.waitTime > 0) {
                this.waitTime--;
                if (this.waitTime <= 0) {
                    this.clear();
                }
            }/* else if (this.getServer().getTick() - this.lastOperateTick > 12000) { //无操作10分钟后重置
                this.lastOperateTick = this.getServer().getTick() + 120000; //无玩家玩时减少重置频率
                this.clear();
            }*/
        }

        if (this.showMessageTick > 0) {
            this.showMessageTick--;
            if (this.showMessageTick <= 0) {
                this.setNameTag("");
                this.setNameTagVisible(false);
                this.setNameTagAlwaysVisible(false);
            }
        }

        return super.onUpdate(currentTick);
    }

    @Override
    public boolean attack(EntityDamageEvent source) {
        if (source.getCause() == EntityDamageEvent.DamageCause.VOID) {
            return super.attack(source);
        }
        return false;
    }

}
