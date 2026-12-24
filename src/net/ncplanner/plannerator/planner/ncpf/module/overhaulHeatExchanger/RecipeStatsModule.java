package net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class RecipeStatsModule extends NCPFSettingsModule implements ElementStatsModule{
    public double heatDifference = 1;
    public int inputTemperature = 300;
    public int outputTemperature = 300;
    public boolean heating = false;
    public int preferredFlowDirection = 0;
    public double flowDirectionBonus = 0;
    public RecipeStatsModule(){
        super("nuclearcraft:overhaul_heat_exchanger:recipe_stats");
        addDouble("heat_difference", () -> heatDifference, (v) -> heatDifference = v, "Heat Difference");
        addInteger("input_temperature", () -> inputTemperature, (v) -> inputTemperature = v, "Input Temperature (K)");
        addInteger("output_temperature", () -> outputTemperature, (v) -> outputTemperature = v, "Output Temperature (K)");
        addBoolean("heating", () -> heating, (v) -> heating = v, "Is Heating (when T_in == T_out)");
        addInteger("preferred_flow_direction", () -> preferredFlowDirection, (v) -> preferredFlowDirection = v, "Preferred Flow Direction (-1=Down, 0=Horiz, 1=Up)");
        addDouble("flow_direction_bonus", () -> flowDirectionBonus, (v) -> flowDirectionBonus = v, "Flow Direction Bonus");
    }
    public boolean isHeating(){
        if(inputTemperature==outputTemperature)return heating;
        return inputTemperature<outputTemperature;
    }
    public double getFlowDirectionMultiplier(double fx, double fy, double fz){
        double flowProjection = preferredFlowDirection==0?Math.sqrt(fx*fx+fz*fz):(preferredFlowDirection>0?fy:-fy);
        double factor = flowProjection>0.5?1:(flowProjection>-0.5?0:-1);
        return Math.max(0, 1+flowDirectionBonus*factor);
    }
}
