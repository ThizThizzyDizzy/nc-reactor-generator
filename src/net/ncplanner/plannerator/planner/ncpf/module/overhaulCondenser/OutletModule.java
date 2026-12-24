package net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class OutletModule extends BlockFunctionModule{
    public OutletModule(){
        super("nuclearcraft:overhaul_condenser:outlet");
    }
    @Override
    public String getFunctionName(){
        return "Outlet";
    }
}
