package net.ncplanner.plannerator.planner.ncpf.design;
import java.util.Set;
import java.util.Objects;
import java.util.function.Supplier;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.overhaul.electrolyzer.Block;
import net.ncplanner.plannerator.multiblock.overhaul.electrolyzer.OverhaulElectrolyzer;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.design.NCPFOverhaulElectrolyzerDesign;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.Electrolyte;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.ElectrolyzerRecipe;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulElectrolyzerDesign extends MultiblockDesign<NCPFOverhaulElectrolyzerDesign, OverhaulElectrolyzer>{
    public ElectrolyzerRecipe recipe;
    public Electrolyte electrolyte;
    public BlockElement[][][] design;
    public OverhaulElectrolyzerDesign(NCPFFile file){
        super(file);
        definition = new NCPFOverhaulElectrolyzerDesign(file);
    }
    public OverhaulElectrolyzerDesign(NCPFFile file, int x, int y, int z){
        this(file);
        design = new BlockElement[x+2][y+2][z+2];
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        electrolyte = definition.electrolyte==null?null:definition.electrolyte.copyTo(Electrolyte::new);
        recipe = definition.recipe==null?null:definition.recipe.copyTo(ElectrolyzerRecipe::new);
        match3DArray(definition.design, design = new BlockElement[definition.design.length][definition.design[0].length][definition.design[0][0].length], file.getConfiguration(OverhaulElectrolyzerConfiguration::new).blocks);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        definition.recipe = recipe;
        definition.electrolyte = electrolyte;
        definition.design = design;
        super.convertToObject(ncpf);
    }
    public BlockElement matchElement(BlockElement block){
        OverhaulElectrolyzerConfiguration config = file.getConfiguration(OverhaulElectrolyzerConfiguration::new);
        if(config.settings==null)block = config.convertElement(block, Core.project.getConfiguration(OverhaulElectrolyzerConfiguration::new));
        return block;
    }
    public boolean matchModule(BlockElement block, Supplier<NCPFModule> module){
        return matchElement(block).hasModule(module);
    }
    @Override
    public OverhaulElectrolyzer convertToMultiblock(){
        OverhaulElectrolyzer electrolyzer = new OverhaulElectrolyzer(file.conglomeration, design.length-2, design[0].length-2, design[0][0].length-2, recipe);
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]==null)continue;
                    Block block = new Block(file.conglomeration, new BlockPos(x, y, z), design[x][y][z]);
                    electrolyzer.setBlock(new BlockPos(x, y, z), block);
                }
            }
        }
        electrolyzer.electrolyte = electrolyte;
        return electrolyzer;
    }
    @Override
    public void convertElements(){
        OverhaulElectrolyzerConfiguration config = file.getConfiguration(OverhaulElectrolyzerConfiguration::new);
        convertElements(design, config);
        recipe = convertElement(recipe, config);
        if(electrolyte!=null){
            Electrolyte match = null;
            for(Electrolyte candidate : config.electrolytes){
                if(candidate.definition.matches(electrolyte.definition)
                        &&Objects.equals(candidate.stats.group, electrolyte.stats.group)){
                    match = candidate;
                    break;
                }
            }
            if(match==null)throw new IllegalArgumentException("Failed to match electrolyte "+electrolyte.definition+" in group "+electrolyte.stats.group+"!");
            electrolyte = match;
        }
    }
    @Override
    public Set<NCPFElementDefinition> getElements(){
        Set<NCPFElementDefinition> elems = super.getElements();
        if(recipe!=null)elems.add(recipe.definition);
        if(electrolyte!=null)elems.add(electrolyte.definition);
        getElements(design, elems);
        return elems;
    }
}
