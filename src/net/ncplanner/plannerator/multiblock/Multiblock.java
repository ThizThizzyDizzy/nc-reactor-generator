package net.ncplanner.plannerator.multiblock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.Stack;
import java.util.function.Consumer;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.editor.ActionResult;
import net.ncplanner.plannerator.multiblock.editor.Decal;
import net.ncplanner.plannerator.multiblock.editor.EditorSpace;
import net.ncplanner.plannerator.multiblock.editor.action.SetblockAction;
import net.ncplanner.plannerator.multiblock.generator.Priority;
import net.ncplanner.plannerator.multiblock.generator.lite.LiteMultiblock;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFPlacementRule;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
import net.ncplanner.plannerator.planner.MathUtil;
import net.ncplanner.plannerator.planner.Queue;
import net.ncplanner.plannerator.planner.StringUtil;
import net.ncplanner.plannerator.planner.Task;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestor;
import net.ncplanner.plannerator.planner.gui.GUI;
import net.ncplanner.plannerator.planner.gui.Menu;
import net.ncplanner.plannerator.planner.gui.menu.MenuEdit;
import net.ncplanner.plannerator.planner.module.Module;
import net.ncplanner.plannerator.planner.ncpf.design.MultiblockDesign;
import net.ncplanner.plannerator.planner.ncpf.module.MetadataModule;
import net.ncplanner.plannerator.planner.vr.VRGUI;
import net.ncplanner.plannerator.planner.vr.menu.VRMenuEdit;
import static com.thizthizzydizzy.dizzyengine.platform.GL.glDepthMask;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
public abstract class Multiblock<T extends AbstractBlock>{
    public long lastChangeTime;
    public Stack<Action> history = new Stack<>();
    public Stack<Action> future = new Stack<>();
    public Queue<Action> queue = new Queue<>();
    public HashMap<String, String> metadata = new HashMap<>();
    public Boolean showDetails = null;//details override
    public NCPFConfigurationContainer configuration;
    private boolean calculated = false;
    public HashMap<Module, Object> moduleData = new HashMap<Module, Object>();
    public Task calculateTask;
    public final int[] dimensions;
    public final Queue<Decal> decals = new Queue<>();
    public boolean calculationPaused = false;//if calculation is incomplete and paused
    {
        resetMetadata();
        lastChangeTime = MathUtil.nanoTime();
    }
    public void resetMetadata(){
        metadata.clear();
        metadata.put("Name", "");
        metadata.put("Author", "");
    }
    public ArrayList<BlockGrid<T>> blockGrids = new ArrayList<>();
    public Multiblock(NCPFConfigurationContainer configuration, int... dimensions){
        this.configuration = configuration;
        this.dimensions = dimensions;
        createBlockGrids();
    }
    protected abstract void createBlockGrids();
    public T getBlock(BlockPos pos){
        for(BlockGrid<T> grid : blockGrids){
            if(grid.contains(pos))return grid.getBlock(pos);
        }
        throw new IndexOutOfBoundsException("Position "+pos.toString()+" is not in this multiblock! check contains(...) first!");
    }
    public void setBlock(BlockPos pos, T block){
        setBlockExact(pos, block==null?null:(T)block.copy(pos));
    }
    public void setBlockExact(BlockPos pos, T block){
        for(BlockGrid<T> grid : blockGrids){
            if(grid.contains(pos)){
                grid.setBlock(pos, block);//block==null?null:(T)block.copy(x, y, z));//dunno why this was the same as setBlock :thonk:
                return;
            }
        }
    }
    public boolean isEmpty(){
        return getBlocks().isEmpty();
    }
    public abstract String getDefinitionName();
    public abstract Multiblock<T> newInstance(NCPFConfigurationContainer configuration);
    public abstract Multiblock<T> newInstance(NCPFConfigurationContainer configuration, int... dimensions);
    public final Multiblock<T> newInstance(){
        return newInstance(Core.project.conglomeration);
    }
    public abstract void getAvailableBlocks(List<T> blocks);
    public final List<T> getAvailableBlocks(){
        ArrayList<T> list = new ArrayList<>();
        getAvailableBlocks(list);
        return list;
    }
    public void clearData(List<T> blocks){
        for(T t : blocks){
            t.clearData();
        }
        moduleData.clear();
    }
    public abstract void genCalcSubtasks();
    /**
     * Do a single calculation step. An existing calculation must be completed before another calculation may be run!
     * @param blocks the blocks to calculate
     * @return true if there are more steps (false if calculation is complete)
     */
    public abstract boolean doCalculationStep(List<T> blocks, boolean addDecals);
    private boolean calculationStep(List<T> blocks, boolean addDecals){
        synchronized(decals){
            decals.clear();
        }
        return doCalculationStep(blocks, addDecals);
    }
    public void calculate(List<T> blocks){
        calculateTask = new Task("Calculating Multiblock");
        genCalcSubtasks();
        while(calculationStep(blocks, false));
        calculationPaused = false;
        synchronized(decals){
            decals.clear();
        }
        for(Module m : Core.modules){
            if(m.isActive()){
                Object result = m.calculateMultiblock(this);
                if(result!=null)moduleData.put(m, result);
            }
        }
        calculated = true;
        calculateTask = null;
    }
    public void recalcStep(){
        List<T> blox = getBlocks();
        if(!calculationPaused){
            clearData(blox);
            validate();
        }
        calcStep(blox);
    }
    private void calcStep(List<T> blocks){
        if(calculateTask==null){
            calculateTask = new Task("Calculating Multiblock");
            genCalcSubtasks();
            return;
        }
        if(!calculationStep(blocks, true)){
            calculationPaused = false;
            synchronized(decals){
                decals.clear();
            }
            for(Module m : Core.modules){
                if(m.isActive()){
                    Object result = m.calculateMultiblock(this);
                    if(result!=null)moduleData.put(m, result);
                }
            }
            calculated = true;
            calculateTask = null;
        }else calculationPaused = true;
    }
    private ArrayList<T> blocksCache = null;
    private boolean forceRescan = false;
    public ArrayList<T> getBlocks(){
        return getBlocks(false);
    }
    public ArrayList<T> getBlocks(boolean rescan){
        if(blocksCache!=null&&!rescan&&!forceRescan)return blocksCache;
        ArrayList<T> lastBlox = new ArrayList<>();
        for(BlockGrid<T> grid : blockGrids){
            lastBlox.addAll(grid.getBlocks());
        }
        return blocksCache = lastBlox;
    }
    public abstract FormattedText getTooltip(boolean full);
    public FormattedText getFullTooltip(){
        return getTooltip(true);
    }
    public FormattedText getShortenedTooltip(){
        return getTooltip(false);
    }
    public String getModuleTooltip(){
        String s = "";
        for(Module m : moduleData.keySet()){
            String str = m.getTooltip(this, moduleData.get(m));
            if(str!=null)s+="\n"+str;
        }
        return s;
    }
    public FormattedText getSaveTooltip(){
        FormattedText s = new FormattedText();
        for(String key : metadata.keySet()){
            if(key.equalsIgnoreCase("name")){
                s.addText(metadata.get(key)+"\n");
            }
        }
        s.addText(getDimensionsStr()+" "+getDefinitionName());
        for(String key : metadata.keySet()){
            if(key.equalsIgnoreCase("name"))continue;
            if(metadata.get(key)!=null)s.addText(key+": "+metadata.get(key)+"\n");
        }
        s.addText("\n");
        FormattedText extra = getExtraSaveTooltip();
        if(!extra.isEmpty()){
            s.addText(extra).addText("\n");
        }
        return s.addText(getTooltip(true));
    }
    public String getBotTooltip(){
        String s = "";
        for(String key : metadata.keySet()){
            if(key.equalsIgnoreCase("name")){
                s+=metadata.get(key)+"\n";
            }
        }
        s+=getDefinitionName()+"\n";
        for(String key : metadata.keySet()){
            if(key.equalsIgnoreCase("name"))continue;
            if(metadata.get(key)!=null)s+=key+": "+metadata.get(key)+"\n";
        }
        s+="\n";
        return s+getTooltip(false).text;
    }
    protected FormattedText getExtraSaveTooltip(){
        return new FormattedText();
    }
    public void draw3D(){
        ArrayList<T> allBlocks = getBlocks(true);
        ArrayList<T> opaque = new ArrayList<>(allBlocks.size());
        ArrayList<T> transparent = new ArrayList<>();
        for(T block : allBlocks){
            if(Core.hasAlpha(block.getBaseTexture()))transparent.add(block);
            else opaque.add(block);
        }
        Collections.sort(opaque, (T o1, T o2) -> o1.getName().compareTo(o2.getName()));
        AbstractBlock last = null;
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        for(T block : opaque){
            if(last==null||last.getBaseTexture()!=block.getBaseTexture()){
                renderer.bindTexture(block.getBaseTexture());
            }
            drawCube(block, true);
            last = block;
        }
        if(!transparent.isEmpty()){
            Matrix4f modelView = PlanneratorRenderer.getModelViewMatrix();
            boolean isOrtho = PlanneratorRenderer.isOrthoProjection();
            Collections.sort(transparent, (T o1, T o2) -> {
                float[] b1 = getCubeBounds(o1);
                float[] b2 = getCubeBounds(o2);
                float d1 = PlanneratorRenderer.getDepthSortKey(modelView, isOrtho,
                        o1.pos.x+(b1[0]+b1[3])*.5f, o1.pos.y+(b1[1]+b1[4])*.5f, o1.pos.z+(b1[2]+b1[5])*.5f);
                float d2 = PlanneratorRenderer.getDepthSortKey(modelView, isOrtho,
                        o2.pos.x+(b2[0]+b2[3])*.5f, o2.pos.y+(b2[1]+b2[4])*.5f, o2.pos.z+(b2[2]+b2[5])*.5f);
                return Float.compare(d1, d2);
            });
            last = null;
            glDepthMask(false);
            try{
                for(T block : transparent){
                    if(last==null||last.getBaseTexture()!=block.getBaseTexture()){
                        renderer.bindTexture(block.getBaseTexture());
                    }
                    drawCube(block, true);
                    last = block;
                }
            }finally{
                glDepthMask(true);
            }
        }
    }
    public void draw3DInOrder(boolean includeCasing){
        ArrayList<T> blocks = new ArrayList<>(getBlocks(true));
        if(!includeCasing){
            for(Iterator<T> it = blocks.iterator(); it.hasNext();){
                T block = it.next();
                if(shouldHideWithCasing(block.pos))it.remove();
            }
        }
        // Match the export camera: -X, +Y and +Z are closest to the viewer.
        // All three axes must participate so higher layers cannot cover nearer blocks.
        Collections.sort(blocks, (T o1, T o2) -> Integer.compare(
                -o1.pos.x+o1.pos.y+o1.pos.z,
                -o2.pos.x+o2.pos.y+o2.pos.z));
        AbstractBlock last = null;
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        for(T block : blocks){
            if(last==null||last.getBaseTexture()!=block.getBaseTexture()){
                renderer.bindTexture(block.getBaseTexture());
            }
            drawCube(block, includeCasing);
            last = block;
        }
    }
    public boolean shouldHideWithCasing(BlockPos pos){
        return false;
    }
    protected float[] getCubeBounds(T block){
        return new float[]{0,0,0,1,1,1};
    }
    protected void drawCube(T block, boolean includeCasing){
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        BlockPos pos = block.pos;
        float[] bounds = getCubeBounds(block);
        float x1 = pos.x+bounds[0];
        float y1 = pos.y+bounds[1];
        float z1 = pos.z+bounds[2];
        float x2 = pos.x+bounds[3];
        float y2 = pos.y+bounds[4];
        float z2 = pos.z+bounds[5];
        BlockPos offsetPos;
        // Back faces must precede front faces when exporting without a depth buffer.
        // Keep them visible through glass, including the inside of the casing.
        //yz +x
        offsetPos = pos.offset(1,0,0);
        if(!contains(offsetPos)||(!includeCasing&&shouldHideWithCasing(offsetPos))||block.shouldRenderFace(getBlock(offsetPos))){
            renderer.drawQuad(
                    new Vector3f(x2, y1, z1),
                    new Vector3f(x2, y1, z2),
                    new Vector3f(x2, y2, z1),
                    new Vector3f(x2, y2, z2),
                    new Vector2f(0, 1),
                    new Vector2f(1, 1),
                    new Vector2f(0, 0),
                    new Vector2f(1, 0),
                    new Vector3f(1, 0, 0));
        }
        //xz -y
        offsetPos = pos.offset(0,-1,0);
        if(!contains(offsetPos)||(!includeCasing&&shouldHideWithCasing(offsetPos))||block.shouldRenderFace(getBlock(offsetPos))){
            renderer.drawQuad(
                    new Vector3f(x1, y1, z1),
                    new Vector3f(x1, y1, z2),
                    new Vector3f(x2, y1, z1),
                    new Vector3f(x2, y1, z2),
                    new Vector2f(0, 1),
                    new Vector2f(0, 0),
                    new Vector2f(1, 1),
                    new Vector2f(1, 0),
                    new Vector3f(0, -1, 0));
        }
        //xy -z
        offsetPos = pos.offset(0,0,-1);
        if(!contains(offsetPos)||(!includeCasing&&shouldHideWithCasing(offsetPos))||block.shouldRenderFace(getBlock(offsetPos))){
            renderer.drawQuad(
                    new Vector3f(x1, y1, z1),
                    new Vector3f(x2, y1, z1),
                    new Vector3f(x1, y2, z1),
                    new Vector3f(x2, y2, z1),
                    new Vector2f(0, 1),
                    new Vector2f(1, 1),
                    new Vector2f(0, 0),
                    new Vector2f(1, 0),
                    new Vector3f(0, 0, -1));
        }
        //yz -x
        offsetPos = pos.offset(-1,0,0);
        if(!contains(offsetPos)||(!includeCasing&&shouldHideWithCasing(offsetPos))||block.shouldRenderFace(getBlock(offsetPos))){
            renderer.drawQuad(
                    new Vector3f(x1, y1, z1),
                    new Vector3f(x1, y2, z1),
                    new Vector3f(x1, y1, z2),
                    new Vector3f(x1, y2, z2),
                    new Vector2f(0, 1),
                    new Vector2f(0, 0),
                    new Vector2f(1, 1),
                    new Vector2f(1, 0),
                    new Vector3f(-1, 0, 0));
        }        //xz +y
        offsetPos = pos.offset(0,1,0);
        if(!contains(offsetPos)||(!includeCasing&&shouldHideWithCasing(offsetPos))||block.shouldRenderFace(getBlock(offsetPos))){
            renderer.drawQuad(
                    new Vector3f(x1, y2, z1),
                    new Vector3f(x2, y2, z1),
                    new Vector3f(x1, y2, z2),
                    new Vector3f(x2, y2, z2),
                    new Vector2f(0, 0),
                    new Vector2f(1, 0),
                    new Vector2f(0, 1),
                    new Vector2f(1, 1),
                    new Vector3f(0, 1, 0));
        }
        //xy +z
        offsetPos = pos.offset(0,0,1);
        if(!contains(offsetPos)||(!includeCasing&&shouldHideWithCasing(offsetPos))||block.shouldRenderFace(getBlock(offsetPos))){
            renderer.drawQuad(
                    new Vector3f(x1, y1, z2),
                    new Vector3f(x1, y2, z2),
                    new Vector3f(x2, y1, z2),
                    new Vector3f(x2, y2, z2),
                    new Vector2f(0, 1),
                    new Vector2f(0, 0),
                    new Vector2f(1, 1),
                    new Vector2f(1, 0),
                    new Vector3f(0, 0, 1));
        }

    }
    /**
     * @return true if anything changed
     */
    public abstract boolean validate();
    public String getName(){
        for(String key : metadata.keySet()){
            if(key.equalsIgnoreCase("name"))return metadata.get(key);
        }
        return "";
    }
    public boolean exists(){
        for(Multiblock m : Core.multiblockTypes){
            if(m.getDefinitionName().equals(getDefinitionName())){
                return getSpecificConfiguration()!=null;
            }
        }
        return false;
    }
    public void undo(boolean calculate){
        if(!history.isEmpty()){
            lastChangeTime = MathUtil.nanoTime();
            Action a = history.pop();
            ActionResult result = a.undo(this);
            if(calculate)recalculate(result);
            future.push(a);
        }
    }
    public void redo(boolean calculate){
        if(!future.isEmpty()){
            lastChangeTime = MathUtil.nanoTime();
            Action a = future.pop();
            ActionResult result = a.apply(this, true);
            if(calculate)recalculate(result);
            history.push(a);
        }
    }
    public void action(Action action, boolean calculate, boolean allowUndo){
        lastChangeTime = MathUtil.nanoTime();
        ActionResult result = action.apply(this, allowUndo);
        if(calculate)recalculate(result);
        future.clear();
        if(allowUndo)history.push(action);
    }
    public void recalculate(){
        forceRescan = true;
        while(calculationPaused)recalcStep();
        List<T> blox = getBlocks();
        clearData(blox);
        validate();
        calculate(blox);
        forceRescan = false;
    }
    private void recalculate(ActionResult result){
        forceRescan = true;
        ArrayList<T> affectedGroups = result.getAffectedGroups();
        recalculate(affectedGroups==null?getBlocks(true):affectedGroups);
        forceRescan = false;
        calculateTask = null;
    }
    private void recalculate(ArrayList<T> blox){
        forceRescan = true;
        clearData(blox);
        if(validate()){
            recalculate();
            return;
        }
        calculate(blox);
        forceRescan = false;
    }
    public ArrayList<T> getGroup(T block){
        ArrayList<T> group = new ArrayList<>();
        if(block==null)return group;
        if(!block.canGroup())return null;
        group.add(block);
        boolean somethingChanged;
        do{
            somethingChanged = false;
            for(T blok : getBlocks()){
                if(group.contains(blok))continue;
                boolean req = false;
                for(T b : group){
                    if(b.requires(blok, this)||blok.requires(b, this))req = true;
                }
                if(req){
                    group.add(blok);
                    somethingChanged = true;
                }
            }
        }while(somethingChanged);
        return group;
    }
    ArrayList<ArrayList<T>> groupCache = new ArrayList<>();
    private ArrayList<T> getGroupWithCache(T block){
        for(ArrayList<T> group : groupCache){
            if(group.contains(block))return group;
        }
        ArrayList<T> group = getGroup(block);
        groupCache.add(group);
        return group;
    }
    public ArrayList<T> getAffectedGroups(ArrayList<T> blocks){
        ArrayList<T> group = new ArrayList<>();
        groupCache.clear();
        for(int i = 0; i<blocks.size(); i++){
            T block = blocks.get(i);
            ArrayList<T> g = getGroupWithCache(block);
            if(g==null)return getBlocks();
            for(T b : g){
                if(!group.contains(b))group.add(b);
            }
        }
        return group;
    }
    public void queueAction(Action action){
        queue.enqueue(action);
    }
    public void performActions(boolean allowUndo){
        future.clear();
        ArrayList<T> affected = new ArrayList<>();
        while(!queue.isEmpty()){
            Action action = queue.dequeue();
            ActionResult result = action.apply(this, allowUndo);
            ArrayList<T> affectedGroups = result.getAffectedGroups();
            if(affected!=null){
                if(affectedGroups==null)affected = null;
                else affected.addAll(affectedGroups);
            }
            history.push(action);
        }
        if(affected==null){
            recalculate(getBlocks(true));
            return;
        }
        Set<T> actual = new HashSet<>();
        for(T t : affected){
            T b = getBlock(t.pos);
            if(b==null)continue;
            actual.add(b);
        }
        recalculate(new ArrayList<>(actual));
    }
    public boolean isBetterThan(Multiblock other, ArrayList<Priority> priorities){
        if(priorities==null)return true;
        for(Priority p : priorities){
            double result = p.compare(this, other);
            if(result>0)return true;
            if(result<0)return false;
        }
        return false;
    }
    public int compareTo(Multiblock other, ArrayList<Priority> priorities){
        if(priorities==null)return 0;
        for(Priority p : priorities){
            double result = p.compare(this, other);
            if(result>0)return 1;
            if(result<0)return -1;
        }
        return 0;
    }
    public abstract Multiblock<T> blankCopy();
    public Multiblock<T> copy(){
        Multiblock<T> copy = doCopy();
        copy.metadata = new HashMap<>(metadata);
        copy.moduleData = new HashMap<>(moduleData);
        copy.calculated = calculated;
        return copy;
    }
    public abstract Multiblock<T> doCopy();
    public long nanosSinceLastChange(){
        return MathUtil.nanoTime()-lastChangeTime;
    }
    public long millisSinceLastChange(){
        return nanosSinceLastChange()/1_000_000;
    }
    public int count(Object o){
        if(o==null){
            int[] total = new int[1];
            forEachPosition((pos) -> {
                AbstractBlock block = getBlock(pos);
                for(Action a : queue){
                    if(a instanceof SetblockAction){
                        SetblockAction set = (SetblockAction)a;
                        if(set.pos.equals(pos))block = set.block;
                    }
                }
                if(block==null)total[0]++;
            });
            return total[0];
        }
        if(o instanceof AbstractBlock){
            return getBlocks((T)o);
        }
        if(o instanceof NCPFElement){
            int[] count = new int[1];
            NCPFElement r = (NCPFElement)o;
            forEachPosition((pos) -> {
                T b = getBlock(pos);
                if(b==null)return;
                if(b.getRecipe()==r)count[0]++;
            });
            return count[0];
        }
        throw new IllegalArgumentException("Cannot count "+o.getClass().getName()+" in "+getDefinitionName()+"!");
    }
    public int getBlocks(T type){
        int[] total = new int[1];
        forEachPosition((pos) -> {
            AbstractBlock block = getBlock(pos);
            for(Action a : queue){
                if(a instanceof SetblockAction){
                    SetblockAction set = (SetblockAction)a;
                    if(set.pos.equals(pos))block = set.block;
                }
            }
            if(block==null)return;
            if(block.isEqual(type))total[0]++;
        });
        return total[0];
    }
    public abstract String getGeneralName();
    protected abstract boolean isCompatible(Multiblock<T> other);
    public boolean isShapeEqual(Multiblock<T> other){
        if(blockGrids.size()!=other.blockGrids.size())return false;
        for(int i = 0; i<blockGrids.size(); i++){
            BlockGrid grid = blockGrids.get(i);
            BlockGrid otherGrid = other.blockGrids.get(i);
            if(grid.x!=otherGrid.x)return false;
            if(grid.y!=otherGrid.y)return false;
            if(grid.z!=otherGrid.z)return false;
            if(grid.getWidth()!=otherGrid.getWidth())return false;
            if(grid.getHeight()!=otherGrid.getHeight())return false;
            if(grid.getDepth()!=otherGrid.getDepth())return false;
        }
        return isCompatible(other);
    }
    public NCPFConfigurationContainer getConfiguration(){
        if(configuration==null)return Core.project.conglomeration;//TODO maybe force it to have a specific configuration?
        return configuration;
    }
    public abstract NCPFConfiguration getSpecificConfiguration();
    public final ArrayList<PartCount> getPartsList(){
        ArrayList<PartCount> parts = new ArrayList<>();
        getMainParts(parts);
        getExtraParts(parts);
        Collections.sort(parts);
        return parts;
    }
    protected void getMainParts(ArrayList<PartCount> parts){
        HashMap<T, Integer> blocks = new HashMap<>();
        FOR:for(T block : getBlocks(true)){
            for(T t : blocks.keySet()){
                if(t.matches(block)){
                    blocks.put(t, blocks.get(t)+1);
                    continue FOR;
                }
            }
            blocks.put(block, 1);
        }
        for(T block : blocks.keySet()){
            parts.add(new PartCount(block.getTexture(), block.getName(), blocks.get(block)));
        }
    }
    protected abstract void getExtraParts(ArrayList<PartCount> parts);
    /**
     * Checks if a block's placement rules are valid in a specific location.
     * <strong>Returns false for blocks without placement rules.</strong>
     * @param block The block to check
     * @param pos the position to check
     * @return true if the block has rules, and all rules are valid at the specified position
     */
    public boolean isValid(AbstractBlock block, BlockPos pos){
        AbstractBlock b = block.newInstance(pos);
        List<NCPFPlacementRule> rules = b.getRules();
        if(rules.isEmpty())return false;
        for(NCPFPlacementRule rule : rules){
            if(!rule.isValid(b, this)){
                return false;
            }
        }
        return true;
    }
    public boolean isValid(AbstractBlock block, BlockPos pos, T assumingBlock, BlockPos assumingPos){
        T was = getBlock(assumingPos);
        setBlockExact(assumingPos, assumingBlock);
        boolean ret = isValid(block, pos);
        setBlockExact(assumingPos, was);
        return ret;
    }
    public abstract String getDescriptionTooltip();
    public float get3DPreviewScale(){
        return 1;
    }
    @Deprecated
    public abstract Menu getResizeMenu(GUI gui, MenuEdit editor);
    @Deprecated
    public abstract void openVRResizeMenu(VRGUI gui, VRMenuEdit editor);
    public boolean areBlocksEqual(Multiblock other){
        if(!isShapeEqual(other))return false;
        boolean[] isEqual = new boolean[1];
        isEqual[0] = true;
        forEachPosition((pos) -> {
            if(!isEqual[0])return;
            AbstractBlock a = getBlock(pos);
            AbstractBlock b = other.getBlock(pos);
            if(a==b)return;//all good
            if(a==null||b==null)isEqual[0] = false;//if they were both null, a==b already caught it
            if(!a.isEqual(b))isEqual[0] = false;
        });
        return isEqual[0];
    }
    public ArrayList<Suggestor> getSuggestors(){
        ArrayList<Suggestor> suggestors = new ArrayList<>();
        getSuggestors(suggestors);
        return suggestors;
    }
    public abstract void getSuggestors(ArrayList<Suggestor> suggestors);
    public boolean isCalculated(){
        return calculated;
    }
    public Task getTask(){
        return calculateTask;
    }
    public ArrayList<EditorSpace<T>> getEditorSpaces(){
        ArrayList<EditorSpace<T>> spaces = new ArrayList<>();
        getEditorSpaces(spaces);
        return spaces;
    }
    public abstract void getEditorSpaces(ArrayList<EditorSpace<T>> editorSpaces);
    public void forEachPosition(Consumer<BlockPos> func){
        for(BlockGrid<T> grid : blockGrids){
            grid.getBoundingBox().forEachPosition(func);
        }
    }
    public BoundingBox getBoundingBox(){
        return getBoundingBox(true);
    }
    public BoundingBox getBoundingBox(boolean includeCasing){
        return BoundingBox.around(BlockGrid::getBoundingBox, blockGrids.toArray(BlockGrid[]::new));
    }
    public boolean contains(BlockPos pos){
        for(BlockGrid grid : blockGrids){
            if(grid.contains(pos))return true;
        }
        return false;
    }
    public String getDimensionsStr(){
        return Arrays.toString(dimensions);
    }
    public int getTotalVolume(){
        int volume = 0;
        for(BlockGrid grid : blockGrids){
            volume+=grid.getVolume();
        }
        return volume;
    }
    public void clearCaches(){
        forceRescan = true;
        groupCache.clear();
    }
    public abstract String getPreviewTexture();
    /**
     *initialize a new multiblock, filling it with default features
     */
    public void init(){}
    public int getVolume(){
        BoundingBox bbox = getBoundingBox();
        return bbox.getWidth()*bbox.getHeight()*bbox.getDepth();
    }
    private ArrayList<GraphLink> links = new ArrayList<>();
    private HashMap<AbstractBlock, String> graphBlocks = new HashMap<>();
    private HashMap<String, String> labels = new HashMap<>();
    public void generateCrazyGraph(){
        for(AbstractBlock b1 : getBlocks(true)){
            if(b1.getName().contains("Casing"))continue;
            if(b1.getName().contains("Glass"))continue;
            if(b1.getName().contains("Source"))continue;
            if(b1.getName().contains("Port"))continue;
            if(b1.getName().contains("Vent"))continue;
            for(Direction d : Direction.values()){
                if(contains(b1.pos.offset(d))){
                    AbstractBlock b2 = getBlock(b1.pos.offset(d));
                    if(b2==null)continue;
                    if(b2.getName().contains("Casing"))continue;
                    if(b2.getName().contains("Glass"))continue;
                    if(b2.getName().contains("Source"))continue;
                    if(b2.getName().contains("Port"))continue;
                    if(b2.getName().contains("Vent"))continue;
                    if(getGraphLink(b1, b2)==null&&(b1.canRequire(b2)||b2.canRequire(b1))){
                        links.add(new GraphLink(b1, b2));
                        if(!graphBlocks.containsKey(b1))graphBlocks.put(b1, genNewGraphName(b1));
                        if(!graphBlocks.containsKey(b2))graphBlocks.put(b2, genNewGraphName(b2));
                    }
                }
            }
        }
        for(String key : labels.keySet()){
            System.out.println(key+"[label=\""+labels.get(key)+"\"]");
        }
        for(GraphLink link : links){
            System.out.println(graphBlocks.get(link.b1)+" -- "+graphBlocks.get(link.b2));
        }
    }
    private String genNewGraphName(AbstractBlock b){
        int i = 1;
        String nam = StringUtil.superRemove(b.getName(), "Liquid", "Cooler", "Reactor", "Fuel", "Transparent", " ", "Heat Sink").trim();
        String name;
        do{
            name = nam+i;
            i++;
        }while(graphBlocks.values().contains(name));
        labels.put(name, nam);
        return name;
    }
    private GraphLink getGraphLink(AbstractBlock b1, AbstractBlock b2){
        for(GraphLink l : links){
            if(l.b1==b1&&l.b2==b2)return l;
            if(l.b2==b1&&l.b1==b2)return l;
        }
        return null;
    }
    public boolean supportsGeneration(){
        return false;
    }
    public abstract <T extends LiteMultiblock> T compile();
    public <T extends MultiblockDesign> T toDesign(){
        T design = convertToDesign();
        if(!metadata.isEmpty()){
            if(design.metadata==null)design.metadata = new MetadataModule();
            design.metadata.metadata.putAll(metadata);
        }
        return design;
    }
    public abstract <T extends MultiblockDesign> T convertToDesign();
    public NCPFElement[] getMultiblockRecipes(){
        return new NCPFElement[0];
    }
    public void setMultiblockRecipe(int recipeType, NCPFElement recipe){}
    public void applyMultiblockSymmetry(BlockPos pos, Consumer<BlockPos> consumer){
    }
    private static class GraphLink{
        private final AbstractBlock b1;
        private final AbstractBlock b2;
        public GraphLink(AbstractBlock b1, AbstractBlock b2){
            this.b1 = b1;
            this.b2 = b2;
        }
    }
}
