package net.ncplanner.plannerator.planner.ncpf.module.configuration.settings;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulElectrolyzerSettingsModule extends NCPFSettingsModule{
    public int minSize = 1;
    public int maxSize = 24;
    public int baseTime = 20;
    public int basePower = 320;
    public OverhaulElectrolyzerSettingsModule(){
        super("nuclearcraft:overhaul_electrolyzer_configuration_settings");
        addInteger("min_size", () -> minSize, (v) -> minSize = v, "Minimum Size", "The minimum size of this multiblock");
        addInteger("max_size", () -> maxSize, (v) -> maxSize = v, "Maximum Size", "The maximum size of this multiblock");
        addInteger("base_time", () -> baseTime, (v) -> baseTime = v, "Base Time", "Base ticks per electrolyzer process.");
        addInteger("base_power", () -> basePower, (v) -> basePower = v, "Base Power", "Base RF/t use during electrolysis");
    }

}
