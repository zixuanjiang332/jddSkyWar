package jdd.skyWar.Command;

import jdd.skyWar.Game.GameManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SkyBattleCommand implements CommandExecutor {
    private GameManager gameManager;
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
            sender.sendMessage("/sb join");
            return true;
        }
        boolean result = gameManager.addPlayer(player);
        if (!result){
            player.sendMessage("加入失败");
            return true;
        }
        player.sendMessage("您已加入空岛战争！");
        return true;
    }
}
