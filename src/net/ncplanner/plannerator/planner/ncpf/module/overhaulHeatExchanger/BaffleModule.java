package net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class BaffleModule extends BlockFunctionModule{
    public BaffleModule(){
        super("nuclearcraft:overhaul_heat_exchanger:baffle");
    }
    @Override
    public String getFunctionName(){
        return "Shell Baffle";
    }
}
