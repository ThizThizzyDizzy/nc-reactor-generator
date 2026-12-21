package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.ncplanner.plannerator.planner.FormattedText;
public abstract class GraphNode{
    public static final float GRID_SIZE = 24f;
    public static final float HEADER_HEIGHT = GRID_SIZE*2;
    public static final float PORT_ROW_HEIGHT = GRID_SIZE;
    public final String id;
    public float x, y;
    public float width = GRID_SIZE*14;
    public float height = GRID_SIZE*8;
    public static float snapToGrid(float value){
        return Math.round(value/GRID_SIZE)*GRID_SIZE;
    }
    public void snapPosition(){
        this.x = snapToGrid(this.x);
        this.y = snapToGrid(this.y);
    }
    public final List<NodePort> inputPorts = new ArrayList<>();
    public final List<NodePort> outputPorts = new ArrayList<>();
    public final List<NodeDiagnostic> diagnostics = new ArrayList<>();
    public final List<String> summaryLines = new ArrayList<>();
    public double powerOutputRF = 0;
    public double throughputScale = 1;
    public NodePort.Status overallStatus = NodePort.Status.UNLINKED;
    public GraphNode(){
        this(UUID.randomUUID().toString());
    }
    public GraphNode(String id){
        this.id = id;
    }
    public abstract String getTitle();
    public abstract String getSubtitle();
    public Image getIcon(){
        return null;
    }
    public abstract void refreshPorts();
    /**
     * Evaluate this node given the supplied input rates for linked input ports.
     * Input ports with no incoming links are omitted from {@code linkedInputRates},
     * allowing the node to fall back to standalone defaults.
     */
    public abstract void evaluate(Map<String, Double> linkedInputRates);
    public abstract FormattedText getDetailedTooltip();
    public NodePort getInputPort(String portId){
        for(NodePort port : inputPorts){
            if(port.id.equals(portId))return port;
        }
        return null;
    }
    public NodePort getOutputPort(String portId){
        for(NodePort port : outputPorts){
            if(port.id.equals(portId))return port;
        }
        return null;
    }
    public boolean hasError(){
        for(NodeDiagnostic d : diagnostics){
            if(d.severity==NodeDiagnostic.Severity.ERROR)return true;
        }
        return overallStatus==NodePort.Status.BOTTLENECKED;
    }
    public boolean hasWarning(){
        for(NodeDiagnostic d : diagnostics){
            if(d.severity==NodeDiagnostic.Severity.WARNING)return true;
        }
        return overallStatus==NodePort.Status.OVERLOADED||overallStatus==NodePort.Status.UNDERFED;
    }
    public static final float SECTION_HEADER_HEIGHT = 14f;
    public void updateLayoutSize(){
        int portRows = Math.max(1, inputPorts.size()+outputPorts.size());
        int sections = (inputPorts.isEmpty()?0:1)+(outputPorts.isEmpty()?0:1);
        int diagRows = Math.min(diagnostics.size(), 2);
        boolean upgradeRow = (this instanceof MachineGraphNode)&&((MachineGraphNode)this).hasVisibleUpgrades();
        float rawH = HEADER_HEIGHT
                +sections*SECTION_HEADER_HEIGHT
                +portRows*PORT_ROW_HEIGHT
                +(upgradeRow?22:0)
                +(diagRows>0?(6+diagRows*18):0)
                +8;
        width = GRID_SIZE*14;
        height = (float)(Math.ceil(rawH/GRID_SIZE)*GRID_SIZE);
        snapPosition();
    }
}
