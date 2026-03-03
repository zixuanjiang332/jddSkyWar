package jdd.skyWar.menu;

import jdd.skyWar.Game.Game;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;

public class SkyBattleExpansion extends PlaceholderExpansion {
    private final Game game;
    public SkyBattleExpansion(Game game) {
        this.game = game;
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


}
