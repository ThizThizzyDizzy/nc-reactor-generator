package net.ncplanner.plannerator.planner.editor.tool;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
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
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.OverhaulHeatExchanger;
import net.ncplanner.plannerator.multiblock.symmetry.Symmetry;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.editor.Editor;
import net.ncplanner.plannerator.planner.gui.menu.component.editor.MenuComponentEditorGrid;
public class LineTool extends EditorTool{
    public LineTool(Editor editor, int id){
        super(editor, id);
    }
    private BlockPos leftDragStart;
    private BlockPos rightDragStart;
    private BlockPos leftDragEnd;
    private BlockPos rightDragEnd;
    private Direction leftBaffleFace;
    private Direction rightBaffleFace;
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, int themeIndex){
        renderer.setColor(Core.theme.getEditorToolTextColor(themeIndex));
        renderer.fillQuad(x+width*.25f, y+height*.875f, x+width*.125f, y+height*.75f, x+width*.875f, y+height*.25f, x+width*.75f, y+height*.125f);
    }
    @Override
    public void drawGhosts(PlanneratorRenderer renderer, EditorSpace editorSpace, int x1, int y1, int x2, int y2, int blocksWide, int blocksHigh, Axis axis, int layer, float x, float y, float width, float height, int blockSize, Image texture){
        if(HeatExchangerEditorHelper.isTubeSelected(editor, id)){
            OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
            if(leftDragEnd!=null&&leftDragStart!=null){
                HeatExchangerEditorHelper.drawTubeStrokeGhosts(renderer, hx, (Block)editor.getSelectedBlock(id), HeatExchangerEditorHelper.orthogonalLine(leftDragStart, leftDragEnd), editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
            }
            return;
        }
        if(CondenserEditorHelper.isTubeSelected(editor, id)){
            OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
            if(leftDragEnd!=null&&leftDragStart!=null){
                CondenserEditorHelper.drawTubeStrokeGhosts(renderer, condenser, (net.ncplanner.plannerator.multiblock.overhaul.condenser.Block)editor.getSelectedBlock(id), CondenserEditorHelper.orthogonalLine(leftDragStart, leftDragEnd), editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
            }
            return;
        }
        if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
            OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
            if(leftDragEnd!=null&&leftDragStart!=null){
                ArrayList<BlockPos> line = new ArrayList<>();
                raytrace(leftDragStart, leftDragEnd, line::add);
                HeatExchangerEditorHelper.drawBaffleGhosts(renderer, hx, (Block)editor.getSelectedBlock(id), line, leftBaffleFace, false, editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
            }
            if(rightDragEnd!=null&&rightDragStart!=null){
                ArrayList<BlockPos> line = new ArrayList<>();
                raytrace(rightDragStart, rightDragEnd, line::add);
                HeatExchangerEditorHelper.drawBaffleGhosts(renderer, hx, (Block)editor.getSelectedBlock(id), line, rightBaffleFace, true, editor.getSymmetry(), editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
            }
            return;
        }
        BoundingBox bbox = editor.getMultiblock().getBoundingBox();
        renderer.setWhite(.5f);
        if(leftDragEnd!=null&&leftDragStart!=null)raytrace(leftDragStart, leftDragEnd, (pos) -> {
            if(!editorSpace.isSpaceValid(editor.getSelectedBlock(id), pos))return;
            Axis xAxis = axis.get2DXAxis();
            Axis yAxis = axis.get2DYAxis();
            int sx = pos.x*xAxis.x+pos.y*xAxis.y+pos.z*xAxis.z-x1;
            int sy = pos.x*yAxis.x+pos.y*yAxis.y+pos.z*yAxis.z-y1;
            int sz = pos.x*axis.x+pos.y*axis.y+pos.z*axis.z;
            if(sz!=layer)return;
            if(sx<0||sx>x2)return;
            if(sy<0||sy>y2)return;
            renderer.drawImage(texture, x+sx*blockSize, y+sy*blockSize, x+(sx+1)*blockSize, y+(sy+1)*blockSize);
        }, editor.getSymmetry(), bbox.getWidth(), bbox.getHeight(), bbox.getDepth());
        renderer.setColor(Core.theme.getEditorBackgroundColor(), .5f);
        if(rightDragEnd!=null&&rightDragStart!=null)raytrace(rightDragStart, rightDragEnd, (pos) -> {
            Axis xAxis = axis.get2DXAxis();
            Axis yAxis = axis.get2DYAxis();
            int sx = pos.x*xAxis.x+pos.y*xAxis.y+pos.z*xAxis.z-x1;
            int sy = pos.x*yAxis.x+pos.y*yAxis.y+pos.z*yAxis.z-y1;
            int sz = pos.x*axis.x+pos.y*axis.y+pos.z*axis.z;
            if(sz!=layer)return;
            if(sx<0||sx>x2)return;
            if(sy<0||sy>y2)return;
            renderer.fillRect(x+sx*blockSize, y+sy*blockSize, x+(sx+1)*blockSize, y+(sy+1)*blockSize);
        }, editor.getSymmetry(), bbox.getWidth(), bbox.getHeight(), bbox.getDepth());
        renderer.setWhite();
    }
    @Override
    public void drawVRGhosts(PlanneratorRenderer renderer, EditorSpace editorSpace, float x, float y, float z, float width, float height, float depth, float blockSize, Image texture){
        BoundingBox bbox = editor.getMultiblock().getBoundingBox();
        renderer.setColor(Core.theme.getEditorBackgroundColor(), .5f);
        float border = blockSize/64;
        if(leftDragEnd!=null&&leftDragStart!=null)raytrace(leftDragStart, leftDragEnd, (pos) -> {
            if(!editorSpace.isSpaceValid(editor.getSelectedBlock(id), pos))return;
            renderer.drawCube(x+pos.x*blockSize-border, y+pos.y*blockSize-border, z+pos.z*blockSize-border, x+(pos.x+1)*blockSize+border, y+(pos.y+1)*blockSize+border, z+(pos.z+1)*blockSize+border, texture);
        }, editor.getSymmetry(), bbox.getWidth(), bbox.getHeight(), bbox.getDepth());
        renderer.setWhite(.5f);
        if(rightDragEnd!=null&&rightDragStart!=null)raytrace(rightDragStart, rightDragEnd, (pos) -> {
            if(editor.getMultiblock().getBlock(pos)==null)return;
            renderer.drawCube(x+pos.x*blockSize-border, y+pos.y*blockSize-border, z+pos.z*blockSize-border, x+(pos.x+1)*blockSize+border, y+(pos.y+1)*blockSize+border, z+(pos.z+1)*blockSize+border, null);
        }, editor.getSymmetry(), bbox.getWidth(), bbox.getHeight(), bbox.getDepth());
        renderer.setWhite();
    }
    @Override
    public void mouseReset(EditorSpace editorSpace, int button){
        if(button==0){leftDragStart = leftDragEnd = null; leftBaffleFace = null;}
        if(button==1){rightDragStart = rightDragEnd = null; rightBaffleFace = null;}
    }
    @Override
    public void mousePressed(Object obj, EditorSpace editorSpace, BlockPos pos, int button){
        if(button==0){
            leftDragStart = leftDragEnd = pos;
            if(HeatExchangerEditorHelper.isBaffleSelected(editor, id))leftBaffleFace = targetFaceFrom(obj);
        }
        if(button==1){
            rightDragStart = rightDragEnd = pos;
            if(HeatExchangerEditorHelper.isBaffleSelected(editor, id))rightBaffleFace = targetFaceFrom(obj);
        }
    }
    private Direction targetFaceFrom(Object obj){
        if(obj instanceof MenuComponentEditorGrid)return ((MenuComponentEditorGrid)obj).getTargetBaffleFace();
        return Core.isShiftPressed()?Direction.NY:Direction.PY;
    }
    @Override
    public void mouseReleased(Object obj, EditorSpace editorSpace, BlockPos pos, int button){
        if(button==0&&leftDragStart!=null){
            if(HeatExchangerEditorHelper.isTubeSelected(editor, id)){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                List<BlockPos> line = HeatExchangerEditorHelper.orthogonalLine(leftDragStart, pos);
                SetblocksStateAction act = HeatExchangerEditorHelper.buildTubeStrokeAction(hx, (Block)editor.getSelectedBlock(id), line, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(CondenserEditorHelper.isTubeSelected(editor, id)){
                OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
                List<BlockPos> line = CondenserEditorHelper.orthogonalLine(leftDragStart, pos);
                SetblocksStateAction act = CondenserEditorHelper.buildTubeStrokeAction(condenser, (net.ncplanner.plannerator.multiblock.overhaul.condenser.Block)editor.getSelectedBlock(id), line, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BlockPos> line = new ArrayList<>();
                raytrace(leftDragStart, pos, line::add);
                Direction face = leftBaffleFace!=null?leftBaffleFace:targetFaceFrom(obj);
                SetblocksStateAction act = HeatExchangerEditorHelper.buildBafflePaintAction(hx, (Block)editor.getSelectedBlock(id), line, face, false, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else{
                SetblocksAction set = new SetblocksAction(editor.getSelectedBlock(id));
                raytrace(leftDragStart, pos, (p) -> {
                    if(editorSpace.isSpaceValid(set.block, p))set.add(p);
                });
                set.symmetrize(editor.getMultiblock(), editor.getSymmetry());
                if(!set.isEmpty())editor.setblocks(id, set);
            }
        }
        if(button==1&&rightDragStart!=null){
            if(HeatExchangerEditorHelper.isBaffleSelected(editor, id)){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BlockPos> line = new ArrayList<>();
                raytrace(rightDragStart, pos, line::add);
                Direction face = rightBaffleFace!=null?rightBaffleFace:targetFaceFrom(obj);
                SetblocksStateAction act = HeatExchangerEditorHelper.buildBafflePaintAction(hx, (Block)editor.getSelectedBlock(id), line, face, true, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(editor.getMultiblock() instanceof OverhaulHeatExchanger){
                OverhaulHeatExchanger hx = (OverhaulHeatExchanger)editor.getMultiblock();
                ArrayList<BlockPos> cells = new ArrayList<>();
                raytrace(rightDragStart, pos, cells::add);
                SetblocksStateAction act = HeatExchangerEditorHelper.buildTubeEraseAction(hx, cells, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else if(editor.getMultiblock() instanceof OverhaulCondenser){
                OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
                ArrayList<BlockPos> cells = new ArrayList<>();
                raytrace(rightDragStart, pos, cells::add);
                SetblocksStateAction act = CondenserEditorHelper.buildTubeEraseAction(condenser, cells, editor.getSymmetry(), editor, id);
                if(!act.isEmpty())editor.action(act, true);
            }else{
                SetblocksAction set = new SetblocksAction(null);
                raytrace(rightDragStart, pos, set::add);
                set.symmetrize(editor.getMultiblock(), editor.getSymmetry());
                if(!set.isEmpty())editor.setblocks(id, set);
            }
        }
        mouseReset(editorSpace, button);
    }
    @Override
    public void mouseDragged(Object obj, EditorSpace editorSpace, BlockPos pos, int button){
        if(button==0)leftDragEnd = pos;
        if(button==1)rightDragEnd = pos;
    }
    @Override
    public boolean isEditTool(){
        return true;
    }
    @Override
    public String getTooltip(){
        return "Line tool (L)\nUse this tool to draw blocks in a line through the multiblock\nHold CTRL to only place blocks where they are valid";
    }
    @Override
    public void mouseMoved(Object obj, EditorSpace editorSpace, BlockPos pos){}
    @Override
    public void mouseMovedElsewhere(Object obj, EditorSpace editorSpace){}
    private Iterable<BlockPos> symmetrize(ArrayList<BlockPos> leftSelectedBlocks, Symmetry symmetry){
        HashSet<BlockPos> set = new HashSet<>();
        BoundingBox bbox = editor.getMultiblock().getBoundingBox();
        leftSelectedBlocks.forEach((t) -> {
            symmetry.apply(t, bbox.getWidth(), bbox.getHeight(), bbox.getDepth(), set::add);
        });
        return set;
    }
}
