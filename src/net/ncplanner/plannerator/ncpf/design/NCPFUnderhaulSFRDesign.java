package net.ncplanner.plannerator.ncpf.design;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.configuration.NCPFUnderhaulSFRConfiguration;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.UnderhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@Deprecated
@RegisterWith(module = UnderhaulModule.class)
public class NCPFUnderhaulSFRDesign extends NCPFCuboidalMultiblockDesign{
    public NCPFElement fuel;
    public NCPFElement[][][] blockRecipes;
    public NCPFUnderhaulSFRDesign(){
        super("nuclearcraft:underhaul_sfr");
    }
    public NCPFUnderhaulSFRDesign(NCPFFile file){
        this();
        this.file = file;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length];
        NCPFUnderhaulSFRConfiguration config = getConfiguration();
        ncpf.getDefined3DArray("design", design, config.blocks);
        multipart = new int[design.length][design[0].length][design[0][0].length][];
        ncpf.getMultipart4DArray("multipart", multipart, design);
        ncpf.getRecipe3DArray("block_recipes", blockRecipes, design);
        fuel = ncpf.getIndex("fuel", config.fuels);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        NCPFUnderhaulSFRConfiguration config = getConfiguration();
        ncpf.setDefined3DArray("design", design, config.blocks);
        ncpf.setMultipart4DArray("multipart", multipart, design);
        ncpf.setRecipe3DArray("block_recipes", blockRecipes, design);
        ncpf.setIndex("fuel", fuel, config.fuels);
        super.convertToObject(ncpf);
    }
}
