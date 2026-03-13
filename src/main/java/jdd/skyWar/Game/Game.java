package jdd.skyWar.Game;
import jdd.skyWar.GameConfig.PlayerConfig;
import jdd.skyWar.GameConfig.PluginConfigManager;
import jdd.skyWar.Message;
import jdd.skyWar.PlayerUtils;
import jdd.skyWar.SkyWar;
import jdd.skyWar.tasks.ChestRefillCountdown;
import jdd.skyWar.tasks.EndCountdown;
import jdd.skyWar.tasks.StartCountdown;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scoreboard.*;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

public class Game {
    private final GameConfiguration gameConfiguration;
    private final GameManager gameManager;
    private final GameMap map;
    private final ChestManager chestManager;
    private GameState gameState;
    private final String id;
    private final HashMap<Player, PlayerSession> gamePlayers;
    private final Set<GameTeam> gameTeams;
    private final StartCountdown startCountdown;
    private final ChestRefillCountdown chestRefillCountdown;
    private final HashSet<Player> alivePlayers;
    private final HashSet<Player> deadPlayers;
    private final HashMap<GameTeam, Location> teamSpawnLocations;
    private final int minPlayers;
    private final int maxPlayers;
    private final Set<Player> spectators;
    private final HashMap<GameTeam, Boolean> teamAliveMap;
    private final HashMap<Player, List<Player>> hiddenPlayers;
    private final GameScoreboard gameScoreboard;
    private final HashMap<Player, Integer> kills;

    private final MiniMessage mm = MiniMessage.miniMessage();

