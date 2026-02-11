package jdd.skyWar.Game;
import jdd.skyWar.Island.Island;

import java.util.UUID;

public class GamePlayer {
     private final UUID uuid;
     private Island island;
     private final  boolean isAlived;
    public GamePlayer(UUID uuid) {
        this.uuid = uuid;
        this.isAlived = true;
    }
    public Island getisland(){
        return island;
    }
    public UUID getUUID(){
        return uuid;
    }
    public void setIsland(Island island){
        this.island = island;
    }
}
