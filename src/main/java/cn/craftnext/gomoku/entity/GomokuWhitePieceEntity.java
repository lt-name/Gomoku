package cn.craftnext.gomoku.entity;

import cn.nukkit.entity.custom.EntityDefinition;
import cn.nukkit.level.format.FullChunk;
import cn.nukkit.nbt.tag.CompoundTag;


/**
 * 棋子实体基础
 *
 * @author LT_Name
 */
public class GomokuWhitePieceEntity extends GomokuBasePieceEntity {

    public static final EntityDefinition ENTITY_DEFINITION = EntityDefinition.builder()
            .identifier("gomoku:gomoku_white_piece")
            .spawnEgg(false)
            .implementation(GomokuWhitePieceEntity.class)
            .build();

    public GomokuWhitePieceEntity(FullChunk chunk, CompoundTag nbt) {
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

    @Override
    public int getType() {
        return 0;
    }
}