    public Game(GameConfiguration gameConfiguration, GameManager gameManager, GameMap map) {
        this.gameConfiguration = gameConfiguration;
        this.gameManager = gameManager;
        this.map = map;
        this.chestManager = new ChestManager(this);
        this.gameState = GameState.WAITING;
        this.id = GameManager.generateID();
        this.gamePlayers = new HashMap<>();
        this.startCountdown = new StartCountdown(this);
        this.chestRefillCountdown = new ChestRefillCountdown(this);
        this.maxPlayers = gameConfiguration.getMaxTeams() * gameConfiguration.getTeamSize();
        this.minPlayers = gameConfiguration.getMinTeams() * gameConfiguration.getTeamSize();
        this.gameTeams = new HashSet<>();
        this.teamSpawnLocations = new HashMap<>();
        this.alivePlayers = new HashSet<>();
        this.deadPlayers = new HashSet<>();
        this.spectators = new HashSet<>();
        this.teamAliveMap = new HashMap<>();
        this.gameScoreboard = new GameScoreboard(this, gameManager);
        this.hiddenPlayers = new HashMap<>();
        this.kills = new HashMap<>();


        for (int x=0; x<gameConfiguration.getMaxTeams(); x++){
            GameTeam team = new GameTeam();
            gameTeams.add(team);
            teamAliveMap.put(team, true);
        }

        for (int x=0; x<gameConfiguration.getMaxTeams(); x++)
            teamSpawnLocations.put(gameTeams.stream().toList().get(x),map.getTeamSpawnLocations().get(x));

        startCountdown.runTaskTimer(SkyWar.getInstance(), 0, 20);

        Bukkit.getServer().getPluginManager().registerEvents(this.chestManager, SkyWar.getInstance());

        if (map.getTeamSpawnLocations().size()<gameTeams.size())
            SkyWar.getInstance().getLogger().warning("%s没有足够的人数, 地图: %s".formatted(map.getName(), gameConfiguration.getName()));

        spawnCages();

    }
    public  void updateVisibility(Player player) {
        if (gameManager.hasActiveSession(player)){
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (player.equals(other)) continue;
                if (!gameManager.hasActiveSession( other)){
                    player.hidePlayer(SkyWar.getInstance(), other);
                    other.hidePlayer(SkyWar.getInstance(), player);
                }
                else{
                    String otherId=gameManager.getPlayerSessions().get(other).getGame().getId();
                    String thisId=gameManager.getPlayerSessions().get(player).getGame().getId();
                    if (!otherId.equals(thisId)){
                        player.hidePlayer(SkyWar.getInstance(), other);
                        other.hidePlayer(SkyWar.getInstance(), player);
                    }
                    else{
                        player.showPlayer(SkyWar.getInstance(), other);
                        other.showPlayer(SkyWar.getInstance(), player);
                    }
                }
            }
        }
        else{
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (player.equals(other)) continue;
                if (gameManager.hasActiveSession(other)){
                    player.hidePlayer(SkyWar.getInstance(), other);
                    other.hidePlayer(SkyWar.getInstance(), player);
                }
                else{
                    player.showPlayer(SkyWar.getInstance(), other);
                    other.showPlayer(SkyWar.getInstance(), player);
                }
            }
        }
    }

    public void playerJoin(Player player){
        player.showPlayer(SkyWar.getInstance(), player);
        if (hasStarted()){
            if (isActive())
                Message.send(player, "<gray>游戏已开始");
            else
                Message.send(player, "<gray>游戏已结束");
            return;
        }
        Message.send(player, "<gray>加入 %s".formatted(id));

        PlayerUtils.refreshPlayer(player);
        PlayerSession session = gameManager.createPlayerSession(player, this);
        gamePlayers.put(player, session);
        alivePlayers.add(player);
        player.teleport(map.getSpectatorLocation());
        assignTeam(player);
        teleportToTeamSpawnLocation(player);
        gameScoreboard.createScoreboard(player);
        broadcastMessage(Message.PLAYER_JOINED_GAME.setPlaceholders(
                Placeholder.unparsed("player", player.getName()),
                Placeholder.unparsed("player-count", String.valueOf(getPlayerCount())),
                Placeholder.unparsed("max-players", String.valueOf(maxPlayers))));

        if (isWaiting()){
            if (getPlayerCount()==minPlayers){
                setGameState(GameState.STARTING);
                setupHealthDisplay();
            }
            if (getPlayerCount()==maxPlayers){
                setGameState(GameState.STARTING);
                startCountdown.setTime(20);
            }
        }
        updateScoreboardPlayerCount();
        updateVisibility(player);
    }

    public void playerLeave(Player player){
        showSpectators(player);
        player.showPlayer(SkyWar.getInstance(), player);
        if (!hasStarted()){
            getTeam(player).removePlayer(player);
            gamePlayers.remove(player);
            alivePlayers.remove(player);
            broadcastMessage(Message.PLAYER_LEFT_GAME.setPlaceholders(
                    Placeholder.unparsed("player", player.getName()),
                    Placeholder.unparsed("player-count", String.valueOf(getPlayerCount())),
                    Placeholder.unparsed("max-players", String.valueOf(maxPlayers))));
        }
        else if (isActive()) {
            if (deadPlayers.contains(player)) {
                removeSpectator(player);
            } else {
                broadcastMessage(Message.PLAYER_QUIT_GAME.setPlaceholders(
                        Placeholder.unparsed("player", player.getName()),
                        Placeholder.unparsed("player-count", String.valueOf(getPlayerCount())),
                        Placeholder.unparsed("max-players", String.valueOf(maxPlayers))));
                player.setHealth(0);
                removeSpectator(player);
            }
        }

        gameManager.deletePlayerSession(player);
        PlayerUtils.refreshPlayer(player);
        PlayerUtils.teleport(player, gameManager.getLobbyLocation());
        player.clearTitle();
        gameScoreboard.removeScoreboard(player);

        if (isStarting()){
            if (getPlayerCount()<minPlayers)
                setGameState(GameState.WAITING);
        }

        updateScoreboardPlayerCount();

        if (getPlayerCount()==0) {
            deleteGame();
        }
        updateVisibility(player);
    }

    public void playerDie(Player player){
        if (spectators.contains(player))
            return;
        PlayerSession session = gameManager.getPlayerSession(player);
        session.markAsDead();
        alivePlayers.remove(player);
        deadPlayers.add(player);
        addSpectator(player);

        if (!isTeamAlive(getTeam(player)))
            teamAliveMap.put(getTeam(player), false);

        updateScoreboardPlayersLeft();
        updateScoreboardTeamsLeft();

        if (getAliveTeams().size()==1){
            setGameState(GameState.ENDED);
        }
    }

    public void updateScoreboardPlayersLeft(){
        getInGamePlayers().forEach(gameScoreboard::updatePlayersLeft);
    }

    public void updateScoreboardTeamsLeft(){
        getInGamePlayers().forEach(gameScoreboard::updateTeamsLeft);
    }

    public void updateScoreboardPlayerCount(){
        getInGamePlayers().forEach(gameScoreboard::updatePlayerCount);
    }

    public void updateScoreboardChestRefill(){
        getInGamePlayers().forEach(gameScoreboard::updateChestRefill);
    }

    public void updateScoreboardStartCountdown(){
        getInGamePlayers().forEach(gameScoreboard::updateStartCountdown);
    }
    public void setupHealthDisplay() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        Scoreboard board = manager.getMainScoreboard();

        // 如果已经存在该目标，先移除
        if (board.getObjective("showHealth") != null) {
            board.getObjective("showHealth").unregister();
        }

        // 创建计分板目标：类型为 Health，显示在名称下方 (BELOW_NAME)
        Objective healthObjective = board.registerNewObjective("showHealth", Criteria.HEALTH, "§c❤");
        healthObjective.setDisplaySlot(DisplaySlot.BELOW_NAME);
    }

    public boolean isAlive(Player player){
        return alivePlayers.contains(player);
    }

    public @Nullable GameTeam getTeamWon(){
        if (getAliveTeams().size()!=1)
            return null;
        else
            return getAliveTeams().stream().toList().getFirst();
    }

    public Set<Player> getDeadPlayers(){
        return deadPlayers;
    }

    public void broadcastMessage(String message){
        for (Player player : getInGamePlayers())
            player.sendRichMessage(message);
    }

    public void broadcastMessage(Component component){
        for (Player player : getInGamePlayers())
            player.sendMessage(component);
    }

    public void broadcastTitle(Component title, Component subtitle, Duration fadeIn, Duration stay, Duration fadeOut, @Nullable Collection<Player> players){
        List<Player> playerList;
        if (players == null)
            playerList = getInGamePlayers().stream().toList();
        else playerList = players.stream().toList();

        for (Player player : playerList)
            player.showTitle(Title.title(title, subtitle, Title.Times.times(fadeIn, stay, fadeOut)));
    }

    public void broadcastTitle(Component title, Component subtitle, @Nullable Collection<Player> players){
        List<Player> playerList;
        if (players == null)
            playerList = getInGamePlayers().stream().toList();
        else playerList = players.stream().toList();

        for (Player player : playerList)
            player.showTitle(Title.title(title, subtitle));
    }

    public GameConfiguration getGameConfiguration() {
        return gameConfiguration;
    }

    public GameState getGameState() {
        return gameState;
    }

    public void setGameState(GameState newState) {
        GameState before = this.gameState;
        this.gameState = newState;

        if (before == GameState.STARTING && newState == GameState.WAITING ) {
            broadcastMessage("<gray>没有足够的玩家开始游戏");
            startCountdown.setTime(40);
        }

        switch (newState){

            case STARTED -> {
                gameTeams.forEach(team -> {if (!isTeamAlive(team)) teamAliveMap.remove(team);});
                removeCages();
                chestRefillCountdown.runTaskTimer(SkyWar.getInstance(), 0, 20);
                getInGamePlayers().forEach(player -> {hiddenPlayers.put(player, new ArrayList<>()); gameScoreboard.registerStartedTeams(player);});
                for (Player player : gamePlayers.keySet()){
                    kills.put(player, 0);
                    player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 3*20, 10));
                }
            }
            case ENDED -> {
                new EndCountdown(this).runTaskTimer(SkyWar.getInstance(), 0, 20);
                Set<Player> lost = new HashSet<>();
                getGameTeams().forEach(team -> {if (team!=getTeamWon()) lost.addAll(team.getTeamPlayers());});
                lost.retainAll(spectators);

                Set<Player> others = new HashSet<>(spectators);

                others.removeAll(lost);
                others.removeAll(getTeamWon().getTeamPlayers());

                broadcastTitle(mm.deserialize(Message.VICTORY_TITLE.text()), mm.deserialize(Message.VICTORY_SUBTITLE.text()), getTeamWon().getTeamPlayers());
                broadcastTitle(mm.deserialize(Message.GAME_ENDED_TITLE.text()), mm.deserialize(Message.GAME_ENDED_SUBTITLE.text()), others);
                broadcastTitle(mm.deserialize(Message.LOST_TITLE.text()), mm.deserialize(Message.LOST_SUBTITLE.text()), lost);

                getInGamePlayers().forEach(gameScoreboard::removeScoreboard);

                getTeamWon().getTeamPlayers().forEach(player -> {
                    PlayerConfig.addWin(player, gameConfiguration);
                    PlayerUtils.addXp(player, gameConfiguration.getXpPerWin(), Message.WIN_XP_GAINED);
                    PlayerUtils.displayProgressBar(player);
                });

                lost.forEach(PlayerUtils::displayProgressBar);
                getDeadTeams().forEach(team -> team.getTeamPlayers().forEach(player -> PlayerConfig.addLoss(player, gameConfiguration)));
            }
        }
    }

    public GameMap getMap() {
        return map;
    }

    public String getId() {
        return id;
    }

    public HashMap<Player, PlayerSession> getGamePlayers() {
        return gamePlayers;
    }

    public int getPlayerCount(){
        return gamePlayers.size();
    }

    public void deleteGame(){
        map.getBukkitWorld().getPlayers().forEach(player -> {gameManager.deletePlayerSession(player); gameScoreboard.removeScoreboard(player); PlayerUtils.refreshPlayer(player); player.setGameMode(GameMode.SURVIVAL);player.teleport(gameManager.getLobbyLocation()); showSpectators(player); if (isSpectator(player)) removeSpectator(player);});
        map.unload();
        gameManager.getGames().remove(id);
    }

    public void assignTeam(Player player){
        List<GameTeam> teams = gameTeams.stream().filter(team -> team.getPlayerCount()< gameConfiguration.getTeamSize()).toList();
        if (teams.isEmpty()) {
            playerLeave(player);
            Message.send(player, "<red>你被踢出了: 没有足够的队伍去加入！");
        } else
            teams.getFirst().addPlayer(player);
    }

    public StartCountdown getStartCountdown() {
        return startCountdown;
    }

    public ChestManager getChestManager(){return chestManager;}

    public HashSet<Player> getAlivePlayers() {
        return alivePlayers;
    }

    public Set<GameTeam> getGameTeams() {
        return gameTeams;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public HashMap<GameTeam, Location> getTeamSpawnLocations() {
        return teamSpawnLocations;
    }

    public GameTeam getTeam(Player player){
        for (GameTeam team : gameTeams){
            if (team.getTeamPlayers().contains(player))
                return team;
        }
        return null;
    }

    public void teleportToTeamSpawnLocations(){
        for (Player player : gamePlayers.keySet())
            teleportToTeamSpawnLocation(player);
    }

    public void teleportToTeamSpawnLocation(Player player){
        player.teleport(teamSpawnLocations.get(getTeam(player)));
    }

    public void setCages(Material material) {
        int size = 1;
        int start = -2;

        for (GameTeam team : gameTeams) {
            Location center = getTeamSpawnLocations().get(team).clone();

            for (int x = start; x <= size; x++) {
                for (int y = -1; y <= size +2; y++) {
                    for (int z = start; z <= size; z++) {
                        Location loc = center.clone().add(x, y, z);
                        Block block = loc.getBlock();

                        boolean isEdge = x == start || x == size || y == -1 || y == size +2 || z == start || z == size;

                        if (isEdge) {
                            block.setType(material);
                        } else {
                            block.setType(Material.AIR);
                        }
                    }
                }
            }
        }
    }


    public void spawnCages(){
        setCages(PluginConfigManager.getCageMaterial());
    }

    public void removeCages(){
        setCages(Material.AIR);
    }

    public Set<Player> getSpectators(){
        return spectators;
    }

    public Set<Player> getInGamePlayers(){
        HashSet<Player> players = new HashSet<>();
        players.addAll(getAlivePlayers());
        players.addAll(getSpectators());
        return players;
    }

    public Set<GameTeam> getAliveTeams(){
        return teamAliveMap.keySet().stream().filter(teamAliveMap::get).collect(Collectors.toSet());
    }

    public Set<GameTeam> getDeadTeams(){
        return teamAliveMap.keySet().stream().filter(team -> !teamAliveMap.get(team)).collect(Collectors.toSet());
    }

    public boolean isTeamAlive(GameTeam team){
        if (team.getPlayerCount()==0)
            return false;
        return !deadPlayers.containsAll(team.getTeamPlayers());
    }

    public void addSpectator(Player player){
        player.setCollidable(false);
        player.setGameMode(GameMode.CREATIVE);

        GameManager.getSpectatorTeam().addPlayer(player);

        if (!hiddenPlayers.containsKey(player))
            hiddenPlayers.put(player, List.of());

        hiddenPlayers.keySet().forEach(inGamePlayer -> {
            if (inGamePlayer==player)
                return;
            inGamePlayer.hidePlayer(SkyWar.getInstance(), player);
            List<Player> hidden = hiddenPlayers.get(inGamePlayer);
            hidden.add(player);
            hiddenPlayers.put(inGamePlayer, hidden);
        });

        spectators.add(player);
    }

    public void removeSpectator(Player player){
        player.setCollidable(true);
        player.setGameMode(GameMode.SURVIVAL);

        GameManager.getSpectatorTeam().removePlayer(player);

        hiddenPlayers.keySet().forEach(inGamePlayer -> {
            if (inGamePlayer==player)
                return;
            inGamePlayer.showPlayer(SkyWar.getInstance(), player);
            List<Player> hidden = hiddenPlayers.get(inGamePlayer);
            hidden.remove(player);
            hiddenPlayers.put(inGamePlayer, hidden);
        });

        spectators.remove(player);
    }

    public boolean isSpectator(Player player){
        return spectators.contains(player);
    }

    public void showSpectators(Player player){
        spectators.forEach(spectator -> player.showPlayer(SkyWar.getInstance(), spectator));
    }

    public void hideSpectators(Player player){
        spectators.forEach(spectator -> player.hidePlayer(SkyWar.getInstance(), spectator));
    }

    public void addKill(Player player){
        kills.put(player, kills.get(player) + 1);
    }

    public ChestRefillCountdown getChestRefillCountdown(){
        return chestRefillCountdown;
    }

    public GameScoreboard getGameScoreboard(){
        return gameScoreboard;
    }

    public boolean hasStarted(){
        return gameState == GameState.STARTED || gameState == GameState.ENDED;
    }

    public boolean hasEnded(){
        return gameState == GameState.ENDED;
    }

    public boolean isWaiting(){
        return gameState == GameState.WAITING;
    }

    public boolean isStarting(){
        return gameState == GameState.STARTING;
    }

    public boolean isActive(){
        return gameState == GameState.STARTED;
    }
}