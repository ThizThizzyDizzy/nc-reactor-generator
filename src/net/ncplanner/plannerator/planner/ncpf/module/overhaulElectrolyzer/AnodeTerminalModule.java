package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class AnodeTerminalModule extends BlockFunctionModule{
    public AnodeTerminalModule(){
        super("nuclearcraft:overhaul_electrolyzer:anode_terminal");
    }
    @Override
    public String getFunctionName(){return "Anode Terminal";}
}
