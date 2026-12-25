package net.ncplanner.plannerator.planner.graph;
import java.util.List;
/**
 * Toggleable suggestion generator for {@link ProcessingGraph}.
 */
public abstract class GraphSuggestor{
    public final String name;
    public final String description;
    public boolean active = false;
    public GraphSuggestor(String name, String description){
        this.name = name;
        this.description = description;
    }
    public abstract void generateSuggestions(ProcessingGraph graph, List<GraphNode> scopedNodes, List<GraphSuggestion> out);
}
