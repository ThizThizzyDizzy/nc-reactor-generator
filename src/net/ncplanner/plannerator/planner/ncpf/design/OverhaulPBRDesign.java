package net.ncplanner.plannerator.planner.ncpf.design;
import java.util.Set;
import java.util.function.Supplier;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.design.NCPFOverhaulPBRDesign;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulPBRConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.CoolerRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.Fuel;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.IrradiatorRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.CoolerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.FuelChamberModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.IrradiatorModule;
@RegisterWith(module = OverhaulModule.class)
@Deprecated
public class OverhaulPBRDesign extends MultiblockDesign<NCPFOverhaulPBRDesign, OverhaulPBR>{
    public BlockElement[][][] design;
    public Fuel[][][] fuels;
    public IrradiatorRecipe[][][] irradiatorRecipes;
    public CoolerRecipe[][][] coolerRecipes;
    public OverhaulPBRDesign(NCPFFile file){
        super(file);
        definition = new NCPFOverhaulPBRDesign(file);
    }
    public OverhaulPBRDesign(NCPFFile file, int x, int y, int z){
        this(file);
        design = new BlockElement[x+2][y+2][z+2];
        fuels = new Fuel[x+2][y+2][z+2];
        irradiatorRecipes = new IrradiatorRecipe[x+2][y+2][z+2];
        coolerRecipes = new CoolerRecipe[x+2][y+2][z+2];
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        match3DArray(definition.design, design = new BlockElement[definition.design.length][definition.design[0].length][definition.design[0][0].length], file.getConfiguration(OverhaulPBRConfiguration::new).blocks);
        match3DArrayConditional(definition.blockRecipes, fuels = new Fuel[definition.design.length][definition.design[0].length][definition.design[0][0].length], design, (BlockElement chamber) -> matchElement(chamber).fuels, (BlockElement chamber) -> matchModule(chamber, FuelChamberModule::new));
        match3DArrayConditional(definition.blockRecipes, irradiatorRecipes = new IrradiatorRecipe[definition.design.length][definition.design[0].length][definition.design[0][0].length], design, (BlockElement irradiator) -> matchElement(irradiator).irradiatorRecipes, (BlockElement irradiator) -> matchModule(irradiator, IrradiatorModule::new));
        match3DArrayConditional(definition.blockRecipes, coolerRecipes = new CoolerRecipe[definition.design.length][definition.design[0].length][definition.design[0][0].length], design, (BlockElement cooler) -> matchElement(cooler).coolerRecipes, (BlockElement cooler) -> matchModule(cooler, CoolerModule::new));
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        definition.design = design;
        definition.blockRecipes = combine3DArraysInto(definition.blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length], fuels, irradiatorRecipes, coolerRecipes);
        super.convertToObject(ncpf);
    }
    public BlockElement matchElement(BlockElement block){
        OverhaulPBRConfiguration config = file.getConfiguration(OverhaulPBRConfiguration::new);
        if(config.settings==null)block = config.convertElement(block, Core.project.getConfiguration(OverhaulPBRConfiguration::new));
        return block;
    }
    public boolean matchModule(BlockElement block, Supplier<NCPFModule> module){
        block = matchElement(block);
        return block.hasModule(module)||block.parent!=null&&block.parent.hasModule(module);
    }
    @Override
    public OverhaulPBR convertToMultiblock(){
        OverhaulPBR pbr = new OverhaulPBR(file.conglomeration, design.length-2, design[0].length-2, design[0][0].length-2);
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]==null)continue;
                    Block block = new Block(file.conglomeration, new BlockPos(x, y, z), design[x][y][z]);
                    block.fuel = fuels[x][y][z];
                    block.irradiatorRecipe = irradiatorRecipes[x][y][z];
                    block.coolerRecipe = coolerRecipes[x][y][z];
                    pbr.setBlock(new BlockPos(x, y, z), block);
                }
            }
        }
        return pbr;
    }
    @Override
    public void convertElements(){
        OverhaulPBRConfiguration config = file.getConfiguration(OverhaulPBRConfiguration::new);
        convertElements(design, config);
        convertRecipes(design, fuels, (b) -> b.fuels, config);
        convertRecipes(design, irradiatorRecipes, (b) -> b.irradiatorRecipes, config);
        convertRecipes(design, coolerRecipes, (b) -> b.coolerRecipes, config);
    }
    @Override
    public Set<NCPFElementDefinition> getElements(){
        Set<NCPFElementDefinition> elems = super.getElements();
        getElements(design, elems);
        getElements(fuels, elems);
        getElements(irradiatorRecipes, elems);
        getElements(coolerRecipes, elems);
        return elems;
    }
}
