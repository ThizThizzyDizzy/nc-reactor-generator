package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class ConductorModule extends BlockFunctionModule{
    public ConductorModule(){
        super("nuclearcraft:overhaul_pbr:conductor");
    }
    @Override
    public String getFunctionName(){
        return "Conductor";
    }
}
