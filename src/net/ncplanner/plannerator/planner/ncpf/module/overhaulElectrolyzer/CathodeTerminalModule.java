package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class CathodeTerminalModule extends BlockFunctionModule{
    public CathodeTerminalModule(){
        super("nuclearcraft:overhaul_electrolyzer:cathode_terminal");
    }
    @Override
    public String getFunctionName(){return "Cathode Terminal";}
}
