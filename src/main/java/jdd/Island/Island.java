package jdd.skyWar.Island;

import org.bukkit.Location;

public class Island {
    private int id;
    private Location spawn;
    private boolean occupied;
    public Island (int id,Location spawn){
        this.id=id;
        this.spawn=spawn;
        this.occupied=false;
    }
    public Location getSpawn(){
        return spawn;
    }
    public void setOccupied(boolean occupied){
        this.occupied=occupied;
    }
    public boolean isOccupied(){
        return occupied;
    }
}

