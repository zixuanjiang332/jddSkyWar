package jdd.skyWar.Command;

import jdd.skyWar.Game.Game;
import jdd.skyWar.Game.GameConfiguration;
import jdd.skyWar.Game.GameJoinHandler;
import jdd.skyWar.Game.GameManager;
import jdd.skyWar.GameConfig.GameConfigurationManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SkyBattleCommand implements CommandExecutor {
    private final GameManager gameManager;
    public SkyBattleCommand(GameManager gameManager){
        this.gameManager = gameManager;
    }
    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ){
        if (!(sender instanceof Player player)){
            sender.sendMessage("只有玩家可使用");
            return true;
        }
        if (args.length==0||!args[0].equalsIgnoreCase("join")){
            sender.sendMessage("/sb join MODEL1");
            return true;
        }
        GameJoinHandler.joinGame(player, GameConfigurationManager.getGameConfiguration(args[1]), gameManager);
        return true;
    }
}
