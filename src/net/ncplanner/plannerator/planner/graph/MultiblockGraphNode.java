package net.ncplanner.plannerator.planner.graph;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.planner.FormattedText;
public class MultiblockGraphNode extends GraphNode{
    public final Multiblock multiblock;
    public MultiblockGraphNode(Multiblock multiblock){
        super();
        this.multiblock = multiblock;
    }
    public MultiblockGraphNode(String id, Multiblock multiblock){
        super(id);
        this.multiblock = multiblock;
    }
    @Override
    public String getTitle(){
        String name = multiblock.getName();
        return (name==null||name.trim().isEmpty())?multiblock.getDefinitionName():name;
    }
    @Override
    public String getSubtitle(){
        return multiblock.getDefinitionName()+" ("+multiblock.getDimensionsStr()+")";
    }
    @Override
    @SuppressWarnings("unchecked")
    public void refreshPorts(){
        MultiblockIOAdapter<Multiblock> adapter = MultiblockIOAdapter.forMultiblock(multiblock);
        adapter.populatePorts(multiblock, this);
    }
    @Override
    @SuppressWarnings("unchecked")
    public void evaluate(Map<String, Double> linkedInputRates){
        MultiblockIOAdapter<Multiblock> adapter = MultiblockIOAdapter.forMultiblock(multiblock);
        adapter.evaluate(multiblock, this, linkedInputRates);
    }
    @Override
    public FormattedText getDetailedTooltip(){
        return multiblock.getTooltip(false);
    }
}
