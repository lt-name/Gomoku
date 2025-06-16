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
import lombok.Setter;

import java.lang.ref.SoftReference;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * @author LT_Name
 */
public class GomokuStoneBasketEntity extends Entity implements CustomEntity {

    public static final EntityDefinition ENTITY_DEFINITION = EntityDefinition.builder()
            .identifier("gomoku:gomoku_stone_basket")
            .spawnEgg(false)
            .implementation(GomokuStoneBasketEntity.class)
            .build();

    private static final float PIECE_SPAWN_RADIUS = 0.13f;
    private static final int MAX_PIECE_COUNT = 10;

    @Setter
    @Getter
    private boolean allowSpawnPiece = true;

    private SoftReference<GomokuChessboardEntity> parent;
    @Getter
    private final List<GomokuBasePieceEntity> pieces = new LinkedList<>();

    private final int type;

    public GomokuStoneBasketEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);

        this.setScale(0.5f);

        this.type = this.namedTag.getInt("type");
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
    public boolean canBeSavedWithChunk() {
        return false;
    }

    public void setParent(GomokuChessboardEntity parent) {
        this.parent = new SoftReference<>(parent);
        for (GomokuBasePieceEntity entity : pieces) {
            entity.setParent(parent);
        }
    }

    public GomokuChessboardEntity getParent() {
        return this.parent!= null? this.parent.get() : null;
    }

    @Override
    public void saveNBT() {
        this.namedTag.putInt("type", this.type);

        super.saveNBT();
    }

    public void spawnPiece(int count) {
        if (count <= 0) {
            return;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        Position center = this.add(0, 0.2f, 0);
        GomokuChessboardEntity chessboardEntity = this.getParent();
        if (this.type == 0) {
            //白棋
            for (int i = 0; i <= count; i++) {
                Vector3 now = center.add(random.nextDouble(-PIECE_SPAWN_RADIUS, PIECE_SPAWN_RADIUS), 0, random.nextDouble(-PIECE_SPAWN_RADIUS, PIECE_SPAWN_RADIUS));
                GomokuWhitePieceEntity entity = new GomokuWhitePieceEntity(this.chunk, Entity.getDefaultNBT(now));
                entity.setParent(chessboardEntity);
                pieces.add(entity);
                chessboardEntity.getPieceEntities().add(entity);
                entity.spawnToAll();
            }
        } else {
            //黑棋
            for (int i = 0; i <= count; i++) {
                Vector3 now = center.add(random.nextDouble(-PIECE_SPAWN_RADIUS, PIECE_SPAWN_RADIUS), 0, random.nextDouble(-PIECE_SPAWN_RADIUS, PIECE_SPAWN_RADIUS));
                GomokuBlackPieceEntity entity = new GomokuBlackPieceEntity(this.chunk, Entity.getDefaultNBT(now));
                entity.setParent(chessboardEntity);
                pieces.add(entity);
                chessboardEntity.getPieceEntities().add(entity);
                entity.spawnToAll();
            }
        }
    }

    @Override
    public boolean onUpdate(int currentTick) {
        if (this.closed) {
            return false;
        }

        if (this.age >= 10 && this.getParent() == null) {
            this.close();
            return false;
        }

        //补充棋子
        if (this.allowSpawnPiece && currentTick % 40 == 0 && this.getParent() != null) {
            this.pieces.removeIf(entity -> entity.isClosed() || entity.isPlace());
            this.spawnPiece(MAX_PIECE_COUNT - this.pieces.size());
        }

        return super.onUpdate(currentTick);
    }

    @Override
    public void close() {
        for (GomokuBasePieceEntity entity : pieces) {
            entity.close();
        }
        super.close();
    }

    @Override
    public boolean attack(EntityDamageEvent source) {
        if (source.getCause() == EntityDamageEvent.DamageCause.VOID) {
            return super.attack(source);
        }
        return false;
    }
}
