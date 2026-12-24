package net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import net.ncplanner.plannerator.multiblock.generator.lite.LiteMultiblock;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.Variable;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.VariableFloat;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.VariableInt;
import net.ncplanner.plannerator.multiblock.overhaul.electrolyzer.Block;
import net.ncplanner.plannerator.multiblock.overhaul.electrolyzer.OverhaulElectrolyzer;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.planner.MathUtil;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.Electrolyte;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.ElectrolyzerRecipe;
public class LiteOverhaulElectrolyzer extends LiteMultiblock<OverhaulElectrolyzer>{
    public final CompiledOverhaulElectrolyzerConfiguration configuration;
    public final int[] dims;
    // External coordinates include the casing, whose units affect performance.
    public final int[][][] blocks;
    public boolean[][][] blockValid;
    public int recipe = -1;
    public int numControllers, missingCasings, inputPortCount, outputPortCount;
    public int regionCount, electrolyte = -1;
    public double baseSpeedMultiplier, basePowerMultiplier, speedMultiplier, efficiencyMultiplier, electrolyteEfficiency;
    public double processTime, processPower, processEnergy;
    public boolean structureValid;
    public final List<String> errors = new ArrayList<>();
    private final int[] blockCount;
    public LiteOverhaulElectrolyzer(CompiledOverhaulElectrolyzerConfiguration configuration){
        this.configuration = configuration;
        dims = new int[]{configuration.minSize, configuration.minSize, configuration.minSize};
        int size = configuration.maxSize+2;
        blocks = new int[size][size][size];
        blockCount = new int[configuration.blockDefinition.length];
        for(int[][] plane : blocks)for(int[] row : plane)Arrays.fill(row, -1);
    }
    private static int find(NCPFElementDefinition[] definitions, NCPFElementDefinition definition){
        if(definition!=null)for(int i = 0; i<definitions.length; i++)if(definitions[i].matches(definition))return i;
        return -1;
    }
    @Override
    public void importAndConvert(OverhaulElectrolyzer electrolyzer){
        dims[0] = electrolyzer.getInternalWidth();
        dims[1] = electrolyzer.getInternalHeight();
        dims[2] = electrolyzer.getInternalDepth();
        recipe = -1;
        if(electrolyzer.recipe!=null)for(int i = 0; i<configuration.recipeDefinition.length; i++){
            if(CompiledOverhaulElectrolyzerConfiguration.matchesRecipe(configuration.recipeDefinition[i], electrolyzer.recipe.definition)){recipe = i;break;}
        }
        electrolyte = -1;
        if(electrolyzer.electrolyte!=null)for(int i = 0; i<configuration.electrolyteDefinition.length; i++){
            if(configuration.electrolyteDefinition[i].matches(electrolyzer.electrolyte.definition)&&electrolyzer.electrolyte.stats!=null
                    &&Objects.equals(configuration.electrolyteGroup[i], electrolyzer.electrolyte.stats.group)){electrolyte = i;break;}
        }
        // Like the reactor lite models, generate the default casing for an unfinished design.
        OverhaulElectrolyzer source = electrolyzer.doCopy();
        source.buildDefaultCasing();
        source.forEachPosition(pos -> {
            Block b = source.getBlock(pos);
            blocks[pos.x][pos.y][pos.z] = find(configuration.blockDefinition, b==null?null:b.template.definition);
        });
    }
    private void error(String message){
        structureValid = false;
        if(!errors.contains(message))errors.add(message);
    }
    @Override
    public void calculate(){
        numControllers = missingCasings = inputPortCount = outputPortCount = 0;
        regionCount = 0;
        baseSpeedMultiplier = basePowerMultiplier = speedMultiplier = efficiencyMultiplier = electrolyteEfficiency = 0;
        processTime = processPower = processEnergy = 0;
        structureValid = true;
        errors.clear();
        Arrays.fill(blockCount, 0);
        blockValid = new boolean[dims[0]+2][dims[1]+2][dims[2]+2];
        CompiledOverhaulElectrolyzerConfiguration c = configuration;
        for(int x = 0; x<dims[0]+2; x++)for(int y = 0; y<dims[1]+2; y++)for(int z = 0; z<dims[2]+2; z++){
            int b = blocks[x][y][z];
            if(b>=0)blockCount[b]++;
            int boundaries = (x==0||x==dims[0]+1?1:0)+(y==0||y==dims[1]+1?1:0)+(z==0||z==dims[2]+1?1:0);
            if(boundaries==0)continue;
            if(b<0){
                missingCasings++;
                continue;
            }
            boolean valid = c.blockCasing[b]&&(boundaries==1||c.blockEdge[b]);
            if(c.blockController[b])numControllers++;
            if(c.blockCathodeTerminal[b]||c.blockAnodeTerminal[b]){
                boolean bottom = y==0, top = y==dims[1]+1;
                int paired = blocks[x][bottom?dims[1]+1:0][z];
                valid &= (bottom||top)&&paired==b;
                if(!valid)error("Electrode terminals must be paired on the top and bottom faces.");
            }
            blockValid[x][y][z] = valid;
            if(!valid)error("Invalid casing block placement.");
            else{
                if(c.blockInputPort[b])inputPortCount++;
                if(c.blockOutputPort[b])outputPortCount++;
            }
        }
        if(numControllers!=1)error(numControllers==0?"No controller!":"Too many controllers!");
        if(missingCasings>0)error("Casing incomplete! (Missing "+missingCasings+")");
        calculateRegions();
        // NuclearCraft's controller normalizes electrode efficiency by a factor of eight.
        efficiencyMultiplier = basePowerMultiplier>0?8*baseSpeedMultiplier/basePowerMultiplier:0;
        if(recipe<0||!c.recipeHasStats[recipe])errors.add("No recipe selected!");
        else if(electrolyte<0||!Objects.equals(c.recipeGroup[recipe], c.electrolyteGroup[electrolyte]))errors.add("Select an electrolyte from the recipe's electrolyte group.");
        else{
            electrolyteEfficiency = c.electrolyteEfficiency[electrolyte];
            speedMultiplier = baseSpeedMultiplier*electrolyteEfficiency;
            if(speedMultiplier<=0)errors.add("No effective electrode pairs!");
            processPower = c.basePower*c.recipePower[recipe]*basePowerMultiplier;
            if(speedMultiplier>0){
                processTime = c.baseTime*c.recipeTime[recipe]/speedMultiplier;
                processEnergy = processTime*processPower;
            }
        }
    }
    private static class Region{
        Map<Integer, Double> cathodes = new LinkedHashMap<>(), anodes = new LinkedHashMap<>(), diaphragms = new LinkedHashMap<>();
        double efficiency = 1;
    }
    private void calculateRegions(){
        CompiledOverhaulElectrolyzerConfiguration c = configuration;
        int width = dims[0], depth = dims[2];
        int[][] kind = new int[width][depth]; // 0 air, 1 cathode, 2 anode, 3 diaphragm, 4 invalid
        boolean[][] visited = new boolean[width][depth];
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
        int cathodeTerminals = 0, anodeTerminals = 0;
        for(int x = 0; x<width; x++)for(int z = 0; z<depth; z++){
            int b = blocks[x+1][1][z+1], terminal = blocks[x+1][0][z+1];
            int type = b<0?0:c.blockCathode[b]&&terminal>=0&&c.blockCathodeTerminal[terminal]?1:
                    c.blockAnode[b]&&terminal>=0&&c.blockAnodeTerminal[terminal]?2:c.blockDiaphragm[b]?3:4;
            kind[x][z] = type;
            boolean valid = type!=4;
            for(int y = 1; y<=dims[1]; y++)if(blocks[x+1][y][z+1]!=b)valid = false;
            if(!valid)error("Interior columns must be uniform and contain air, a diaphragm, or an electrode with matching terminals.");
            for(int y = 1; y<=dims[1]; y++)blockValid[x+1][y][z+1] = valid;
            if(terminal>=0&&(c.blockCathodeTerminal[terminal]||c.blockAnodeTerminal[terminal])){
                if(c.blockCathodeTerminal[terminal])cathodeTerminals += 2;
                else anodeTerminals += 2;
                if(type!=(c.blockCathodeTerminal[terminal]?1:2))error("Electrode terminal has no matching electrode column.");
            }
        }
        List<Region> regions = new ArrayList<>();
        Map<Integer, Double> diaphragmContacts = new HashMap<>();
        for(int x = 0; x<width; x++)for(int z = 0; z<depth; z++){
            if(visited[x][z]||kind[x][z]>=3)continue;
            Region r = new Region();
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(x*depth+z);visited[x][z] = true;
            while(!queue.isEmpty()){
                int cell = queue.remove(), X = cell/depth, Z = cell%depth, b = blocks[X+1][1][Z+1];
                if(kind[X][Z]==1)r.cathodes.put(cell, c.cathodeEfficiency[b]);
                if(kind[X][Z]==2)r.anodes.put(cell, c.anodeEfficiency[b]);
                for(int[] dir : dirs){
                    int nx = X+dir[0], nz = Z+dir[1];
                    if(nx<0||nx>=width||nz<0||nz>=depth)continue;
                    int next = nx*depth+nz;
                    if(kind[nx][nz]==3){
                        int diaphragm = blocks[nx+1][1][nz+1];
                        r.diaphragms.put(next, c.diaphragmEfficiency[diaphragm]);
                        diaphragmContacts.put(next, c.diaphragmContact[diaphragm]);
                    }else if(kind[nx][nz]<3&&!visited[nx][nz]){visited[nx][nz] = true;queue.add(next);}
                }
            }
            if(!r.cathodes.isEmpty()||!r.anodes.isEmpty()){
                if(!r.cathodes.isEmpty()&&!r.anodes.isEmpty()){
                    error("Short circuit! Separate cathodes and anodes with diaphragms.");
                    for(Map<Integer, Double> electrodes : Arrays.asList(r.cathodes, r.anodes))for(int cell : electrodes.keySet()){
                        for(int y = 1; y<=dims[1]; y++)blockValid[cell/depth+1][y][cell%depth+1] = false;
                    }
                }
                if(!r.diaphragms.isEmpty())r.efficiency = r.diaphragms.values().stream().mapToDouble(Double::doubleValue).average().orElse(1);
                regions.add(r);
            }
        }
        regionCount = regions.size();
        for(Region r : regions)for(Map.Entry<Integer,Double> cathode : r.cathodes.entrySet()){
            for(Region other : regions)for(Map.Entry<Integer,Double> anode : other.anodes.entrySet()){
                int dx = cathode.getKey()/depth-anode.getKey()/depth, dz = cathode.getKey()%depth-anode.getKey()%depth;
                double distance = Math.sqrt(dx*dx+dz*dz);
                if(distance>0)baseSpeedMultiplier += r.efficiency*cathode.getValue()*other.efficiency*anode.getValue()/distance;
            }
        }
        int maxTerminals = Math.max(cathodeTerminals, anodeTerminals);
        baseSpeedMultiplier *= maxTerminals==0?0:(double)dims[1]*Math.min(cathodeTerminals, anodeTerminals)/maxTerminals;
        for(int x = 0; x<width; x++)for(int z = 0; z<depth; z++)if(kind[x][z]==1||kind[x][z]==2){
            basePowerMultiplier++;
            for(int[] dir : dirs){
                int nx = x+dir[0], nz = z+dir[1];
                if(nx>=0&&nx<width&&nz>=0&&nz<depth)basePowerMultiplier += diaphragmContacts.getOrDefault(nx*depth+nz, 0D);
            }
        }
        basePowerMultiplier *= dims[1];
        if(!structureValid){baseSpeedMultiplier = basePowerMultiplier = 0;}
    }

