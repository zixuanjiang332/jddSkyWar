package jdd.skyWar.Game;

import jdd.skyWar.SkyWar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;

public class GameScoreboard {

    private final Game game;
    private final GameManager gameManager;
    private final HashMap<Player, Boolean> hasRegisteredStartedTeams;
    private final HashMap<Player, Boolean> hasScoreboard;

    public GameScoreboard(Game game, GameManager gameManager) {
        this.game = game;
        this.gameManager = gameManager;
        hasRegisteredStartedTeams = new HashMap<>();
        hasScoreboard = new HashMap<>();
    }



    public void createScoreboard(Player player){
        hasScoreboard.put(player, true);
        hasRegisteredStartedTeams.put(player, false);

        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective(SkyWar.getInstance().getName(), "dummy");
        Objective healthObj = scoreboard.registerNewObjective("health_display", Criteria.HEALTH, Component.text("❤", NamedTextColor.RED));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.displayName(Component.text("空岛战争", NamedTextColor.GOLD, TextDecoration.BOLD));
        healthObj.setDisplaySlot(DisplaySlot.BELOW_NAME);

        Team countdown = scoreboard.registerNewTeam("countdown");

        countdown.addEntry(ChatColor.DARK_BLUE.toString());
        countdown.prefix(Component.text("开始: ", NamedTextColor.GREEN));
        if (game.isWaiting()) {
            countdown.prefix(Component.text("等待玩家中", NamedTextColor.DARK_GRAY));
            countdown.suffix(Component.empty());
        } else {
            countdown.suffix(Component.text(game.getStartCountdown().getTime() + "s", NamedTextColor.GREEN));
        }

        objective.getScore(ChatColor.DARK_BLUE.toString()).setScore(8);

        Team playerCount = scoreboard.registerNewTeam("playerCount");

        playerCount.addEntry(ChatColor.DARK_AQUA.toString());
        playerCount.prefix(Component.text("玩家: "));
        playerCount.suffix(Component.text(game.getAlivePlayers().size() + "/" + game.getMaxPlayers()));

        objective.getScore(ChatColor.DARK_AQUA.toString()).setScore(5);

        Team config = scoreboard.registerNewTeam("Config");

        config.addEntry(ChatColor.YELLOW.toString());
        config.prefix(Component.text("模式: "));
        config.suffix(Component.text(game.getGameConfiguration().getName()));

        objective.getScore(ChatColor.YELLOW.toString()).setScore(0);

        Team map = scoreboard.registerNewTeam("Map");

        map.addEntry(ChatColor.RED.toString());
        map.prefix(Component.text("地图: "));
        map.suffix(Component.text(game.getMap().getName()));

        objective.getScore(ChatColor.RED.toString()).setScore(1);

        LocalDateTime dateTime = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        objective.getScore("§7" + formatter.format(dateTime) + "  §8" + game.getId()).setScore(11);
        objective.getScore(ChatColor.DARK_GREEN + " ").setScore(4);
        objective.getScore(ChatColor.DARK_PURPLE + " ").setScore(9);
        objective.getScore(ChatColor.DARK_GRAY + " ").setScore(7);
        player.setScoreboard(scoreboard);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            onlinePlayer.setHealth(onlinePlayer.getHealth());
        }
    }

    public void updateKills(Player player){
        Scoreboard scoreboard = player.getScoreboard();
        Team kills = scoreboard.getTeam("kills");
        if (kills != null) {
            kills.suffix(Component.text(gameManager.getPlayerSession(player).getKills(), NamedTextColor.AQUA));
        }
    }

    public void updatePlayersLeft(Player player){
        Scoreboard scoreboard = player.getScoreboard();
        Team playersLeft = scoreboard.getTeam("playersLeft");
        if (playersLeft != null) {
            playersLeft.suffix(Component.text(game.getAlivePlayers().size()));
        }
    }

    public void updateTeamsLeft(Player player){
        Scoreboard scoreboard = player.getScoreboard();

        if (game.getGameConfiguration().getTeamSize() > 1) {
            Team teamsLeft = scoreboard.getTeam("teamsLeft");
            if (teamsLeft != null) {
                teamsLeft.suffix(Component.text(game.getAliveTeams().size()));
            }
        }
    }

    public void updateChestRefill(Player player){
        Scoreboard scoreboard = player.getScoreboard();

        Team chestRefill = scoreboard.getTeam("chestRefill");
        if (chestRefill != null) {
            chestRefill.suffix(Component.text(game.getChestRefillCountdown().getTimeLeftFormatted(), NamedTextColor.GREEN));
        }
    }

    public void updateStartCountdown(Player player){
        Scoreboard scoreboard = player.getScoreboard();
        Team countdown = scoreboard.getTeam("countdown");
        if (countdown != null) {
            if (game.isWaiting()) {
                countdown.prefix(Component.text("等待玩家中", NamedTextColor.DARK_GRAY));
                countdown.suffix(Component.empty());
            } else {
                countdown.prefix(Component.text("开始于: ", NamedTextColor.GREEN));
                countdown.suffix(Component.text(game.getStartCountdown().getTime() + "s", NamedTextColor.GREEN));
            }
        }
    }

    public void updatePlayerCount(Player player){
        Scoreboard scoreboard = player.getScoreboard();

        Team playerCount = scoreboard.getTeam("playerCount");
        if (playerCount != null)
            playerCount.suffix(Component.text(game.getAlivePlayers().size() + "/" + game.getMaxPlayers()));

    }

    public void registerStartedTeams(Player player){
        Scoreboard scoreboard = player.getScoreboard();

        if (!hasRegisteredStartedTeams.getOrDefault(player, false)
                && game.isActive()) {
            registerGameStartedTeams(scoreboard, scoreboard.getObjective(SkyWar.getInstance().getName()), player);
        }
    }


    public void registerGameStartedTeams(Scoreboard scoreboard, Objective objective, Player player){
        hasRegisteredStartedTeams.put(player, true);

        scoreboard.getTeam("countdown").unregister();
        scoreboard.getTeam("playerCount").unregister();

        objective.getScore(ChatColor.GOLD + " ").setScore(2);

        Team kills = scoreboard.registerNewTeam("kills");

        kills.addEntry(ChatColor.AQUA.toString());
        kills.prefix(Component.text("Kills: "));
        kills.suffix(Component.text(gameManager.getPlayerSession(player).getKills(), NamedTextColor.AQUA));

        objective.getScore(ChatColor.AQUA.toString()).setScore(3);

        Team playersLeft = scoreboard.registerNewTeam("playersLeft");

        playersLeft.addEntry(ChatColor.DARK_AQUA.toString());
        playersLeft.prefix(Component.text("剩余玩家: "));
        playersLeft.suffix(Component.text(game.getAlivePlayers().size()));

        objective.getScore(ChatColor.DARK_AQUA.toString()).setScore(5);

        if (game.getGameConfiguration().getTeamSize()>1){

            Team teamsLeft = scoreboard.registerNewTeam("teamsLeft");

            teamsLeft.addEntry(ChatColor.BLUE.toString());
            teamsLeft.prefix(Component.text("剩余队伍: "));
            teamsLeft.suffix(Component.text(game.getAliveTeams().size()));

            objective.getScore(ChatColor.BLUE.toString()).setScore(6);
        }

        Team chestRefill = scoreboard.registerNewTeam("chestRefill");

        chestRefill.addEntry(ChatColor.DARK_BLUE.toString());
        chestRefill.prefix(Component.text("箱子重新填充倒计时: "));
        chestRefill.suffix(Component.text(game.getChestRefillCountdown().getTimeLeftFormatted(), NamedTextColor.GREEN));

        objective.getScore(ChatColor.DARK_BLUE.toString()).setScore(8);
    }

    public void removeScoreboard(Player player){
        player.getScoreboard().clearSlot(DisplaySlot.SIDEBAR);
    }

}
