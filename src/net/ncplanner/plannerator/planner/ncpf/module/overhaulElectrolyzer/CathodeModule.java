package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class CathodeModule extends BlockFunctionModule implements ElementStatsModule{
    public double efficiency = 1;
    public CathodeModule(){
        super("nuclearcraft:overhaul_electrolyzer:cathode");
        addDouble("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
    }
    @Override
    public String getFunctionName(){return "Cathode";}
}
