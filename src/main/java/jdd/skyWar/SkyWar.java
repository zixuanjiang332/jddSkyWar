package jdd.skyWar;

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
    }

    public static SkyWar getInstance(){
        return instance;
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
