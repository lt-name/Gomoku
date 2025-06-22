package cn.craftnext.gomoku.entity;

import cn.nukkit.Player;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.CustomEntity;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.level.format.FullChunk;
import cn.nukkit.math.Vector3;
import cn.nukkit.nbt.tag.CompoundTag;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.SoftReference;

/**
 * @author LT_Name
 */
public abstract class GomokuBasePieceEntity extends Entity implements CustomEntity {

    public static final float Y_OFFSET = 0.15f;

    private SoftReference<GomokuChessboardEntity> parent;
    private SoftReference<Player> chose;
    private GomokuPlacePointEntity pointEntity;

    private int chessboardX = -1;
    private int chessboardZ = -1;

    @Setter
    @Getter
    private boolean isPlace = false;

    public GomokuBasePieceEntity(FullChunk chunk, CompoundTag nbt) {
        super(chunk, nbt);
    }

    @Override
    public int getNetworkId() {
        return this.getEntityDefinition().getRuntimeId();
    }

    @Override
    public float getHeight() {
        return 0.2f;
    }

    @Override
    public float getWidth() {
        return 0.2f;
    }

    @Override
    public float getLength() {
        return 0.2f;
    }

    public void setParent(GomokuChessboardEntity parent) {
        this.parent = new SoftReference<>(parent);
    }

    @Nullable
    public GomokuChessboardEntity getParent() {
        return this.parent != null ? this.parent.get() : null;
    }

    public abstract int getType();

    public void setChose(Player player) {
        this.chose = new SoftReference<>(player);
    }

    @Nullable
    public Player getChose() {
        return this.chose != null ? this.chose.get() : null;
    }

    @Override
    public boolean onUpdate(int currentTick) {
        if (this.closed) {
            return false;
        }

        GomokuChessboardEntity chessboardEntity = this.getParent();
        if (chessboardEntity == null) {
            if (this.age > 10) {
                this.close();
            }
            return false;
        }

        if (this.getChose() != null && currentTick % 2 == 0) {
            Player player = this.getChose();
            if (!player.isOnline() || !player.isAlive() || player.getLevel() != this.getLevel() || player.distance(this) > 5) {
                this.close();
                return false;
            }
            double yaw = Math.toRadians(player.yaw);
            double pitch = Math.toRadians(player.pitch);

            double dx = -Math.sin(yaw) * Math.cos(pitch);
            double dy = -Math.sin(pitch);
            double dz = Math.cos(yaw) * Math.cos(pitch);

            double px = player.x;
            double py = player.y + player.getEyeHeight();
            double pz = player.z;

            double y0 = chessboardEntity.getY() + GomokuChessboardEntity.HEIGHT + Y_OFFSET;

            double t = (y0 - py) / dy;

            if (dy != 0) { // 视线水平时，可能没有交点，忽略移动
                double intersectX = px + t * dx;
                double intersectZ = pz + t * dz;

                this.y = y0;
                if (Math.abs(intersectX - chessboardEntity.getX()) < 1.7
                        && Math.abs(intersectZ - chessboardEntity.getZ()) < 1.7) {
                    Vector3 now = new Vector3(intersectX, y0, intersectZ);
                    Vector3 closestPoint = null;
                    double closestDistance = Integer.MAX_VALUE;
                    int cx = 0;
                    int cz = 0;
                    for (Vector3[] points : chessboardEntity.getPoints()) {
                        for (Vector3 p : points) {
                            double distance = p.distance(now);
                            if (distance < closestDistance && chessboardEntity.getPieces()[cx][cz] == null) {
                                closestPoint = p;
                                closestDistance = distance;
                                this.chessboardX = cx;
                                this.chessboardZ = cz;
                            }
                            cz++;
                        }
                        cx++;
                        cz = 0;
                    }
                    if (closestPoint != null) {
                        this.x = closestPoint.getX();
                        this.z = closestPoint.getZ();
                    } else {
                        this.x = intersectX;
                        this.z = intersectZ;
                    }
                }
            }

            if (Math.abs(this.lastX - this.x) > 0.01 || Math.abs(this.lastZ - this.z) > 0.01) {
                this.teleport(this, null);
                //this.updateMovement();
                if (this.pointEntity == null) {
                    this.pointEntity = new GomokuPlacePointEntity(this.chunk, Entity.getDefaultNBT(this.add(0, -Y_OFFSET, 0)));
                    this.pointEntity.spawnToAll();
                }
                this.pointEntity.teleport(this.add(0, -Y_OFFSET, 0), null);
            }
        }
        return true;
    }

    public void placePiece() {
        if (this.chessboardX < 0 || this.chessboardZ < 0) {
            return; // 未选择有效的位置
        }

        if (this.getParent() == null) {
            this.close();
            return;
        }

        GomokuChessboardEntity chessboardEntity = this.getParent();
        if (chessboardEntity.getPieces()[this.chessboardX][this.chessboardZ] != null) {
            return; // 该位置已经有棋子
        }

        this.isPlace = true;
        this.chose = null;
        if (this.pointEntity != null) {
            this.pointEntity.close();
            this.pointEntity = null;
        }

        chessboardEntity.placePiece(this.chessboardX, this.chessboardZ, this);
    }

    @Override
    public void close() {
        if (this.pointEntity != null) {
            this.pointEntity.close();
        }
        this.chose = null;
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
