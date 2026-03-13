package jdd.skyWar.menu;

import jdd.skyWar.Game.Game;
import jdd.skyWar.Game.GameManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SkyBattleExpansion extends PlaceholderExpansion {
    private final GameManager gameManager;
    public SkyBattleExpansion(GameManager gameManager) {
        this.gameManager=gameManager;
    }
    public String getIdentifier() {
        return "skybattle";
    }
    public String getAuthor() {
        return "JDD";
    }
    public String getVersion() {
        return "1.0.0";
    }
    public boolean persist() {
        return true;
    }
    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        if (params.equalsIgnoreCase("players")) {
            return String.valueOf(gameManager.getPlayerCount());
        }
        if (params.equalsIgnoreCase("Waittingplayers")) {
            for (Game game : gameManager.getGames().values()) {
                if (!(game.hasStarted()||game.hasEnded())){
                    return String.valueOf(game.getPlayerCount());
                }
            }
            return "0";
        }

        return null; // 如果占位符不存在，返回 null
    }

}
