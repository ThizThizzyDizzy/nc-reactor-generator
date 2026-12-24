package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import java.util.function.Supplier;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.IrradiatorRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.RecipesBlockModule;
@RegisterWith(module = OverhaulModule.class)
public class IrradiatorModule extends BlockFunctionModule implements RecipesBlockModule{
    public IrradiatorModule(){
        super("nuclearcraft:overhaul_pbr:irradiator");
    }
    @Override
    public String getFunctionName(){
        return "Irradiator";
    }
    @Override
    public Supplier<NCPFElement> getRecipeElement(){
        return IrradiatorRecipe::new;
    }
}
