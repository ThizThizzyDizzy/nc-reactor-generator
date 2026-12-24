package net.ncplanner.plannerator.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.ElectrolyteModule;
@Deprecated
public class NCPFOverhaulElectrolyzerConfiguration extends NCPFConfiguration{
    public List<NCPFElement> blocks = new ArrayList<>();
    public List<NCPFElement> recipes = new ArrayList<>();
    // Flatten groups for the shared configuration editor and recipe selector; the file keeps NC's map format.
    public List<NCPFElement> electrolytes = new ArrayList<>();
    public NCPFOverhaulElectrolyzerConfiguration(){
        super("nuclearcraft:overhaul_electrolyzer");
        defineNCPFField(getClass(), "blocks", (config) -> config.blocks, (lst) -> blocks = lst);
        defineNCPFField(getClass(), "electrolytes", (config) -> config.electrolytes, (lst) -> electrolytes = lst);
        defineNCPFField(getClass(), "recipes", (config) -> config.recipes, (lst) -> recipes = lst);
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        NCPFObject source = new NCPFObject();
        source.putAll(ncpf);
        NCPFObject groups = ncpf.getNCPFObject("electrolyte_groups");
        List<NCPFElement> flattened = new ArrayList<>();
        if(groups!=null)for(String group : new TreeSet<>(groups.keySet())){
            List<NCPFElement> elements = groups.getDefinedNCPFListOrEmpty(group, NCPFElement::new);
            for(NCPFElement element : elements){
                element.withModuleOrCreate(ElectrolyteModule::new, m -> m.group = group);
                flattened.add(element);
            }
        }
        source.setDefinedNCPFList("electrolytes", flattened);
        super.convertFromObject(source);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        super.convertToObject(ncpf);
        NCPFObject groups = new NCPFObject();
        Map<String, List<NCPFElement>> grouped = new TreeMap<>();
        for(NCPFElement element : electrolytes){
            ElectrolyteModule stats = element.getModule(ElectrolyteModule::new);
            if(stats!=null)grouped.computeIfAbsent(stats.group, k -> new ArrayList<>()).add(element);
        }
        grouped.forEach((group, elements) -> groups.setDefinedNCPFList(group, elements));
        ncpf.remove("electrolytes");
        ncpf.setNCPFObject("electrolyte_groups", groups);
    }
    @Override
    public String getName(){
        return "Overhaul Electrolyzer Configuration";
    }
}
