package net.ncplanner.plannerator.multiblock.overhaul.condenser;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.Arrays;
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
    public boolean isFullBlock(){
        return !isTube();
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
                tip += "\nTube Flow: ("+MathUtil.round(flowX, 2)+", "+MathUtil.round(flowY, 2)+", "+MathUtil.round(flowZ, 2)+")";
            }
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
        renderTube2D(renderer, x, y, width, height, alpha, axis==null?Axis.Y:axis);
        if(overlays!=null){
            for(EditorOverlay overlay : overlays){
                if(overlay.isActive())overlay.render(renderer, x, y, width, height, this, multiblock);
            }
        }
    }
    private void renderTube2D(PlanneratorRenderer renderer, float x, float y, float width, float height, float alpha, Axis axis){
        Axis xAxis = axis.get2DXAxis();
        Axis yAxis = axis.get2DYAxis();
        int idxRight = directionToIndex(Direction.get(xAxis.x, xAxis.y, xAxis.z));
        int idxLeft = oppositeIndex(idxRight);
        int idxDown = directionToIndex(Direction.get(yAxis.x, yAxis.y, yAxis.z));
        int idxUp = oppositeIndex(idxDown);
        int idxOut = directionToIndex(Direction.get(axis.x, axis.y, axis.z));
        int idxIn = oppositeIndex(idxOut);

        Image tex = getTexture();
        // Exact NuclearCraft model proportions: center hub is 2/16..14/16 (0.125..0.875)
        float c0 = TUBE_MIN, c1 = TUBE_MAX;

        renderer.setWhite(alpha);
        // 1. Draw tube center hub (2/16..14/16 at 1:1 UV scale so texels align seamlessly with open arms)
        drawRectOrTex(renderer, tex, x+width*c0, y+height*c0, x+width*c1, y+height*c1, c0, c0, c1, c1);

        // 2. Draw 2px-wide (7/16..9/16) connection bridge from the inner lattice (4/16 or 12/16) to the edge using 1:1 center texels
        float br0 = 7f/16f, br1 = 9f/16f;
        float lat0 = 4f/16f, lat1 = 12f/16f;
        float uMid0 = 6f/16f, uMid1 = 10f/16f;
        renderer.setWhite(alpha);
        if(isFaceOpen(idxLeft)){
            drawRectOrTex(renderer, tex, x, y+height*br0, x+width*lat0, y+height*br1, uMid0, br0, uMid1, br1);
        }
        if(isFaceOpen(idxRight)){
            drawRectOrTex(renderer, tex, x+width*lat1, y+height*br0, x+width, y+height*br1, uMid0, br0, uMid1, br1);
        }
        if(isFaceOpen(idxUp)){
            drawRectOrTex(renderer, tex, x+width*br0, y, x+width*br1, y+height*lat0, br0, uMid0, br1, uMid1);
        }
        if(isFaceOpen(idxDown)){
            drawRectOrTex(renderer, tex, x+width*br0, y+height*lat1, x+width*br1, y+height, br0, uMid0, br1, uMid1);
        }

        // 3. Out-of-plane open indicators (+axis = open pipe rim facing viewer, -axis = recessed pipe bore going down)
        if(isFaceOpen(idxOut)){
            renderer.setColor(new Color(32, 36, 42), alpha*0.95f);
            renderer.fillRect(x+width*0.28f, y+height*0.28f, x+width*0.72f, y+height*0.72f);
            renderer.setColor(new Color(210, 216, 224), alpha*0.95f);
            renderer.fillRect(x+width*0.34f, y+height*0.34f, x+width*0.66f, y+height*0.66f);
            renderer.setColor(new Color(52, 58, 66), alpha*0.95f);
            renderer.fillRect(x+width*0.40f, y+height*0.40f, x+width*0.60f, y+height*0.60f);
        }
        if(isFaceOpen(idxIn)){
            renderer.setColor(new Color(95, 102, 112), alpha*0.95f);
            renderer.fillRect(x+width*0.34f, y+height*0.34f, x+width*0.66f, y+height*0.66f);
            renderer.setColor(new Color(28, 32, 38), alpha*0.95f);
            renderer.fillRect(x+width*0.40f, y+height*0.40f, x+width*0.60f, y+height*0.60f);
        }

        // 4. Dangling face red warning markers
        boolean anyDangling = false;
        for(boolean d : danglingFace){
            if(d){anyDangling = true; break;}
        }
        if(anyDangling){
            renderer.setColor(Core.theme.getBlockColorOutlineInvalid(), alpha);
            float dt = Math.max(2f, width*0.09f);
            if(danglingFace[idxLeft])renderer.fillRect(x, y+height*0.25f, x+dt, y+height*0.75f);
            if(danglingFace[idxRight])renderer.fillRect(x+width-dt, y+height*0.25f, x+width, y+height*0.75f);
            if(danglingFace[idxUp])renderer.fillRect(x+width*0.25f, y, x+width*0.75f, y+dt);
            if(danglingFace[idxDown])renderer.fillRect(x+width*0.25f, y+height-dt, x+width*0.75f, y+height);
            if(danglingFace[idxOut]||danglingFace[idxIn]){
                renderer.fillRect(x+width*0.42f, y+height*0.42f, x+width*0.58f, y+height*0.58f);
            }
        }
        renderer.unbindTexture();
        renderer.setWhite();
    }
    private static void drawRectOrTex(PlanneratorRenderer renderer, Image tex, float x1, float y1, float x2, float y2, float u1, float v1, float u2, float v2){
        if(tex==null){
            renderer.setColor(new Color(190, 130, 85));
            renderer.fillRect(x1, y1, x2, y2);
        }else{
            renderer.drawImage(tex, x1, y1, x2, y2, u1, v1, u2, v2);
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
        Function<Direction, Boolean> allFaces = (d) -> true;
        float x0 = x+width*TUBE_MIN, x1 = x+width*TUBE_MAX;
        float y0 = y+height*TUBE_MIN, y1 = y+height*TUBE_MAX;
        float z0 = z+depth*TUBE_MIN, z1 = z+depth*TUBE_MAX;
        // Exact NuclearCraft 12x12x12 center core [2/16..14/16]
        renderer.drawCube(x0, y0, z0, x1, y1, z1, tex, allFaces);
        // Exact NuclearCraft 12x12x2 open face extensions
        if(isFaceOpen(FACE_DOWN))renderer.drawCube(x0, y, z0, x1, y0, z1, tex, allFaces);
        if(isFaceOpen(FACE_UP))renderer.drawCube(x0, y1, z0, x1, y+height, z1, tex, allFaces);
        if(isFaceOpen(FACE_NORTH))renderer.drawCube(x0, y0, z, x1, y1, z0, tex, allFaces);
        if(isFaceOpen(FACE_SOUTH))renderer.drawCube(x0, y0, z1, x1, y1, z+depth, tex, allFaces);
        if(isFaceOpen(FACE_WEST))renderer.drawCube(x, y0, z0, x0, y1, z1, tex, allFaces);
        if(isFaceOpen(FACE_EAST))renderer.drawCube(x1, y0, z0, x+width, y1, z1, tex, allFaces);
        if(overlays!=null)renderOverlay(renderer, x0, y0, z0, x1-x0, y1-y0, z1-z0, multiblock, allFaces);
        renderer.unbindTexture();
        renderer.setWhite();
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
    @Override
    public boolean isEqual(AbstractBlock other){
        if(!super.isEqual(other))return false;
        if(other instanceof Block){
            Block b = (Block)other;
            if(recipe==null?b.recipe!=null:!recipe.equals(b.recipe))return false;
            if(!Arrays.equals(tubeSettings, b.tubeSettings))return false;
        }
        return true;
    }
}
