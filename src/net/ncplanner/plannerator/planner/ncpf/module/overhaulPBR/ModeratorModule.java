package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class ModeratorModule extends BlockFunctionModule implements ElementStatsModule{
    public int flux;
    public float efficiency;
    public ModeratorModule(){
        super("nuclearcraft:overhaul_pbr:moderator");
        addInteger("flux", () -> flux, (v) -> flux = v, "Flux");
        addFloat("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
    }
    @Override
    public String getFunctionName(){
        return "Moderator";
    }
}
