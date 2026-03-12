package jdd.skyWar.Command;

import jdd.skyWar.Game.Game;
import jdd.skyWar.Game.GameConfiguration;
import jdd.skyWar.Game.GameJoinHandler;
import jdd.skyWar.Game.GameManager;
import jdd.skyWar.GameConfig.GameConfigurationManager;
import org.bukkit.Bukkit;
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
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("只有玩家可使用此指令。");
            return true;
        }
        if (command.getName().equalsIgnoreCase("sb")) {
            if (args.length < 2 || !args[0].equalsIgnoreCase("join")) {
                sender.sendMessage("用法: /sb join <MODEL>");
                return true;
            }
            GameJoinHandler.joinGame(player, GameConfigurationManager.getGameConfiguration(args[1]), gameManager);
            return true;
        }
        // 处理 /hub 指令
        if (command.getName().equalsIgnoreCase("leave")) {
            Bukkit.getLogger().info("玩家 " + player.getName() + " 请求返回大厅");
            if (gameManager.hasActiveSession(player)) {
                var session = gameManager.getPlayerSession(player);
                Game game = session.getGame();
                game.playerLeave(player);
                player.sendMessage("§a已退出当前对局，正在返回大厅...");
            } else {
                player.sendMessage("§c你当前不在对局中！");
            }
            return true;
        }

        return false;
    }
}
