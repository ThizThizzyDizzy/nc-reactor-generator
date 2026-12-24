package net.ncplanner.plannerator.planner.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.Electrolyte;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.ElectrolyzerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.ConfigurationMetadataModule;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulElectrolyzerSettingsModule;
@Deprecated
@RegisterWith(module = OverhaulModule.class)
public class OverhaulElectrolyzerConfiguration extends NCPFOverhaulElectrolyzerConfiguration{
    public ConfigurationMetadataModule metadata = new ConfigurationMetadataModule();
    public OverhaulElectrolyzerSettingsModule settings;
    public List<BlockElement> blocks = new ArrayList<>();
    public List<ElectrolyzerRecipe> recipes = new ArrayList<>();
    public List<Electrolyte> electrolytes = new ArrayList<>();
    public OverhaulElectrolyzerConfiguration(){
        definePlanneratorModule(true, () -> metadata, (m) -> metadata = m, ConfigurationMetadataModule::new);
        definePlanneratorModule(false, () -> settings, (m) -> settings = m, OverhaulElectrolyzerSettingsModule::new);
        definePlanneratorField(super.getClass(), getClass(), "blocks", (c) -> c.blocks, (lst) -> blocks = lst, BlockElement::new);
        definePlanneratorField(super.getClass(), getClass(), "electrolytes", (c) -> c.electrolytes, (lst) -> electrolytes = lst, Electrolyte::new);
        definePlanneratorField(super.getClass(), getClass(), "recipes", (c) -> c.recipes, (lst) -> recipes = lst, ElectrolyzerRecipe::new);
    }
    @Override
    public List<NCPFElement>[] getMultiblockRecipes(){
        return new List[]{recipes, electrolytes};
    }
    public int boundSize(int size){
        return Math.max(settings.minSize, Math.min(settings.maxSize, size));
    }
}
