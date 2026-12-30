package net.ncplanner.plannerator.planner.ncpf.module.configuration.settings;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulHeatExchangerSettingsModule extends NCPFSettingsModule{
    public int minSize = 1;
    public int maxSize = 24;
    public boolean lmtd = false;
    public OverhaulHeatExchangerSettingsModule(){
        super("nuclearcraft:overhaul_heat_exchanger_configuration_settings");
        addInteger("min_size", () -> minSize, (v) -> minSize = v, "Minimum Size", "The minimum interior size of this multiblock");
        addInteger("max_size", () -> maxSize, (v) -> maxSize = v, "Maximum Size", "The maximum interior size of this multiblock");
        addBoolean("lmtd", () -> lmtd, (v) -> lmtd = v, "Use LMTD", "Use logarithmic mean temperature difference instead of arithmetic mean");
    }
}
