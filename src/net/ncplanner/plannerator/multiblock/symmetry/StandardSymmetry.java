package net.ncplanner.plannerator.multiblock.symmetry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.BoundingBox;
import net.ncplanner.plannerator.multiblock.Direction;
public class StandardSymmetry extends Symmetry{
    public boolean mx;
    public boolean my;
    public boolean mz;
    public boolean rx180;
    public boolean ry180;
    public boolean rz180;
    public StandardSymmetry(){
        this(false,false,false,false,false,false);
    }
    public StandardSymmetry(boolean mx, boolean my, boolean mz, boolean rx180, boolean ry180, boolean rz180){
        this.mx = mx;
        this.my = my;
        this.mz = mz;
        this.rx180 = rx180;
        this.ry180 = ry180;
        this.rz180 = rz180;
    }
    @Override
    public void apply(BlockPos pos, BoundingBox bbox, Consumer<BlockPos> consumer){
        apply(pos, bbox.getWidth(), bbox.getHeight(), bbox.getDepth(), consumer);
    }
    @Override
    public void apply(BlockPos pos, int w, int h, int d, Consumer<BlockPos> consumer){
        HashSet<BlockPos> positions = new HashSet<>();
        positions.add(pos);
        if(mx){
            ArrayList<BlockPos> newPositions = new ArrayList<>();
            positions.forEach((p) -> {
                newPositions.add(new BlockPos(w-p.x-1, p.y, p.z));
            });
            positions.addAll(newPositions);
        }
        if(my){
            ArrayList<BlockPos> newPositions = new ArrayList<>();
            positions.forEach((p) -> {
                newPositions.add(new BlockPos(p.x, h-p.y-1, p.z));
            });
            positions.addAll(newPositions);
        }
        if(mz){
            ArrayList<BlockPos> newPositions = new ArrayList<>();
            positions.forEach((p) -> {
                newPositions.add(new BlockPos(p.x, p.y, d-p.z-1));
            });
            positions.addAll(newPositions);
        }
        if(rx180){
            ArrayList<BlockPos> newPositions = new ArrayList<>();
            positions.forEach((p) -> {
                newPositions.add(new BlockPos(p.x, h-p.y-1, d-p.z-1));
            });
            positions.addAll(newPositions);
        }
        if(ry180){
            ArrayList<BlockPos> newPositions = new ArrayList<>();
            positions.forEach((p) -> {
                newPositions.add(new BlockPos(w-p.x-1, p.y, d-p.z-1));
            });
            positions.addAll(newPositions);
        }
        if(rz180){
            ArrayList<BlockPos> newPositions = new ArrayList<>();
            positions.forEach((p) -> {
                newPositions.add(new BlockPos(w-p.x-1, h-p.y-1, p.z));
            });
            positions.addAll(newPositions);
        }
        positions.forEach((p) -> {
            if(p.x<0||p.y<0||p.z<0||p.x>=w||p.y>=h||p.z>=d)return;
            consumer.accept(p);
        });
    }
    @Override
    public void applyWithDirection(BlockPos pos, int w, int h, int d, BiConsumer<BlockPos, UnaryOperator<Direction>> consumer){
        // Key by (pos, sx, sy, sz) so cells lying on a symmetry plane preserve every distinct direction transform!
        LinkedHashMap<String, Object[]> transforms = new LinkedHashMap<>();
        transforms.put(symKey(pos, 1, 1, 1), new Object[]{pos, new int[]{1, 1, 1}});
        if(mx){
            ArrayList<Object[]> snapshot = new ArrayList<>(transforms.values());
            for(Object[] e : snapshot){
                BlockPos p = (BlockPos)e[0];
                int[] s = (int[])e[1];
                BlockPos np = new BlockPos(w-p.x-1, p.y, p.z);
                int[] ns = new int[]{-s[0], s[1], s[2]};
                transforms.putIfAbsent(symKey(np, ns[0], ns[1], ns[2]), new Object[]{np, ns});
            }
        }
        if(my){
            ArrayList<Object[]> snapshot = new ArrayList<>(transforms.values());
            for(Object[] e : snapshot){
                BlockPos p = (BlockPos)e[0];
                int[] s = (int[])e[1];
                BlockPos np = new BlockPos(p.x, h-p.y-1, p.z);
                int[] ns = new int[]{s[0], -s[1], s[2]};
                transforms.putIfAbsent(symKey(np, ns[0], ns[1], ns[2]), new Object[]{np, ns});
            }
        }
        if(mz){
            ArrayList<Object[]> snapshot = new ArrayList<>(transforms.values());
            for(Object[] e : snapshot){
                BlockPos p = (BlockPos)e[0];
                int[] s = (int[])e[1];
                BlockPos np = new BlockPos(p.x, p.y, d-p.z-1);
                int[] ns = new int[]{s[0], s[1], -s[2]};
                transforms.putIfAbsent(symKey(np, ns[0], ns[1], ns[2]), new Object[]{np, ns});
            }
        }
        if(rx180){
            ArrayList<Object[]> snapshot = new ArrayList<>(transforms.values());
            for(Object[] e : snapshot){
                BlockPos p = (BlockPos)e[0];
                int[] s = (int[])e[1];
                BlockPos np = new BlockPos(p.x, h-p.y-1, d-p.z-1);
                int[] ns = new int[]{s[0], -s[1], -s[2]};
                transforms.putIfAbsent(symKey(np, ns[0], ns[1], ns[2]), new Object[]{np, ns});
            }
        }
        if(ry180){
            ArrayList<Object[]> snapshot = new ArrayList<>(transforms.values());
            for(Object[] e : snapshot){
                BlockPos p = (BlockPos)e[0];
                int[] s = (int[])e[1];
                BlockPos np = new BlockPos(w-p.x-1, p.y, d-p.z-1);
                int[] ns = new int[]{-s[0], s[1], -s[2]};
                transforms.putIfAbsent(symKey(np, ns[0], ns[1], ns[2]), new Object[]{np, ns});
            }
        }
        if(rz180){
            ArrayList<Object[]> snapshot = new ArrayList<>(transforms.values());
            for(Object[] e : snapshot){
                BlockPos p = (BlockPos)e[0];
                int[] s = (int[])e[1];
                BlockPos np = new BlockPos(w-p.x-1, h-p.y-1, p.z);
                int[] ns = new int[]{-s[0], -s[1], s[2]};
                transforms.putIfAbsent(symKey(np, ns[0], ns[1], ns[2]), new Object[]{np, ns});
            }
        }
        for(Object[] e : transforms.values()){
            BlockPos p = (BlockPos)e[0];
            if(p.x<0||p.y<0||p.z<0||p.x>=w||p.y>=h||p.z>=d)continue;
            int[] s = (int[])e[1];
            consumer.accept(p, (dir) -> dir==null?null:Direction.get(dir.x*s[0], dir.y*s[1], dir.z*s[2]));
        }
    }
    private static String symKey(BlockPos p, int sx, int sy, int sz){
        return p.x+","+p.y+","+p.z+","+sx+","+sy+","+sz;
    }
}