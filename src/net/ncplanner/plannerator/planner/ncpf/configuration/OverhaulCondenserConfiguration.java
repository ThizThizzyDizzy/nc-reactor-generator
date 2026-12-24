package net.ncplanner.plannerator.planner.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulCondenserConfiguration;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.DissipationFluid;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.ConfigurationMetadataModule;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulCondenserSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulCondenserConfiguration extends NCPFOverhaulCondenserConfiguration{
    public ConfigurationMetadataModule metadata = new ConfigurationMetadataModule();
    public OverhaulCondenserSettingsModule settings;
    public List<BlockElement> blocks = new ArrayList<>();
    public List<DissipationFluid> dissipationFluids = new ArrayList<>();
    public OverhaulCondenserConfiguration(){
        definePlanneratorModule(true, () -> metadata, (m) -> metadata = m, ConfigurationMetadataModule::new);
        definePlanneratorModule(false, () -> settings, (m) -> settings = m, OverhaulCondenserSettingsModule::new);
        definePlanneratorField(super.getClass(), getClass(), "blocks", (c) -> c.blocks, (lst) -> blocks = lst, BlockElement::new);
        definePlanneratorField(super.getClass(), getClass(), "dissipation_fluids", (c) -> c.dissipationFluids, (lst) -> dissipationFluids = lst, DissipationFluid::new);
    }
    @Override
    public List<NCPFElement>[] getMultiblockRecipes(){
        return new List[]{dissipationFluids};
    }
    public int boundSize(int size){
        return Math.max(settings.minSize, Math.min(settings.maxSize, size));
    }
}
