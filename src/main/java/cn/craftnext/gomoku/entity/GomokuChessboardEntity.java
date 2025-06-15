package cn.craftnext.gomoku.entity;

import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.CustomEntity;
import cn.nukkit.entity.custom.EntityDefinition;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.level.Position;
import cn.nukkit.level.format.FullChunk;
import cn.nukkit.math.Vector3;
import cn.nukkit.nbt.tag.CompoundTag;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
    private static final int[][] DIRECTIONS = {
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

    @Getter
    private int currentPlayerType = 1;
    private int waitTime = 0;

    private int lastOperateTick = 0;

    private GomokuPlacePointEntity lastPoint = null;

    public GomokuChessboardEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);

        this.setScale(0.2f);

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
    public void close() {
        this.clear();
        this.pieces = null;
        this.pieceEntities = null;

        this.whiteBasket.close();
        this.blackBasket.close();

        super.close();
    }

    public void switchPlayer() {
        this.currentPlayerType = this.currentPlayerType == 0 ? 1 : 0;
    }

    public void placePiece(int x, int z, GomokuBasePieceEntity entity) {
        if (this.lastPoint == null) {
            this.lastPoint = new GomokuPlacePointEntity(this.getChunk(), Entity.getDefaultNBT(this.points[x][z]));
            this.lastPoint.spawnToAll();
        }
        Vector3 clone = this.points[x][z].clone();
        clone.setY(this.getY() + 0.02);
        this.lastPoint.teleport(clone, null);
        this.pieces[x][z] = entity;
        this.switchPlayer();
        this.checkWin(x, z);
    }

    public void checkWin(int x, int z) {
        // 检查四个方向
        this.lastOperateTick = this.getServer().getTick();
        GomokuBasePieceEntity nowEntity = this.pieces[x][z];
        ArrayList<int[]> list = new ArrayList<>(5);
        int player = nowEntity.getType();
        for (int[] dir : DIRECTIONS) {
            int count = 1;

            // 向一个方向延伸
            for (int i = 1; i < WIN_COUNT; i++) {
                int newRow = x + dir[0] * i;
                int newCol = z + dir[1] * i;

                if (this.isValidPosition(newRow, newCol) && this.pieces[newRow][newCol].getType() == player) {
                    count++;
                    list.add(new int[]{newRow, newCol});
                } else {
                    break;
                }
            }

            // 向相反方向延伸
            for (int i = 1; i < WIN_COUNT; i++) {
                int newRow = x - dir[0] * i;
                int newCol = z - dir[1] * i;

                if (this.isValidPosition(newRow, newCol) && this.pieces[newRow][newCol].getType() == player) {
                    count++;
                    list.add(new int[]{newRow, newCol});
                } else {
                    break;
                }
            }


            if (count >= WIN_COUNT) {
                list.add(new int[]{x, z});
                for (int[] pos : list) {
                    this.pieces[pos[0]][pos[1]].setScale(0.35f);
                }

                this.currentPlayerType = -1;
                this.waitTime = 8;
            } else {
                list.clear();
            }
        }

        if (this.currentPlayerType >= 0 && this.pieceEntities.size() >= 240) { //15x15 + 10 + 10
            boolean hasEmpty = false;
            for (int i = 0; i < 15; i++) {
                for (int j = 0; j < 15; j++) {
                    if (this.pieces[i][j] == null) {
                        hasEmpty = true;
                        break;
                    }
                }
            }
            if (!hasEmpty) {
                this.currentPlayerType = -1;
                this.waitTime = 8;
                //平局
            }
        }
    }

    /**
     * 检查指定位置是否放置棋子
     */
    public boolean isValidPosition(int x, int y) {
        return x >= 0 && x < 15 && y >= 0 && y < 15 && this.pieces[x][y] != null;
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
