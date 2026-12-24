package net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class DissipationFluidModule extends NCPFStatsModule{
    public int temperature = 300;
    public DissipationFluidModule(){
        super("nuclearcraft:overhaul_condenser:dissipation_fluid");
        addInteger("temperature", () -> temperature, (v) -> temperature = v, "Temperature (K)");
    }
    public DissipationFluidModule(int temperature){
        this();
        this.temperature = temperature;
    }
    @Override
    public String getFriendlyName(){
        return "Dissipation Fluid";
    }
}
