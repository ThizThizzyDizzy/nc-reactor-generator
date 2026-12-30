package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
/** Native tube & baffle drawing helpers shared by Pencil, Line, and Rectangle tools. */
public final class HeatExchangerEditorHelper{
    private HeatExchangerEditorHelper(){}
    public static final class BaffleTarget{
        public final BlockPos pos;
        public final Direction face;
        public BaffleTarget(BlockPos pos, Direction face){
            this.pos = pos;
            this.face = face;
        }
        @Override
        public boolean equals(Object o){
            if(!(o instanceof BaffleTarget))return false;
            BaffleTarget other = (BaffleTarget)o;
            return Objects.equals(pos, other.pos)&&face==other.face;
        }
        @Override
        public int hashCode(){
            return Objects.hash(pos, face);
        }
    }
    public static boolean isTubeSelected(Editor editor, int id){
        if(!(editor.getMultiblock() instanceof OverhaulHeatExchanger))return false;
        AbstractBlock b = editor.getSelectedBlock(id);
        return b instanceof Block&&((Block)b).isTube();
    }
    public static boolean isBaffleSelected(Editor editor, int id){
        if(!(editor.getMultiblock() instanceof OverhaulHeatExchanger))return false;
        AbstractBlock b = editor.getSelectedBlock(id);
        return b instanceof Block&&((Block)b).isBaffle();
    }
    /**
     * Resolves which tube face a sub-cell cursor position (lx, ly in [0, 1]) targets:
     * - Near any of the 4 cell edges (excluding the 4 corners): that in-plane border face.
     * - In the center zone (0.28..0.72): the between-layer face (+axis, or -axis when invertOutOfPlane is true).
     * - In the 4 corner dead-zones: returns null so straight-line drags across tube borders don't trigger 90-degree edges.
     */
    public static Direction resolveSubCellFace(Axis axis, double lx, double ly, boolean invertOutOfPlane){
        Axis ax = axis==null?Axis.Y:axis;
        Axis xAxis = ax.get2DXAxis();
        Axis yAxis = ax.get2DYAxis();
        double clampedX = Math.max(0.0, Math.min(1.0, lx));
        double clampedY = Math.max(0.0, Math.min(1.0, ly));
        if(clampedX>=0.28&&clampedX<=0.72&&clampedY>=0.28&&clampedY<=0.72){
            return invertOutOfPlane
                    ?Direction.get(-ax.x, -ax.y, -ax.z)
                    :Direction.get(ax.x, ax.y, ax.z);
        }
        boolean inXBand = clampedX>=0.22&&clampedX<=0.78;
        boolean inYBand = clampedY>=0.22&&clampedY<=0.78;
        if(!inXBand&&!inYBand)return null; // Corner dead-zone: avoid accidental 90-degree baffles
        if(clampedX<0.28&&inYBand)return Direction.get(-xAxis.x, -xAxis.y, -xAxis.z);
        if(clampedX>0.72&&inYBand)return Direction.get(xAxis.x, xAxis.y, xAxis.z);
        if(clampedY<0.28&&inXBand)return Direction.get(-yAxis.x, -yAxis.y, -yAxis.z);
        if(clampedY>0.72&&inXBand)return Direction.get(yAxis.x, yAxis.y, yAxis.z);
        return null;
    }
    /** Builds an undoable batch action for a connected tube stroke (Pencil or Line). */
    public static SetblocksStateAction buildTubeStrokeAction(OverhaulHeatExchanger hx, Block tubeTemplate, List<BlockPos> stroke, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(stroke==null||stroke.isEmpty())return action;
        BoundingBox bbox = hx.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();

        Map<BlockPos, Block> staged = new LinkedHashMap<>();

        for(BlockPos rawPos : stroke){
            symmetry.applyWithDirection(rawPos, w, h, d, (pos, dirTransform) -> {
                if(!hx.isInInterior(pos))return;
                if(editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                getOrStageTube(hx, staged, pos, tubeTemplate);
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
                boolean aInterior = hx.isInInterior(aPos)&&(!editor.hasSelection(id)||editor.isSelected(id, aPos));
                boolean bInterior = hx.isInInterior(bPos)&&(!editor.hasSelection(id)||editor.isSelected(id, bPos));
                Block aExisting = hx.getBlock(aPos);
                Block bExisting = hx.getBlock(bPos);

                if(aInterior&&bInterior){
                    Block ta = getOrStageTube(hx, staged, aPos, tubeTemplate);
                    Block tb = getOrStageTube(hx, staged, bPos, tubeTemplate);
                    ta.setOpen(dir, true);
                    tb.setOpen(dir.getOpposite(), true);
                }else if(aInterior&&(bExisting!=null&&(bExisting.isInlet()||bExisting.isOutlet()))){
                    Block ta = getOrStageTube(hx, staged, aPos, tubeTemplate);
                    ta.setOpen(dir, true);
                }else if(bInterior&&(aExisting!=null&&(aExisting.isInlet()||aExisting.isOutlet()))){
                    Block tb = getOrStageTube(hx, staged, bPos, tubeTemplate);
                    tb.setOpen(dir.getOpposite(), true);
                }
            });
        }

        for(Map.Entry<BlockPos, Block> e : staged.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** Builds an undoable batch action placing tubes across a set of cells (e.g. Rectangle) while preserving existing tube settings and inheriting opposing baffles from adjacent tubes. */
    public static SetblocksStateAction buildTubeSetAction(OverhaulHeatExchanger hx, Block tubeTemplate, List<BlockPos> cells, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(cells==null||cells.isEmpty())return action;
        BoundingBox bbox = hx.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();
        Map<BlockPos, Block> staged = new LinkedHashMap<>();
        for(BlockPos rawPos : cells){
            symmetry.applyWithDirection(rawPos, w, h, d, (pos, dirTransform) -> {
                if(!hx.isInInterior(pos))return;
                if(editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                getOrStageTube(hx, staged, pos, tubeTemplate);
            });
        }
        for(Map.Entry<BlockPos, Block> e : staged.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** Builds an undoable batch action erasing tubes/ports and closing surviving neighbor openings. */
    public static SetblocksStateAction buildTubeEraseAction(OverhaulHeatExchanger hx, List<BlockPos> eraseCells, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(eraseCells==null||eraseCells.isEmpty())return action;
        BoundingBox bbox = hx.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();

        Set<BlockPos> toErase = new LinkedHashSet<>();
        for(BlockPos rawPos : eraseCells){
            symmetry.apply(rawPos, w, h, d, (pos) -> {
                if(!hx.contains(pos))return;
                if(editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                toErase.add(pos);
            });
        }

        Map<BlockPos, Block> neighborUpdates = new LinkedHashMap<>();
        for(BlockPos pos : toErase){
            Block existing = hx.getBlock(pos);
            if(existing!=null&&(existing.isTube()||existing.isInlet()||existing.isOutlet())){
                for(Direction dir : Direction.values()){
                    BlockPos nPos = pos.offset(dir);
                    if(toErase.contains(nPos)||!hx.isInInterior(nPos))continue;
                    Block neighbor = neighborUpdates.containsKey(nPos)?neighborUpdates.get(nPos):hx.getBlock(nPos);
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
    /** Convenience overload applying a single face direction across a list of cells (Line/Rectangle). */
    public static SetblocksStateAction buildBafflePaintAction(OverhaulHeatExchanger hx, Block baffleTemplate, List<BlockPos> cells, Direction targetFace, boolean erase, Symmetry symmetry, Editor editor, int id){
        List<BaffleTarget> targets = new ArrayList<>();
        if(cells!=null){
            for(BlockPos p : cells)targets.add(new BaffleTarget(p, targetFace));
        }
        return buildBaffleTargetsAction(hx, baffleTemplate, targets, erase, symmetry, editor, id);
    }
    /** Builds an undoable batch action painting full-block baffles on empty cells and border-targeted face baffles on tubes. */
    public static SetblocksStateAction buildBaffleTargetsAction(OverhaulHeatExchanger hx, Block baffleTemplate, List<BaffleTarget> targets, boolean erase, Symmetry symmetry, Editor editor, int id){
        SetblocksStateAction action = new SetblocksStateAction();
        if(targets==null||targets.isEmpty())return action;
        BoundingBox bbox = hx.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();

        Map<BlockPos, AbstractBlock> staged = new LinkedHashMap<>();
        Set<String> seenPosFace = new LinkedHashSet<>();
        for(BaffleTarget target : targets){
            if(target==null||target.pos==null)continue;
            symmetry.applyWithDirection(target.pos, w, h, d, (pos, dirTransform) -> {
                if(!hx.isInInterior(pos))return;
                if(editor!=null&&editor.hasSelection(id)&&!editor.isSelected(id, pos))return;
                Direction mappedFace = target.face==null?null:dirTransform.apply(target.face);
                if(mappedFace==null&&target.face!=null)mappedFace = target.face;
                String key = pos.x+","+pos.y+","+pos.z+":"+(mappedFace==null?"block":mappedFace.ordinal());
                if(!seenPosFace.add(key))return;

                Block original = hx.getBlock(pos);
                AbstractBlock current = staged.containsKey(pos)?staged.get(pos):original;
                if(current instanceof Block&&((Block)current).isTube()){
                    if(mappedFace==null)return;
                    Block tubeCopy = (Block)current.copy();
                    boolean changed = false;
                    if(erase){
                        if(tubeCopy.isBaffle(mappedFace)){
                            tubeCopy.setBaffle(mappedFace, false);
                            changed = true;
                        }
                    }else{
                        if(!tubeCopy.isBaffle(mappedFace)){
                            tubeCopy.setBaffle(mappedFace, true);
                            changed = true;
                        }
                    }
                    if(changed)staged.put(pos, tubeCopy);

                    // Mirror the baffle state onto the adjacent tube across the shared face so two tubes never disagree
                    BlockPos nPos = pos.offset(mappedFace);
                    if(hx.isInInterior(nPos)){
                        AbstractBlock nCur = staged.containsKey(nPos)?staged.get(nPos):hx.getBlock(nPos);
                        if(nCur instanceof Block&&((Block)nCur).isTube()){
                            Direction opp = mappedFace.getOpposite();
                            Block nCopy = (Block)nCur.copy();
                            if(erase){
                                if(nCopy.isBaffle(opp)){
                                    nCopy.setBaffle(opp, false);
                                    staged.put(nPos, nCopy);
                                }
                            }else{
                                if(!nCopy.isBaffle(opp)){
                                    nCopy.setBaffle(opp, true);
                                    staged.put(nPos, nCopy);
                                }
                            }
                        }
                    }
                }else if(erase){
                    if(current instanceof Block&&((Block)current).isBaffle()){
                        staged.put(pos, null);
                    }
                }else{
                    if(baffleTemplate!=null&&(current==null||(current instanceof Block&&((Block)current).isBaffle()))){
                        staged.put(pos, baffleTemplate.copy());
                    }
                }
            });
        }
        for(Map.Entry<BlockPos, AbstractBlock> e : staged.entrySet()){
            action.put(e.getKey(), e.getValue());
        }
        return action;
    }
    /** Toggles a single face connection on a tube (and its adjacent tube's opposite face if present). */
    public static SetblocksStateAction buildToggleTubeFaceAction(OverhaulHeatExchanger hx, BlockPos pos, Direction dir, Symmetry symmetry){
        SetblocksStateAction action = new SetblocksStateAction();
        Block tube = hx.getBlock(pos);
        if(tube==null||!tube.isTube()||dir==null)return action;
        boolean newOpen = !tube.isOpen(dir);
        BoundingBox bbox = hx.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();
        Map<BlockPos, Block> staged = new LinkedHashMap<>();
        symmetry.applyWithDirection(pos, w, h, d, (p, dirTransform) -> {
            Direction md = dirTransform.apply(dir);
            if(md==null)return;
            Block t = staged.containsKey(p)?staged.get(p):hx.getBlock(p);
            if(t==null||!t.isTube())return;
            BlockPos np = p.offset(md);
            Block nt = staged.containsKey(np)?staged.get(np):hx.getBlock(np);
            if(newOpen&&!canConnectTube(hx, p, md))return;
            Block tc = (Block)t.copy();
            tc.setOpen(md, newOpen);
            staged.put(p, tc);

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
    public static boolean canConnectTube(OverhaulHeatExchanger hx, BlockPos pos, Direction dir){
        if(dir==null)return false;
        Block neighbor = hx.getBlock(pos.offset(dir));
        return neighbor!=null&&(neighbor.isTube()||(!hx.isInInterior(neighbor.pos)&&(neighbor.isInlet()||neighbor.isOutlet())));
    }
    /** Matching, directional previews on both sides of an inter-layer edit. */
    public static void drawLayerLinkHighlight(PlanneratorRenderer r, float x, float y, int size, Axis axis, Direction face, boolean tube, boolean erase, float alpha){
        if(face==null)return;
        boolean positive = face.x*axis.x+face.y*axis.y+face.z*axis.z>0;
        Color color = erase?new Color(245, 100, 90):new Color(90, 220, 255);
        float pad = size*(tube?.30f:.17f), thick = Math.max(2, size*.04f);
        r.setColor(new Color(15, 25, 32), alpha*.65f);
        r.fillRect(x+pad-thick, y+pad-thick, x+size-pad+thick, y+size-pad+thick);
        r.setColor(color, alpha);
        r.fillRect(x+pad, y+pad, x+size-pad, y+pad+thick);
        r.fillRect(x+pad, y+size-pad-thick, x+size-pad, y+size-pad);
        r.fillRect(x+pad, y+pad, x+pad+thick, y+size-pad);
        r.fillRect(x+size-pad-thick, y+pad, x+size-pad, y+size-pad);
        float cx=x+size*.5f, cy=y+size*.46f, a=size*.09f;
        if(positive)r.fillTri(cx-a,cy+a,cx+a,cy+a,cx,cy-a);
        else r.fillTri(cx-a,cy-a,cx+a,cy-a,cx,cy+a);
        r.setColor(new Color(15,25,32),alpha*.9f);
        r.fillRect(x+size*.22f,y+size*.65f,x+size*.78f,y+size*.91f);
        r.setColor(color,alpha);
        String label=axis==Axis.Y?(positive?"UP":"DOWN"):(positive?"+":"-")+axis.name();
        r.drawCenteredText(x+size*.23f,y+size*.66f,x+size*.77f,y+size*.90f,label);
        r.setWhite();
    }
    public static void drawTubeTargetHighlight(PlanneratorRenderer r,float x,float y,int size,Axis axis,Direction face){
        if(face==null)return;
        if(face.x*axis.x+face.y*axis.y+face.z*axis.z!=0){
            drawLayerLinkHighlight(r,x,y,size,axis,face,true,false,.95f);
            return;
        }
        Axis ax=axis.get2DXAxis(), ay=axis.get2DYAxis();
        float dx=face.x*ax.x+face.y*ax.y+face.z*ax.z;
        float dy=face.x*ay.x+face.y*ay.y+face.z*ay.z;
        float cx=x+size*.5f,cy=y+size*.5f,t=Math.max(2,size*.07f);
        r.setColor(new Color(90,220,255),.95f);
        if(dx!=0)r.fillRect(Math.min(cx,cx+dx*size*.5f),cy-t,Math.max(cx,cx+dx*size*.5f),cy+t);
        else r.fillRect(cx-t,Math.min(cy,cy+dy*size*.5f),cx+t,Math.max(cy,cy+dy*size*.5f));
        r.setWhite();
    }
    private static Block getOrStageTube(OverhaulHeatExchanger hx, Map<BlockPos, Block> staged, BlockPos pos, Block tubeTemplate){
        Block b = staged.get(pos);
        if(b!=null)return b;
        Block existing = hx.getBlock(pos);
        if(existing!=null&&existing.isTube()){
            if(existing.template==tubeTemplate.template){
                b = (Block)existing.copy();
            }else{
                b = new Block(hx.getConfiguration(), pos, tubeTemplate.template);
                for(Direction d : Direction.values())b.setTubeSetting(d, existing.getTubeSetting(d));
            }
        }else{
            b = new Block(hx.getConfiguration(), pos, tubeTemplate.template);
            // Inherit any existing baffle on an adjacent tube's facing side so shared faces stay mirrored
            for(Direction d : Direction.values()){
                BlockPos np = pos.offset(d);
                if(!hx.isInInterior(np))continue;
                Block nb = staged.containsKey(np)?staged.get(np):hx.getBlock(np);
                if(nb!=null&&nb.isTube()&&nb.isBaffle(d.getOpposite())){
                    b.setBaffle(d, true);
                }
            }
        }
        staged.put(pos, b);
        return b;
    }
    /** Draws 2D ghost preview for a tube stroke. */
    public static void drawTubeStrokeGhosts(PlanneratorRenderer renderer, OverhaulHeatExchanger hx, Block tubeTemplate, List<BlockPos> stroke, Symmetry symmetry, Editor editor, int id, int x1, int y1, int x2, int y2, Axis axis, int layer, float x, float y, int blockSize){
        if(stroke==null||stroke.isEmpty())return;
        SetblocksStateAction preview = buildTubeStrokeAction(hx, tubeTemplate, stroke, symmetry, editor, id);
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
                b.render(renderer, x+sx*blockSize, y+sy*blockSize, blockSize, blockSize, null, 0.7f, hx, axis);
            }
        }
        renderer.setWhite();
    }
    /** Draws a clean borderless hover/ghost highlight for a single baffle target in normal metallic tones. */
    public static void drawBaffleTargetHighlight(PlanneratorRenderer renderer, float X, float Y, int blockSize, Axis axis, Direction targetFace, boolean isTube, boolean erase, float alpha){
        Color col = erase?new Color(220, 70, 70):new Color(225, 230, 238);
        if(!isTube){
            float t = Math.max(3f, blockSize*0.09f);
            renderer.setColor(col, alpha*0.25f);
            renderer.fillRect(X, Y, X+blockSize, Y+blockSize);
            renderer.setColor(col, alpha*0.9f);
            renderer.fillRect(X, Y, X+blockSize, Y+t);
            renderer.fillRect(X, Y+blockSize-t, X+blockSize, Y+blockSize);
            renderer.fillRect(X, Y, X+t, Y+blockSize);
            renderer.fillRect(X+blockSize-t, Y, X+blockSize, Y+blockSize);
            renderer.setWhite();
            return;
        }
        Axis xAxis = axis.get2DXAxis();
        Axis yAxis = axis.get2DYAxis();
        Direction dirRight = Direction.get(xAxis.x, xAxis.y, xAxis.z);
        Direction dirLeft = dirRight.getOpposite();
        Direction dirDown = Direction.get(yAxis.x, yAxis.y, yAxis.z);
        Direction dirUp = dirDown.getOpposite();
        Direction dirOut = Direction.get(axis.x, axis.y, axis.z);
        Direction dirIn = dirOut.getOpposite();

        float bar = Math.max(3f, blockSize*(2f/16f));
        renderer.setColor(col, alpha*0.85f);
        if(targetFace==dirLeft){
            renderer.fillRect(X, Y, X+bar, Y+blockSize);
        }else if(targetFace==dirRight){
            renderer.fillRect(X+blockSize-bar, Y, X+blockSize, Y+blockSize);
        }else if(targetFace==dirUp){
            renderer.fillRect(X, Y, X+blockSize, Y+bar);
        }else if(targetFace==dirDown){
            renderer.fillRect(X, Y+blockSize-bar, X+blockSize, Y+blockSize);
        }else if(targetFace==dirOut||targetFace==dirIn){
            drawLayerLinkHighlight(renderer, X, Y, blockSize, axis, targetFace, false, erase, alpha);
        }
        renderer.setWhite();
    }
    /** Draws 2D ghost preview for baffle target list (Line/Rectangle/Pencil). */
    public static void drawBaffleTargetGhosts(PlanneratorRenderer renderer, OverhaulHeatExchanger hx, Block baffleTemplate, List<BaffleTarget> targets, boolean erase, Symmetry symmetry, Editor editor, int id, int x1, int y1, int x2, int y2, Axis axis, int layer, float x, float y, int blockSize){
        if(targets==null||targets.isEmpty())return;
        BoundingBox bbox = hx.getBoundingBox();
        int w = bbox.getWidth(), h = bbox.getHeight(), d = bbox.getDepth();
        Axis xAxis = axis.get2DXAxis();
        Axis yAxis = axis.get2DYAxis();

        // Draw full-block preview on empty cells + crisp targeted border highlights on tubes
        Set<String> seen = new LinkedHashSet<>();
        for(BaffleTarget t : targets){
            if(t==null||t.pos==null)continue;
            symmetry.applyWithDirection(t.pos, w, h, d, (p, dirTransform) -> {
                if(!hx.isInInterior(p))return;
                if(editor!=null&&editor.hasSelection(id)&&!editor.isSelected(id, p))return;
                Direction mappedFace = t.face==null?null:dirTransform.apply(t.face);
                if(mappedFace==null&&t.face!=null)mappedFace = t.face;
                String key = p.x+","+p.y+","+p.z+":"+(mappedFace==null?"block":mappedFace.ordinal());
                if(!seen.add(key))return;
                int sx = p.x*xAxis.x+p.y*xAxis.y+p.z*xAxis.z-x1;
                int sy = p.x*yAxis.x+p.y*yAxis.y+p.z*yAxis.z-y1;
                int sz = p.x*axis.x+p.y*axis.y+p.z*axis.z;
                Block existing = hx.getBlock(p);
                boolean isTube = existing!=null&&existing.isTube();
                if(isTube&&mappedFace==null)return;
                if(sz==layer&&sx>=0&&sx<=x2-x1&&sy>=0&&sy<=y2-y1){
                    float X = x+sx*blockSize;
                    float Y = y+sy*blockSize;
                    if(!isTube&&!erase&&existing==null&&baffleTemplate!=null){
                        baffleTemplate.render(renderer, X, Y, blockSize, blockSize, null, 0.55f, hx, axis);
                    }
                    drawBaffleTargetHighlight(renderer, X, Y, blockSize, axis, mappedFace, isTube, erase, 0.85f);
                }
                if(isTube&&mappedFace!=null){
                    BlockPos np = p.offset(mappedFace);
                    Block nb = hx.isInInterior(np)?hx.getBlock(np):null;
                    if((nb!=null&&nb.isTube())||(hx.isInInterior(np)&&(mappedFace.x*axis.x+mappedFace.y*axis.y+mappedFace.z*axis.z)!=0)){
                        int nsx = np.x*xAxis.x+np.y*xAxis.y+np.z*xAxis.z-x1;
                        int nsy = np.x*yAxis.x+np.y*yAxis.y+np.z*yAxis.z-y1;
                        int nsz = np.x*axis.x+np.y*axis.y+np.z*axis.z;
                        if(nsz==layer&&nsx>=0&&nsx<=x2-x1&&nsy>=0&&nsy<=y2-y1){
                            drawBaffleTargetHighlight(renderer, x+nsx*blockSize, y+nsy*blockSize, blockSize, axis, mappedFace.getOpposite(), true, erase, 0.85f);
                        }
                    }
                }
            });
        }
        renderer.setWhite();
    }
    /** Convenience overload for single-face ghost preview (Line/Rectangle). */
    public static void drawBaffleGhosts(PlanneratorRenderer renderer, OverhaulHeatExchanger hx, Block baffleTemplate, List<BlockPos> cells, Direction targetFace, boolean erase, Symmetry symmetry, Editor editor, int id, int x1, int y1, int x2, int y2, Axis axis, int layer, float x, float y, int blockSize){
        List<BaffleTarget> targets = new ArrayList<>();
        if(cells!=null){
            for(BlockPos p : cells)targets.add(new BaffleTarget(p, targetFace));
        }
        drawBaffleTargetGhosts(renderer, hx, baffleTemplate, targets, erase, symmetry, editor, id, x1, y1, x2, y2, axis, layer, x, y, blockSize);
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
