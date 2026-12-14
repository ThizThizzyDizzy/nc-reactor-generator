package net.ncplanner.plannerator.ncpf.design;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulMSRConfiguration;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@Deprecated
@RegisterWith(module = OverhaulModule.class)
public class NCPFOverhaulMSRDesign extends NCPFCuboidalMultiblockDesign{
    public NCPFElement coolantRecipe;
    public NCPFElement[][][] blockRecipes;
    public NCPFOverhaulMSRDesign(){
        super("nuclearcraft:overhaul_msr");
    }
    public NCPFOverhaulMSRDesign(NCPFFile file){
        this();
        this.file = file;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length];
        NCPFOverhaulMSRConfiguration config = getConfiguration();
        ncpf.getDefined3DArray("design", design, config.blocks);
        multipart = new int[design.length][design[0].length][design[0][0].length][];
        ncpf.getMultipart4DArray("multipart", multipart, design);
        ncpf.getRecipe3DArray("block_recipes", blockRecipes, design);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        super.convertToObject(ncpf);
        NCPFOverhaulMSRConfiguration config = getConfiguration();
        ncpf.setDefined3DArray("design", design, config.blocks);
        ncpf.setMultipart4DArray("multipart", multipart, design);
        ncpf.setRecipe3DArray("block_recipes", blockRecipes, design);
    }
}
