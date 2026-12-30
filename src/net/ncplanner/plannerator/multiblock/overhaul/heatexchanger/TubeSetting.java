package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;
import net.ncplanner.plannerator.multiblock.Direction;
public enum TubeSetting{
    CLOSED("closed", false, false),
    OPEN("open", true, false),
    CLOSED_BAFFLE("closed_baffle", false, true),
    OPEN_BAFFLE("open_baffle", true, true);
    public final String name;
    public final boolean open;
    public final boolean baffle;
    TubeSetting(String name, boolean open, boolean baffle){
        this.name = name;
        this.open = open;
        this.baffle = baffle;
    }
    public boolean isOpen(){
        return open;
    }
    public boolean isBaffle(){
        return baffle;
    }
    public TubeSetting withOpen(boolean open){
        return of(open, this.baffle);
    }
    public TubeSetting withBaffle(boolean baffle){
        return of(this.open, baffle);
    }
    public static TubeSetting of(boolean open, boolean baffle){
        if(open)return baffle?OPEN_BAFFLE:OPEN;
        return baffle?CLOSED_BAFFLE:CLOSED;
    }
    public static TubeSetting fromName(String name){
        if(name==null)return CLOSED;
        for(TubeSetting s : values()){
            if(s.name.equals(name))return s;
        }
        return CLOSED;
    }
    /** Maps a Plannerator Direction to the NuclearCraft multipart property name. */
    public static String propertyName(Direction dir){
        switch(dir){
            case NY: return "down";
            case PY: return "up";
            case NZ: return "north";
            case PZ: return "south";
            case NX: return "west";
            case PX: return "east";
            default: throw new IllegalArgumentException("Unknown direction: "+dir);
        }
    }
    public static Direction directionFromProperty(String propName){
        if(propName==null)return null;
        switch(propName){
            case "down": return Direction.NY;
            case "up": return Direction.PY;
            case "north": return Direction.NZ;
            case "south": return Direction.PZ;
            case "west": return Direction.NX;
            case "east": return Direction.PX;
            default: return null;
        }
    }
}
