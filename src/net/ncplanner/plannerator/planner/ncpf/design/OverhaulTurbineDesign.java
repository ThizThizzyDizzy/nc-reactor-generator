package net.ncplanner.plannerator.planner.ncpf.design;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.Block;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.design.NCPFOverhaulTurbineDesign;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.Design;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulTurbineConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulTurbine.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulTurbine.TurbineRecipe;
@RegisterWith(module = OverhaulModule.class)
@Deprecated
public class OverhaulTurbineDesign extends MultiblockDesign<NCPFOverhaulTurbineDesign, OverhaulTurbine>{
    public TurbineRecipe recipe;
    public final ArrayList<MultiblockDesign> inputs = new ArrayList<>();
    public void resolveInputs(List<Design> designs){
        inputs.clear();
        for(int index : definition.inputIndices){
            if(index<0||index>=designs.size()||!(designs.get(index) instanceof MultiblockDesign))
                throw new IllegalArgumentException("Invalid turbine input design index: "+index);
            inputs.add((MultiblockDesign)designs.get(index));
        }
    }
    public BlockElement[][][] design;
    public int[][][][] multipart;
    public OverhaulTurbineDesign(NCPFFile file){
        super(file);
        definition = new NCPFOverhaulTurbineDesign(file);
    }
    public OverhaulTurbineDesign(NCPFFile file, int x, int y, int z){
        this(file);
        design = new BlockElement[x+2][y+2][z+2];
        multipart = new int[x+2][y+2][z+2][];
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        recipe = definition.recipe==null?null:definition.recipe.copyTo(TurbineRecipe::new);
        match3DArray(definition.design, design = new BlockElement[definition.design.length][definition.design[0].length][definition.design[0][0].length], file.getConfiguration(OverhaulTurbineConfiguration::new).blocks);
        multipart = cloneMultipart(definition.multipart, design.length, design[0].length, design[0][0].length);
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        definition.recipe = recipe;
        definition.design = design;
        definition.multipart = multipart;
        super.convertToObject(ncpf);
    }
    @Override
    public OverhaulTurbine convertToMultiblock(){
        OverhaulTurbine turbine = new OverhaulTurbine(file.conglomeration, design.length-2, design[0][0].length-2, recipe);
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]==null)continue;
                    Block block = new Block(file.conglomeration, new BlockPos(x, y, z), design[x][y][z]);
                    applyMultipart(block, multipart, x, y, z);
                    turbine.setBlock(new BlockPos(x, y, z), block);
                }
            }
        }
        return turbine;
    }
    @Override
    public void convertElements(){
        OverhaulTurbineConfiguration config = file.getConfiguration(OverhaulTurbineConfiguration::new);
        net.ncplanner.plannerator.ncpf.module.NCPFMultipartModule[][][] oldDefs = snapshotMultipartDefs(design);
        convertElements(design, config);
        recipe = convertElement(recipe, config);
        remapMultipart(multipart, oldDefs, design);
    }
    @Override
    public Set<NCPFElementDefinition> getElements(){
        Set<NCPFElementDefinition> elems = super.getElements();
        if(recipe!=null)elems.add(recipe.definition);
        getElements(design, elems);
        return elems;
    }
}
