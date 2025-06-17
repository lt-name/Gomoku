package cn.craftnext.gomoku.entity;

import cn.craftnext.gomoku.Main;
import cn.craftnext.gomoku.ai.BaseAI;
import cn.craftnext.gomoku.ai.EasyAI;
import cn.craftnext.gomoku.ai.HardAI;
import cn.craftnext.gomoku.ai.MediumAI;
import cn.craftnext.gomoku.utils.Utils;
import cn.nukkit.Server;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.CustomEntity;
import cn.nukkit.entity.custom.EntityDefinition;
import cn.nukkit.event.entity.EntityDamageEvent;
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

    private static final double POINTS_OFFSET = 0.198;
    @Getter
    private final Vector3[][] points = new Vector3[15][15];

    @Getter
    private List<GomokuBasePieceEntity> pieceEntities = new ArrayList<>();
    private GomokuStoneBasketEntity whiteBasket;
    private GomokuStoneBasketEntity blackBasket;

    @Getter
    private GomokuBasePieceEntity[][] pieces = new GomokuBasePieceEntity[15][15];

    private GomokuPlacePointEntity lastPoint = null;
    private int lastX;
    private int lastZ;

    @Getter
    private int currentPlayerType = 1;
    private int waitTime = 0;

    private int lastOperateTick = 0;

    @Getter
    private int gameMode = 0;
    @Setter
    @Getter
    private int aiLevel = 1;

    private BaseAI ai = null;

    public GomokuChessboardEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);

        this.setScale(0.2f);

        this.gameMode = nbt.getInt("gameMode");
        this.aiLevel = nbt.getInt("aiLevel");

        //以棋盘中心开始，生成15*15的棋子放置坐标
        Position add = this.getPosition().add(0, 0.05, 0);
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

        /*for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) {
                if (POINTS[i][j] != null) {
                    GomokuBlackPieceEntity entity = new GomokuBlackPieceEntity(this.getChunk(), Entity.getDefaultNBT(POINTS[i][j]));
                    entity.setParent(this);
                    entity.spawnToAll();
                    this.pieces.add(entity);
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
        return 0.1f;
    }

    @Override
    public float getWidth() {
        return 10;
    }

    @Override
    public float getLength() {
        return 10;
    }

    @Override
    public void saveNBT() {
        this.namedTag.putInt("gameMode", this.gameMode);
        this.namedTag.putInt("aiLevel", this.aiLevel);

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
        }
    }

    public void switchPlayer() {
        this.currentPlayerType = this.currentPlayerType == 0 ? 1 : 0;
        if (this.currentPlayerType == 0 && this.gameMode == 1) {
            //等待胜利检查，顺便随机延迟下，避免ai秒走影响玩家体验
            Server.getInstance().getScheduler().scheduleDelayedTask(Main.getInstance(), () -> {
                if (this.currentPlayerType != 0) {
                    return;
                }
                if (this.ai == null || this.aiLevel != this.ai.getLevel()) {
                    if (this.ai != null) {
                        this.ai.close();
                    }
                    switch (this.aiLevel) {
                        case 1:
                            this.ai = new MediumAI(this);
                            break;
                        case 2:
                            this.ai = new HardAI(this);
                            break;
                        case 0:
                        default:
                            this.ai = new EasyAI(this);
                            break;
                    }
                }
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
        Vector3 clone = this.points[x][z].clone();
        clone.setY(this.getY() + 0.02);
        this.lastPoint.teleport(clone, null);
        entity.teleport(clone, null);
        entity.setPlace(true);
        this.pieces[x][z] = entity;
        this.switchPlayer();
        this.checkWin(x, z);
    }

    public void checkWin(int x, int z) {
        // 检查四个方向
        this.lastOperateTick = this.getServer().getTick();

        List<int[]> ints = Utils.checkWin(this.pieces, x, z);
        if (ints != null && !ints.isEmpty()) {
            for (int[] pos : ints) {
                this.pieces[pos[0]][pos[1]].setScale(0.35f);
            }

            this.currentPlayerType = -1;
            this.waitTime = 8;
        } else {
            //平局检查
            if (this.currentPlayerType >= 0 && this.pieceEntities.size() >= 240) { //15x15 + 10 + 10
                if (Utils.isBoardFull(this.pieces)) {
                    this.currentPlayerType = -1;
                    this.waitTime = 8;
                    //平局
                }
            }
        }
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
    }

    @Override
    public boolean onUpdate(int currentTick) {
        if (this.closed) {
            return false;
        }

        if (currentTick % 20 == 0) {
            if (this.waitTime > 0) {
                this.waitTime--;
                if (this.waitTime <= 0) {
                    this.clear();
                }
            } else if (this.getServer().getTick() - this.lastOperateTick > 12000) { //无操作10分钟后重置
                this.lastOperateTick = this.getServer().getTick() + 120000; //无玩家玩时减少重置频率
                this.clear();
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
