package jdd.skyWar.GameConfig;

import jdd.skyWar.SkyWar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.Map;

public class LootItemsConfig {

    private static final File file = new File(SkyWar.getInstance().getDataFolder(), "loot_items.yml");
    private static FileConfiguration config;

    public static void init(){
        if (!file.exists())
            SkyWar.getInstance().saveResource("loot_items.yml", false);
        load();

    }

    public static void load(){
        config = YamlConfiguration.loadConfiguration(file);
    }

    public static void saveConfig(){
        try {
            config.save(file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        load();
    }
    public static FileConfiguration getConfig(){
        return config;
    }
    public static void setLootItems(Inventory inventory, boolean isOPChestLoot){
        String path = "loot-items.normal-chest";
        if (isOPChestLoot)
            path = "loot-items.op-chest";

        config.set(path, "");

        int key = 0;
        for (int slot=0; slot<inventory.getSize(); slot++){
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack == null)
                continue;
            String name = itemStack.getItemMeta().getItemName();
            double chance = 1.0;
            int minAmount = 1;
            int maxAmount = itemStack.getAmount();

            config.set(path+"."+key , Map.of("item-stack", itemStack, "name", name, "min-amount", minAmount, "max-amount", maxAmount, "chance", chance));
            key++;
        }
        saveConfig();
    }

    public static void addLootItems(Inventory inventory, boolean isMiddleChestLoot){
        String path = "loot-items.normal-chest";
        if (isMiddleChestLoot)
            path = "loot-items.op-chest";

        int key = Integer.parseInt(config.getConfigurationSection(path).getKeys(false).stream().toList().getLast());
        for (int slot=0; slot<inventory.getSize(); slot++){
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack == null)
                continue;
            String name = itemStack.getItemMeta().getItemName();
            double chance = 1.0;
            int minAmount = 1;
            int maxAmount = itemStack.getAmount();

            config.set(path+"."+key , Map.of("item-stack", itemStack, "name", name, "min-amount", minAmount, "max-amount", maxAmount, "chance", chance));
            key++;
        }
        saveConfig();
    }

    public static ConfigurationSection getOPChestItemsSection(){
        return config.getConfigurationSection("loot-items.op-chest");
    }

    public static ConfigurationSection getNormalChestItemsSection(){
        return config.getConfigurationSection("loot-items.normal-chest");
    }
}
