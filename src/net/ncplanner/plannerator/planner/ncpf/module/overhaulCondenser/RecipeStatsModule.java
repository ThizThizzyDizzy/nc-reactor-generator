package net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class RecipeStatsModule extends NCPFStatsModule{
    public double coolingRequired = 32;
    public int inputTemperature = 550;
    public int outputTemperature = 350;
    public int preferredFlowDirection = 0;
    public double flowDirectionBonus = 0;
    public RecipeStatsModule(){
        super("nuclearcraft:overhaul_condenser:recipe_stats");
        addDouble("cooling_required", () -> coolingRequired, (v) -> coolingRequired = v, "Cooling Required");
        addInteger("input_temperature", () -> inputTemperature, (v) -> inputTemperature = v, "Input Temperature (K)");
        addInteger("output_temperature", () -> outputTemperature, (v) -> outputTemperature = v, "Output Temperature (K)");
        addInteger("preferred_flow_direction", () -> preferredFlowDirection, (v) -> preferredFlowDirection = v, "Preferred Flow Direction", "-1 = Down, 0 = Horizontal, 1 = Up");
        addDouble("flow_direction_bonus", () -> flowDirectionBonus, (v) -> flowDirectionBonus = v, "Flow Direction Bonus");
    }
    @Override
    public String getFriendlyName(){
        return "Recipe Stats";
    }
}
