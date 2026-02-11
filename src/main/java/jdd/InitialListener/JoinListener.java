package jdd.skyWar.InitialListener;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class JoinListener implements Listener {
        @EventHandler
        public void onJoin(PlayerJoinEvent event) {

            Player player = event.getPlayer();

            // 渐变颜色文本（手动做一个简单渐变）
            String title =
                    ChatColor.of("#ff0000") + "欢" +
                            ChatColor.of("#ff5500") + "迎" +
                            ChatColor.of("#ffaa00") + "来" +
                            ChatColor.of("#ffff00") + "到" +
                            ChatColor.of("#00ff00") + "空" +
                            ChatColor.of("#00aaff") + "岛" +
                            ChatColor.of("#aa00ff") + "战" +
                            ChatColor.of("#ff00ff") + "争";

            String subtitle = ChatColor.of("#00ffff") + "祝你游戏愉快！";
            player.sendTitle(title, subtitle, 20, 60, 20);
        }

}
