package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class RecipeStatsModule extends NCPFStatsModule{
    public double timeMult = 1;
    public double powerMult = 1;
    public String electrolyteGroup = "hydroxide_solution";
    public RecipeStatsModule(){
        super("nuclearcraft:overhaul_electrolyzer:recipe_stats");
        addString("electrolyte_group", () -> electrolyteGroup, (v) -> electrolyteGroup = v, "Electrolyte Group");
        addDouble("time", () -> timeMult, (v) -> timeMult = v, "Time Multiplier");
        addDouble("power", () -> powerMult, (v) -> powerMult = v, "Power Multiplier");
    }
    @Override
    public String getFriendlyName(){
        return "Recipe Stats";
    }
}
