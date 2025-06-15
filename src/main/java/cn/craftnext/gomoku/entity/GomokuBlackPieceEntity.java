package cn.craftnext.gomoku.entity;

import cn.nukkit.entity.custom.EntityDefinition;
import cn.nukkit.level.format.FullChunk;
import cn.nukkit.nbt.tag.CompoundTag;


/**
 * 棋子实体基础
 *
 * @author LT_Name
 */
public class GomokuBlackPieceEntity extends GomokuBasePieceEntity {

    public static final EntityDefinition ENTITY_DEFINITION = EntityDefinition.builder()
            .identifier("gomoku:gomoku_black_piece")
            .spawnEgg(false)
            .implementation(GomokuBlackPieceEntity.class)
            .build();

    public GomokuBlackPieceEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);

        this.setScale(0.2f);
    }

    @Override
    public boolean canBeSavedWithChunk() {
        return false;
    }

    @Override
    public EntityDefinition getEntityDefinition() {
        return ENTITY_DEFINITION;
    }

    public int getType() {
        return 1;
    }
}