    private void checkPorts(boolean output, int missing){
        if(missing>0)error("Missing "+missing+(output?" output":" input")+" port"+(missing==1?"":"s")+"!");
    }
    private double getProcessRate(){
        return recipe>=0&&processTime>0?configuration.recipeFluidInputAmount[recipe]/processTime:0;
    }
    @Override
    public String getTooltip(){
        return (errors.isEmpty()?"":String.join("\n", errors)+"\n")+"Electrode regions: "+regionCount+"\nSpeed multiplier: "+MathUtil.round(speedMultiplier, 3)
                +"\nElectrode efficiency multiplier: "+MathUtil.round(efficiencyMultiplier, 3)
                +"\nElectrolyte efficiency multiplier: "+MathUtil.round(electrolyteEfficiency, 3)
                +"\nPower multiplier: "+MathUtil.round(basePowerMultiplier, 3)+"\nPower use: "+MathUtil.round(processPower, 3)+" RF/t"
                +(speedMultiplier>0?"\nProcess rate: "+MathUtil.round(getProcessRate(), 3)+" mB/t\nEnergy per process: "+MathUtil.round(processEnergy, 3)+" RF":"");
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
        vars.add(integer("Electrode Regions", () -> regionCount));
        vars.add(decimal("Speed Multiplier", () -> speedMultiplier));
        vars.add(decimal("Power Multiplier", () -> basePowerMultiplier));
        vars.add(decimal("Efficiency Multiplier", () -> efficiencyMultiplier));
        vars.add(decimal("Electrolyte Efficiency", () -> electrolyteEfficiency));
        vars.add(decimal("Process Time", () -> processTime));
        vars.add(decimal("Process Rate", this::getProcessRate));
        vars.add(decimal("Power Use", () -> processPower));
        vars.add(decimal("Energy Per Process", () -> processEnergy));
        for(int i = 0; i<blockCount.length; i++){
            final int index = i;
            vars.add(integer("Block Count: "+configuration.blockDefinition[i], () -> blockCount[index]));
        }
        return vars.toArray(new Variable[vars.size()]);
    }
    @Override
    public LiteOverhaulElectrolyzer copy(){
        LiteOverhaulElectrolyzer copy = new LiteOverhaulElectrolyzer(configuration);
        copy.copyFrom(this);
        return copy;
    }
    @Override
    public void copyFrom(LiteMultiblock<OverhaulElectrolyzer> other){
        LiteOverhaulElectrolyzer d = (LiteOverhaulElectrolyzer)other;
        recipe = d.recipe;
        electrolyte = d.electrolyte;
        System.arraycopy(d.dims, 0, dims, 0, 3);
        for(int x = 0; x<dims[0]+2; x++)for(int y = 0; y<dims[1]+2; y++)System.arraycopy(d.blocks[x][y], 0, blocks[x][y], 0, dims[2]+2);
    }
    @Override
    public void copyVarsFrom(LiteMultiblock<OverhaulElectrolyzer> other){
        LiteOverhaulElectrolyzer d = (LiteOverhaulElectrolyzer)other;
        numControllers = d.numControllers;
        missingCasings = d.missingCasings;
        inputPortCount = d.inputPortCount;
        outputPortCount = d.outputPortCount;
        regionCount = d.regionCount;
        baseSpeedMultiplier = d.baseSpeedMultiplier;
        basePowerMultiplier = d.basePowerMultiplier;
        speedMultiplier = d.speedMultiplier;
        efficiencyMultiplier = d.efficiencyMultiplier;
        electrolyteEfficiency = d.electrolyteEfficiency;
        processTime = d.processTime;
        processPower = d.processPower;
        processEnergy = d.processEnergy;
        structureValid = d.structureValid;
        errors.clear();
        errors.addAll(d.errors);
        System.arraycopy(d.blockCount, 0, blockCount, 0, blockCount.length);
        blockValid = new boolean[dims[0]+2][dims[1]+2][dims[2]+2];
        if(d.blockValid!=null)for(int x = 0; x<dims[0]+2; x++)for(int y = 0; y<dims[1]+2; y++)System.arraycopy(d.blockValid[x][y], 0, blockValid[x][y], 0, dims[2]+2);
    }
    @Override
    public OverhaulElectrolyzer export(NCPFConfigurationContainer container){
        OverhaulElectrolyzerConfiguration config = container.getConfiguration(OverhaulElectrolyzerConfiguration::new);
        ElectrolyzerRecipe r = null;
        if(recipe>=0)for(ElectrolyzerRecipe candidate : config.recipes)if(CompiledOverhaulElectrolyzerConfiguration.matchesRecipe(candidate.definition, configuration.recipeDefinition[recipe])){r = candidate;break;}
        if(recipe>=0&&r==null)throw new IllegalArgumentException("Electrolyzer recipe missing from export configuration");
        BlockElement[] templates = new BlockElement[configuration.blockDefinition.length];
        for(int i = 0; i<templates.length; i++)for(BlockElement b : config.blocks)if(b.definition.matches(configuration.blockDefinition[i])){templates[i] = b;break;}
        OverhaulElectrolyzer d = new OverhaulElectrolyzer(container, dims[0], dims[1], dims[2], r);
        d.recipe = r;
        d.electrolyte = null;
        if(electrolyte>=0)for(Electrolyte e : config.electrolytes){
            if(e.definition.matches(configuration.electrolyteDefinition[electrolyte])&&e.stats!=null&&Objects.equals(e.stats.group, configuration.electrolyteGroup[electrolyte])){d.electrolyte = e;break;}
        }
        if(electrolyte>=0&&d.electrolyte==null)throw new IllegalArgumentException("Electrolyte missing from export configuration");
        d.forEachPosition(pos -> {
            int b = blocks[pos.x][pos.y][pos.z];
            if(b>=0){
                if(templates[b]==null)throw new IllegalArgumentException("Electrolyzer block missing from export configuration: "+configuration.blockDefinition[b]);
                d.setBlock(pos, new Block(container, pos, templates[b]));
            }
        });
        d.buildDefaultCasing();
        return d;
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
        // Casing and its required ports are fixed infrastructure for generation.
        for(int x = 1; x<=dims[0]; x++)for(int y = 1; y<=dims[1]; y++)for(int z = 1; z<=dims[2]; z++)blocks[x][y][z] = -1;
        calculate();
    }
    public void setColumn(int x, int z, int block, boolean cathode){
        for(int y = 1; y<=dims[1]; y++)blocks[x][y][z] = block;
        int terminal = block<0||configuration.blockDiaphragm[block]?configuration.plainCasing:
                cathode?configuration.cathodeTerminal:configuration.anodeTerminal;
        for(int y : new int[]{0, dims[1]+1}){
            int old = blocks[x][y][z];
            if(old<0||configuration.blockPlainCasing[old]||configuration.blockCathodeTerminal[old]||configuration.blockAnodeTerminal[old])blocks[x][y][z] = terminal;
        }
    }
}
