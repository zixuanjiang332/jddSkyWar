package jdd.skyWar;

import jdd.skyWar.Command.SkyBattleCommand;
import jdd.skyWar.Game.GameManager;
import jdd.skyWar.Game.GameState;
import jdd.skyWar.InitialListener.JoinListener;
import jdd.skyWar.playerEvent.MyfirstListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class SkyWar extends JavaPlugin implements Listener {
    private GameManager gameManager;
    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(
                new JoinListener(),
                this
        );
        getCommand("sb").setExecutor(new SkyBattleCommand(gameManager));

    }
    public GameManager getGameManager() {
        return gameManager;
    }
    @Override
    public void onDisable() {

    }
}
