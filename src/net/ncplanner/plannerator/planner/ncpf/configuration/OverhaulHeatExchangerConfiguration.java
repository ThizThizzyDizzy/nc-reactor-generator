package net.ncplanner.plannerator.planner.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulHeatExchangerConfiguration;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.ConfigurationMetadataModule;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulHeatExchangerSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulHeatExchangerConfiguration extends NCPFOverhaulHeatExchangerConfiguration{
    public ConfigurationMetadataModule metadata = new ConfigurationMetadataModule();
    public OverhaulHeatExchangerSettingsModule settings;
    public List<BlockElement> blocks = new ArrayList<>();
    public OverhaulHeatExchangerConfiguration(){
        definePlanneratorModule(true, () -> metadata, (m) -> metadata = m, ConfigurationMetadataModule::new);
        definePlanneratorModule(false, () -> settings, (m) -> settings = m, OverhaulHeatExchangerSettingsModule::new);
        definePlanneratorField(super.getClass(), getClass(), "blocks", (c) -> c.blocks, (lst) -> blocks = lst, BlockElement::new);
    }
    public int boundSize(int size){
        if(settings==null)return Math.max(1, Math.min(24, size));
        return Math.max(settings.minSize, Math.min(settings.maxSize, size));
    }
}
