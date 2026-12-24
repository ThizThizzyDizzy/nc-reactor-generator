package net.ncplanner.plannerator.ncpf.module;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ncplanner.plannerator.ncpf.DefinedNCPFModularObject;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.DisplayNameModule;
import net.ncplanner.plannerator.planner.ncpf.module.TextureModule;
@RegisterWith(module = CoreModule.class)
public class NCPFMachineRecipesModule extends NCPFModule{
    public LinkedHashMap<String, MachineEntry> machines = new LinkedHashMap<>();
    private final Map<String, List<NCPFElement>> effectiveRecipesCache = new LinkedHashMap<>();
    public NCPFMachineRecipesModule(){
        super("ncpf:machine_recipes");
    }
    public void invalidateCache(){
        effectiveRecipesCache.clear();
    }
    /**
     * Returns all recipes supported by {@code machineId}, including any recipes
     * inherited via {@link NCPFMachineIncludesModule} (cycle-safe, with time/power overrides applied).
     */
    public List<NCPFElement> getEffectiveRecipes(String machineId){
        if(machineId==null||!machines.containsKey(machineId))return new ArrayList<>();
        List<NCPFElement> cached = effectiveRecipesCache.get(machineId);
        if(cached!=null)return cached;
        List<NCPFElement> resolved = new ArrayList<>();
        collectEffectiveRecipes(machineId, resolved, new HashSet<>());
        effectiveRecipesCache.put(machineId, resolved);
        return resolved;
    }
    private void collectEffectiveRecipes(String machineId, List<NCPFElement> out, Set<String> visited){
        if(machineId==null||!visited.add(machineId))return;
        MachineEntry entry = machines.get(machineId);
        if(entry==null)return;
        out.addAll(entry.recipes);
        NCPFMachineIncludesModule incMod = entry.getModule(NCPFMachineIncludesModule::new);
        if(incMod==null||incMod.includes.isEmpty())return;
        for(NCPFMachineIncludesModule.IncludeEntry inc : incMod.includes){
            if(inc==null||inc.machine==null||!machines.containsKey(inc.machine))continue;
            List<NCPFElement> inherited = new ArrayList<>();
            collectEffectiveRecipes(inc.machine, inherited, new HashSet<>(visited));
            boolean hasOverride = inc.time!=null||inc.timeMultiplier!=null||inc.power!=null||inc.powerMultiplier!=null;
            if(!hasOverride){
                out.addAll(inherited);
            }else{
                for(NCPFElement src : inherited){
                    NCPFElement copy = src.copyTo(NCPFElement::new);
                    NCPFRecipeProcessingModule proc = copy.getOrCreateModule(NCPFRecipeProcessingModule::new);
                    if(inc.time!=null){
                        proc.time = inc.time;
                    }else if(inc.timeMultiplier!=null&&proc.time!=null){
                        proc.time = proc.time*inc.timeMultiplier;
                    }
                    if(inc.power!=null){
                        proc.power = inc.power;
                    }else if(inc.powerMultiplier!=null&&proc.power!=null){
                        proc.power = proc.power*inc.powerMultiplier;
                    }
                    out.add(copy);
                }
            }
        }
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        machines.clear();
        effectiveRecipesCache.clear();
        NCPFObject machinesObj = ncpf.getNCPFObject("machines");
        if(machinesObj!=null){
            for(String id : machinesObj.keySet()){
                MachineEntry entry = machinesObj.getDefinedNCPFObject(id, MachineEntry::new);
                if(entry!=null)machines.put(id, entry);
            }
        }
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        if(machines.isEmpty())return;
        NCPFObject machinesObj = new NCPFObject();
        for(Map.Entry<String, MachineEntry> entry : machines.entrySet()){
            machinesObj.setDefinedNCPFObject(entry.getKey(), entry.getValue());
        }
        ncpf.setNCPFObject("machines", machinesObj);
    }
    @Override
    public void conglomerate(NCPFModule addon){
        if(!(addon instanceof NCPFMachineRecipesModule))return;
        effectiveRecipesCache.clear();
        NCPFMachineRecipesModule other = (NCPFMachineRecipesModule)addon;
        for(Map.Entry<String, MachineEntry> entry : other.machines.entrySet()){
            String id = entry.getKey();
            MachineEntry otherMachine = entry.getValue();
            if(machines.containsKey(id)){
                machines.get(id).conglomerateMachine(otherMachine);
            }else{
                machines.put(id, otherMachine.copyTo(MachineEntry::new));
            }
        }
    }
    @Override
    public void setReferences(List<NCPFElement> lst, boolean soft){
        for(MachineEntry entry : machines.values()){
            for(NCPFElement recipe : entry.recipes)recipe.setReferences(lst, soft);
        }
    }
    @Override
    public boolean exists(){
        return !machines.isEmpty();
    }
    @Override
    public String getFriendlyName(){
        return "Machine Recipes";
    }
    public MachineEntry getOrCreateMachine(String machineId){
        return machines.computeIfAbsent(machineId, k -> new MachineEntry());
    }
    public static String formatMachineId(String machineId){
        if(machineId==null||machineId.isEmpty())return "Unknown Machine";
        String raw = machineId;
        int colon = raw.indexOf(':');
        if(colon>=0&&colon<raw.length()-1)raw = raw.substring(colon+1);
        String[] parts = raw.split("[_\\-/]+");
        StringBuilder sb = new StringBuilder();
        for(String part : parts){
            if(part.isEmpty())continue;
            if(sb.length()>0)sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if(part.length()>1)sb.append(part.substring(1));
        }
        return sb.length()>0?sb.toString():machineId;
    }
    public static class MachineEntry extends DefinedNCPFModularObject{
        public ArrayList<NCPFElement> recipes = new ArrayList<>();
        public ArrayList<NCPFElement> removedRecipes = new ArrayList<>();
        @Override
        public void convertFromObject(NCPFObject ncpf){
            super.convertFromObject(ncpf);
            recipes = ncpf.getDefinedNCPFListOrEmpty("recipes", NCPFElement::new);
            removedRecipes = ncpf.getDefinedNCPFListOrEmpty("removed_recipes", NCPFElement::new);
        }
        @Override
        public void convertToObject(NCPFObject ncpf){
            super.convertToObject(ncpf);
            ncpf.setDefinedNCPFList("recipes", recipes);
            if(!removedRecipes.isEmpty())ncpf.setDefinedNCPFList("removed_recipes", removedRecipes);
        }
        public void conglomerateMachine(MachineEntry addon){
            modules.conglomerate(addon.modules);
            for(NCPFElement removed : addon.removedRecipes){
                for(var iterator = recipes.iterator(); iterator.hasNext();){
                    if(iterator.next().definition.matches(removed.definition)){
                        iterator.remove();
                        break;
                    }
                }
            }
            for(NCPFElement r : addon.recipes){
                recipes.add(r.copyTo(NCPFElement::new));
            }
        }
        public String getDisplayName(String machineId){
            DisplayNameModule dn = getModule(DisplayNameModule::new);
            if(dn!=null&&dn.displayName!=null&&!dn.displayName.isEmpty())return dn.displayName;
            return formatMachineId(machineId);
        }
        public void setDisplayName(String name){
            if(name==null||name.trim().isEmpty()){
                modules.modules.remove("plannerator:display_name");
            }else{
                DisplayNameModule dn = getOrCreateModule(DisplayNameModule::new);
                dn.displayName = name.trim();
            }
        }
        public Image getTexture(){
            TextureModule tex = getModule(TextureModule::new);
            return tex!=null?tex.texture:null;
        }
    }
}
