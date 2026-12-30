package net.ncplanner.plannerator.ncpf.module;
import java.util.ArrayList;
import net.ncplanner.plannerator.ncpf.DefinedNCPFObject;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
/**
 * Machine-level module allowing a machine entry in {@link NCPFMachineRecipesModule}
 * to inherit all recipes from one or more other machine recipe families without
 * duplicating them (e.g. {@code nuclearcraft:electric_furnace} including
 * {@code minecraft:furnace} with Electric Furnace base time and RF/t).
 */
@RegisterWith(module = CoreModule.class)
public class NCPFMachineIncludesModule extends NCPFModule{
    public ArrayList<IncludeEntry> includes = new ArrayList<>();
    public NCPFMachineIncludesModule(){
        super("ncpf:machine_includes");
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        includes = ncpf.getDefinedNCPFListOrEmpty("includes", IncludeEntry::new);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        if(!includes.isEmpty())ncpf.setDefinedNCPFList("includes", includes);
    }
    @Override
    public void conglomerate(NCPFModule addon){
        if(!(addon instanceof NCPFMachineIncludesModule))return;
        NCPFMachineIncludesModule other = (NCPFMachineIncludesModule)addon;
        for(IncludeEntry e : other.includes){
            if(e==null||e.machine==null)continue;
            boolean replaced = false;
            for(int i = 0; i<includes.size(); i++){
                if(e.machine.equals(includes.get(i).machine)){
                    includes.set(i, e.copy());
                    replaced = true;
                    break;
                }
            }
            if(!replaced)includes.add(e.copy());
        }
    }
    @Override
    public boolean exists(){
        return !includes.isEmpty();
    }
    @Override
    public String getFriendlyName(){
        return "Machine Recipe Includes";
    }
    public static class IncludeEntry extends DefinedNCPFObject{
        public String machine;
        public Float time;
        public Float timeMultiplier;
        public Float power;
        public Float powerMultiplier;
        public IncludeEntry(){}
        public IncludeEntry(String machine, Float time, Float power){
            this.machine = machine;
            this.time = time;
            this.power = power;
        }
        @Override
        public void convertFromObject(NCPFObject ncpf){
            machine = ncpf.getString("machine");
            time = ncpf.getFloat("time");
            timeMultiplier = ncpf.getFloat("time_multiplier");
            power = ncpf.getFloat("power");
            powerMultiplier = ncpf.getFloat("power_multiplier");
        }
        @Override
        public void convertToObject(NCPFObject ncpf){
            if(machine!=null)ncpf.setString("machine", machine);
            if(time!=null)ncpf.setFloat("time", time);
            if(timeMultiplier!=null)ncpf.setFloat("time_multiplier", timeMultiplier);
            if(power!=null)ncpf.setFloat("power", power);
            if(powerMultiplier!=null)ncpf.setFloat("power_multiplier", powerMultiplier);
        }
        public IncludeEntry copy(){
            IncludeEntry c = new IncludeEntry();
            c.machine = machine;
            c.time = time;
            c.timeMultiplier = timeMultiplier;
            c.power = power;
            c.powerMultiplier = powerMultiplier;
            return c;
        }
    }
}
