package net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class ProcessPortModule extends BlockFunctionModule{
    public boolean output;
    public ProcessPortModule(){
        super("nuclearcraft:overhaul_electrolyzer:process_port");
        addBoolean("output", () -> output, (v) -> output = v, "Output");
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        // Legacy electrolyzer ports used two input tank indices followed by output indices.
        Boolean direction = ncpf.getBoolean("output");
        Integer index = ncpf.getInteger("index");
        output = direction!=null?direction:index!=null&&index>=2;
    }
    @Override
    public String getFunctionName(){
        return "Process Port";
    }
}
