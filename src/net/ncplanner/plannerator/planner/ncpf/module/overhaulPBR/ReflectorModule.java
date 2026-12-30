package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class ReflectorModule extends BlockFunctionModule implements ElementStatsModule{
    public float efficiency;
    public float reflectivity;
    public ReflectorModule(){
        super("nuclearcraft:overhaul_pbr:reflector");
        addFloat("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
        addFloat("reflectivity", () -> reflectivity, (v) -> reflectivity = v, "Reflectivity");
    }
    @Override
    public String getFunctionName(){
        return "Reflector";
    }
}
