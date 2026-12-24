package net.ncplanner.plannerator.planner.editor.tool;
import java.util.ArrayList;
import java.util.HashSet;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.BoundingBox;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.editor.EditorSpace;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksAction;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksStateAction;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.CondenserEditorHelper;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.HeatExchangerEditorHelper;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.HeatExchangerEditorHelper.BaffleTarget;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.OverhaulHeatExchanger;
import net.ncplanner.plannerator.multiblock.symmetry.Symmetry;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.editor.Editor;
import net.ncplanner.plannerator.planner.gui.menu.component.editor.MenuComponentEditorGrid;
public class PencilTool extends EditorTool{
    public PencilTool(Editor editor, int id){
        super(editor, id);
    }
    private BlockPos leftDragStart;
    private Object leftStart = null;
    private BlockPos rightDragStart;
    private Object rightStart = null;
    private ArrayList<BlockPos> leftSelectedBlocks = new ArrayList<>();
    private ArrayList<BlockPos> rightSelectedBlocks = new ArrayList<>();
    private ArrayList<BaffleTarget> leftBaffleTargets = new ArrayList<>();
    private ArrayList<BaffleTarget> rightBaffleTargets = new ArrayList<>();
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, int themeIndex){
        renderer.setColor(Core.theme.getEditorToolTextColor(themeIndex));
        renderer.drawElement("pencil", x, y, width, height);
    }
    @Override
    public void mouseReset(EditorSpace editorSpace, int button){
        if(button==0&&leftDragStart==null)return;
        if(button==1&&rightDragStart==null)return;
        mouseReleased(null, editorSpace, null, button);//allow you to release outside the editor grid and still place blocks
    }
    @Override
    public void mousePressed(Object obj, EditorSpace editorSpace, BlockPos pos, int button){
        AbstractBlock selected = editor.getSelectedBlock(id);
        if(button==0){
            synchronized(leftSelectedBlocks){
                if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
                    Direction face = targetFaceFrom(obj);
                    if(editorSpace.isSpaceValid(selected, pos))addBaffleTarget(leftBaffleTargets, pos, face);
                }else if(editorSpace.isSpaceValid(selected, pos)||isHXPortTouch(pos)||CondenserEditorHelper.isPortTouch(editor, id, pos)){
                    leftSelectedBlocks.add(pos);
                }
                leftDragStart = pos;
                leftStart = obj;
            }
        }
        if(button==1){
            synchronized(rightSelectedBlocks){
                if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
                    Direction face = targetFaceFrom(obj);
                    addBaffleTarget(rightBaffleTargets, pos, face);
                }else{
                    rightSelectedBlocks.add(pos);
                }
                rightDragStart = pos;
                rightStart = obj;
            }
        }
    }
    @Override
    public void mouseReleased(Object obj, EditorSpace editorSpace, BlockPos pos, int button){
        if(button==0){
            if(HeatExchangerEditorHelper.isTubeSelected(editor, id)){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BlockPos> stroke;
                synchronized(leftSelectedBlocks){
                    stroke = new ArrayList<>(leftSelectedBlocks);
                }
                SetblocksStateAction act = HeatExchangerEditorHelper.buildTubeStrokeAction(hx, (Block)editor.getSelectedBlock(id), stroke, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(CondenserEditorHelper.isTubeSelected(editor, id)){
                OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
                ArrayList<BlockPos> stroke;
                synchronized(leftSelectedBlocks){
                    stroke = new ArrayList<>(leftSelectedBlocks);
                }
                SetblocksStateAction act = CondenserEditorHelper.buildTubeStrokeAction(condenser, (net.ncplanner.plannerator.multiblock.overhaul.condenser.Block)editor.getSelectedBlock(id), stroke, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BaffleTarget> targets;
                synchronized(leftSelectedBlocks){
                    targets = new ArrayList<>(leftBaffleTargets);
                }
                SetblocksStateAction act = HeatExchangerEditorHelper.buildBaffleTargetsAction(hx, (Block)editor.getSelectedBlock(id), targets, false, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else{
                SetblocksAction set = new SetblocksAction(editor.getSelectedBlock(id));
                synchronized(leftSelectedBlocks){
                    for(BlockPos p : leftSelectedBlocks){
                        set.add(p);
                    }
                }
                set.symmetrize(editor.getMultiblock(), editor.getSymmetry());
                if(!set.isEmpty())editor.setblocks(id, set);
            }
        }
        if(button==1){
            if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BaffleTarget> targets;
                synchronized(rightSelectedBlocks){
                    targets = new ArrayList<>(rightBaffleTargets);
                }
                SetblocksStateAction act = HeatExchangerEditorHelper.buildBaffleTargetsAction(hx, (Block)editor.getSelectedBlock(id), targets, true, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(editor.getMultiblock() instanceof OverhaulHeatExchanger){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BlockPos> cells;
                synchronized(rightSelectedBlocks){
                    cells = new ArrayList<>(rightSelectedBlocks);
                }
                SetblocksStateAction act = HeatExchangerEditorHelper.buildTubeEraseAction(hx, cells, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(editor.getMultiblock() instanceof OverhaulCondenser){
                OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
                ArrayList<BlockPos> cells;
                synchronized(rightSelectedBlocks){
                    cells = new ArrayList<>(rightSelectedBlocks);
                }
                SetblocksStateAction act = CondenserEditorHelper.buildTubeEraseAction(condenser, cells, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else{
                SetblocksAction set = new SetblocksAction(null);
                synchronized(rightSelectedBlocks){
                    for(BlockPos p : rightSelectedBlocks){
                        set.add(p);
                    }
                }
                set.symmetrize(editor.getMultiblock(), editor.getSymmetry());
                if(!set.isEmpty())editor.setblocks(id, set);
            }
        }
        if(button==0){
            leftDragStart = null;
            leftStart = null;
            synchronized(leftSelectedBlocks){
                leftSelectedBlocks.clear();
                leftBaffleTargets.clear();
            }
        }
        if(button==1){
            rightDragStart = null;
            rightStart = null;
            synchronized(rightSelectedBlocks){
                rightSelectedBlocks.clear();
                rightBaffleTargets.clear();
            }
        }
    }
    @Override
    public void mouseDragged(Object obj, EditorSpace editorSpace, BlockPos pos, int button){
        if(button==0){
            boolean hxTubeMode = HeatExchangerEditorHelper.isTubeSelected(editor, id);
            boolean condenserTubeMode = CondenserEditorHelper.isTubeSelected(editor, id);
            boolean tubeMode = hxTubeMode||condenserTubeMode;
            boolean baffleMode = HeatExchangerEditorHelper.isBaffleSelected(editor, id);
            if(obj!=leftStart){
                // Preserve cross-layer connection when dragging tubes or baffles to an adjacent layer!
                if(tubeMode&&leftDragStart!=null&&BlockPos.taxicabDistance(leftDragStart, pos)==1){
                    leftStart = obj;
                }else if(baffleMode&&leftDragStart!=null&&BlockPos.taxicabDistance(leftDragStart, pos)==1){
                    Direction between = Direction.get(leftDragStart, pos);
                    synchronized(leftSelectedBlocks){
                        if(between!=null&&editorSpace.isSpaceValid(editor.getSelectedBlock(id), leftDragStart)){
                            addBaffleTarget(leftBaffleTargets, leftDragStart, between);
                        }
                    }
                    leftDragStart = pos;
                    leftStart = obj;
                    return;
                }else{
                    leftDragStart = pos;
                    leftStart = obj;
                    if(tubeMode&&(editorSpace.isSpaceValid(editor.getSelectedBlock(id), pos)||isHXPortTouch(pos)||CondenserEditorHelper.isPortTouch(editor, id, pos))){
                        synchronized(leftSelectedBlocks){
                            if(leftSelectedBlocks.isEmpty()||!leftSelectedBlocks.get(leftSelectedBlocks.size()-1).equals(pos)){
                                leftSelectedBlocks.add(pos);
                            }
                        }
                    }
                }
            }
            if(leftDragStart!=null){
                if(baffleMode){
                    Direction face = targetFaceFrom(obj);
                    synchronized(leftSelectedBlocks){
                        if(leftDragStart.equals(pos)){
                            if(editorSpace.isSpaceValid(editor.getSelectedBlock(id), pos))addBaffleTarget(leftBaffleTargets, pos, face);
                        }else{
                            raytrace(leftDragStart, pos, (P) -> {
                                if(P.equals(leftDragStart))return;
                                if(editorSpace.isSpaceValid(editor.getSelectedBlock(id), P))addBaffleTarget(leftBaffleTargets, P, face);
                            }, false);
                            if(editorSpace.isSpaceValid(editor.getSelectedBlock(id), pos))addBaffleTarget(leftBaffleTargets, pos, face);
                        }
                    }
                    leftDragStart = pos;
                    return;
                }
                if(leftDragStart.equals(pos))return;
                if(tubeMode){
                    for(BlockPos P : (condenserTubeMode?CondenserEditorHelper.orthogonalLine(leftDragStart, pos):HeatExchangerEditorHelper.orthogonalLine(leftDragStart, pos))){
                        if(P.equals(leftDragStart))continue;
                        if(!editorSpace.isSpaceValid(editor.getSelectedBlock(id), P)&&!isHXPortTouch(P)&&!CondenserEditorHelper.isPortTouch(editor, id, P))continue;
                        synchronized(leftSelectedBlocks){
                            if(!leftSelectedBlocks.isEmpty()&&leftSelectedBlocks.get(leftSelectedBlocks.size()-1).equals(P))continue;
                            leftSelectedBlocks.add(P);
                        }
                    }
                }else{
                    raytrace(leftDragStart, pos, (P) -> {
                        if(P.equals(leftDragStart))return;
                        if(!editorSpace.isSpaceValid(editor.getSelectedBlock(id), P))return;
                        synchronized(leftSelectedBlocks){
                            for(BlockPos p : leftSelectedBlocks){
                                if(p.equals(P))return;
                            }
                            leftSelectedBlocks.add(P);
                        }
                    });
                }
                leftDragStart = pos;
            }
        }
        if(button==1){
            boolean baffleMode = HeatExchangerEditorHelper.isBaffleSelected(editor, id);
            if(obj!=rightStart){
                if(baffleMode&&rightDragStart!=null&&BlockPos.taxicabDistance(rightDragStart, pos)==1){
                    Direction between = Direction.get(rightDragStart, pos);
                    synchronized(rightSelectedBlocks){
                        if(between!=null)addBaffleTarget(rightBaffleTargets, rightDragStart, between);
                    }
                    rightDragStart = pos;
                    rightStart = obj;
                    return;
                }
                rightDragStart = pos;
                rightStart = obj;
            }
            if(rightDragStart!=null){
                if(baffleMode){
                    Direction face = targetFaceFrom(obj);
                    synchronized(rightSelectedBlocks){
                        if(rightDragStart.equals(pos)){
                            addBaffleTarget(rightBaffleTargets, pos, face);
                        }else{
                            raytrace(rightDragStart, pos, (P) -> {
                                if(P.equals(rightDragStart))return;
                                addBaffleTarget(rightBaffleTargets, P, face);
                            }, false);
                            addBaffleTarget(rightBaffleTargets, pos, face);
                        }
                    }
                    rightDragStart = pos;
                    return;
                }
                if(rightDragStart.equals(pos))return;
                raytrace(rightDragStart, pos, (P) -> {
                    if(P.equals(rightDragStart))return;
                    synchronized(rightSelectedBlocks){
                        for(BlockPos p : rightSelectedBlocks){
                            if(p.equals(P))return;
                        }
                        rightSelectedBlocks.add(P);
                    }
                }, false);
                rightDragStart = pos;
            }
        }
    }
    @Override
    public boolean isEditTool(){
        return true;
    }
    @Override
    public void drawGhosts(PlanneratorRenderer renderer, EditorSpace editorSpace, int x1, int y1, int x2, int y2, int blocksWide, int blocksHigh, Axis axis, int layer, float x, float y, float width, float height, int blockSize, Image texture){
        if(HeatExchangerEditorHelper.isTubeSelected(editor, id)){
            OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
            synchronized(leftSelectedBlocks){
                if(!leftSelectedBlocks.isEmpty()){
                    HeatExchangerEditorHelper.drawTubeStrokeGhosts(renderer, hx, (Block)editor.getSelectedBlock(id), leftSelectedBlocks, editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
                }
            }
        }else if(CondenserEditorHelper.isTubeSelected(editor, id)){
            OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
            synchronized(leftSelectedBlocks){
                if(!leftSelectedBlocks.isEmpty()){
                    CondenserEditorHelper.drawTubeStrokeGhosts(renderer, condenser, (net.ncplanner.plannerator.multiblock.overhaul.condenser.Block)editor.getSelectedBlock(id), leftSelectedBlocks, editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
                }
            }
        }else if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
            OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
            synchronized(leftSelectedBlocks){
                if(!leftBaffleTargets.isEmpty()){
                    HeatExchangerEditorHelper.drawBaffleTargetGhosts(renderer, hx, (Block)editor.getSelectedBlock(id), leftBaffleTargets, false, editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
                }
            }
            synchronized(rightSelectedBlocks){
                if(!rightBaffleTargets.isEmpty()){
                    HeatExchangerEditorHelper.drawBaffleTargetGhosts(renderer, hx, (Block)editor.getSelectedBlock(id), rightBaffleTargets, true, editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
                }
            }
            return;
        }else{
        renderer.setWhite(.5f);
        synchronized(leftSelectedBlocks){
            for(BlockPos p : symmetrize(leftSelectedBlocks, editor.getSymmetry())){
                Axis xAxis = axis.get2DXAxis();
                Axis yAxis = axis.get2DYAxis();
                int sx = p.x*xAxis.x+p.y*xAxis.y+p.z*xAxis.z-x1;
                int sy = p.x*yAxis.x+p.y*yAxis.y+p.z*yAxis.z-y1;
                int sz = p.x*axis.x+p.y*axis.y+p.z*axis.z;
                if(sz!=layer)continue;
                if(sx<0||sx>x2)continue;
                if(sy<0||sy>y2)continue;
                renderer.drawImage(texture, x+sx*blockSize, y+sy*blockSize, x+(sx+1)*blockSize, y+(sy+1)*blockSize);
            }
        }
        }
        renderer.setColor(Core.theme.getEditorBackgroundColor(), .5f);
        synchronized(rightSelectedBlocks){
            for(BlockPos p : symmetrize(rightSelectedBlocks, editor.getSymmetry())){
                Axis xAxis = axis.get2DXAxis();
                Axis yAxis = axis.get2DYAxis();
                int sx = p.x*xAxis.x+p.y*xAxis.y+p.z*xAxis.z-x1;
                int sy = p.x*yAxis.x+p.y*yAxis.y+p.z*yAxis.z-y1;
                int sz = p.x*axis.x+p.y*axis.y+p.z*axis.z;
                if(sz!=layer)continue;
                if(sx<0||sx>x2)continue;
                if(sy<0||sy>y2)continue;
                renderer.fillRect(x+sx*blockSize, y+sy*blockSize, x+(sx+1)*blockSize, y+(sy+1)*blockSize);
            }
        }
        renderer.setWhite();
    }
    @Override
    public void drawVRGhosts(PlanneratorRenderer renderer, EditorSpace editorSpace, float x, float y, float z, float width, float height, float depth, float blockSize, Image texture){
        renderer.setWhite(.5f);
        float border = blockSize/64;
        synchronized(leftSelectedBlocks){
            for(BlockPos p : symmetrize(leftSelectedBlocks, editor.getSymmetry())){
                renderer.drawCube(x+p.x*blockSize-border, y+p.y*blockSize-border, z+p.z*blockSize-border, x+(p.x+1)*blockSize+border, y+(p.y+1)*blockSize+border, z+(p.z+1)*blockSize+border, texture);
            }
        }
        renderer.setColor(Core.theme.getEditorBackgroundColor(), .5f);
        synchronized(rightSelectedBlocks){
            for(BlockPos p : symmetrize(rightSelectedBlocks, editor.getSymmetry())){
                if(editor.getMultiblock().getBlock(p)==null)continue;
                renderer.drawCube(x+p.x*blockSize-border, y+p.y*blockSize-border, z+p.z*blockSize-border, x+(p.x+1)*blockSize+border, y+(p.y+1)*blockSize+border, z+(p.z+1)*blockSize+border, null);
            }
        }
        renderer.setWhite();
    }
    @Override
    public String getTooltip(){
        return "Pencil tool (P)\nUse this tool to draw blocks one at a time\nHold CTRL to only place blocks where they are valid";
    }
    @Override
    public void mouseMoved(Object obj, EditorSpace editorSpace, BlockPos pos){}
    @Override
    public void mouseMovedElsewhere(Object obj, EditorSpace editorSpace){
        leftStart = rightStart = null;
    }
    private Direction targetFaceFrom(Object obj){
        if(obj instanceof MenuComponentEditorGrid){
            return ((MenuComponentEditorGrid)obj).getTargetBaffleFace();
        }
        return Core.isShiftPressed()?Direction.NY:Direction.PY;
    }
    private static void addBaffleTarget(ArrayList<BaffleTarget> list, BlockPos pos, Direction face){
        if(pos==null)return;
        BaffleTarget t = new BaffleTarget(pos, face);
        if(!list.contains(t))list.add(t);
    }
    private boolean isHXPortTouch(BlockPos pos){
        if(!HeatExchangerEditorHelper.isTubeSelected(editor, id))return false;
        OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
        Block existing = hx.getBlock(pos);
        return existing!=null&&(existing.isInlet()||existing.isOutlet());
    }
    private Iterable<BlockPos> symmetrize(ArrayList<BlockPos> blocks, Symmetry symmetry){
        HashSet<BlockPos> set = new HashSet<>();
        BoundingBox bbox = editor.getMultiblock().getBoundingBox();
        blocks.forEach((t) -> {
            symmetry.apply(t, bbox.getWidth(), bbox.getHeight(), bbox.getDepth(), (pos) -> {
                set.add(pos);
            });
        });
        return set;
    }
}
