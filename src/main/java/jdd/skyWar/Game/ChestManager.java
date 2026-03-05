package jdd.skyWar.Game;

import jdd.skyWar.GameConfig.LootItemsConfig;
import jdd.skyWar.GameConfig.MapConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ChestManager implements Listener {
    private  final GameMap map;
    private final Game game;
    private final World world;
    private final YamlConfiguration config;
    private final Set<Location> defaultNormalChestLocations = new HashSet<>();
    private final Set<Location> defaultOPChestLocations = new HashSet<>();
    private final Set<Location> playerPlacedChestLocations = new HashSet<>();
    private final Set<Location> openedChests = new HashSet<>();
    private final List<LootItem> normalChestItems = new ArrayList<>();
    private final List<LootItem> opChestItems = new ArrayList<>();
    private final Map<Location, List<Integer>> islandGroups = new HashMap<>();

    public ChestManager(Game game) {
        this.game = game;
        this.map = game.getMap();
        this.world = map.getBukkitWorld();
        this.defaultOPChestLocations.addAll(map.getOPChestLocations());
        ConfigurationSection normalChestItemsSection = LootItemsConfig.getNormalChestItemsSection();
        ConfigurationSection opChestItemsSection = LootItemsConfig.getOPChestItemsSection();
        this.config = MapConfig.getMapConfig();
        if (normalChestItemsSection==null || opChestItemsSection==null)
            Bukkit.getLogger().severe("设置填充物品");

        for (String key : normalChestItemsSection.getKeys(false)){
            ConfigurationSection section = normalChestItemsSection.getConfigurationSection(key);
            normalChestItems.add(new LootItem(section));
        }

        for (String key : opChestItemsSection.getKeys(false)){
            ConfigurationSection section = opChestItemsSection.getConfigurationSection(key);
            opChestItems.add(new LootItem(section));
        }
    }

    @EventHandler
    public void onChestPlace(BlockPlaceEvent event){
        if (event.getBlockPlaced().getWorld()!=world)
            return;

        if (event.getBlockPlaced().getType()== Material.CHEST){
            if (!defaultNormalChestLocations.contains(event.getBlockPlaced().getLocation()) && !defaultOPChestLocations.contains(event.getBlockPlaced().getLocation()))
                playerPlacedChestLocations.add(event.getBlockPlaced().getLocation());
        }
    }

    @EventHandler
    public void onChestBreak(BlockBreakEvent event){
        if (event.getBlock().getWorld()!=world)
            return;

        if (event.getBlock().getState() instanceof Chest chest)
            checkChest(chest);
    }

    @EventHandler
    public void onChestOpen(InventoryOpenEvent event){
        if (event.getPlayer().getWorld()!=world)
            return;

        InventoryHolder holder = event.getInventory().getHolder();

        if (holder instanceof Chest chest)
            checkChest(chest);

    }
    public Map<Location, List<Integer>> getIslandGroups() {

        ConfigurationSection teamsSection = config.getConfigurationSection("test-map.teams");
        for (String teamKey : teamsSection.getKeys(false)) {
            List<Double> spawnCoords = teamsSection.getDoubleList(teamKey + ".spawn");
            Location spawnLoc = new Location(world, spawnCoords.get(0), spawnCoords.get(1), spawnCoords.get(2));
            List<Integer> chestsList = teamsSection.getIntegerList(teamKey + ".chests");
            islandGroups.put(spawnLoc, chestsList);
        }
        return islandGroups;
    }
    public void fill(Inventory inventory, String cateGory){
        inventory.clear();
        if (cateGory.equals("normal")){
            List<ItemStack> finalLoot = new ArrayList<>();
            ThreadLocalRandom random = ThreadLocalRandom.current();

            // --- 1. 必然出现的武器 (随机材质) ---
            finalLoot.add(pullFromCategory("sword", cateGory));
            finalLoot.add(pullFromCategory("axe", cateGory));
            finalLoot.add(pullFromCategory("pickaxe", cateGory));
            // --- 2. 必然出现的防具 (保底 3 件，部位不重复，材质随机) ---
            List<String> armorTypes = new ArrayList<>(List.of(
                    "helmet","chestplate","leggings","boots"
            ));
            Collections.shuffle(armorTypes);
            for (int i = 0; i < 3; i++) { // 保证给 3 个部位
                finalLoot.add(pullFromCategory(armorTypes.get(i), cateGory));
            }

            // --- 3. 必然出现的方块 (1-2 组) ---
            finalLoot.add(pullFromCategory("blocks", cateGory));

            // --- 4. 填充剩余随机池 (杂项/消耗品) ---
            int extraCount = 8 + random.nextInt(5); // 额外随机给 8-12 件
            for (int i = 0; i < extraCount; i++) {
                finalLoot.add(pullFromCategory("random", cateGory));
            }
        }
    }

    public ItemStack pullFromCategory(String category, String cateGory) {
        ConfigurationSection section = config.getConfigurationSection("loot-items." + category + "." + cateGory);
        if (section == null || section.getKeys(false).isEmpty()) {
            return new ItemStack(Material.AIR);
        }

        // 1. 计算总权重
        double totalWeight = 0;
        for (String key : section.getKeys(false)) {
            totalWeight += section.getDouble(key + ".chance");
        }

        // 2. 生成 0.0 到 totalWeight 之间的随机数
        double randomValue = ThreadLocalRandom.current().nextDouble() * totalWeight;

        // 3. 遍历区间查找落在哪个范围内
        double cumulativeWeight = 0;
        for (String key : section.getKeys(false)) {
            cumulativeWeight += section.getDouble(key + ".chance");

            if (randomValue <= cumulativeWeight) {
                // 命中该物品
                ItemStack item = section.getItemStack(key + ".item-stack").clone();

                // 4. 计算随机数量范围 [min, max]
                int min = section.getInt(key + ".min-amount", 1);
                int max = section.getInt(key + ".max-amount", min);

                if (max > min) {
                    item.setAmount(ThreadLocalRandom.current().nextInt(min, max + 1));
                } else {
                    item.setAmount(min);
                }

                return item;
            }
        }
        return new ItemStack(Material.AIR);
    }

    public void markAsOpened(Location location){
        openedChests.add(location);
    }

    public boolean hasBeenOpened(Location location){
        return openedChests.contains(location);
    }

    public void resetChests(){
        openedChests.clear();
        defaultNormalChestLocations.forEach(location -> {
            if (location.getBlock().getState() instanceof Chest chest)
                checkChest(chest);
        });

        defaultOPChestLocations.forEach(location -> {
            if (location.getBlock().getState() instanceof Chest chest)
                checkChest(chest);
        });
    }

    public void checkChest(Chest chest) {
        boolean playerPlaced = playerPlacedChestLocations.contains(chest.getLocation());
        boolean defaultNormalChest = defaultNormalChestLocations.contains(chest.getLocation());
        boolean defaultMiddleChest = defaultOPChestLocations.contains(chest.getLocation());

        if ((playerPlaced && (!defaultNormalChest && !defaultMiddleChest)))
            return;

        if (!hasBeenOpened(chest.getLocation())){
            markAsOpened(chest.getLocation());

            if (defaultMiddleChest) {
                fill(chest.getBlockInventory(), true);
            } else{
                defaultNormalChestLocations.add(chest.getLocation());
                fill(chest.getBlockInventory(), false);
            }
        }
    }
}
