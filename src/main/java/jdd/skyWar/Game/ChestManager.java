package jdd.skyWar.Game;

import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import jdd.skyWar.GameConfig.LootItemsConfig;
import jdd.skyWar.GameConfig.MapConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Container;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.Listener;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ChestManager implements Listener {
    private  final GameMap map;
    private final Game game;
    private final World world;
    private final YamlConfiguration mapConfig;
    private final FileConfiguration lootConfig;
    private final List<LootItem> normalChestItems = new ArrayList<>();
    private final List<LootItem> opChestItems = new ArrayList<>();

    public ChestManager(Game game) {
        this.game = game;
        this.map = game.getMap();
        this.world = map.getBukkitWorld();
        this.mapConfig = MapConfig.getMapConfig();
        this.lootConfig = LootItemsConfig.getConfig();
        fillAllChestsOnStart();
    }



    public List<ItemStack> getLoot( String cateGory){
        List<ItemStack> finalLoot = new ArrayList<>();

            int randomCount =0;
            int armorCount = 0;
            int blocksCount = 0;
            int toolCount=0;
            switch (cateGory) {
                case "normal":
                    randomCount = 8; armorCount = 4;blocksCount=4;toolCount=2;break;
                case "middle":
                    randomCount = 7;armorCount = 8;blocksCount=3;toolCount=3;break;
                case "op":
                    randomCount = 7;armorCount = 2;blocksCount=3;toolCount=1;break;
            }


            ThreadLocalRandom random = ThreadLocalRandom.current();

            // --- 1. 必然出现的武器 (随机材质) ---
        for (int i = 0; i < toolCount; i++) {
            finalLoot.add(pullFromCategory("sword", cateGory));
            finalLoot.add(pullFromCategory("axe", cateGory));
            finalLoot.add(pullFromCategory("pickaxe", cateGory));
        }
        if (cateGory=="op"){
            finalLoot.add(pullFromCategory("sword", cateGory));
        }
            // --- 2. 必然出现的防具 (保底 3 件，部位不重复，材质随机) ---
            List<String> armorTypes = new ArrayList<>(List.of(
                    "helmet","chestplate","leggings","boots"
            ));
            Collections.shuffle(armorTypes);

            if (cateGory=="op"||cateGory=="middle"){
                for (int i=0;i<armorCount;i++){
                    int index = random.nextInt(armorTypes.size());
                    finalLoot.add(pullFromCategory(armorTypes.get(index), cateGory));
                }
            }
            else{
                for (int i = 0; i < armorCount; i++) { // 保证给 3 个部位
                    finalLoot.add(pullFromCategory(armorTypes.get(i), cateGory));
                }
            }

            // --- 3. 必然出现的方块 (1-2 组) ---
            for (int i=0;i<blocksCount;i++){
                finalLoot.add(pullFromCategory("blocks", cateGory));
            }

            // --- 4. 填充剩余随机池 (杂项/消耗品) ---
            int extraCount = 8 + random.nextInt(randomCount); // 额外随机给 8-12 件
            for (int i = 0; i < extraCount; i++) {
                ItemStack newitem=pullFromCategory("random", cateGory);
                int tryCount=0;
                while(isDuplicate(newitem, finalLoot)&&tryCount<10){
                    newitem=pullFromCategory("random", cateGory);
                    tryCount++;
                }
                if (newitem.getType() == Material.POTION ) {
                    if (hasStrengthEffect(newitem)){
                        PotionEffect strengthEffect = new PotionEffect(PotionEffectType.STRENGTH, 200, 0);
                        PotionMeta potionMeta = (PotionMeta) newitem.getItemMeta();
                        potionMeta.addCustomEffect(strengthEffect, true);
                        newitem.setItemMeta(potionMeta);
                    }
                }
                finalLoot.add(newitem);
            }
        return finalLoot;
    }
    public boolean hasStrengthEffect(ItemStack item) {
        if (!(item.getItemMeta() instanceof PotionMeta)) return false;
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        // 检查自定义效果
        return meta.getCustomEffects().stream()
                .anyMatch(e -> e.getType().equals(PotionEffectType.STRENGTH));
    }
    private boolean isDuplicate(ItemStack newItem, List<ItemStack> existingItems) {
        // 只有不可堆叠的物品（如弓、剑、药水）才参与去重逻辑
        if (newItem.getMaxStackSize() != 1) return false;
        for (ItemStack existing : existingItems) {
           if (existing.isSimilar(newItem)){
               return true;
           }
        }
        return false;
    }
    public void distributeToGroup(List<Location> locations, String cateGory) {
        if (locations == null || locations.isEmpty()) return;
        // 1. 获取该区域所有的 Inventory 实例
        List<Inventory> invs = new ArrayList<>();
        for (Location loc : locations) {
            // --- 修复 1：强制加载区块 ---
            if (!loc.isChunkLoaded()) {
                loc.getChunk().load();
            }
            // --- 修复 2：检查 BlockState 前确保它是容器 ---
            // 建议增加一个小的延迟或直接获取 State
            if (loc.getBlock().getType() == Material.CHEST ||
                    loc.getBlock().getType() == Material.TRAPPED_CHEST ||
                    loc.getBlock().getType() == Material.BARREL) {

                if (loc.getBlock().getState() instanceof Container container) {
                    Inventory inv = container.getInventory();
                    inv.clear();
                    invs.add(inv);
                }
            } else {
                Bukkit.getLogger().warning("[空岛战争] 补充箱子: " + loc.toVector());
                loc.getBlock().setType(Material.CHEST);
                Inventory inv = ((Container) loc.getBlock().getState()).getInventory();
                inv.clear();
                invs.add(inv);
            }
        }
        if (invs.isEmpty()) return;

        // 2. 生成该组的总物资包
        List<ItemStack> loot = getLoot(cateGory);
        Collections.shuffle(loot); // 彻底打乱顺序
        // 3. 将物资随机散布到不同的箱子的随机格子中
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (ItemStack item : loot) {
            // 随机选一个箱子
            Inventory targetInv = invs.get(random.nextInt(invs.size()));
            // 在该箱子里找一个随机空格 (防止重叠)
            int slot = random.nextInt(targetInv.getSize());
            int attempts = 0;
            while (targetInv.getItem(slot) != null && attempts < 20) {
                slot = random.nextInt(targetInv.getSize());
                attempts++;
            }
            targetInv.setItem(slot, item);
        }
    }
    public void fillAllChestsOnStart() {
        // 1. 填充出生岛箱子 (Normal)
        for (List<Location> islandChests :map.getInitialIslandGroups().values()) {
            distributeToGroup(islandChests, "normal");
        }
        // 2. 填充副岛箱子 (Middle)
        for (List<Location> middleChests : map.getMiddleGroups().values()) {
            distributeToGroup(middleChests, "middle");
        }
        // 3. 填充中心箱子 (OP)
        for (List<Location> opChests : map.getOpGroups().values()) {
            distributeToGroup(opChests, "op");
        }
        Bukkit.getLogger().info("§a[Loot] 所有箱子物资已根据分组填充完毕！");
    }
    public ItemStack pullFromCategory(String category, String cateGory) {
        ConfigurationSection section = lootConfig.getConfigurationSection("loot-items." + category + "." + cateGory);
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

}
