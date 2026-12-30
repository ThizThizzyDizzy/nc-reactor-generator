package net.ncplanner.plannerator.planner.ncpf.design;
import java.util.IdentityHashMap;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.CuboidalMultiblock;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.design.NCPFDesignDefinition;
import net.ncplanner.plannerator.ncpf.module.NCPFMultipartModule;
import net.ncplanner.plannerator.planner.ncpf.Design;
public abstract class MultiblockDesign<Definition extends NCPFDesignDefinition, T extends Multiblock> extends Design<Definition>{
    public MultiblockDesign(NCPFFile file){
        super(file);
    }
    private static final ThreadLocal<IdentityHashMap<MultiblockDesign,Multiblock>> conversions = new ThreadLocal<>();
    public T toMultiblock(){
        boolean root = conversions.get()==null;
        if(root)conversions.set(new IdentityHashMap<>());
        try{
            Multiblock existing = conversions.get().get(this);
            if(existing!=null)return (T)existing;
            T mb = convertToMultiblock();
            conversions.get().put(this, mb);
            if(metadata!=null)mb.metadata.putAll(metadata.metadata);
            if(this instanceof OverhaulTurbineDesign && mb instanceof net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine){
                OverhaulTurbineDesign design = (OverhaulTurbineDesign)this;
                net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine turbine = (net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine)mb;
                for(MultiblockDesign input : design.inputs)turbine.inputs.add(input.toMultiblock());
                turbine.inputDesignIndices.addAll(design.definition.inputIndices);
            }
            return mb;
        }finally{
            if(root)conversions.remove();
        }
    }
    public abstract T convertToMultiblock();
    public abstract void convertElements();
    protected static int[][][][] cloneMultipart(int[][][][] src, int w, int h, int d){
        int[][][][] out = new int[w][h][d][];
        if(src==null)return out;
        for(int x = 0; x<Math.min(w, src.length); x++){
            if(src[x]==null)continue;
            for(int y = 0; y<Math.min(h, src[x].length); y++){
                if(src[x][y]==null)continue;
                for(int z = 0; z<Math.min(d, src[x][y].length); z++){
                    if(src[x][y][z]!=null)out[x][y][z] = src[x][y][z].clone();
                }
            }
        }
        return out;
    }
    protected static NCPFMultipartModule[][][] snapshotMultipartDefs(NCPFElement[][][] design){
        NCPFMultipartModule[][][] defs = new NCPFMultipartModule[design.length][design[0].length][design[0][0].length];
        for(int x = 0; x<design.length; x++){
            for(int y = 0; y<design[x].length; y++){
                for(int z = 0; z<design[x][y].length; z++){
                    if(design[x][y][z]!=null)defs[x][y][z] = design[x][y][z].getModule(NCPFMultipartModule::new);
                }
            }
        }
        return defs;
    }
    protected static void remapMultipart(int[][][][] multipart, NCPFMultipartModule[][][] oldDefs, NCPFElement[][][] newDesign){
        if(multipart==null||oldDefs==null)return;
        for(int x = 0; x<newDesign.length; x++){
            for(int y = 0; y<newDesign[x].length; y++){
                for(int z = 0; z<newDesign[x][y].length; z++){
                    if(newDesign[x][y][z]==null||multipart[x][y][z]==null)continue;
                    NCPFMultipartModule oldDef = oldDefs[x][y][z];
                    NCPFMultipartModule newDef = newDesign[x][y][z].getModule(NCPFMultipartModule::new);
                    if(oldDef!=null&&newDef!=null&&oldDef!=newDef){
                        multipart[x][y][z] = oldDef.remap(multipart[x][y][z], newDef);
                    }
                }
            }
        }
    }
    protected static void applyMultipart(AbstractBlock block, int[][][][] multipart, int x, int y, int z){
        if(block!=null&&multipart!=null&&multipart[x][y][z]!=null&&block.hasMultipart()){
            block.setMultipartSelections(multipart[x][y][z]);
        }
    }
    public static int[][][][] extractMultipart(CuboidalMultiblock<? extends AbstractBlock> mb){
        int[][][][] mp = new int[mb.getExternalWidth()][mb.getExternalHeight()][mb.getExternalDepth()][];
        mb.forEachPosition((pos) -> {
            AbstractBlock b = mb.getBlock(pos);
            if(b!=null&&b.hasMultipart()){
                mp[pos.x][pos.y][pos.z] = b.getMultipartSelections();
            }
        });
        return mp;
    }
}
