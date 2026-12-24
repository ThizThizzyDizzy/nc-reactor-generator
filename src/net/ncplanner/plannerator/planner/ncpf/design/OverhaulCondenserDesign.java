package net.ncplanner.plannerator.planner.ncpf.design;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Supplier;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.Block;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.design.NCPFOverhaulCondenserDesign;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulCondenserConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.DissipationFluid;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.InletModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulCondenserDesign extends MultiblockDesign<NCPFOverhaulCondenserDesign, OverhaulCondenser>{
    public DissipationFluid dissipationFluid;
    public BlockElement[][][] design;
    public CondenserRecipe[][][] recipes;
    public byte[][][][] tubeSettings;
    public OverhaulCondenserDesign(NCPFFile file){
        super(file);
        definition = new NCPFOverhaulCondenserDesign(file);
    }
    public OverhaulCondenserDesign(NCPFFile file, int x, int y, int z){
        this(file);
        design = new BlockElement[x+2][y+2][z+2];
        recipes = new CondenserRecipe[x+2][y+2][z+2];
        tubeSettings = new byte[x+2][y+2][z+2][];
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        dissipationFluid = definition.dissipationFluid==null?null:definition.dissipationFluid.copyTo(DissipationFluid::new);
        int w = definition.design.length;
        int h = definition.design[0].length;
        int d = definition.design[0][0].length;
        match3DArray(definition.design, design = new BlockElement[w][h][d], file.getConfiguration(OverhaulCondenserConfiguration::new).blocks);
        match3DArrayConditional(definition.blockRecipes, recipes = new CondenserRecipe[w][h][d], design, (BlockElement inlet) -> matchElement(inlet).recipes, (BlockElement inlet) -> matchModule(inlet, InletModule::new));
        tubeSettings = new byte[w][h][d][];
        if(definition.tubeSettings!=null){
            for(int x = 0; x<w; x++){
                for(int y = 0; y<h; y++){
                    for(int z = 0; z<d; z++){
                        if(definition.tubeSettings[x][y][z]!=null){
                            tubeSettings[x][y][z] = Arrays.copyOf(definition.tubeSettings[x][y][z], 6);
                        }
                    }
                }
            }
        }
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        definition.dissipationFluid = dissipationFluid;
        definition.design = design;
        definition.blockRecipes = combine3DArraysInto(definition.blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length], recipes);
        definition.tubeSettings = tubeSettings;
        super.convertToObject(ncpf);
    }
    public BlockElement matchElement(BlockElement block){
        OverhaulCondenserConfiguration config = file.getConfiguration(OverhaulCondenserConfiguration::new);
        if(config.settings==null)block = config.convertElement(block, Core.project.getConfiguration(OverhaulCondenserConfiguration::new));
        return block;
    }
    public boolean matchModule(BlockElement block, Supplier<NCPFModule> module){
        return matchElement(block).hasModule(module);
    }
    @Override
    public OverhaulCondenser convertToMultiblock(){
        OverhaulCondenser condenser = new OverhaulCondenser(file.conglomeration, design.length-2, design[0].length-2, design[0][0].length-2, dissipationFluid);
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]==null)continue;
                    Block block = new Block(file.conglomeration, new BlockPos(x, y, z), design[x][y][z]);
                    block.recipe = recipes[x][y][z];
                    if(tubeSettings!=null&&tubeSettings[x][y][z]!=null){
                        block.tubeSettings = Arrays.copyOf(tubeSettings[x][y][z], 6);
                    }
                    condenser.setBlockExact(new BlockPos(x, y, z), block);
                }
            }
        }
        return condenser;
    }
    @Override
    public void convertElements(){
        OverhaulCondenserConfiguration config = file.getConfiguration(OverhaulCondenserConfiguration::new);
        convertElements(design, config);
        convertRecipes(design, recipes, (b) -> b.recipes, config);
        dissipationFluid = convertElement(dissipationFluid, config);
    }
    @Override
    public Set<NCPFElementDefinition> getElements(){
        Set<NCPFElementDefinition> elems = super.getElements();
        if(dissipationFluid!=null)elems.add(dissipationFluid.definition);
        getElements(design, elems);
        getElements(recipes, elems);
        return elems;
    }
}
