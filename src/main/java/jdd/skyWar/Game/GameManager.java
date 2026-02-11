package jdd.skyWar.Game;

import jdd.skyWar.Island.Island;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class GameManager {
    private final JavaPlugin plugin;
    private GameState state=GameState.WAITING;//创建一个游戏状态
    private Map<UUID,GamePlayer> players = new HashMap<>();//创建一个玩家列表
    private List<Island> Islands = new ArrayList<>();//创建一个岛列表
    public GameManager(JavaPlugin plugin){
        this.plugin = plugin;
        loadIslands();
    }
    private void loadIslands(){
        ConfigurationSection Section = plugin.getConfig().getConfigurationSection("islands");//获取idlands配置文件
        if (Section==null){
            plugin.getLogger().warning("没有找到岛配置文件");
            return ;
        }
        for (String key : Section.getKeys(false)) {
            String worldname = Section.getString(key+".world");
            double x= Section.getDouble(key+".x");
            double y= Section.getDouble(key+".y");
            double z = Section.getDouble(key+".z");
            float yaw = (float) Section.getDouble(key+".yaw");
            float pitch = (float) Section.getDouble(key+".pitch");
            World world = plugin.getServer().getWorld(worldname);
            if (world==null){
                plugin.getLogger().warning("没有找到"+worldname+"世界");
            }
            Location spawn = new Location(world,x,y,z,yaw,pitch);
            Island island = new Island(Integer.parseInt( key),spawn);
            Islands.add(island);
        }
        plugin.getLogger().info("成功加载"+Islands.size()+"个岛");
    }
    public GameState getState(){
        return state;
    }
    public boolean isInGame(Player player){
            return players.containsKey(player.getUniqueId());
    }
    private void preparePlayer(Player player) {

        player.getInventory().clear(); // 清空背包
        player.setGameMode(GameMode.SURVIVAL); // 生存模式
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setExp(0);
        player.setLevel(0);

        // 给基础物资（先简单）
        player.getInventory().addItem(
                new ItemStack(Material.WOODEN_SWORD)
        );

        player.getInventory().addItem(
                new ItemStack(Material.OAK_PLANKS, 32)
        );
    }
    public boolean addPlayer(Player player){
        if (state!=GameState.WAITING)return false;//判断游戏状态
        if(isInGame( player))return false;//判断玩家是否在游戏内
        Island island = Islands.stream()
                .filter(Island -> !Island.isOccupied())
                .findFirst()
                .orElse(null);//获取一个没有被占用的岛
        if (island==null)return false;//判断是否获取到岛
        island.setOccupied(true);
        GamePlayer gp = new GamePlayer(player.getUniqueId());
        gp.setIsland(island);
        players.put(player.getUniqueId(),gp);
        player.teleport(island.getSpawn());
        preparePlayer(player);
        return true;
    }
}
