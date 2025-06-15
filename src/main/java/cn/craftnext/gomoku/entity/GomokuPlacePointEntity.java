package cn.craftnext.gomoku.entity;

import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.CustomEntity;
import cn.nukkit.entity.custom.EntityDefinition;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.level.format.FullChunk;
import cn.nukkit.nbt.tag.CompoundTag;

/**
 * @author LT_Name
 */
public class GomokuPlacePointEntity extends Entity implements CustomEntity {

    public static final EntityDefinition ENTITY_DEFINITION = EntityDefinition.builder()
            .identifier("gomoku:gomoku_place_point")
            .spawnEgg(false)
            .implementation(GomokuPlacePointEntity.class)
            .build();

    public GomokuPlacePointEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);

        this.setScale(0.2f);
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

    @Override
    public boolean attack(EntityDamageEvent source) {
        if (source.getCause() == EntityDamageEvent.DamageCause.VOID) {
            return super.attack(source);
        }
        return false;
    }
}
