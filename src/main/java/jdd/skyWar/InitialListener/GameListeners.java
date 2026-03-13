package jdd.skyWar.InitialListener;

import com.destroystokyo.paper.event.entity.ThrownEggHatchEvent;
import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PlayerPickItemEvent;
import jdd.skyWar.GameConfig.PluginConfigManager;
import jdd.skyWar.Message;
import jdd.skyWar.PlayerUtils;
import jdd.skyWar.GameConfig.KillMessagesConfig;
import jdd.skyWar.GameConfig.PlayerConfig;
import jdd.skyWar.Game.*;
import jdd.skyWar.SkyWar;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.TNT;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.server.BroadcastMessageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scoreboard.Objective;
import org.bukkit.util.Vector;

import java.util.Objects;
import java.util.Set;

import static org.bukkit.Bukkit.getLogger;
import static org.bukkit.Bukkit.getServer;

public class GameListeners implements Listener {

    private final GameManager gameManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public GameListeners(GameManager gameManager) {
        this.gameManager = gameManager;
    }
    @EventHandler
    public void onPlayerChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Set<Audience> recipients = event.viewers();

        if (gameManager.hasActiveSession(player)){
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (player.equals(other)) continue;
                if (!gameManager.hasActiveSession( other)){
                    recipients.remove( other);
                }
                else{
                    String otherId=gameManager.getPlayerSessions().get(other).getGame().getId();
                    String thisId=gameManager.getPlayerSessions().get(player).getGame().getId();
                    if (!otherId.equals(thisId)){
                        recipients.remove( other);
                    }
                    else{
                        recipients.add( other);
                    }
                }
            }
        }
        else{
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (player.equals(other)) continue;
                if (gameManager.hasActiveSession(other)){
                    recipients.remove( other);
                }
                else{
                    recipients.add( other);
                }
            }
        }
    }
    @EventHandler
    public void onTeleport(PlayerTeleportEvent event){
        if (gameManager.hasActiveSession(event.getPlayer()) && event.getTo().getWorld() != gameManager.getPlayerSession(event.getPlayer()).getGame().getMap().getBukkitWorld()) {
            event.setCancelled(true);
            Message.send(event.getPlayer(),"<red>不能传送到游戏之外的世界");
        }
        Player player = event.getPlayer();
        String targetWorld = event.getTo().getWorld().getName();
        if (targetWorld.equals("world")){
            ItemStack compass = new ItemStack(Material.COMPASS);
            ItemMeta meta = compass.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§b§l空岛战争");
                compass.setItemMeta(meta);
            }
            if (!player.getInventory().contains(Material.COMPASS)) {
                player.getInventory().addItem(compass);
            }
        }
    }

    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent event){
        event.setQuitMessage(null);
        Player player = event.getPlayer();
        if (gameManager.hasActiveSession(player) && gameManager.getPlayerSession(player).getGame().isAlive(player)){
            gameManager.getPlayerSession(player).getGame().playerLeave(player);
        }
    }

    @EventHandler
    public void onProjectileHitPlayer(ProjectileHitEvent event){
        if (event.getHitEntity()!=null && event.getHitEntity() instanceof Player player){
            if (gameManager.hasActiveSession(player)){
                if (event.getEntity().getType() == EntityType.SNOWBALL || event.getEntityType() == EntityType.EGG){
                    if (event.getEntity().getShooter() instanceof Entity shooter)
                        player.damage(0.0001, shooter);
                    else
                        player.damage(0.0001);
                    Vector velocity = event.getEntity().getVelocity();
                    velocity = velocity.multiply(-0.3);
                    player.knockback(0.25, velocity.getX(), velocity.getZ());
                } else if (event.getEntity().getType() == EntityType.ARROW) {
                    if (event.getEntity().getShooter() instanceof Entity shooter)
                        if (shooter instanceof Player shooterPlayer)
                            shooterPlayer.playSound(shooterPlayer.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 1.0f, 1.0f);
                }
            }
        }
    }

    @EventHandler
    public void onEggCrack(ThrownEggHatchEvent event){
        if (event.getEgg().getWorld().getPersistentDataContainer().has(new NamespacedKey(SkyWar.getInstance(), "skywars_map")))
            event.setHatching(false);
    }

    @EventHandler
    public void onDrinkPotion(PlayerItemConsumeEvent event){
        if (gameManager.hasActiveSession(event.getPlayer())){
            if (event.getItem().getType() == Material.POTION){
                event.setReplacement(new ItemStack(Material.AIR));
            }
        }
    }

    // 辅助方法：判断两个玩家是否属于同一个游戏上下文
    private boolean isSameContext(Player observer, java.util.UUID targetUUID) {
        // 这里调用你的游戏管理类，获取玩家所在的 Game 实例
        // Game observerGame = GameManager.getGame(observer);
        // Game targetGame = GameManager.getGame(targetUUID);
        // return observerGame == targetGame;
        return true; // 替换为你的判断逻辑
    }
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event){
        Player player = event.getPlayer();
        if (gameManager.hasActiveSession(player)){
            Game game = gameManager.getPlayerSession(player).getGame();

            player.teleport(game.getMap().getSpectatorLocation());
            if (game.getSpectators().contains(player)){
                event.setCancelled(true);
                return;
            }

            if (game.isActive()){
                PlayerConfig.addDeath(player, game.getGameConfiguration());

                Player killer = player.getKiller();
                EntityDamageEvent.DamageCause cause = player.getLastDamageCause().getCause();
                if (cause == EntityDamageEvent.DamageCause.LAVA) {
                    game.broadcastMessage(Component.text("§7[!] §f玩家 §e" + player.getName() + " §7想要在岩浆里游泳。"));
                    game.playerDie(player);
                    event.deathMessage(Component.empty());
                    return;
                }
                if (cause==EntityDamageEvent.DamageCause.FALL){
                    game.broadcastMessage(Component.text("§7[!] §f玩家 §e" + player.getName() + " §7死于意外。"));
                    game.playerDie(player);
                    event.deathMessage(Component.empty());
                    return;
                }
                if (cause==EntityDamageEvent.DamageCause.FIRE){
                    game.broadcastMessage(Component.text("§7[!] §f玩家 §e" + player.getName() + " §7感到很热情。"));
                    game.playerDie(player);
                    event.deathMessage(Component.empty());
                    return;
                }
                if (killer!=null){
                    PlayerConfig.addKill(killer, game.getGameConfiguration());
                    game.addKill(killer);
                    game.getGameScoreboard().updateKills(player);
                    gameManager.getPlayerSession(player.getKiller()).addKill();

                    String key = "default";
                    if (!Objects.equals(key, "null")) {
                        game.broadcastMessage(KillMessagesConfig.getMessage(key, killer.getName(), player.getName()));
                    }
                    else {
                        game.broadcastMessage(Objects.requireNonNullElse(event.deathMessage(), Component.empty()).color(NamedTextColor.GRAY));
                    }
                    PlayerUtils.addXp(killer, game.getGameConfiguration().getXpPerKill(), Message.KILL_XP_GAINED);
                } else {
                    game.broadcastMessage(Component.text("§7[!] §f玩家 §e" + player.getName() + " §7不小心跌入了无尽虚空。"));
                }
                    game.playerDie(player);
                }
            event.deathMessage(Component.empty());
            }else
                event.setCancelled(true);
        }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event){
        Player player = event.getPlayer();
        if (gameManager.hasActiveSession(player)){
            player.setGameMode(GameMode.SPECTATOR);
            event.setRespawnLocation(gameManager.getPlayerSession(player).getGame().getMap().getSpectatorLocation());
        }
    }
    @EventHandler
    public void onPlayerJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        event.setJoinMessage(null);
        Player player = event.getPlayer();
        if (gameManager.hasActiveSession(event.getPlayer())){
            gameManager.getPlayerSession( player).getGame().playerLeave( player);
        }
        player.teleport(PluginConfigManager.getLobbyLocation());
        ItemStack compass = new ItemStack(Material.COMPASS);
        ItemMeta meta = compass.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§b§l空岛战争");
            compass.setItemMeta(meta);
        }

        // 给玩家（你可以根据需要判断是否已经有这个指南针）
        if (!player.getInventory().contains(Material.COMPASS)) {
            player.getInventory().addItem(compass);
        }
        Player joiner = event.getPlayer();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(joiner)) continue;
            // 如果对方在游戏里，而我在大厅，互相隐藏
            if (gameManager.getPlayerSessions().containsKey( online)) {
                joiner.hidePlayer(SkyWar.getInstance(), online);
                online.hidePlayer(SkyWar.getInstance(), joiner);
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event){
        Player player = event.getPlayer();
        if (gameManager.hasActiveSession(player)){
            if (!gameManager.getPlayerSession(player).getGame().isActive())
                event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event){
        Player player = event.getPlayer();
        if(event.getBlockPlaced().getType()==Material.TNT){
            Block block = event.getBlockPlaced();
            block.setType(Material.AIR);
            Location spawnLoc = block.getLocation().add(0.5, 0.1, 0.5);
            TNTPrimed tnt = block.getWorld().spawn(spawnLoc, TNTPrimed.class);
            tnt.setFuseTicks(40);
            tnt.setYield(3.5F);
        }
        if (gameManager.hasActiveSession(player)){
            if (!gameManager.getPlayerSession(player).getGame().isActive())
                event.setCancelled(true);
        }
    }
    @EventHandler
    public void onCreeperSpawn(CreatureSpawnEvent event) {
        if (event.getEntity() instanceof Creeper creeper) {
                creeper.ignite();
                creeper.setExplosionRadius(5);
                creeper.setMaxFuseTicks(25);
        }
    }
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event){
        Action action = event.getAction();
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            Player player = event.getPlayer();
            ItemStack item = event.getItem();
            if (item != null && item.getType() == Material.COMPASS) {
                ItemMeta meta = item.getItemMeta();
                if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals("§b§l空岛战争")) {
                    getServer().dispatchCommand(getServer().getConsoleSender(), "dm open skybattle " + player.getName());
                    event.setCancelled(true);
                    return ;
                }
            }
        }
        Player player = event.getPlayer();
        if (!gameManager.hasActiveSession(player))
            return;
        Game game = gameManager.getPlayerSession(player).getGame();
        if (!game.isActive() || game.isSpectator(player))
            event.setCancelled(true);

    }

    @EventHandler
    public void onPlayerHurt(EntityDamageEvent event){
        if (!(event.getEntity() instanceof Player player))
            return;

        if (!gameManager.hasActiveSession(player))
            return;

        Game game = gameManager.getPlayerSession(player).getGame();
        if (event.getDamageSource().getCausingEntity() instanceof Player causedPlayer){
            if ( game.isSpectator(causedPlayer) || game.getTeam(player) == game.getTeam(causedPlayer))
                event.setCancelled(true);
            return;
        }

        if (!game.isActive())
            event.setCancelled(true);

        if (game.getSpectators().contains(player))
            event.setCancelled(true);

        if (event.getDamageSource().getDamageType()== DamageType.OUT_OF_WORLD){
            if (game.isWaiting()){
                event.setCancelled(true);
                player.teleport(game.getMap().getSpectatorLocation());
            } else if (game.isActive()) {
                if (game.getSpectators().contains(player)){
                    event.setCancelled(true);
                    player.teleport(game.getMap().getSpectatorLocation());
                }
            } else {
                event.setCancelled(true);
                if (game.getTeam(player)!=null){
                    player.teleport(game.getTeamSpawnLocations().get(game.getTeam(player)));
                } else{
                    player.teleport(game.getMap().getSpectatorLocation());
                }
            }
        }
    }

    @EventHandler
    public void onChatEvent(AsyncChatEvent event){
        Player player = event.getPlayer();
        PlayerSession playerSession = gameManager.getPlayerSession(player);

        if (playerSession!=null){
            event.viewers().clear();
            event.viewers().addAll(playerSession.getGame().getGamePlayers().keySet());

            event.renderer(((sender, name, message, audience) ->
                    Component.text(sender.getName(), NamedTextColor.GRAY).append(Component.text(": ")).append(message.color(NamedTextColor.WHITE))
            ));
        } else {
            for (Player p : gameManager.getPlayerSessions().keySet()){
                event.viewers().remove(p);
            }
        }

    }

    @EventHandler
    public void onMessageBroadcast(BroadcastMessageEvent event){
        event.getRecipients().removeIf(sender -> {
            if (sender instanceof Player player){
                gameManager.hasActiveSession(player);
            }
            return false;
        });
    }

    @EventHandler
    public void onItemPickUp(PlayerPickItemEvent event){
        Player player = event.getPlayer();
        if (!gameManager.hasActiveSession(player))
            return;

        PlayerSession session = gameManager.getPlayerSession(player);
        if (session.getGame().isSpectator(player) || !session.getGame().isActive())
            event.setCancelled(true);
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event){
        Player player = event.getPlayer();
        if (!gameManager.hasActiveSession(player))
            return;

        PlayerSession session = gameManager.getPlayerSession(player);
        if (session.getGame().isSpectator(player))
            event.setCancelled(true);
    }

    @EventHandler
    public void onExpPickup(PlayerPickupExperienceEvent event){
        Player player = event.getPlayer();
        if (!gameManager.hasActiveSession(player))
            return;

        PlayerSession session = gameManager.getPlayerSession(player);
        if (session.getGame().isSpectator(player) || !session.getGame().hasStarted())
            event.setCancelled(true);
    }

    @EventHandler
    public void onRespawnPointSet(PlayerSetSpawnEvent event){
        if (gameManager.hasActiveSession(event.getPlayer()))
            event.setCancelled(true);
    }
}
