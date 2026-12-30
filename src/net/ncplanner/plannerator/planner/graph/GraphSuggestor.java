package net.ncplanner.plannerator.planner.graph;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.ncplanner.plannerator.planner.Task;
/**
 * Toggleable suggestion generator for {@link ProcessingGraph}.
 * Streams suggestions as they are found and updates {@link Task} progress.
 */
public abstract class GraphSuggestor{
    public final String name;
    public final String description;
    public boolean active = false;
    public GraphSuggestor(String name, String description){
        this.name = name;
        this.description = description;
    }
    public abstract void generateSuggestions(
            ProcessingGraph graph,
            List<GraphNode> scopedNodes,
            Consumer<GraphSuggestion> acceptor,
            Task task,
            BooleanSupplier cancelled);
}
