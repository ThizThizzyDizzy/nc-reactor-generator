package net.ncplanner.plannerator.planner.gui.menu.component.editor;
import com.thizthizzydizzy.dizzyengine.DizzyEngine;
import com.thizthizzydizzy.dizzyengine.platform.Input;
import java.util.ArrayList;
import java.util.function.Consumer;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.BoundingBox;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksStateAction;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.HeatExchangerEditorHelper;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.OverhaulHeatExchanger;
import net.ncplanner.plannerator.multiblock.configuration.TextureManager;
import net.ncplanner.plannerator.multiblock.editor.Decal;
import net.ncplanner.plannerator.multiblock.editor.EditorSpace;
import net.ncplanner.plannerator.multiblock.editor.action.MSRAllShieldsAction;
import net.ncplanner.plannerator.multiblock.editor.action.MSRSourceAction;
import net.ncplanner.plannerator.multiblock.editor.action.MSRToggleAction;
import net.ncplanner.plannerator.multiblock.editor.action.PBRAllShieldsAction;
import net.ncplanner.plannerator.multiblock.editor.action.PBRSourceAction;
import net.ncplanner.plannerator.multiblock.editor.action.PBRToggleAction;
import net.ncplanner.plannerator.multiblock.editor.action.SFRAllShieldsAction;
import net.ncplanner.plannerator.multiblock.editor.action.SFRSourceAction;
import net.ncplanner.plannerator.multiblock.editor.action.SFRToggleAction;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksStateAction;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.CondenserEditorHelper;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
import net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.OverhaulMSR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.OverhaulSFR;
import net.ncplanner.plannerator.multiblock.overhaul.fusion.OverhaulFusionReactor;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.editor.overlay.EditorOverlay;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestion;
import net.ncplanner.plannerator.planner.gui.Component;
import net.ncplanner.plannerator.planner.gui.menu.MenuEdit;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulMSRConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulPBRConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulSFRConfiguration;
import static org.lwjgl.glfw.GLFW.*;
public class MenuComponentEditorGrid extends Component{
    private final Object synchronizer = new Object();
    private final Multiblock multiblock;
    public final int layer;
    public final MenuEdit editor;
    public int blockSize;
    public int[] mouseover;
    public double mouseoverSubX = 0.5;
    public double mouseoverSubY = 0.5;
    /** Disable hardware polling for tutorial grids driven by simulated cursor/button events. */
    public boolean usePhysicalMouseState = true;
    private static final int resonatingTime = 60;
    private static final float resonatingMin = .25f;
    private static final float resonatingMax = .5f;
    private float resonatingTick = 0;
    private float resonatingAlpha = 0;
    public final Axis axis;
    public final Axis xAxis;
    public final Axis yAxis;
    private final EditorSpace editorSpace;
    public final int x1;
    public final int y1;
    public final int x2;
    public final int y2;
    private final int blocksWide, blocksHigh;
    public MenuComponentEditorGrid(int x, int y, int blockSize, MenuEdit editor, Multiblock multiblock, EditorSpace editorSpace, int x1, int y1, int x2, int y2, Axis axis, int layer){
        super(x, y, blockSize*(x2-x1+1), blockSize*(y2-y1+1));
        this.multiblock = multiblock;
        this.axis = axis;
        this.layer = layer;
        this.editor = editor;
        this.blockSize = blockSize;
        this.editorSpace = editorSpace;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        blocksWide = x2-x1+1;
        blocksHigh = y2-y1+1;
        xAxis = axis.get2DXAxis();
        yAxis = axis.get2DYAxis();
    }
    @Override
    public void render2d(double deltaTime){
        if(usePhysicalMouseState&&Input.getMouseButton(DizzyEngine.window, GLFW_MOUSE_BUTTON_LEFT)==GLFW_RELEASE){
            editor.getSelectedTool(0).mouseReset(editorSpace, 0);
        }
        if(usePhysicalMouseState&&Input.getMouseButton(DizzyEngine.window, GLFW_MOUSE_BUTTON_RIGHT)==GLFW_RELEASE){
            editor.getSelectedTool(0).mouseReset(editorSpace, 1);
        }
        resonatingTick+=deltaTime*20;
        if(resonatingTick>resonatingTime)resonatingTick-=resonatingTime;
        resonatingAlpha = (float) (-Math.cos(2*Math.PI*resonatingTick/resonatingTime)/(2/(resonatingMax-resonatingMin))+(resonatingMax+resonatingMin)/2);
        super.render2d(deltaTime);
    }
    private void forEachMouseover(Consumer<BlockPos> func){
        BlockPos bmo = mouseover==null?null:gridToBlockCoords(mouseover[0], mouseover[1]);
        if(mouseover==null){
            for(Component comp : editor.multibwauk.components){
                if(comp instanceof MenuComponentEditorGrid){
                    MenuComponentEditorGrid grid = (MenuComponentEditorGrid)comp;
                    if(grid==this)continue;
                    if(grid.axis!=axis)continue;
                    if(grid.x1!=x1)continue;
                    if(grid.x2!=x2)continue;
                    if(grid.y1!=y1)continue;
                    if(grid.y2!=y2)continue;
                    if(grid.mouseover==null)continue;
                    bmo = grid.gridToBlockCoords(grid.mouseover[0], grid.mouseover[1]);
                    break;
                }
            }
        }
        if(bmo==null)return;
        editor.getSymmetry().apply(bmo, multiblock.getBoundingBox(), func);
    }
    @Override
    public void draw(double deltaTime){
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        synchronized(synchronizer){
            if(!isMouseFocused)mouseover = null;
            if(mouseover!=null){
                if(mouseover[0]<0||mouseover[1]<0||mouseover[0]>blocksWide-1||mouseover[1]>blocksHigh-1)mouseover = null;
            }
            blockSize = (int) Math.min(width/blocksWide, height/blocksHigh);
            renderer.setColor(Core.theme.getEditorBackgroundColor());
            renderer.fillRect(x,y,x+width,y+height);
            forEachMouseover((pos) -> {
                int[] coords = toMouseCoords(pos);
                if(coords==null)return;
                renderer.setColor(Core.theme.getEditorBackgroundMouseoverColor());
                renderer.fillRect(x+coords[0]*blockSize, y+coords[1]*blockSize, x+(coords[0]+1)*blockSize, y+(coords[1]+1)*blockSize);
            });
        }
        renderer.setColor(Core.theme.getEditorGridColor());
        for(int x = 0; x<=blocksWide; x++){
            float border = blockSize/32f;
            float X = this.x+x*blockSize;
            renderer.fillRect(X-(x==0?0:border), y, X+(x==blocksWide?0:border), y+height);
        }
        for(int y = 0; y<=blocksHigh; y++){
            float border = blockSize/32f;
            float Y = this.y+y*blockSize;
            renderer.fillRect(x, Y-(y==0?0:border), x+width, Y+(y==blocksHigh?0:border));
        }
        for(int x = 0; x<blocksWide; x++){
            for(int y = 0; y<blocksHigh; y++){
                BlockPos pos = new BlockPos(
                    (x+x1)*xAxis.x+(y+y1)*yAxis.x+layer*axis.x,
                    (x+x1)*xAxis.y+(y+y1)*yAxis.y+layer*axis.y,
                    (x+x1)*xAxis.z+(y+y1)*yAxis.z+layer*axis.z
                );
                if(!multiblock.contains(pos))continue;
                AbstractBlock block = multiblock.getBlock(pos);
                float X = this.x+x*blockSize;
                float Y = this.y+y*blockSize;
                if(block!=null){
                    block.render(renderer, X, Y, blockSize, blockSize, editor.overlays, multiblock, axis);
                    if(block.hasRecipes()&&block.getRecipe()==editor.getSelectedBlockRecipe(0)){
                        renderer.setColor(Core.theme.getSelectionColor(), resonatingAlpha);
                        renderer.fillRect(X, Y, X+blockSize, Y+blockSize);
                    }
                }
                if(block==null&&multiblock instanceof OverhaulHeatExchanger){
                    for(EditorOverlay overlay:editor.overlays){
                        if(overlay.isActive()&&overlay instanceof net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.HeatExchangerOverlay){
                            ((net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.HeatExchangerOverlay)overlay).renderEmpty(renderer,X,Y,blockSize,blockSize,pos,(OverhaulHeatExchanger)multiblock);
                        }
                    }
                }
                if(multiblock instanceof OverhaulFusionReactor&&((OverhaulFusionReactor)multiblock).getLocationCategory(pos)==OverhaulFusionReactor.LocationCategory.PLASMA){
                    renderer.setWhite();
                    renderer.drawImage(TextureManager.getImage("overhaul/fusion/plasma"), X, Y, X+blockSize, Y+blockSize);
                }
                if(Core.isControlPressed()&&editor.getSelectedTool(0).isEditTool()){
                    if(block==null||(Core.isShiftPressed()&&block.canBeQuickReplaced())){
                        if(editorSpace.isSpaceValid(editor.getSelectedBlock(0), pos)&&multiblock.isValid(editor.getSelectedBlock(0), pos)){
                            editor.getSelectedBlock(0).render(renderer, X, Y, blockSize, blockSize, null, resonatingAlpha, multiblock);
                        }
                    }
                }
                synchronized(multiblock.decals){
                    for(Object o : multiblock.decals){
                        Decal decal = (Decal)o;
                        if(decal.pos.equals(pos)){
                            decal.render(renderer, X, Y, blockSize);
                        }
                    }
                }
                for(EditorOverlay overlay : editor.overlays){
                    if(!overlay.isActive())continue;
                    for(Object o : overlay.decals){
                        Decal decal = (Decal)o;
                        if(decal.pos.equals(pos)){
                            decal.render(renderer, X, Y, blockSize);
                        }
                    }
                }
                if(isSelected(x, y)){
                    renderer.setColor(Core.theme.getSelectionColor(), .5f);
                    renderer.fillRect(X, Y, X+blockSize, Y+blockSize);
                    renderer.setColor(Core.theme.getSelectionColor());
                    float border = blockSize/8f;
                    boolean top = isSelected(x, y-1);
                    boolean right = isSelected(x+1, y);
                    boolean bottom = isSelected(x, y+1);
                    boolean left = isSelected(x-1, y);
                    if(!top||!left||!isSelected(x-1, y-1)){//top left
                        renderer.fillRect(X, Y, X+border, Y+border);
                    }
                    if(!top){//top
                        renderer.fillRect(X+border, Y, X+blockSize-border, Y+border);
                    }
                    if(!top||!right||!isSelected(x+1, y-1)){//top right
                        renderer.fillRect(X+blockSize-border, Y, X+blockSize, Y+border);
                    }
                    if(!right){//right
                        renderer.fillRect(X+blockSize-border, Y+border, X+blockSize, Y+blockSize-border);
                    }
                    if(!bottom||!right||!isSelected(x+1, y+1)){//bottom right
                        renderer.fillRect(X+blockSize-border, Y+blockSize-border, X+blockSize, Y+blockSize);
                    }
                    if(!bottom){//bottom
                        renderer.fillRect(X+border, Y+blockSize-border, X+blockSize-border, Y+blockSize);
                    }
                    if(!bottom||!left||!isSelected(x-1, y+1)){//bottom left
                        renderer.fillRect(X, Y+blockSize-border, X+border, Y+blockSize);
                    }
                    if(!left){//left
                        renderer.fillRect(X, Y+border, X+border, Y+blockSize-border);
                    }
                }
                {
                    boolean stl = false, st = false, str = false, sr = false, sbr = false, sb = false, sbl = false, sl = false, sg = false;
                    for(Suggestion s : editor.getSuggestions()){
                        if(affects(s, x, y)){
                            if(s.selected&&s.result!=null){
                                AbstractBlock b = s.result.getBlock(pos);
                                renderer.setWhite(resonatingAlpha+.5f);
                                if(b==null){
                                    renderer.fillRect(X, Y, X+blockSize, Y+blockSize);
                                }else{
                                    b.render(renderer, X, Y, blockSize, blockSize, null, resonatingAlpha+.5f, s.result);
                                }
                            }
                            renderer.setColor(Core.theme.getSuggestionOutlineColor());
                            if(s.selected)sg = true;
                            boolean top = affects(s, x, y-1);
                            boolean right = affects(s, x+1, y);
                            boolean bottom = affects(s, x, y+1);
                            boolean left = affects(s, x-1, y);
                            stl |= (!top||!left||!affects(s, x-1, y-1));
                            st |= (!top);
                            str |= (!top||!right||!affects(s, x+1, y-1));
                            sr |= (!right);
                            sbr |= (!bottom||!right||!affects(s, x+1, y+1));
                            sb |= (!bottom);
                            sbl |= (!bottom||!left||!affects(s, x-1, y+1));
                            sl |= (!left);
                        }
                    }
                    renderer.setColor(Core.theme.getSuggestionOutlineColor());
                    float border = blockSize/40f;
                    if(sg)border*=3;
                    if(stl)renderer.fillRect(X, Y, X+border, Y+border);
                    if(st)renderer.fillRect(X+border, Y, X+blockSize-border, Y+border);
                    if(str)renderer.fillRect(X+blockSize-border, Y, X+blockSize, Y+border);
                    if(sr)renderer.fillRect(X+blockSize-border, Y+border, X+blockSize, Y+blockSize-border);
                    if(sbr)renderer.fillRect(X+blockSize-border, Y+blockSize-border, X+blockSize, Y+blockSize);
                    if(sb)renderer.fillRect(X+border, Y+blockSize-border, X+blockSize-border, Y+blockSize);
                    if(sbl)renderer.fillRect(X, Y+blockSize-border, X+border, Y+blockSize);
                    if(sl)renderer.fillRect(X, Y+border, X+border, Y+blockSize-border);
                }
            }
        }
        editor.getSelectedTool(0).drawGhosts(renderer, editorSpace, x1, y1, x2, y2, blocksWide, blocksHigh, axis, layer, x, y, width, height, blockSize, (editor.getSelectedBlock(0)==null?null:editor.getSelectedBlock(0).getTexture()));
        synchronized(synchronizer){
            forEachMouseover((pos) -> {
                int[] coords = toMouseCoords(pos);
                if(coords==null)return;
                float X = this.x+coords[0]*blockSize;
                float Y = this.y+coords[1]*blockSize;
                float border = blockSize/8;
                renderer.setColor(Core.theme.getEditorMouseoverLightColor(), .6375f);
                renderer.fillRect(X, Y, X+border, Y+border);
                renderer.fillRect(X+blockSize-border, Y, X+blockSize, Y+border);
                renderer.fillRect(X, Y+blockSize-border, X+border, Y+blockSize);
                renderer.fillRect(X+blockSize-border, Y+blockSize-border, X+blockSize, Y+blockSize);
                renderer.setColor(Core.theme.getEditorMouseoverDarkColor(), .6375f);
                renderer.fillRect(X+border, Y, X+blockSize-border, Y+border);
                renderer.fillRect(X+border, Y+blockSize-border, X+blockSize-border, Y+blockSize);
                renderer.fillRect(X, Y+border, X+border, Y+blockSize-border);
                renderer.fillRect(X+blockSize-border, Y+border, X+blockSize, Y+blockSize-border);
            });
            if(multiblock instanceof OverhaulHeatExchanger&&editor.getSelectedTool(0).isEditTool()&&(HeatExchangerEditorHelper.isBaffleSelected(editor, 0)||Core.isShiftPressed())){
                MenuComponentEditorGrid hoveredGrid = mouseover!=null?this:null;
                if(hoveredGrid==null){
                    for(Component comp : editor.multibwauk.components){
                        if(comp instanceof MenuComponentEditorGrid){
                            MenuComponentEditorGrid grid = (MenuComponentEditorGrid)comp;
                            if(grid==this||grid.axis!=axis||grid.x1!=x1||grid.x2!=x2||grid.y1!=y1||grid.y2!=y2||grid.mouseover==null)continue;
                            hoveredGrid = grid;
                            break;
                        }
                    }
                }
                if(hoveredGrid!=null){
                    int[] mo = hoveredGrid.mouseover;
                    if(mo!=null){
                        OverhaulHeatExchanger hx = (OverhaulHeatExchanger)multiblock;
                        BlockPos bmo = hoveredGrid.gridToBlockCoords(mo[0], mo[1]);
                        boolean baffle = HeatExchangerEditorHelper.isBaffleSelected(editor, 0);
                        Direction targetFace = baffle?hoveredGrid.getTargetBaffleFace():hoveredGrid.getTargetTubeFace(Core.isControlPressed());
                        BoundingBox bbox = multiblock.getBoundingBox();
                        editor.getSymmetry().applyWithDirection(bmo, bbox.getWidth(), bbox.getHeight(), bbox.getDepth(), (pos, dirTransform) -> {
                            if(!hx.isInInterior(pos))return;
                            Direction mapped = targetFace==null?null:dirTransform.apply(targetFace);
                            if(mapped==null&&targetFace!=null)mapped = targetFace;
                            net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block hb = hx.getBlock(pos);
                            boolean isTube = hb!=null&&hb.isTube();
                            if(isTube&&mapped==null)return;
                            if(!baffle&&(!isTube||(!hb.isOpen(mapped)&&!HeatExchangerEditorHelper.canConnectTube(hx,pos,mapped))))return;
                            int[] coords = toMouseCoords(pos);
                            if(coords!=null){
                                if(baffle)HeatExchangerEditorHelper.drawBaffleTargetHighlight(renderer, this.x+coords[0]*blockSize, this.y+coords[1]*blockSize, blockSize, axis, mapped, isTube, false, 0.95f);
                                else HeatExchangerEditorHelper.drawTubeTargetHighlight(renderer, this.x+coords[0]*blockSize, this.y+coords[1]*blockSize, blockSize, axis, mapped);
                            }
                            if(isTube&&mapped!=null){
                                BlockPos nPos = pos.offset(mapped);
                                net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block nb = hx.isInInterior(nPos)?hx.getBlock(nPos):null;
                                if((nb!=null&&nb.isTube())||(baffle&&hx.isInInterior(nPos)&&(mapped.x*axis.x+mapped.y*axis.y+mapped.z*axis.z)!=0)){
                                    int[] nCoords = toMouseCoords(nPos);
                                    if(nCoords!=null){
                                        if(baffle)HeatExchangerEditorHelper.drawBaffleTargetHighlight(renderer, this.x+nCoords[0]*blockSize, this.y+nCoords[1]*blockSize, blockSize, axis, mapped.getOpposite(), true, false, 0.95f);
                                        else HeatExchangerEditorHelper.drawTubeTargetHighlight(renderer, this.x+nCoords[0]*blockSize, this.y+nCoords[1]*blockSize, blockSize, axis, mapped.getOpposite());
                                    }
                                }
                            }
                        });
                    }
                }
            }
            if(multiblock instanceof OverhaulCondenser&&editor.getSelectedTool(0).isEditTool()&&Core.isShiftPressed()){
                MenuComponentEditorGrid hoveredGrid = mouseover!=null?this:null;
                if(hoveredGrid==null){
                    for(Component comp : editor.multibwauk.components){
                        if(comp instanceof MenuComponentEditorGrid){
                            MenuComponentEditorGrid grid = (MenuComponentEditorGrid)comp;
                            if(grid==this||grid.axis!=axis||grid.x1!=x1||grid.x2!=x2||grid.y1!=y1||grid.y2!=y2||grid.mouseover==null)continue;
                            hoveredGrid = grid;
                            break;
                        }
                    }
                }
                if(hoveredGrid!=null){
                    int[] mo = hoveredGrid.mouseover;
                    if(mo!=null){
                        OverhaulCondenser condenser = (OverhaulCondenser)multiblock;
                        BlockPos bmo = hoveredGrid.gridToBlockCoords(mo[0], mo[1]);
                        Direction targetFace = hoveredGrid.getTargetTubeFace(Core.isControlPressed());
                        BoundingBox bbox = multiblock.getBoundingBox();
                        editor.getSymmetry().applyWithDirection(bmo, bbox.getWidth(), bbox.getHeight(), bbox.getDepth(), (pos, dirTransform) -> {
                            if(!condenser.isInInterior(pos))return;
                            Direction mapped = targetFace==null?null:dirTransform.apply(targetFace);
                            if(mapped==null&&targetFace!=null)mapped = targetFace;
                            net.ncplanner.plannerator.multiblock.overhaul.condenser.Block cb = condenser.getBlock(pos);
                            if(cb==null||!cb.isTube()||mapped==null)return;
                            if(!cb.isOpen(mapped)&&!CondenserEditorHelper.canConnectTube(condenser, pos, mapped))return;
                            int[] coords = toMouseCoords(pos);
                            if(coords!=null){
                                HeatExchangerEditorHelper.drawTubeTargetHighlight(renderer, this.x+coords[0]*blockSize, this.y+coords[1]*blockSize, blockSize, axis, mapped);
                            }
                            BlockPos nPos = pos.offset(mapped);
                            net.ncplanner.plannerator.multiblock.overhaul.condenser.Block nb = condenser.isInInterior(nPos)?condenser.getBlock(nPos):null;
                            if(nb!=null&&nb.isTube()){
                                int[] nCoords = toMouseCoords(nPos);
                                if(nCoords!=null){
                                    HeatExchangerEditorHelper.drawTubeTargetHighlight(renderer, this.x+nCoords[0]*blockSize, this.y+nCoords[1]*blockSize, blockSize, axis, mapped.getOpposite());
                                }
                            }
                        });
                    }
                }
            }
            if(mouseover!=null){
                float X = this.x+mouseover[0]*blockSize;
                float Y = this.y+mouseover[1]*blockSize;
                float border = blockSize/8;
                renderer.setColor(Core.theme.getEditorMouseoverLineColor(), 0.6375f);
                renderer.fillRect(this.x, Y+blockSize/2-border/2, X, Y+blockSize/2+border/2);
                renderer.fillRect(X+blockSize, Y+blockSize/2-border/2, this.x+this.width, Y+blockSize/2+border/2);
                renderer.fillRect(X+blockSize/2-border/2, this.y, X+blockSize/2+border/2, Y);
                renderer.fillRect(X+blockSize/2-border/2, Y+blockSize, X+blockSize/2+border/2, this.y+this.height);
            }
            for(Component comp : editor.multibwauk.components){
                if(multiblock instanceof OverhaulHeatExchanger||multiblock instanceof OverhaulCondenser)break;
                if(comp instanceof MenuComponentEditorGrid){
                    MenuComponentEditorGrid grid = (MenuComponentEditorGrid)comp;
                    if(grid==this)continue;
                    if(grid.axis!=axis)continue;
                    if(grid.x1!=x1)continue;
                    if(grid.x2!=x2)continue;
                    if(grid.y1!=y1)continue;
                    if(grid.y2!=y2)continue;
                    if(grid.mouseover==null)continue;
                    float X = this.x+grid.mouseover[0]*blockSize;
                    float Y = this.y+grid.mouseover[1]*blockSize;
                    float border = blockSize/6;
                    renderer.setColor(Core.theme.getEditorMouseoverLineColor(), 0.6375f);
                    renderer.fillRect(X+blockSize/2-border/2, Y+blockSize/2-border/2, X+blockSize/2+border/2, Y+blockSize/2+border/2);
                }
            }
        }
    }
    public BlockPos gridToBlockCoords(int sx, int sy){
        return rawToBlockCoords(sx+x1, sy+y1); // convert (0,0) grid-space to (x1,y1)
    }
    public BlockPos mouseToBlockCoords(double x, double y){
        int sx = Math.max(x1, Math.min(x2, x1+(int) (x/blockSize)));
        int sy = Math.max(y1, Math.min(y2, y1+(int) (y/blockSize)));
        return rawToBlockCoords(sx, sy);
    }
    public BlockPos rawToBlockCoords(int sx, int sy){
        int bx = sx*xAxis.x+sy*yAxis.x+layer*axis.x;
        int by = sx*xAxis.y+sy*yAxis.y+layer*axis.y;
        int bz = sx*xAxis.z+sy*yAxis.z+layer*axis.z;
        return new BlockPos(bx, by, bz);
    }
    public int[] toMouseCoords(BlockPos pos){
        int sx = xAxis.x*pos.x+xAxis.y*pos.y+xAxis.z*pos.z-x1;
        int sy = yAxis.x*pos.x+yAxis.y*pos.y+yAxis.z*pos.z-y1;
        if(axis.x!=0&&pos.x!=layer)return null;
        if(axis.y!=0&&pos.y!=layer)return null;
        if(axis.z!=0&&pos.z!=layer)return null;
        if(sx<0||sx>x2-x1)return null;
        if(sy<0||sy>y2-y1)return null;
        return new int[]{sx,sy};
    }
    private void updateMouseoverSub(double x, double y){
        if(blockSize<=0||Double.isNaN(x)||Double.isNaN(y))return;
        double sx = (x%blockSize)/blockSize;
        double sy = (y%blockSize)/blockSize;
        if(sx<0)sx+=1;
        if(sy<0)sy+=1;
        mouseoverSubX = sx;
        mouseoverSubY = sy;
    }
    /** Resolves which face of the hovered cell is targeted by the cursor sub-cell position for baffle painting. */
    public Direction getTargetBaffleFace(){
        return HeatExchangerEditorHelper.resolveSubCellFace(axis, mouseoverSubX, mouseoverSubY, Core.isShiftPressed());
    }
    public Direction getTargetTubeFace(boolean below){
        if(mouseoverSubX>=0.3&&mouseoverSubX<=0.7&&mouseoverSubY>=0.3&&mouseoverSubY<=0.7){
            return below?Direction.get(-axis.x,-axis.y,-axis.z):Direction.get(axis.x,axis.y,axis.z);
        }
        double dx=mouseoverSubX-.5, dy=mouseoverSubY-.5;
        return Math.abs(dx)>=Math.abs(dy)
                ?Direction.get(dx<0?-xAxis.x:xAxis.x,dx<0?-xAxis.y:xAxis.y,dx<0?-xAxis.z:xAxis.z)
                :Direction.get(dy<0?-yAxis.x:yAxis.x,dy<0?-yAxis.y:yAxis.y,dy<0?-yAxis.z:yAxis.z);
    }
    @Override
    public void onCursorMoved(double x, double y){
        super.onCursorMoved(x, y);
        synchronized(synchronizer){
            mouseover = new int[]{(int)x/blockSize,(int)y/blockSize};
            updateMouseoverSub(x, y);
        }
        if(usePhysicalMouseState&&Input.getMouseButton(DizzyEngine.window, GLFW_MOUSE_BUTTON_LEFT)==GLFW_PRESS)mouseDragged(x, y, 0);
        if(usePhysicalMouseState&&Input.getMouseButton(DizzyEngine.window, GLFW_MOUSE_BUTTON_RIGHT)==GLFW_PRESS)mouseDragged(x, y, 1);
        if(usePhysicalMouseState&&Input.getMouseButton(DizzyEngine.window, GLFW_MOUSE_BUTTON_MIDDLE)==GLFW_PRESS)mouseDragged(x, y, 2);
        if(Double.isNaN(x)||Double.isNaN(y)){
            return;
        }
        editor.getSelectedTool(0).mouseMoved(this, editorSpace, mouseToBlockCoords(x, y));
    }
    @Override
    public void onCursorExited(){
        super.onCursorExited();
        synchronized(synchronizer){
            if(mouseover!=null)editor.getSelectedTool(0).mouseMovedElsewhere(this, editorSpace);
            mouseover = null;
        }
    }
    @Override
    public void onMouseButton(double x, double y, int button, int action, int mods){
        super.onMouseButton(x, y, button, action, mods);
        synchronized(synchronizer){
            updateMouseoverSub(x, y);
        }
        BlockPos pos = mouseToBlockCoords(x, y);
        if(action==GLFW_PRESS){
            AbstractBlock block = multiblock.getBlock(pos);
            boolean didSomething = false;
            if(editor.getSelectedTool(0).isEditTool()&&Core.isShiftPressed()&&block!=null){
                if(multiblock instanceof OverhaulCondenser){
                    OverhaulCondenser condenser = (OverhaulCondenser)multiblock;
                    net.ncplanner.plannerator.multiblock.overhaul.condenser.Block b = (net.ncplanner.plannerator.multiblock.overhaul.condenser.Block)block;
                    if(button==GLFW_MOUSE_BUTTON_LEFT&&b.isTube()){
                        Direction targetDir = getTargetTubeFace(Core.isControlPressed());
                        SetblocksStateAction act = CondenserEditorHelper.buildToggleTubeFaceAction(condenser, pos, targetDir, editor.getSymmetry());
                        if(!act.isEmpty()){
                            editor.action(act, true);
                            didSomething = true;
                        }
                    }else if(b.isInlet()&&editor.getSelectedBlockRecipe(0)!=null){
                        net.ncplanner.plannerator.multiblock.overhaul.condenser.Block copy = (net.ncplanner.plannerator.multiblock.overhaul.condenser.Block)b.copy();
                        copy.setRecipe(editor.getSelectedBlockRecipe(0));
                        SetblocksStateAction act = new SetblocksStateAction().put(pos, copy);
                        editor.action(act, true);
                        didSomething = true;
                    }
                }
                if(multiblock instanceof OverhaulSFR){
                    net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block)block;
                    if(b.template.toggled!=null||b.template.unToggled!=null){
                        if(Core.isControlPressed()&&b.template.neutronShield!=null)editor.action(new SFRAllShieldsAction(!b.isToggled()), true);
                        else editor.action(new SFRToggleAction(b), true);
                        didSomething = true;
                    }
                    if(b.template.fuelCell!=null){
                        boolean self = b.fuel!=null&&b.fuel.stats.selfPriming;
                        if(!self){
                            ArrayList<net.ncplanner.plannerator.planner.ncpf.configuration.overhaulSFR.BlockElement> sources = new ArrayList<>();
                            for(net.ncplanner.plannerator.planner.ncpf.configuration.overhaulSFR.BlockElement possible : multiblock.getConfiguration().getConfiguration(OverhaulSFRConfiguration::new).blocks){
                                if(possible.neutronSource!=null)sources.add(possible);
                            }
                            sources.sort((o1, o2) -> {
                                return (int)((o1.neutronSource.efficiency-o2.neutronSource.efficiency)*10000);
                            });
                            int idx = sources.size()-1;
                            if(b.source!=null)idx = sources.indexOf(b.source.template)-1;
                            if(idx<-1)idx = sources.size()-1;
                            editor.action(new SFRSourceAction(b, idx==-1?null:sources.get(idx)), true);
                            didSomething = true;
                        }
                    }
                }
                if(multiblock instanceof OverhaulMSR){
                    net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block) block;
                    if(b.template.toggled!=null||b.template.unToggled!=null){
                        if(Core.isControlPressed()&&b.template.neutronShield!=null)editor.action(new MSRAllShieldsAction(!b.isToggled()), true);
                        else editor.action(new MSRToggleAction(b), true);
                        didSomething = true;
                    }
                    if(b.template.fuelVessel!=null){
                        boolean self = b.fuel!=null&&b.fuel.stats.selfPriming;
                        if(!self){
                            ArrayList<net.ncplanner.plannerator.planner.ncpf.configuration.overhaulMSR.BlockElement> sources = new ArrayList<>();
                            for(net.ncplanner.plannerator.planner.ncpf.configuration.overhaulMSR.BlockElement possible : multiblock.getConfiguration().getConfiguration(OverhaulMSRConfiguration::new).blocks){
                                if(possible.neutronSource!=null)sources.add(possible);
                            }
                            sources.sort((o1, o2) -> {
                                return (int)((o1.neutronSource.efficiency-o2.neutronSource.efficiency)*10000);
                            });
                            int idx = sources.size()-1;
                            if(b.source!=null)idx = sources.indexOf(b.source.template)-1;
                            if(idx<-1)idx = sources.size()-1;
                            editor.action(new MSRSourceAction(b, idx==-1?null:sources.get(idx)), true);
                            didSomething = true;
                        }
                    }
                }
                if(multiblock instanceof OverhaulPBR){
                    net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block) block;
                    if(b.template.toggled!=null||b.template.unToggled!=null){
                        boolean isShield = b.template.neutronShield!=null||(b.template.unToggled!=null&&b.template.unToggled.neutronShield!=null);
                        if(Core.isControlPressed()&&isShield)editor.action(new PBRAllShieldsAction(!b.isToggled()), true);
                        else editor.action(new PBRToggleAction(b), true);
                        didSomething = true;
                    }
                    if(b.template.fuelChamber!=null){
                        boolean self = b.fuel!=null&&b.fuel.stats.selfPriming;
                        if(!self){
                            ArrayList<net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement> sources = new ArrayList<>();
                            for(net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement possible : multiblock.getConfiguration().getConfiguration(OverhaulPBRConfiguration::new).blocks){
                                if(possible.neutronSource!=null)sources.add(possible);
                            }
                            sources.sort((o1, o2) -> {
                                return (int)((o1.neutronSource.efficiency-o2.neutronSource.efficiency)*10000);
                            });
                            int idx = sources.size()-1;
                            if(b.source!=null)idx = sources.indexOf(b.source.template)-1;
                            if(idx<-1)idx = sources.size()-1;
                            editor.action(new PBRSourceAction(b, idx==-1?null:sources.get(idx)), true);
                            didSomething = true;
                        }
                    }
                }
                if(multiblock instanceof OverhaulHeatExchanger){
                    OverhaulHeatExchanger hx = (OverhaulHeatExchanger)multiblock;
                    net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block b = (net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block)block;
                    if(button==GLFW_MOUSE_BUTTON_LEFT&&b.isTube()&&!HeatExchangerEditorHelper.isBaffleSelected(editor, 0)){
                        Direction targetDir = getTargetTubeFace(Core.isControlPressed());
                        SetblocksStateAction act = HeatExchangerEditorHelper.buildToggleTubeFaceAction(hx, pos, targetDir, editor.getSymmetry());
                        if(!act.isEmpty()){
                            editor.action(act, true);
                            didSomething = true;
                        }
                    }else if(b.isInlet()&&editor.getSelectedBlockRecipe(0)!=null){
                        net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block copy = (net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block)b.copy();
                        copy.setRecipe(editor.getSelectedBlockRecipe(0));
                        SetblocksStateAction act = new SetblocksStateAction().put(pos, copy);
                        editor.action(act, true);
                        didSomething = true;
                    }
                }
            }
            if(!didSomething){
                if(button==GLFW_MOUSE_BUTTON_MIDDLE){
                    editor.setSelectedBlock(block);
                }
                editor.getSelectedTool(0).mousePressed(this, editorSpace, pos, button);
            }
        }else{
            if(isMouseFocused)editor.getSelectedTool(0).mouseReleased(this, editorSpace, pos, button);
        }
    }
    public void mouseDragged(double x, double y, int button){
        if(button!=0&&button!=1)return;
        synchronized(synchronizer){
            updateMouseoverSub(x, y);
        }
        editor.getSelectedTool(0).mouseDragged(this, editorSpace, mouseToBlockCoords(x, y), button);
    }
    public boolean isSelected(int x, int y){
        x+=x1;
        y+=y1;
        if(x<x1||y<y1||x>x2||y>y2)return false;
        return editor.isSelected(0, rawToBlockCoords(x, y));
    }
    private boolean affects(Suggestion s, int x, int y){
        x+=x1;
        y+=y1;
        if(x<x1||y<y1||x>x2||y>y2)return false;
        return s.affects(rawToBlockCoords(x, y));
    }
    @Override
    public String getTooltip(){
        synchronized(synchronizer){
            if(mouseover==null)return null;
            BlockPos b = gridToBlockCoords(mouseover[0], mouseover[1]);
            if(!multiblock.contains(b))return null;
            AbstractBlock block = multiblock.getBlock(b);
            String tooltip = "";
            for(Object o : multiblock.decals){
                Decal decal = (Decal)o;
                if(decal.pos.equals(b)){
                    tooltip+=decal.getTooltip()+"\n";
                }
            }
            if(block==null){
                return tooltip.isEmpty()?null:tooltip;
            }else{
                return tooltip.isEmpty()?block.getTooltip(multiblock):(tooltip+"\n"+block.getTooltip(multiblock));
            }
        }
    }
    @Override
    public float getTooltipOffsetX(){
        synchronized(synchronizer){
            return mouseover!=null?mouseover[0]*blockSize:0;
        }
    }
    @Override
    public float getTooltipOffsetY(){
        synchronized(synchronizer){
            return mouseover!=null?(mouseover[1]+1)*blockSize:height;
        }
    }
}
