package net.ncplanner.plannerator.multiblock.symmetry;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.BoundingBox;
import net.ncplanner.plannerator.multiblock.Direction;
public abstract class Symmetry{
    public void apply(BlockPos pos, BoundingBox bbox, Consumer<BlockPos> consumer){
        apply(pos, bbox.getWidth(), bbox.getHeight(), bbox.getDepth(), consumer);
    }
    public abstract void apply(BlockPos pos, int w, int h, int d, Consumer<BlockPos> consumer);
    public void applyWithDirection(BlockPos pos, int w, int h, int d, BiConsumer<BlockPos, UnaryOperator<Direction>> consumer){
        apply(pos, w, h, d, (p) -> consumer.accept(p, UnaryOperator.identity()));
    }
}