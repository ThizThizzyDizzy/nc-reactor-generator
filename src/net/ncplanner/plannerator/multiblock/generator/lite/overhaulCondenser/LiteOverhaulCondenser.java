package net.ncplanner.plannerator.multiblock.generator.lite.overhaulCondenser;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.generator.lite.LiteMultiblock;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.Variable;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.VariableFloat;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.VariableInt;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.Block;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.planner.MathUtil;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulCondenserConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.DissipationFluid;
public class LiteOverhaulCondenser extends LiteMultiblock<OverhaulCondenser>{
    private static final int[] DX = {0, 0, 0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0, 0, 0};
    private static final int[] DZ = {0, 0, -1, 1, 0, 0};
    public final CompiledOverhaulCondenserConfiguration configuration;
    public final int[] dims;
    public final int[][][] blocks;
    public final int[][][] blockRecipes;
    public final byte[][][][] tubeSettings;
    public int dissipationFluid = -1;
    public int numControllers, missingCasings, totalTubes, usefulTubes, networkCount;
    public double totalCoolingRate, totalInputRate, totalOutputRate;
    public boolean structureValid;
    public final List<String> errors = new ArrayList<>();
    private final int[] blockCount;
    public LiteOverhaulCondenser(CompiledOverhaulCondenserConfiguration configuration){
        this.configuration = configuration;
        dims = new int[]{configuration.minSize, configuration.minSize, configuration.minSize};
        int size = configuration.maxSize+2;
        blocks = new int[size][size][size];
        blockRecipes = new int[size][size][size];
        tubeSettings = new byte[size][size][size][6];
        blockCount = new int[configuration.blockDefinition.length];
        for(int[][] plane : blocks)for(int[] row : plane)Arrays.fill(row, -1);
        for(int[][] plane : blockRecipes)for(int[] row : plane)Arrays.fill(row, -1);
    }
    private static int find(NCPFElementDefinition[] definitions, NCPFElementDefinition definition){
        if(definition!=null)for(int i = 0; i<definitions.length; i++)if(definitions[i].matches(definition))return i;
        return -1;
    }
    @Override
    public void importAndConvert(OverhaulCondenser condenser){
        dims[0] = condenser.getInternalWidth();
        dims[1] = condenser.getInternalHeight();
        dims[2] = condenser.getInternalDepth();
        dissipationFluid = condenser.dissipationFluid==null?-1:find(configuration.fluidDefinition, condenser.dissipationFluid.definition);
        OverhaulCondenser source = condenser.doCopy();
        source.buildDefaultCasing();
        // Ensure at least one inlet and one outlet on the casing so generated tubes can connect
        ensureInletOutlet(source);
        source.forEachPosition(pos -> {
            Block b = source.getBlock(pos);
            int idx = find(configuration.blockDefinition, b==null?null:b.template.definition);
            blocks[pos.x][pos.y][pos.z] = idx;
            blockRecipes[pos.x][pos.y][pos.z] = -1;
            Arrays.fill(tubeSettings[pos.x][pos.y][pos.z], (byte)0);
            if(b!=null&&idx>=0){
                if(b.isTube()){
                    System.arraycopy(b.tubeSettings, 0, tubeSettings[pos.x][pos.y][pos.z], 0, 6);
                }
                if(b.isInlet()&&b.recipe!=null){
                    for(int r = 0; r<configuration.blockRecipeDefinition[idx].length; r++){
                        if(configuration.blockRecipeDefinition[idx][r].matches(b.recipe.definition)){
                            blockRecipes[pos.x][pos.y][pos.z] = r;
                            break;
                        }
                    }
                }
            }
        });
    }
    private void ensureInletOutlet(OverhaulCondenser source){
        boolean hasInlet = false, hasOutlet = false;
        BlockElement inletTemplate = null, outletTemplate = null;
        for(BlockElement be : source.getSpecificConfiguration().blocks){
            if(be.inlet!=null&&inletTemplate==null)inletTemplate = be;
            if(be.outlet!=null&&outletTemplate==null)outletTemplate = be;
        }
        for(int x = 0; x<=dims[0]+1; x++)for(int y = 0; y<=dims[1]+1; y++)for(int z = 0; z<=dims[2]+1; z++){
            Block b = source.getBlock(new BlockPos(x, y, z));
            if(b!=null&&b.isInlet())hasInlet = true;
            if(b!=null&&b.isOutlet())hasOutlet = true;
        }
        if(!hasInlet&&inletTemplate!=null){
            BlockPos p = new BlockPos(0, 1, 1);
            Block in = new Block(source.getConfiguration(), p, inletTemplate);
            if(!inletTemplate.recipes.isEmpty())in.recipe = inletTemplate.recipes.get(0);
            source.setBlockExact(p, in);
        }
        if(!hasOutlet&&outletTemplate!=null){
            BlockPos p = new BlockPos(dims[0]+1, 1, 1);
            source.setBlockExact(p, new Block(source.getConfiguration(), p, outletTemplate));
        }
    }
    public void autoConnectTubes(){
        int w = dims[0]+2, h = dims[1]+2, d = dims[2]+2;
        for(int x = 1; x<=dims[0]; x++)for(int y = 1; y<=dims[1]; y++)for(int z = 1; z<=dims[2]; z++){
            int b = blocks[x][y][z];
            Arrays.fill(tubeSettings[x][y][z], (byte)0);
            if(b<0||!configuration.blockTube[b])continue;
            for(int dir = 0; dir<6; dir++){
                int nx = x+DX[dir], ny = y+DY[dir], nz = z+DZ[dir];
                if(nx<0||ny<0||nz<0||nx>=w||ny>=h||nz>=d)continue;
                int nb = blocks[nx][ny][nz];
                if(nb>=0&&(configuration.blockTube[nb]||configuration.blockInlet[nb]||configuration.blockOutlet[nb])){
                    tubeSettings[x][y][z][dir] = 1;
                }
            }
        }
    }
    private void error(String message){
        structureValid = false;
        if(!errors.contains(message))errors.add(message);
    }
    @Override
    public void calculate(){
        numControllers = missingCasings = totalTubes = usefulTubes = networkCount = 0;
        totalCoolingRate = totalInputRate = totalOutputRate = 0;
        structureValid = true;
        errors.clear();
        Arrays.fill(blockCount, 0);
        int w = dims[0]+2, h = dims[1]+2, d = dims[2]+2;
        CompiledOverhaulCondenserConfiguration c = configuration;
        for(int x = 0; x<w; x++)for(int y = 0; y<h; y++)for(int z = 0; z<d; z++){
            int b = blocks[x][y][z];
            if(b>=0)blockCount[b]++;
            int boundaries = (x==0||x==w-1?1:0)+(y==0||y==h-1?1:0)+(z==0||z==d-1?1:0);
            if(boundaries>0){
                if(b<0){missingCasings++;continue;}
                boolean valid = c.blockCasing[b]&&(boundaries==1||c.blockEdge[b]);
                if(c.blockController[b])numControllers++;
                if(!valid)error("Invalid casing block placement.");
            }else if(b>=0){
                if(!c.blockTube[b])error("Invalid interior block.");
                else totalTubes++;
            }
        }
        if(numControllers!=1)error(numControllers==0?"No controller!":"Too many controllers!");
        if(missingCasings>0)error("Casing incomplete!");
        if(dissipationFluid<0||!c.fluidHasStats[dissipationFluid])error("No dissipation fluid selected!");
        int shellTemp = (dissipationFluid>=0&&c.fluidHasStats[dissipationFluid])?c.fluidTemperature[dissipationFluid]:300;
        boolean[][][] visited = new boolean[w][h][d];
        for(int x = 1; x<=dims[0]; x++)for(int y = 1; y<=dims[1]; y++)for(int z = 1; z<=dims[2]; z++){
            int b = blocks[x][y][z];
            if(b<0||!c.blockTube[b]||visited[x][y][z])continue;
            networkCount++;
            List<int[]> netTubes = new ArrayList<>();
            List<int[]> netInlets = new ArrayList<>();
            List<int[]> netOutlets = new ArrayList<>();
            Queue<int[]> q = new ArrayDeque<>();
            visited[x][y][z] = true;
            q.add(new int[]{x, y, z});
            while(!q.isEmpty()){
                int[] cur = q.poll();
                netTubes.add(cur);
                for(int dir = 0; dir<6; dir++){
                    if((tubeSettings[cur[0]][cur[1]][cur[2]][dir]&1)==0)continue;
                    int nx = cur[0]+DX[dir], ny = cur[1]+DY[dir], nz = cur[2]+DZ[dir];
                    if(nx<0||ny<0||nz<0||nx>=w||ny>=h||nz>=d){error("Dangling tube!");continue;}
                    int nb = blocks[nx][ny][nz];
                    if(nb<0){error("Dangling tube!");continue;}
                    if(c.blockInlet[nb])netInlets.add(new int[]{nx, ny, nz, nb});
                    else if(c.blockOutlet[nb])netOutlets.add(new int[]{nx, ny, nz, nb});
                    else if(c.blockTube[nb]&&(tubeSettings[nx][ny][nz][dir^1]&1)!=0){
                        if(!visited[nx][ny][nz]){
                            visited[nx][ny][nz] = true;
                            q.add(new int[]{nx, ny, nz});
                        }
                    }else error("Dangling tube!");
                }
            }
            if(netInlets.isEmpty()||netOutlets.isEmpty()){
                error("Tube network missing inlet or outlet!");
                continue;
            }
            // Fast useful-tube check: any tube connected to both an inlet and an outlet in this component
            double k = 0;
            for(int[] t : netTubes){
                usefulTubes++;
                k += c.blockHeatTransferCoeff[blocks[t[0]][t[1]][t[2]]];
            }
            int[] firstInlet = netInlets.get(0);
            int inletBlk = firstInlet[3];
            int recIdx = blockRecipes[firstInlet[0]][firstInlet[1]][firstInlet[2]];
            if(recIdx<0&&c.blockRecipeDefinition[inletBlk].length>0)recIdx = 0;
            if(recIdx>=0&&recIdx<c.blockRecipeDefinition[inletBlk].length){
                int inTemp = c.blockRecipeInputTemp[inletBlk][recIdx];
                int outTemp = c.blockRecipeOutputTemp[inletBlk][recIdx];
                if(outTemp>=shellTemp){
                    double a = inTemp-shellTemp;
                    double bTemp = outTemp-shellTemp;
                    double deltaT = (c.lmtd&&a!=bTemp&&a!=0&&bTemp!=0)
                            ?(Math.abs(a)-Math.abs(bTemp))/Math.log(Math.abs(a)/Math.abs(bTemp))
                            :Math.abs((a+bTemp)/2.0);
                    double rate = deltaT*k;
                    totalCoolingRate += rate;
                    double req = c.blockRecipeCoolingRequired[inletBlk][recIdx];
                    if(req>0){
                        double batches = rate/req;
                        totalInputRate += batches*c.blockRecipeInputAmount[inletBlk][recIdx];
                        totalOutputRate += batches*c.blockRecipeOutputAmount[inletBlk][recIdx];
                    }
                }
            }
        }
    }
    @Override
    public String getTooltip(){
        return (errors.isEmpty()?"":String.join("\n", errors)+"\n")
                +"Tube Networks: "+networkCount
                +"\nUseful Tubes: "+usefulTubes+"/"+totalTubes
                +"\nTotal Cooling Rate: "+MathUtil.round(totalCoolingRate, 2)+" H/t"
                +"\nTotal Input Rate: "+MathUtil.round(totalInputRate, 2)+" mB/t"
                +"\nTotal Output Rate: "+MathUtil.round(totalOutputRate, 2)+" mB/t";
    }
    private VariableInt integer(String name, IntSupplier value){
        return new VariableInt(name){public int getValue(){return value.getAsInt();}};
    }
    private VariableFloat decimal(String name, DoubleSupplier value){
        return new VariableFloat(name){public float getValue(){return (float)value.getAsDouble();}};
    }
    @Override
    public Variable[] genVariables(){
        ArrayList<Variable> vars = new ArrayList<>();
        vars.add(integer("Valid", () -> errors.isEmpty()?1:0));
        vars.add(integer("Error Count", () -> errors.size()));
        vars.add(integer("Total Tubes", () -> totalTubes));
        vars.add(integer("Useful Tubes", () -> usefulTubes));
        vars.add(decimal("Total Cooling Rate", () -> totalCoolingRate));
        vars.add(decimal("Total Input Rate", () -> totalInputRate));
        vars.add(decimal("Total Output Rate", () -> totalOutputRate));
        for(int i = 0; i<blockCount.length; i++){
            final int index = i;
            vars.add(integer("Block Count: "+configuration.blockDefinition[i], () -> blockCount[index]));
        }
        return vars.toArray(new Variable[vars.size()]);
    }
    @Override
    public LiteOverhaulCondenser copy(){
        LiteOverhaulCondenser copy = new LiteOverhaulCondenser(configuration);
        copy.copyFrom(this);
        return copy;
    }
    @Override
    public void copyFrom(LiteMultiblock<OverhaulCondenser> other){
        LiteOverhaulCondenser c = (LiteOverhaulCondenser)other;
        dissipationFluid = c.dissipationFluid;
        System.arraycopy(c.dims, 0, dims, 0, 3);
        for(int x = 0; x<dims[0]+2; x++)for(int y = 0; y<dims[1]+2; y++){
            System.arraycopy(c.blocks[x][y], 0, blocks[x][y], 0, dims[2]+2);
            System.arraycopy(c.blockRecipes[x][y], 0, blockRecipes[x][y], 0, dims[2]+2);
            for(int z = 0; z<dims[2]+2; z++){
                System.arraycopy(c.tubeSettings[x][y][z], 0, tubeSettings[x][y][z], 0, 6);
            }
        }
    }
    @Override
    public void copyVarsFrom(LiteMultiblock<OverhaulCondenser> other){
        LiteOverhaulCondenser c = (LiteOverhaulCondenser)other;
        numControllers = c.numControllers;
        missingCasings = c.missingCasings;
        totalTubes = c.totalTubes;
        usefulTubes = c.usefulTubes;
        networkCount = c.networkCount;
        totalCoolingRate = c.totalCoolingRate;
        totalInputRate = c.totalInputRate;
        totalOutputRate = c.totalOutputRate;
        structureValid = c.structureValid;
        errors.clear();
        errors.addAll(c.errors);
        System.arraycopy(c.blockCount, 0, blockCount, 0, blockCount.length);
    }
    @Override
    public OverhaulCondenser export(NCPFConfigurationContainer container){
        OverhaulCondenserConfiguration config = container.getConfiguration(OverhaulCondenserConfiguration::new);
        DissipationFluid fluid = null;
        if(dissipationFluid>=0){
            for(DissipationFluid f : config.dissipationFluids){
                if(f.definition.matches(configuration.fluidDefinition[dissipationFluid])){
                    fluid = f;
                    break;
                }
            }
        }
        BlockElement[] templates = new BlockElement[configuration.blockDefinition.length];
        for(int i = 0; i<templates.length; i++){
            for(BlockElement b : config.blocks){
                if(b.definition.matches(configuration.blockDefinition[i])){
                    templates[i] = b;
                    break;
                }
            }
        }
        OverhaulCondenser condenser = new OverhaulCondenser(container, dims[0], dims[1], dims[2], fluid);
        condenser.forEachPosition(pos -> {
            int b = blocks[pos.x][pos.y][pos.z];
            if(b>=0&&templates[b]!=null){
                Block blk = new Block(container, pos, templates[b]);
                if(blk.isTube()){
                    System.arraycopy(tubeSettings[pos.x][pos.y][pos.z], 0, blk.tubeSettings, 0, 6);
                }
                int rIdx = blockRecipes[pos.x][pos.y][pos.z];
                if(blk.isInlet()&&rIdx>=0&&rIdx<templates[b].recipes.size()){
                    blk.recipe = templates[b].recipes.get(rIdx);
                }
                condenser.setBlockExact(pos, blk);
            }
        });
        condenser.buildDefaultCasing();
        return condenser;
    }
    @Override
    public int getDimension(int id){return dims[id]+2;}
    @Override
    public Image getBlockTexture(int x, int y, int z){
        int b = blocks[x][y][z];
        return b<0?null:configuration.blockTexture[b];
    }
    @Override
    public float getCubeBounds(int x, int y, int z, int index){return index<3?0:1;}
    @Override
    public void clear(){
        for(int x = 1; x<=dims[0]; x++)for(int y = 1; y<=dims[1]; y++)for(int z = 1; z<=dims[2]; z++){
            blocks[x][y][z] = -1;
            Arrays.fill(tubeSettings[x][y][z], (byte)0);
        }
        calculate();
    }
}
