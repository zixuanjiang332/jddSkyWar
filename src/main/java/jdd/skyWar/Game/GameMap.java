package jdd.skyWar.Game;
import jdd.skyWar.GameConfig.MapConfig;
import jdd.skyWar.SkyWar;
import net.kyori.adventure.util.TriState;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.persistence.PersistentDataType;
import org.codehaus.plexus.util.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameMap {

    private final File sourceWorldFolder;
    private final String worldName;
    private File activeWorldFolder;
    private final Map<Location, List<Location>> islandGroups = new HashMap<>();
    private final Map<String , List<Location>> middleGroups = new HashMap<>();
    private final Map<String , List<Location>> opGroups = new HashMap<>();
    private World bukkitWorld;
    private ChestManager chestManager;

    public GameMap(String worldName) {
        this.worldName = worldName;
        this.sourceWorldFolder = new File(new File(SkyWar.getInstance().getDataFolder(),"maps"), worldName);
        load();
    }
    public void setChestManager(ChestManager chestManager) {
        this.chestManager = chestManager;
    }
    public boolean load(){
        if (isLoaded()) return true;

        System.out.println(activeWorldFolder);
        this.activeWorldFolder = new File(
                Bukkit.getWorldContainer() ,
                sourceWorldFolder.getName() + "_active_" + System.currentTimeMillis()
        );

        try{
            FileUtils.copyDirectoryStructure(sourceWorldFolder, activeWorldFolder);
            this.bukkitWorld = Bukkit.createWorld(new WorldCreator(activeWorldFolder.getName()).keepSpawnLoaded(TriState.FALSE));

            if (bukkitWorld!=null){
                this.bukkitWorld.setAutoSave(false);
                bukkitWorld.setPVP(true);
                bukkitWorld.setVoidDamageAmount(10000);
                bukkitWorld.getPersistentDataContainer().set(new NamespacedKey(SkyWar.getInstance(), "skywars_map"), PersistentDataType.BOOLEAN, true);
                bukkitWorld.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
                bukkitWorld.setGameRule(GameRule.KEEP_INVENTORY, false);
                bukkitWorld.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
                bukkitWorld.setGameRule(GameRule.DO_MOB_SPAWNING, false);
                bukkitWorld.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
                bukkitWorld.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
                setInitialIslandGroups();
                setMiddleGroups();
                setOpGroups();
            }
        } catch (Exception e) {
            Bukkit.getLogger().severe("无法加载世界: " + activeWorldFolder.getName());
            e.printStackTrace();

            return false;
        }

        return isLoaded();
    }

    public void unload(){
        if (bukkitWorld!=null) Bukkit.unloadWorld(bukkitWorld, false);
        if (activeWorldFolder!=null) {
            try {
                FileUtils.deleteDirectory(activeWorldFolder);
                Bukkit.getLogger().info("Deleted active world: " + activeWorldFolder.getName());
            } catch (IOException e) {
                Bukkit.getLogger().severe("Could not delete active world: " + activeWorldFolder.getName());
                e.printStackTrace();
            }
        }

        bukkitWorld = null;
        activeWorldFolder = null;
    }

    private boolean isLoaded() {
        return bukkitWorld!=null;
    }

    public World getBukkitWorld(){
        return bukkitWorld;
    }

    public String getName() {
        return worldName;
    }

    public List<Location> getTeamSpawnLocations(){
        List<Location> locations = new ArrayList<>();
        for (List<Double> coordsList : MapConfig.getTeamSpawnCoordinates(getName())){
            locations.add(new Location(bukkitWorld, coordsList.getFirst(), coordsList.get(1), coordsList.getLast()));
        }
        return locations;
    }

    public Location getSpectatorLocation(){
        List<Double> coords = MapConfig.getSpectatorTeleportLocation(getName());
        return new Location(bukkitWorld, coords.getFirst(), coords.get(1), coords.getLast());
    }

    public void setInitialIslandGroups() {
        YamlConfiguration config = MapConfig.getMapConfig();
        ConfigurationSection teamsSection = config.getConfigurationSection("test-map.teams");
        for (String teamKey : teamsSection.getKeys(false)) {
            List<Double> spawnCoords = teamsSection.getDoubleList(teamKey + ".spawn");
            Location spawnLoc = new Location(this.getBukkitWorld(), spawnCoords.get(0), spawnCoords.get(1), spawnCoords.get(2));
            List<List<Integer>> intList = (List<List<Integer>>)teamsSection.get(teamKey + ".chests");
            List<Location> locationList = new ArrayList<>();
            for(List<Integer> intLocations : intList){
                int x = intLocations.getFirst();
                int y = intLocations.get(1);
                int z = intLocations.getLast();
                locationList.add(new Location(this.getBukkitWorld(), x, y, z));
            }
            islandGroups.put(spawnLoc, locationList);
        }

    }
    public void setMiddleGroups(){
        YamlConfiguration config = MapConfig.getMapConfig();
        ConfigurationSection middlesSection = config.getConfigurationSection("test-map.middles");
        for (String teamKey : middlesSection.getKeys(false)) {
            List<List<Integer>> intList = (List<List<Integer>>)middlesSection.get(teamKey + ".chests");
            List<Location> locationList = new ArrayList<>();
            for(List<Integer> intLocations : intList){
                int x = intLocations.getFirst();
                int y = intLocations.get(1);
                int z = intLocations.getLast();
                locationList.add(new Location(this.getBukkitWorld(), x, y, z));
            }
            middleGroups.put(teamKey, locationList);
        }

    }
    public void setOpGroups(){
        YamlConfiguration config = MapConfig.getMapConfig();
        ConfigurationSection opSection = config.getConfigurationSection("test-map.op-chests");
        for (String teamKey : opSection.getKeys(false)) {
            List<List<Integer>> intList = (List<List<Integer>>)opSection.get(teamKey + ".chests");
            List<Location> locationList = new ArrayList<>();
            for(List<Integer> intLocations : intList){
                int x = intLocations.getFirst();
                int y = intLocations.get(1);
                int z = intLocations.getLast();
                locationList.add(new Location(this.getBukkitWorld(), x, y, z));
            }
            opGroups.put(teamKey, locationList);
        }
    }
    public   Map<Location, List<Location>> getInitialIslandGroups() {
        return islandGroups;
    }
    public Map<String, List<Location>> getMiddleGroups() {
        return middleGroups;
    }
    public Map<String, List<Location>> getOpGroups() {
        return opGroups;
    }
}