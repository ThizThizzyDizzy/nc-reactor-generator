package net.ncplanner.plannerator.multiblock.overhaul.condenser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.BoundingBox;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksStateAction;
import net.ncplanner.plannerator.multiblock.symmetry.Symmetry;
import net.ncplanner.plannerator.planner.editor.Editor;
/** Native tube drawing & editing helpers for Overhaul Condensers, shared by Pencil, Line, and Rectangle tools. */
public final class CondenserEditorHelper{
    private CondenserEditorHelper(){}
    public static boolean isTubeSelected(Editor editor, int id){
        if(!(editor.getMultiblock() instanceof OverhaulCondenser))return false;
        AbstractBlock b = editor.getSelectedBlock(id);
        return b instanceof Block&&((Block)b).isTube();
    }
    public static boolean isPortTouch(Editor editor, int id, BlockPos pos){
        if(!isTubeSelected(editor, id)||pos==null)return false;
        OverhaulCondenser condenser = (OverhaulCondenser)editor.getMultiblock();
        if(!condenser.contains(pos))return false;
        Block existing = condenser.getBlock(pos);
        return existing!=null&&(existing.isInlet()||existing.isOutlet());
    }
    /** Builds an undoable batch action for a connected tube stroke (Pencil or Line), connecting touched inlets/outlets. */
    public static SetblocksStateAction buildTubeStrokeAction(OverhaulCondenser condenser, Block tubeTemplate, List<BlockPos> stroke, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(stroke==null||stroke.isEmpty())return action;
        BoundingBox bbox = condenser.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();

        Map<BlockPos, Block> staged = new LinkedHashMap<>();

        for(BlockPos rawPos : stroke){
            symmetry.applyWithDirection(rawPos, w, h, d, (pos, dirTransform) -> {
                if(!condenser.isInInterior(pos))return;
                if(editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                getOrStageTube(condenser, staged, pos, tubeTemplate);
            });
        }

        for(int i = 0; i<stroke.size()-1; i++){
            BlockPos aRaw = stroke.get(i);
            BlockPos bRaw = stroke.get(i+1);
            if(BlockPos.taxicabDistance(aRaw, bRaw)!=1)continue;
            Direction rawDir = Direction.get(aRaw, bRaw);
            if(rawDir==null)continue;

            symmetry.applyWithDirection(aRaw, w, h, d, (aPos, dirTransform) -> {
                Direction dir = dirTransform.apply(rawDir);
                if(dir==null)return;
                BlockPos bPos = aPos.offset(dir);
                if(!condenser.contains(aPos)||!condenser.contains(bPos))return;
                boolean aInterior = condenser.isInInterior(aPos)&&(!editor.hasSelection(id)||editor.isSelected(id, aPos));
                boolean bInterior = condenser.isInInterior(bPos)&&(!editor.hasSelection(id)||editor.isSelected(id, bPos));
                Block aExisting = condenser.getBlock(aPos);
                Block bExisting = condenser.getBlock(bPos);

                if(aInterior&&bInterior){
                    Block ta = getOrStageTube(condenser, staged, aPos, tubeTemplate);
                    Block tb = getOrStageTube(condenser, staged, bPos, tubeTemplate);
                    ta.setOpen(dir, true);
                    tb.setOpen(dir.getOpposite(), true);
                }else if(aInterior&&(bExisting!=null&&(bExisting.isInlet()||bExisting.isOutlet()))){
                    Block ta = getOrStageTube(condenser, staged, aPos, tubeTemplate);
                    ta.setOpen(dir, true);
                }else if(bInterior&&(aExisting!=null&&(aExisting.isInlet()||aExisting.isOutlet()))){
                    Block tb = getOrStageTube(condenser, staged, bPos, tubeTemplate);
                    tb.setOpen(dir.getOpposite(), true);
                }
            });
        }

        for(Map.Entry<BlockPos, Block> e : staged.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** Builds an undoable batch action placing/replacing tubes across a set of cells (e.g. Rectangle) while preserving existing tube face settings. */
    public static SetblocksStateAction buildTubeSetAction(OverhaulCondenser condenser, Block tubeTemplate, List<BlockPos> cells, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(cells==null||cells.isEmpty())return action;
        BoundingBox bbox = condenser.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();
        Map<BlockPos, Block> staged = new LinkedHashMap<>();
        for(BlockPos rawPos : cells){
            symmetry.applyWithDirection(rawPos, w, h, d, (pos, dirTransform) -> {
                if(!condenser.isInInterior(pos))return;
                if(editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                getOrStageTube(condenser, staged, pos, tubeTemplate);
            });
        }
        for(Map.Entry<BlockPos, Block> e : staged.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** Builds an undoable batch action erasing tubes/ports and closing surviving neighbor tube openings. */
    public static SetblocksStateAction buildTubeEraseAction(OverhaulCondenser condenser, List<BlockPos> eraseCells, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(eraseCells==null||eraseCells.isEmpty())return action;
        BoundingBox bbox = condenser.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();

        Set<BlockPos> toErase = new LinkedHashSet<>();
        for(BlockPos rawPos : eraseCells){
            symmetry.apply(rawPos, w, h, d, (pos) -> {
                if(!condenser.contains(pos))return;
                if(editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                toErase.add(pos);
            });
        }

        Map<BlockPos, Block> neighborUpdates = new LinkedHashMap<>();
        for(BlockPos pos : toErase){
            Block existing = condenser.getBlock(pos);
            if(existing!=null&&(existing.isTube()||existing.isInlet()||existing.isOutlet())){
                for(Direction dir : Direction.values()){
                    BlockPos nPos = pos.offset(dir);
                    if(toErase.contains(nPos)||!condenser.isInInterior(nPos))continue;
                    Block neighbor = neighborUpdates.containsKey(nPos)?neighborUpdates.get(nPos):condenser.getBlock(nPos);
                    if(neighbor!=null&&neighbor.isTube()&&neighbor.isOpen(dir.getOpposite())){
                        Block copy = (Block)neighbor.copy();
                        copy.setOpen(dir.getOpposite(), false);
                        neighborUpdates.put(nPos, copy);
                    }
                }
            }
            action.put(pos, null);
        }
        for(Map.Entry<BlockPos, Block> e : neighborUpdates.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** Symmetry-aware single face connection toggle on a tube (and its adjacent tube's opposite face if present). */
    public static SetblocksStateAction buildToggleTubeFaceAction(OverhaulCondenser condenser, BlockPos pos, Direction dir, Symmetry symmetry){
        SetblocksStateAction action = new SetblocksStateAction();
        Block tube = condenser.getBlock(pos);
        if(tube==null||!tube.isTube()||dir==null)return action;
        boolean newOpen = !tube.isOpen(dir);
        BoundingBox bbox = condenser.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();
        Map<BlockPos, Block> staged = new LinkedHashMap<>();
        symmetry.applyWithDirection(pos, w, h, d, (p, dirTransform) -> {
            Direction md = dirTransform.apply(dir);
            if(md==null)return;
            Block t = staged.containsKey(p)?staged.get(p):condenser.getBlock(p);
            if(t==null||!t.isTube())return;
            if(newOpen&&!canConnectTube(condenser, p, md))return;
            Block tc = (Block)t.copy();
            tc.setOpen(md, newOpen);
            staged.put(p, tc);

            BlockPos np = p.offset(md);
            if(!condenser.contains(np))return;
            Block nt = staged.containsKey(np)?staged.get(np):condenser.getBlock(np);
            if(nt!=null&&nt.isTube()){
                Block ntc = (Block)nt.copy();
                ntc.setOpen(md.getOpposite(), newOpen);
                staged.put(np, ntc);
            }
        });
        for(Map.Entry<BlockPos, Block> e : staged.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** A tube may open only into another tube or a casing inlet/outlet. */
    public static boolean canConnectTube(OverhaulCondenser condenser, BlockPos pos, Direction dir){
        if(dir==null)return false;
        BlockPos np = pos.offset(dir);
        if(!condenser.contains(np))return false;
        Block neighbor = condenser.getBlock(np);
        return neighbor!=null&&(neighbor.isTube()||(!condenser.isInInterior(neighbor.pos)&&(neighbor.isInlet()||neighbor.isOutlet())));
    }
    private static Block getOrStageTube(OverhaulCondenser condenser, Map<BlockPos, Block> staged, BlockPos pos, Block tubeTemplate){
        Block b = staged.get(pos);
        if(b!=null)return b;
        Block existing = condenser.getBlock(pos);
        if(existing!=null&&existing.isTube()){
            if(existing.template==tubeTemplate.template){
                b = (Block)existing.copy();
            }else{
                b = new Block(condenser.getConfiguration(), pos, tubeTemplate.template);
                System.arraycopy(existing.tubeSettings, 0, b.tubeSettings, 0, 6);
            }
        }else{
            b = new Block(condenser.getConfiguration(), pos, tubeTemplate.template);
        }
        staged.put(pos, b);
        return b;
    }
    /** Draws 2D ghost preview for a connected tube stroke (Pencil or Line). */
    public static void drawTubeStrokeGhosts(PlanneratorRenderer renderer, OverhaulCondenser condenser, Block tubeTemplate, List<BlockPos> stroke, Symmetry symmetry, Editor editor, int id, int x1, int y1, int x2, int y2, Axis axis, int layer, float x, float y, int blockSize){
        if(stroke==null||stroke.isEmpty())return;
        SetblocksStateAction preview = buildTubeStrokeAction(condenser, tubeTemplate, stroke, symmetry, editor, id);
        drawPreviewAction(renderer, condenser, preview, x1, y1, x2, y2, axis, layer, x, y, blockSize);
    }
    /** Draws 2D ghost preview for a tube rectangle/set placement. */
    public static void drawTubeSetGhosts(PlanneratorRenderer renderer, OverhaulCondenser condenser, Block tubeTemplate, List<BlockPos> cells, Symmetry symmetry, Editor editor, int id, int x1, int y1, int x2, int y2, Axis axis, int layer, float x, float y, int blockSize){
        if(cells==null||cells.isEmpty())return;
        SetblocksStateAction preview = buildTubeSetAction(condenser, tubeTemplate, cells, symmetry, editor, id);
        drawPreviewAction(renderer, condenser, preview, x1, y1, x2, y2, axis, layer, x, y, blockSize);
    }
    private static void drawPreviewAction(PlanneratorRenderer renderer, OverhaulCondenser condenser, SetblocksStateAction preview, int x1, int y1, int x2, int y2, Axis axis, int layer, float x, float y, int blockSize){
        Axis xAxis = axis.get2DXAxis();
        Axis yAxis = axis.get2DYAxis();
        for(Map.Entry<BlockPos, AbstractBlock> e : preview.blocks.entrySet()){
            BlockPos p = e.getKey();
            int sx = p.x*xAxis.x+p.y*xAxis.y+p.z*xAxis.z-x1;
            int sy = p.x*yAxis.x+p.y*yAxis.y+p.z*yAxis.z-y1;
            int sz = p.x*axis.x+p.y*axis.y+p.z*axis.z;
            if(sz!=layer||sx<0||sx>x2-x1||sy<0||sy>y2-y1)continue;
            AbstractBlock b = e.getValue();
            if(b!=null){
                b.render(renderer, x+sx*blockSize, y+sy*blockSize, blockSize, blockSize, null, 0.7f, condenser, axis);
            }
        }
        renderer.setWhite();
    }
    /** Generates an orthogonal-stepped cell list between two positions for connected tube drawing. */
    public static List<BlockPos> orthogonalLine(BlockPos start, BlockPos end){
        List<BlockPos> result = new ArrayList<>();
        if(start==null||end==null)return result;
        int x = start.x, y = start.y, z = start.z;
        result.add(new BlockPos(x, y, z));
        int dx = end.x-x, dy = end.y-y, dz = end.z-z;
        int sx = Integer.signum(dx), sy = Integer.signum(dy), sz = Integer.signum(dz);
        int ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        int steps = ax+ay+az;
        for(int i = 0; i<steps; i++){
            double remX = ax==0?-1:(ax-Math.abs(x-start.x))/(double)ax;
            double remY = ay==0?-1:(ay-Math.abs(y-start.y))/(double)ay;
            double remZ = az==0?-1:(az-Math.abs(z-start.z))/(double)az;
            if(remX>=remY&&remX>=remZ&&x!=end.x)x += sx;
            else if(remY>=remZ&&y!=end.y)y += sy;
            else if(z!=end.z)z += sz;
            result.add(new BlockPos(x, y, z));
        }
        return result;
    }
}
