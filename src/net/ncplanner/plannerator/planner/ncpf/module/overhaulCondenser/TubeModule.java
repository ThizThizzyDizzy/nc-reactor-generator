package net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class TubeModule extends BlockFunctionModule{
    public double heatTransferCoefficient = 16;
    public TubeModule(){
        super("nuclearcraft:overhaul_condenser:tube");
        addDouble("heat_transfer_coefficient", () -> heatTransferCoefficient, (v) -> heatTransferCoefficient = v, "Heat Transfer Coefficient");
    }
    public TubeModule(double heatTransferCoefficient){
        this();
        this.heatTransferCoefficient = heatTransferCoefficient;
    }
    @Override
    public String getFunctionName(){
        return "Tube";
    }
}
