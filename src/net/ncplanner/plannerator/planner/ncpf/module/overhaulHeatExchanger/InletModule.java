package net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger;
import java.util.function.Supplier;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.HeatExchangerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.RecipesBlockModule;
@RegisterWith(module = OverhaulModule.class)
public class InletModule extends BlockFunctionModule implements RecipesBlockModule{
    public InletModule(){
        super("nuclearcraft:overhaul_heat_exchanger:inlet");
    }
    @Override
    public String getFunctionName(){
        return "Inlet";
    }
    @Override
    public Supplier<NCPFElement> getRecipeElement(){
        return HeatExchangerRecipe::new;
    }
}
