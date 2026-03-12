package jdd.skyWar;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.PlayerInfoData;
import jdd.skyWar.Command.SkyBattleCommand;
import jdd.skyWar.GameConfig.*;
import jdd.skyWar.Game.Game;
import jdd.skyWar.Game.GameConfiguration;
import jdd.skyWar.Game.GameManager;
import jdd.skyWar.Game.GameMap;
import jdd.skyWar.InitialListener.GameListeners;
import jdd.skyWar.InitialListener.LobbyListeners;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

public final class SkyWar extends JavaPlugin {

    private static SkyWar instance;

    public static final HashMap<Player, GameMap> viewingMaps = new HashMap<>();

    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        ConfigurationSerialization.registerClass(GameConfiguration.class);
        loadConfigs();
        GameConfigurationManager.init();
        KillMessagesConfig.init();
        MessagesConfig.init();
        LevelsConfig.init();
        LootItemsConfig.init();
        MapConfig.init();
        PlayerConfig.init();
        PluginConfigManager.init();
        GameManager gameManager = new GameManager();
        getServer().getPluginManager().registerEvents(new GameListeners(gameManager), this);
        getServer().getPluginManager().registerEvents(new LobbyListeners(), this);
        getCommand("sb").setExecutor(new SkyBattleCommand(gameManager));
        getCommand("leave").setExecutor(new SkyBattleCommand(gameManager));
        getServer().getScheduler().runTask(this, () -> {
            if (getServer().getPluginManager().getPlugin("ProtocolLib") != null) {
                setupTabIsolation(this);
                getLogger().info("ProtocolLib 已成功挂载，TAB 隔离开启！");
            } else {
                getLogger().warning("未找到 ProtocolLib，TAB 隔离功能已跳过。");
            }
        });
    }

    public static SkyWar getInstance(){
        return instance;
    }
    public void setupTabIsolation(SkyWar plugin) {
        ProtocolLibrary.getProtocolManager().addPacketListener(new PacketAdapter(plugin, PacketType.Play.Server.PLAYER_INFO) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                PacketContainer packet = event.getPacket();

                // 获取数据包中的玩家信息列表
                List<PlayerInfoData> dataList = packet.getPlayerInfoDataLists().read(0);

                // 过滤：只保留“与接收者在同一场游戏”或“都在大厅”的玩家
                List<PlayerInfoData> filteredData = dataList.stream()
                        .filter(data -> isSameContext(receiver, data.getProfile().getUUID()))
                        .collect(Collectors.toList());

                packet.getPlayerInfoDataLists().write(0, filteredData);
            }
        });
    }

    // 辅助方法：判断两个玩家是否属于同一个游戏上下文
    private boolean isSameContext(Player observer, java.util.UUID targetUUID) {
        Game observerGame = GameManager.games.get(observer.getUniqueId());
         Game targetGame = GameManager.games.get(targetUUID);
         return observerGame == targetGame;
    }
    @Override
    public void onDisable() {
        GameManager.games.values().forEach(Game::deleteGame);
        viewingMaps.values().forEach(GameMap::unload);
    }

    public static void loadConfigs(){
        PluginConfigManager.load();
        GameConfigurationManager.load();
        LootItemsConfig.load();
        MapConfig.load();
        PlayerConfig.load();
        KillMessagesConfig.load();
        MessagesConfig.load();
        LevelsConfig.load();
    }

}
