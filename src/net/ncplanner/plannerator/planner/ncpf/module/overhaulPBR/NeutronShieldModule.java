package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.ncpf.DefinedNCPFModularObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.BlockReference;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.ElementStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class NeutronShieldModule extends BlockFunctionModule implements ElementStatsModule{
    public float heatPerFlux;
    public float efficiency;
    public BlockReference<BlockElement> closed;
    public NeutronShieldModule(){
        super("nuclearcraft:overhaul_pbr:neutron_shield");
        addFloat("heat_per_flux", () -> heatPerFlux, (v) -> heatPerFlux = v, "Heat Per Flux");
        addFloat("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
        addReference("closed", () -> closed, (v) -> closed = BlockReference.create((BlockElement)v), BlockReference<BlockElement>::new, (r) -> closed = r, "Closed");
    }
    @Override
    public void setLocalReferences(DefinedNCPFModularObject parentObject){
        if(closed!=null&&closed.block!=null){
            ((BlockElement)parentObject).toggled = closed.block;
            closed.block.unToggled = (BlockElement)parentObject;
        }
    }
    @Override
    public String getFunctionName(){
        return "Neutron Shield";
    }
}
