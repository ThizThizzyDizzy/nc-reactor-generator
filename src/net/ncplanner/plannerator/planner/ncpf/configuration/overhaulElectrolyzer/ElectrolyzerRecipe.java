package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer;
import java.util.function.Supplier;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.ncpf.configuration.LegacyRecipeElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.MultiblockRecipeElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.RecipeStatsModule;
public class ElectrolyzerRecipe extends LegacyRecipeElement implements MultiblockRecipeElement{
    public RecipeStatsModule stats = new RecipeStatsModule();
    public long getFluidInputAmount(){
        long amount = 0;
        for(NCPFElementStack stack : getRecipeDefinition().inputs){
            if(stack.amount<=0||!(stack.definition instanceof NCPFLegacyFluidElement
                    ||stack.definition instanceof NCPFFluidElement))continue;
            String name = stack.definition.getName();
            if(name!=null&&!name.isEmpty())amount += stack.amount;
        }
        return amount;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        stats = getModule(RecipeStatsModule::new);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        setModules(stats);
        super.convertToObject(ncpf);
    }
    @Override
    public String getTitle(){
        return "Recipe";
    }
    @Override
    public Supplier<NCPFModule>[] getPreferredModules(){
        return new Supplier[]{RecipeStatsModule::new};
    }
}