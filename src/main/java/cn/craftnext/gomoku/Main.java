package cn.craftnext.gomoku;

import cn.craftnext.gomoku.ai.*;
import cn.craftnext.gomoku.command.admin.AdminCommand;
import cn.craftnext.gomoku.entity.*;
import cn.craftnext.gomoku.utils.FormHelper;
import cn.craftnext.gomoku.utils.I18n;
import cn.nukkit.GameVersion;
import cn.nukkit.Player;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.custom.EntityManager;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerInteractEntityEvent;
import cn.nukkit.event.server.DataPacketSendEvent;
import cn.nukkit.network.protocol.ProtocolInfo;
import cn.nukkit.network.protocol.ResourcePackStackPacket;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.resourcepacks.ResourcePack;
import cn.nukkit.resourcepacks.ResourcePackManager;
import cn.nukkit.resourcepacks.ZippedBehaviourPack;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.Getter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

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

        this.registerBehaviorPack();

        this.registerAI();
    }

    private static final String[] BEHAVIOR_PACK_FILES = {
            "manifest.json",
            "entities/gomoku_chessboard.json",
            "entities/gomoku_stone_basket.json"
    };

    private static final UUID BEHAVIOR_PACK_ID = UUID.fromString("b239bbbb-d892-4c29-8714-c3be53a23608");

    /**
     * 客户端缺少行为定义时，自定义实体没有 minecraft:nameable 组件，命名牌无法常显
     */
    private void registerBehaviorPack() {
        ResourcePackManager packManager = this.getServer().getResourcePackManager();
        // 核心后续可能自行加载插件 jar 内的行为包，已存在时直接复用，避免同 UUID 重复注册
        if (packManager.getPackById(BEHAVIOR_PACK_ID) != null) {
            return;
        }
        File packFile = new File(this.getDataFolder(), "gomoku_behavior_pack.mcpack");
        try {
            this.getDataFolder().mkdirs();
            this.writeBehaviorPack(packFile);

            packManager.registerPackLoader(() -> packManager.getPackById(BEHAVIOR_PACK_ID) != null
                    ? Collections.<ResourcePack>emptyList()
                    : Collections.singletonList(new ZippedBehaviourPack(packFile)));
            packManager.reloadPacks();
        } catch (IOException e) {
            this.getLogger().error("无法加载五子棋行为包", e);
        }
    }

    private void writeBehaviorPack(File packFile) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(packFile))) {
            for (String path : BEHAVIOR_PACK_FILES) {
                try (InputStream in = Main.class.getClassLoader().getResourceAsStream("assets/behavior_pack/" + path)) {
                    if (in == null) {
                        throw new FileNotFoundException("assets/behavior_pack/" + path);
                    }
                    zip.putNextEntry(new ZipEntry(path));
                    in.transferTo(zip);
                    zip.closeEntry();
                }
            }
        }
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
    public void onDataPacketSend(DataPacketSendEvent event) {
        if (!(event.getPacket() instanceof ResourcePackStackPacket stackPacket)) {
            return;
        }
        if (stackPacket.protocol < ProtocolInfo.v1_21_130_28) {
            return;
        }
        ResourcePack[] behaviorPacks = this.getServer().getResourcePackManager().getBehaviorStack(
                GameVersion.byProtocol(stackPacket.protocol, this.getServer().onlyNetEaseMode));
        // 1.21.130 起客户端只接收一个合并列表；按 UUID 去重，兼容核心后续自行合并
        if (behaviorPacks.length > 0) {
            stackPacket.resourcePackStack = mergePacks(stackPacket.resourcePackStack, behaviorPacks);
        }
        // 防止核心后续在编码阶段同时输出两个字段
        stackPacket.behaviourPackStack = ResourcePack.EMPTY_ARRAY;
    }

    private static ResourcePack[] mergePacks(ResourcePack[] resourcePacks, ResourcePack[] behaviorPacks) {
        Map<UUID, ResourcePack> merged = new LinkedHashMap<>();
        for (ResourcePack pack : resourcePacks) {
            merged.putIfAbsent(pack.getPackId(), pack);
        }
        for (ResourcePack pack : behaviorPacks) {
            merged.putIfAbsent(pack.getPackId(), pack);
        }
        return merged.values().toArray(ResourcePack.EMPTY_ARRAY);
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