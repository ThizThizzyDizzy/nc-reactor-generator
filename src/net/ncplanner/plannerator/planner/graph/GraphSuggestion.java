package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
/**
 * A single clickable suggestion for a {@link ProcessingGraph}, analogous to
 * {@link net.ncplanner.plannerator.planner.editor.suggestion.Suggestion} in the multiblock editor.
 */
public class GraphSuggestion implements Comparable<GraphSuggestion>{
    public final String title;
    public final String subtitle;
    public final String tooltip;
    public final Image icon;
    public final int priority;
    public final List<GraphNode> highlightedNodes = new ArrayList<>();
    /** Optional preview anchor for ghost rendering on hover */
    public GraphNode previewTargetNode;
    public String previewTargetPortId;
    public String previewGhostTitle;
    public float previewGhostX, previewGhostY;
    public boolean hasGhostPreview = false;
    private final Consumer<ProcessingGraph> action;
    public GraphSuggestion(String title, String subtitle, String tooltip, Image icon, int priority, Consumer<ProcessingGraph> action){
        this.title = title;
        this.subtitle = subtitle!=null?subtitle:"";
        this.tooltip = tooltip!=null?tooltip:(title+"\n"+this.subtitle);
        this.icon = icon;
        this.priority = priority;
        this.action = action;
    }
    public void apply(ProcessingGraph graph){
        if(action!=null)action.accept(graph);
    }
    @Override
    public int compareTo(GraphSuggestion other){
        int cmp = Integer.compare(other.priority, this.priority);
        if(cmp!=0)return cmp;
        return this.title.compareToIgnoreCase(other.title);
    }
}
