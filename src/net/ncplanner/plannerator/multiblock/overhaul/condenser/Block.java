package net.ncplanner.plannerator.multiblock.overhaul.condenser;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.configuration.IBlockRecipe;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.MathUtil;
import net.ncplanner.plannerator.planner.editor.overlay.EditorOverlay;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
public class Block extends AbstractBlock{
    public static final int FACE_DOWN = 0;
    public static final int FACE_UP = 1;
    public static final int FACE_NORTH = 2;
    public static final int FACE_SOUTH = 3;
    public static final int FACE_WEST = 4;
    public static final int FACE_EAST = 5;
    public static final String[] FACE_NAMES = {"Down", "Up", "North", "South", "West", "East"};
    public BlockElement template;
    public CondenserRecipe recipe;
    /** Six face settings indexed 0..5 = down, up, north, south, west, east. Values: 0=closed, 1=open, 2=closed_baffle, 3=open_baffle. */
    public byte[] tubeSettings = new byte[6];
    public boolean valid;
    public boolean useful;
    public boolean[] danglingFace = new boolean[6];
    public double flowX, flowY, flowZ;
    public boolean hasFlow;
    public OverhaulCondenser.TubeNetwork network;
    public Block(NCPFConfigurationContainer configuration, BlockPos pos, BlockElement template){
        super(configuration, pos);
        if(template==null)throw new IllegalArgumentException("Cannot create null block!");
        this.template = template;
    }
    public static boolean isFaceOpen(byte setting){
        return (setting&1)!=0;
    }
    public static boolean hasBaffle(byte setting){
        return (setting&2)!=0;
    }
    public static Direction indexToDirection(int idx){
        switch(idx){
            case FACE_DOWN: return Direction.NY;
            case FACE_UP: return Direction.PY;
            case FACE_NORTH: return Direction.NZ;
            case FACE_SOUTH: return Direction.PZ;
            case FACE_WEST: return Direction.NX;
            case FACE_EAST: return Direction.PX;
            default: throw new IllegalArgumentException("Invalid face index: "+idx);
        }
    }
    public static int directionToIndex(Direction dir){
        switch(dir){
            case NY: return FACE_DOWN;
            case PY: return FACE_UP;
            case NZ: return FACE_NORTH;
            case PZ: return FACE_SOUTH;
            case NX: return FACE_WEST;
            case PX: return FACE_EAST;
            default: throw new IllegalArgumentException("Invalid direction: "+dir);
        }
    }
    public static int oppositeIndex(int idx){
        return idx^1;
    }
    public boolean isFaceOpen(int idx){
        return isFaceOpen(tubeSettings[idx]);
    }
    public void setFaceOpen(int idx, boolean open){
        tubeSettings[idx] = (byte)((tubeSettings[idx]&~1)|(open?1:0));
    }
    public boolean isOpen(Direction dir){
        return dir!=null&&isFaceOpen(directionToIndex(dir));
    }
    public void setOpen(Direction dir, boolean open){
        if(dir!=null)setFaceOpen(directionToIndex(dir), open);
    }
    @Override
    public boolean isNativeMultipart(){
        return isTube();
    }
    @Override
    public AbstractBlock newInstance(BlockPos pos){
        Block b = new Block(getConfiguration(), pos, template);
        b.recipe = recipe;
        b.tubeSettings = Arrays.copyOf(tubeSettings, 6);
        return b;
    }
    @Override
    public void copyProperties(AbstractBlock other){
        Block o = (Block)other;
        o.recipe = recipe;
        o.tubeSettings = Arrays.copyOf(tubeSettings, 6);
        o.valid = valid;
        o.useful = useful;
        o.danglingFace = Arrays.copyOf(danglingFace, 6);
        o.flowX = flowX;
        o.flowY = flowY;
        o.flowZ = flowZ;
        o.hasFlow = hasFlow;
        o.network = network;
    }
    @Override
    public NCPFElement getTemplate(){
        return template;
    }
    @Override
    public void clearData(){
        valid = false;
        useful = false;
        Arrays.fill(danglingFace, false);
        flowX = flowY = flowZ = 0;
        hasFlow = false;
        network = null;
    }
    @Override
    public String getTooltip(Multiblock multiblock){
        String tip = getName();
        if(isController())tip += "\nController "+(valid?"Valid":"Invalid");
        else if(isInlet()){
            tip += "\nInlet "+(valid?"Valid":"Invalid");
            if(network!=null){
                tip += "\nTube Network #"+network.id;
                if(recipe!=null)tip += "\nRecipe: "+recipe.getDisplayName();
            }else{
                tip += "\nShell Reservoir Inlet";
            }
        }else if(isOutlet()){
            tip += "\nOutlet "+(valid?"Valid":"Invalid");
            if(network!=null)tip += "\nTube Network #"+network.id;
            else tip += "\nShell Reservoir Outlet";
        }else if(isPort()){
            tip += "\nPort "+(valid?"Valid":"Invalid");
        }else if(isCasing()){
            tip += "\nCasing "+(valid?"Valid":"Invalid");
        }
        if(isTube()){
            tip += "\nHeat Transfer Coefficient: "+MathUtil.round(template.tube.heatTransferCoefficient, 2);
            tip += "\nStatus: "+(valid?(useful?"Active (Useful)":"Valid (Idle)"):"Invalid");
            if(network!=null)tip += "\nNetwork #"+network.id;
            StringBuilder openFaces = new StringBuilder();
            for(int i = 0; i<6; i++){
                if(isFaceOpen(i)){
                    if(openFaces.length()>0)openFaces.append(", ");
                    openFaces.append(FACE_NAMES[i]);
                    if(danglingFace[i])openFaces.append(" (Dangling!)");
                }
            }
            tip += "\nOpen Faces: "+(openFaces.length()==0?"None":openFaces.toString());
            if(hasFlow){
                tip += "\nFlow: ("+MathUtil.round(flowX, 2)+", "+MathUtil.round(flowY, 2)+", "+MathUtil.round(flowZ, 2)+")";
            }
            tip += "\nShift+Click edge to toggle N/S/E/W\nShift+LClick/RClick center for Up/Down";
        }
        return tip;
    }
    public boolean isController(){
        return template.controller!=null;
    }
    public boolean isInlet(){
        return template.inlet!=null;
    }
    public boolean isOutlet(){
        return template.outlet!=null;
    }
    public boolean isPort(){
        return template.port!=null;
    }
    public boolean isTube(){
        return template.tube!=null;
    }
    public boolean isCasing(){
        return template.casing!=null||isController()||isInlet()||isOutlet()||isPort();
    }
    public static final float TUBE_MIN = 2f/16f;
    public static final float TUBE_MAX = 14f/16f;
    private static final WeakHashMap<Image, Image[]> TUBE_SUBIMAGE_CACHE = new WeakHashMap<>();
    private static Image[] getTubeSubimages(Image tex){
        if(tex==null)return null;
        synchronized(TUBE_SUBIMAGE_CACHE){
            Image[] cached = TUBE_SUBIMAGE_CACHE.get(tex);
            if(cached!=null)return cached;
            int w = tex.getWidth();
            int h = tex.getHeight();
            int x0 = Math.max(1, Math.round(w*TUBE_MIN));
            int y0 = Math.max(1, Math.round(h*TUBE_MIN));
            int x1 = Math.min(w-1, Math.round(w*TUBE_MAX));
            int y1 = Math.min(h-1, Math.round(h*TUBE_MAX));
            int cw = Math.max(1, x1-x0);
            int ch = Math.max(1, y1-y0);
            Image[] subs = new Image[]{
                tex.getSubimage(x0, y0, cw, ch),        // 0: 12x12 center core
                tex.getSubimage(x0, 0, cw, y0),         // 1: 12x2 north arm
                tex.getSubimage(x0, y1, cw, h-y1),      // 2: 12x2 south arm
                tex.getSubimage(0, y0, x0, ch),         // 3: 2x12 west arm
                tex.getSubimage(x1, y0, w-x1, ch)       // 4: 2x12 east arm
            };
            TUBE_SUBIMAGE_CACHE.put(tex, subs);
            return subs;
        }
    }
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, ArrayList<EditorOverlay> overlays, float alpha, Multiblock multiblock){
        render(renderer, x, y, width, height, overlays, alpha, multiblock, Axis.Y);
    }
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, ArrayList<EditorOverlay> overlays, float alpha, Multiblock multiblock, Axis axis){
        if(!isTube()){
            super.render(renderer, x, y, width, height, overlays, alpha, multiblock);
            return;
        }
        Axis ax = axis==null?Axis.Y:axis;
        Axis xAxis = ax.get2DXAxis();
        Axis yAxis = ax.get2DYAxis();
        int idxRight = directionToIndex(Direction.get(xAxis.x, xAxis.y, xAxis.z));
        int idxLeft = oppositeIndex(idxRight);
        int idxDown = directionToIndex(Direction.get(yAxis.x, yAxis.y, yAxis.z));
        int idxUp = oppositeIndex(idxDown);
        int idxOut = directionToIndex(Direction.get(ax.x, ax.y, ax.z));
        int idxIn = oppositeIndex(idxOut);

        Image tex = getTexture();
        float x0 = x+width*TUBE_MIN;
        float y0 = y+height*TUBE_MIN;
        float x1 = x+width*TUBE_MAX;
        float y1 = y+height*TUBE_MAX;
        if(tex==null){
            renderer.setColor(new Color(255, 0, 255), alpha);
            renderer.fillRect(x0, y0, x1, y1);
        }else{
            Image[] subs = getTubeSubimages(tex);
            renderer.setWhite(alpha);
            // 12x12 center core (1:1 pixel ratio, no squishing)
            renderer.drawImage(subs[0], x0, y0, x1, y1);
            // Open in-plane arms (2/16 x 12/16 each, exact 1:1 sub-rectangles)
            if(isFaceOpen(idxUp))renderer.drawImage(subs[1], x0, y, x1, y0);
            if(isFaceOpen(idxDown))renderer.drawImage(subs[2], x0, y1, x1, y+height);
            if(isFaceOpen(idxLeft))renderer.drawImage(subs[3], x, y0, x0, y1);
            if(isFaceOpen(idxRight))renderer.drawImage(subs[4], x1, y0, x+width, y1);
        }
        // Dangling face warning strips
        Color dangCol = new Color(255, 64, 64);
        float warn = Math.max(2f, width/16f);
        if(danglingFace[idxUp]){renderer.setColor(dangCol, 0.9f*alpha);renderer.fillRect(x0, y, x1, y+warn);}
        if(danglingFace[idxDown]){renderer.setColor(dangCol, 0.9f*alpha);renderer.fillRect(x0, y+height-warn, x1, y+height);}
        if(danglingFace[idxLeft]){renderer.setColor(dangCol, 0.9f*alpha);renderer.fillRect(x, y0, x+warn, y1);}
        if(danglingFace[idxRight]){renderer.setColor(dangCol, 0.9f*alpha);renderer.fillRect(x+width-warn, y0, x+width, y1);}
        // Inset out-of-plane (+axis / -axis) connection markers inside the 12x12 core (never overlapping side edges)
        if(isFaceOpen(idxOut)){
            float ux0 = x+width*(4.5f/16f), uy0 = y+height*(4.5f/16f);
            float ux1 = x+width*(7.5f/16f), uy1 = y+height*(7.5f/16f);
            renderer.setColor(new Color(20, 28, 34), 0.75f*alpha);
            renderer.fillRect(ux0, uy0, ux1, uy1);
            renderer.setColor(danglingFace[idxOut]?dangCol:new Color(140, 235, 180), 0.95f*alpha);
            float pad = Math.max(1f, width*0.03f);
            renderer.fillRect(ux0+pad, uy0+pad, ux1-pad, uy1-pad);
        }
        if(isFaceOpen(idxIn)){
            float dx0 = x+width*(8.5f/16f), dy0 = y+height*(8.5f/16f);
            float dx1 = x+width*(11.5f/16f), dy1 = y+height*(11.5f/16f);
            renderer.setColor(new Color(20, 28, 34), 0.75f*alpha);
            renderer.fillRect(dx0, dy0, dx1, dy1);
            renderer.setColor(danglingFace[idxIn]?dangCol:new Color(235, 195, 110), 0.95f*alpha);
            float pad = Math.max(1f, width*0.03f);
            renderer.fillRect(dx0+pad, dy0+pad, dx1-pad, dy1-pad);
        }
        if(overlays!=null){
            for(EditorOverlay overlay : overlays){
                if(overlay.isActive())overlay.render(renderer, x, y, width, height, this, multiblock);
            }
        }
    }
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float z, float width, float height, float depth, ArrayList<EditorOverlay> overlays, float alpha, Multiblock multiblock, Function<Direction, Boolean> faceRenderFunc){
        if(!isTube()){
            super.render(renderer, x, y, z, width, height, depth, overlays, alpha, multiblock, faceRenderFunc);
            return;
        }
        Image tex = getTexture();
        if(tex==null)renderer.setColor(Core.theme.getBlockUnknownColor(), alpha);
        else renderer.setWhite(alpha);
        float x0 = x+width*TUBE_MIN, x1 = x+width*TUBE_MAX;
        float y0 = y+height*TUBE_MIN, y1 = y+height*TUBE_MAX;
        float z0 = z+depth*TUBE_MIN, z1 = z+depth*TUBE_MAX;
        // Exact NuclearCraft 12x12x12 center core [2/16..14/16], culling faces where an open arm attaches
        renderer.drawCube(x0, y0, z0, x1, y1, z1, tex, (dir) -> !isFaceOpen(directionToIndex(dir)));
        // Exact NuclearCraft 12x12x2 open face extensions
        if(isFaceOpen(FACE_DOWN))renderer.drawCube(x0, y, z0, x1, y0, z1, tex, (dir) -> dir!=Direction.PY);
        if(isFaceOpen(FACE_UP))renderer.drawCube(x0, y1, z0, x1, y+height, z1, tex, (dir) -> dir!=Direction.NY);
        if(isFaceOpen(FACE_NORTH))renderer.drawCube(x0, y0, z, x1, y1, z0, tex, (dir) -> dir!=Direction.PZ);
        if(isFaceOpen(FACE_SOUTH))renderer.drawCube(x0, y0, z1, x1, y1, z+depth, tex, (dir) -> dir!=Direction.NZ);
        if(isFaceOpen(FACE_WEST))renderer.drawCube(x, y0, z0, x0, y1, z1, tex, (dir) -> dir!=Direction.PX);
        if(isFaceOpen(FACE_EAST))renderer.drawCube(x1, y0, z0, x+width, y1, z1, tex, (dir) -> dir!=Direction.NX);
        if(overlays!=null)renderOverlay(renderer, x0, y0, z0, x1-x0, y1-y0, z1-z0, multiblock, faceRenderFunc);
    }
    @Override
    public void renderOverlay(PlanneratorRenderer renderer, float x, float y, float z, float width, float height, float depth, Multiblock multiblock, Function<Direction, Boolean> faceRenderFunc){
        if(!isValid()){
            drawOutline(renderer, x, y, z, width, height, depth, Core.theme.getBlockColorOutlineInvalid(), faceRenderFunc);
        }
    }
    @Override
    public boolean isValid(){
        return valid;
    }
    @Override
    public boolean isActive(){
        return isTube()?useful:valid;
    }
    @Override
    public boolean isCore(){
        return isTube();
    }
    @Override
    public boolean canRequire(AbstractBlock other){
        return false;
    }
    @Override
    public boolean canGroup(){
        return isTube();
    }
    @Override
    public boolean canBeQuickReplaced(){
        return isTube();
    }
    @Override
    public AbstractBlock copy(){
        Block copy = new Block(getConfiguration(), pos, template);
        copyProperties(copy);
        return copy;
    }
    @Override
    public ArrayList<? extends IBlockRecipe> getRecipes(){
        return new ArrayList<>(template.recipes);
    }
    @Override
    public NCPFElement getRecipe(){
        return recipe;
    }
    @Override
    public void setRecipe(NCPFElement recipe){
        if(template.inlet!=null)this.recipe = (CondenserRecipe)recipe;
    }
}
