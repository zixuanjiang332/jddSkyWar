package jdd.skyWar.InitialListener;

import com.destroystokyo.paper.event.entity.ThrownEggHatchEvent;
import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PlayerPickItemEvent;
import jdd.skyWar.Message;
import jdd.skyWar.PlayerUtils;
import jdd.skyWar.GameConfig.KillMessagesConfig;
import jdd.skyWar.GameConfig.PlayerConfig;
import jdd.skyWar.Game.*;
import jdd.skyWar.SkyWar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.server.BroadcastMessageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.Objects;

public class GameListeners implements Listener {

    private final GameManager gameManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public GameListeners(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event){
        if (gameManager.hasActiveSession(event.getPlayer()) && event.getTo().getWorld() != gameManager.getPlayerSession(event.getPlayer()).getGame().getMap().getBukkitWorld()) {
            event.setCancelled(true);
            Message.send(event.getPlayer(),"<red>Teleport canceled: Cannot teleport out of the game world");
        }
    }

    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent event){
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
                    player.knockback(0.5, velocity.getX(), velocity.getZ());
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
               // PlayerConfig.addDeath(player, game.getGameConfiguration());

                Player killer = player.getKiller();
                if (killer!=null){
                   // PlayerConfig.addKill(killer, game.getGameConfiguration());
                    game.addKill(killer);
                    game.getGameScoreboard().updateKills(player);
                    gameManager.getPlayerSession(player.getKiller()).addKill();

                    /*String key = "default";
                    if (!Objects.equals(key, "null"))
                        game.broadcastMessage(KillMessagesConfig.getMessage(key, killer.getName(), player.getName()));
                    else
                        game.broadcastMessage(Objects.requireNonNullElse(event.deathMessage(), Component.empty()).color(NamedTextColor.GRAY));

                    PlayerUtils.addXp(killer, game.getGameConfiguration().getXpPerKill(), Message.KILL_XP_GAINED);
                } else
                    game.broadcastMessage(event.deathMessage());*/
                    game.broadcastMessage(Message.KILL_MESSAGE.setPlaceholders(
                            Placeholder.unparsed("killer", killer.getName()),
                            Placeholder.unparsed("victim", player.getName())
                    ));
                }
                game.playerDie(player);

            event.deathMessage(Component.empty());
            }else
                event.setCancelled(true);
        }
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

        if (gameManager.hasActiveSession(player)){
            if (!gameManager.getPlayerSession(player).getGame().isActive())
                event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event){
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
