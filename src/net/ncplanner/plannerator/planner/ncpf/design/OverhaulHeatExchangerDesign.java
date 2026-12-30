package net.ncplanner.plannerator.planner.ncpf.design;
import java.util.Set;
import java.util.function.Supplier;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.OverhaulHeatExchanger;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.design.NCPFOverhaulHeatExchangerDesign;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.ncpf.module.NCPFMultipartModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulHeatExchangerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.HeatExchangerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.InletModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulHeatExchangerDesign extends MultiblockDesign<NCPFOverhaulHeatExchangerDesign, OverhaulHeatExchanger>{
    public BlockElement[][][] design;
    public HeatExchangerRecipe[][][] recipes;
    public int[][][][] multipart;
    public OverhaulHeatExchangerDesign(NCPFFile file){
        super(file);
        definition = new NCPFOverhaulHeatExchangerDesign(file);
    }
    public OverhaulHeatExchangerDesign(NCPFFile file, int x, int y, int z){
        this(file);
        design = new BlockElement[x+2][y+2][z+2];
        recipes = new HeatExchangerRecipe[x+2][y+2][z+2];
        multipart = new int[x+2][y+2][z+2][];
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        int w = definition.design.length;
        int h = definition.design[0].length;
        int d = definition.design[0][0].length;
        match3DArray(definition.design, design = new BlockElement[w][h][d], file.getConfiguration(OverhaulHeatExchangerConfiguration::new).blocks);
        match3DArrayConditional(definition.blockRecipes, recipes = new HeatExchangerRecipe[w][h][d], design, (BlockElement b) -> matchElement(b).recipes, (BlockElement b) -> matchModule(b, InletModule::new));
        multipart = new int[w][h][d][];
        if(definition.multipart!=null){
            for(int x = 0; x<w; x++){
                for(int y = 0; y<h; y++){
                    for(int z = 0; z<d; z++){
                        if(definition.multipart[x][y][z]!=null){
                            multipart[x][y][z] = definition.multipart[x][y][z].clone();
                        }
                    }
                }
            }
        }
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        definition.design = design;
        definition.blockRecipes = combine3DArraysInto(definition.blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length], recipes);
        definition.multipart = multipart;
        super.convertToObject(ncpf);
    }
    public BlockElement matchElement(BlockElement block){
        OverhaulHeatExchangerConfiguration config = file.getConfiguration(OverhaulHeatExchangerConfiguration::new);
        if(config.settings==null)block = config.convertElement(block, Core.project.getConfiguration(OverhaulHeatExchangerConfiguration::new));
        return block;
    }
    public boolean matchModule(BlockElement block, Supplier<NCPFModule> module){
        block = matchElement(block);
        return block.hasModule(module);
    }
    @Override
    public OverhaulHeatExchanger convertToMultiblock(){
        OverhaulHeatExchanger hx = new OverhaulHeatExchanger(file.conglomeration, design.length-2, design[0].length-2, design[0][0].length-2);
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]==null)continue;
                    Block block = new Block(file.conglomeration, new BlockPos(x, y, z), design[x][y][z]);
                    block.recipe = recipes[x][y][z];
                    if(multipart!=null&&multipart[x][y][z]!=null&&block.hasMultipart()){
                        block.setMultipartSelections(multipart[x][y][z]);
                    }
                    hx.setBlock(new BlockPos(x, y, z), block);
                }
            }
        }
        return hx;
    }
    @Override
    public void convertElements(){
        OverhaulHeatExchangerConfiguration config = file.getConfiguration(OverhaulHeatExchangerConfiguration::new);
        NCPFMultipartModule[][][] oldDefs = new NCPFMultipartModule[design.length][design[0].length][design[0][0].length];
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]!=null)oldDefs[x][y][z] = design[x][y][z].getModule(NCPFMultipartModule::new);
                }
            }
        }
        convertElements(design, config);
        convertRecipes(design, recipes, (b) -> b.recipes, config);
        if(multipart!=null){
            for(int x = 0; x<design.length; x++){
                for(int y = 0; y<design[x].length; y++){
                    for(int z = 0; z<design[x][y].length; z++){
                        if(design[x][y][z]==null||multipart[x][y][z]==null)continue;
                        NCPFMultipartModule oldDef = oldDefs[x][y][z];
                        NCPFMultipartModule newDef = design[x][y][z].getModule(NCPFMultipartModule::new);
                        if(oldDef!=null&&newDef!=null&&oldDef!=newDef){
                            multipart[x][y][z] = oldDef.remap(multipart[x][y][z], newDef);
                        }
                    }
                }
            }
        }
    }
    @Override
    public Set<NCPFElementDefinition> getElements(){
        Set<NCPFElementDefinition> elems = super.getElements();
        getElements(design, elems);
        getElements(recipes, elems);
        return elems;
    }
}
