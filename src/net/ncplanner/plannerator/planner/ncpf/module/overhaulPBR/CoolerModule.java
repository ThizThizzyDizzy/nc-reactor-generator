package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import java.util.function.Supplier;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.CoolerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.BlockRulesModule;
import net.ncplanner.plannerator.planner.ncpf.module.RecipesBlockModule;
@RegisterWith(module = OverhaulModule.class)
public class CoolerModule extends BlockRulesModule implements RecipesBlockModule{
    public CoolerModule(){
        super("nuclearcraft:overhaul_pbr:cooler");
    }
    @Override
    public String getFunctionName(){
        return "Cooler";
    }
    @Override
    public Supplier<NCPFElement> getRecipeElement(){
        return CoolerRecipe::new;
    }
}
