package net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class TubeModule extends BlockFunctionModule implements ElementStatsModule{
    public double heatTransferCoefficient = 16;
    public double heatRetentionMultiplier = 0.9;
    public TubeModule(){
        super("nuclearcraft:overhaul_heat_exchanger:tube");
        addDouble("heat_transfer_coefficient", () -> heatTransferCoefficient, (v) -> heatTransferCoefficient = v, "Heat Transfer Coefficient");
        addDouble("heat_retention_multiplier", () -> heatRetentionMultiplier, (v) -> heatRetentionMultiplier = v, "Heat Retention Multiplier");
    }
    public TubeModule(double heatTransferCoefficient, double heatRetentionMultiplier){
        this();
        this.heatTransferCoefficient = heatTransferCoefficient;
        this.heatRetentionMultiplier = heatRetentionMultiplier;
    }
    @Override
    public String getFunctionName(){
        return "Heat Exchanger Tube";
    }
}
