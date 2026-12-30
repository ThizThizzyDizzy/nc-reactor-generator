package net.ncplanner.plannerator.ncpf.design;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulHeatExchangerConfiguration;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = OverhaulModule.class)
public class NCPFOverhaulHeatExchangerDesign extends NCPFCuboidalMultiblockDesign{
    public NCPFElement[][][] blockRecipes;
    public NCPFOverhaulHeatExchangerDesign(){
        super("nuclearcraft:overhaul_heat_exchanger");
    }
    public NCPFOverhaulHeatExchangerDesign(NCPFFile file){
        this();
        this.file = file;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length];
        multipart = new int[design.length][design[0].length][design[0][0].length][];
        NCPFOverhaulHeatExchangerConfiguration config = getConfiguration();
        ncpf.getDefined3DArray("design", design, config.blocks);
        ncpf.getRecipe3DArray("block_recipes", blockRecipes, design);
        ncpf.getMultipart4DArray("multipart", multipart, design);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        super.convertToObject(ncpf);
        NCPFOverhaulHeatExchangerConfiguration config = getConfiguration();
        ncpf.setDefined3DArray("design", design, config.blocks);
        ncpf.setRecipe3DArray("block_recipes", blockRecipes, design);
        ncpf.setMultipart4DArray("multipart", multipart, design);
    }
}
