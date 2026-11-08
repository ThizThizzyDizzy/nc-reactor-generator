package net.ncplanner.plannerator.ncpf.design;
import java.util.Objects;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.ElectrolyteModule;
@RegisterWith(module = OverhaulModule.class)
public class NCPFOverhaulElectrolyzerDesign extends NCPFCuboidalMultiblockDesign{
    public NCPFElement recipe, electrolyte;
    public NCPFOverhaulElectrolyzerDesign(){
        super("nuclearcraft:overhaul_electrolyzer");
    }
    public NCPFOverhaulElectrolyzerDesign(NCPFFile file){
        this();
        this.file = file;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        NCPFOverhaulElectrolyzerConfiguration config = getConfiguration();
        ncpf.getDefined3DArray("design", design, config.blocks);
        electrolyte = ncpf.getIndex("electrolyte", config.electrolytes);
        recipe = ncpf.getIndex("recipe", config.recipes);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        super.convertToObject(ncpf);
        NCPFOverhaulElectrolyzerConfiguration config = getConfiguration();
        ncpf.setDefined3DArray("design", design, config.blocks);
        int electrolyteIndex = -1;
        if(electrolyte!=null){
            ElectrolyteModule selected = electrolyte.getModule(ElectrolyteModule::new);
            for(int i = 0; i<config.electrolytes.size(); i++){
                NCPFElement candidate = config.electrolytes.get(i);
                ElectrolyteModule stats = candidate.getModule(ElectrolyteModule::new);
                if(candidate.definition.matches(electrolyte.definition)&&selected!=null&&stats!=null&&Objects.equals(selected.group, stats.group)){electrolyteIndex = i;break;}
            }
        }
        ncpf.setInteger("electrolyte", electrolyteIndex);
        ncpf.setIndex("recipe", recipe, config.recipes);
    }
}
