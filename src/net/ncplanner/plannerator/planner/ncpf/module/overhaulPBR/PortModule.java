package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
@RegisterWith(module = OverhaulModule.class)
public class PortModule extends BlockFunctionModule{
    public boolean output;
    public PortModule(){
        super("nuclearcraft:overhaul_pbr:port");
        addBoolean("output", () -> output, (v) -> output = v, "Output");
    }
    public PortModule(boolean output){
        this();
        this.output = output;
    }
    @Override
    public String getFunctionName(){
        return (output?"Output":"Input")+" Port";
    }
    @Override
    public String getFriendlyName(){
        return "Port";
    }
}
