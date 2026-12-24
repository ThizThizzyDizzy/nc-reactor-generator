package net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class ControllerModule extends BlockFunctionModule{
    public ControllerModule(){
        super("nuclearcraft:overhaul_condenser:controller");
    }
    @Override
    public String getFunctionName(){
        return "Controller";
    }
}
