package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger;
import java.util.function.Supplier;
import net.ncplanner.plannerator.multiblock.configuration.IBlockRecipe;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.ncpf.configuration.LegacyRecipeElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.RecipeStatsModule;
public class HeatExchangerRecipe extends LegacyRecipeElement implements IBlockRecipe{
    public RecipeStatsModule stats = new RecipeStatsModule();
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        RecipeStatsModule loaded = getModule(RecipeStatsModule::new);
        if(loaded!=null)stats = loaded;
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        setModules(stats);
        super.convertToObject(ncpf);
    }
    @Override
    public String getTitle(){
        return "Heat Exchanger Recipe";
    }
    @Override
    public Supplier<NCPFModule>[] getPreferredModules(){
        return new Supplier[]{RecipeStatsModule::new};
    }
}
