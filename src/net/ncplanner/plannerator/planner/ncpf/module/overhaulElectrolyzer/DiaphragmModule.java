package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class DiaphragmModule extends BlockFunctionModule implements ElementStatsModule{
    public double efficiency = 1;
    public double contactFactor = 1;
    public DiaphragmModule(){
        super("nuclearcraft:overhaul_electrolyzer:diaphragm");
        addDouble("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
        addDouble("contact_factor", () -> contactFactor, (v) -> contactFactor = v, "Contact Factor");
    }
    @Override
    public String getFunctionName(){return "Diaphragm";}
}
