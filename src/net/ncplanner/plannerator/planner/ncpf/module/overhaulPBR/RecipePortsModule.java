package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.ncpf.DefinedNCPFModularObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFRecipePortsModule;
@RegisterWith(module = OverhaulModule.class)
public class RecipePortsModule extends NCPFRecipePortsModule<BlockElement>{
    public RecipePortsModule(){
        super("nuclearcraft:overhaul_pbr:recipe_ports");
    }
    @Override
    public void setLocalReferences(DefinedNCPFModularObject parentObject){
        if(input!=null&&output!=null&&input.block!=null&&output.block!=null){
            input.block.toggled = output.block;
            output.block.unToggled = input.block;
            input.block.parent = output.block.parent = (BlockElement)parentObject;
        }
    }
}
