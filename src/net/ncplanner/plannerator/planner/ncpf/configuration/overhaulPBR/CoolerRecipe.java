package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR;
import java.util.function.Supplier;
import net.ncplanner.plannerator.multiblock.configuration.IBlockRecipe;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.ncpf.configuration.LegacyRecipeElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.CoolerStatsModule;
public class CoolerRecipe extends LegacyRecipeElement implements IBlockRecipe{
    public CoolerStatsModule stats = new CoolerStatsModule();
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        stats = getModule(CoolerStatsModule::new);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        setModules(stats);
        super.convertToObject(ncpf);
    }
    @Override
    public String getTitle(){
        return "Cooler Recipe";
    }
    @Override
    public Supplier<NCPFModule>[] getPreferredModules(){
        return new Supplier[]{CoolerStatsModule::new};
    }
}
