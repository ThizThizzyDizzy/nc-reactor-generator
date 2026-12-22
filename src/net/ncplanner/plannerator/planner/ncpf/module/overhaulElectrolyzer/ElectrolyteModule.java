package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class ElectrolyteModule extends NCPFStatsModule{
    public String group = "hydroxide_solution";
    public double efficiency = 1;
    public ElectrolyteModule(){
        super("nuclearcraft:overhaul_electrolyzer:electrolyte");
        addString("group", () -> group, (v) -> group = v, "Electrolyte Group");
        addDouble("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
    }
    @Override
    public String getFriendlyName(){return "Electrolyte";}
}
