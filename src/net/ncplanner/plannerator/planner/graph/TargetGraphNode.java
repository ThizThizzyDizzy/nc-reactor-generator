package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.Map;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
/**
 * Crafting goal / sink node that requests a target production rate of an item, fluid, or RF.
 */
public class TargetGraphNode extends GraphNode{
    public static final String PORT_ID = "in:target";
    public NCPFElementDefinition resource;
    public String displayName;
    public String unit;
    public double targetAmount;
    public RateUnit rateUnit;
    private Image cachedTexture;
    private boolean textureResolved = false;
    public TargetGraphNode(NCPFElementDefinition resource, String displayName, String unit, double targetAmount, RateUnit rateUnit){
        super();
        this.resource = resource;
        this.displayName = displayName!=null&&!displayName.isEmpty()?displayName:(resource!=null?resource.getName():"Target");
        this.unit = unit!=null&&!unit.isEmpty()?unit:"items/t";
        this.targetAmount = Math.max(0, targetAmount);
        this.rateUnit = "RF/t".equals(this.unit)?RateUnit.PER_TICK:(rateUnit!=null?rateUnit:RateUnit.defaultForUnit(this.unit));
    }
    public double getTargetRatePerTick(){
        if("RF/t".equals(unit))return Math.max(0, targetAmount);
        return Math.max(0, rateUnit.toPerTick(targetAmount));
    }
    public void setTargetRatePerTick(double perTick){
        if("RF/t".equals(unit)){
            targetAmount = Math.max(0, perTick);
        }else{
            targetAmount = Math.max(0, rateUnit.fromPerTick(perTick));
        }
    }
    public String getFormattedTargetRate(){
        if("RF/t".equals(unit))return RateUnit.formatNum(targetAmount)+" RF/t";
        return rateUnit.formatAmount(targetAmount, unit);
    }
    private Image resolveTexture(){
        if(!textureResolved){
            textureResolved = true;
            if(!"RF/t".equals(unit)&&resource!=null){
                cachedTexture = MultiblockIOAdapter.findElementTexture(Core.project!=null?Core.project.conglomeration:null, resource, null);
            }
        }
        return cachedTexture;
    }
    @Override
    public String getTitle(){
        return "Target: "+displayName;
    }
    @Override
    public String getSubtitle(){
        return "Goal: "+getFormattedTargetRate();
    }
    @Override
    public Image getIcon(){
        return resolveTexture();
    }
    @Override
    public void refreshPorts(){
        inputPorts.clear();
        outputPorts.clear();
        double rate = getTargetRatePerTick();
        Image tex = resolveTexture();
        NodePort port = new NodePort(PORT_ID, NodePort.Direction.INPUT, resource, displayName, unit, rate, Double.MAX_VALUE, tex);
        port.connectable = true;
        port.optional = false;
        if("RF/t".equals(unit)){
            port.color = new Color(210, 120, 45, 255);
        }
        inputPorts.add(port);
    }
    @Override
    public void evaluate(Map<String, Double> linkedInputRates){
        NodePort port = getInputPort(PORT_ID);
        if(port==null)return;
        double target = getTargetRatePerTick();
        port.rate = target;
        port.maxRate = Double.MAX_VALUE;
        if(!linkedInputRates.containsKey(PORT_ID)){
            port.actualRate = 0;
            port.status = NodePort.Status.UNLINKED;
            overallStatus = NodePort.Status.UNLINKED;
            throughputScale = 0;
            diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.INFO, "Needs "+getFormattedTargetRate(), PORT_ID));
            return;
        }
        double supplied = Math.max(0, linkedInputRates.get(PORT_ID));
        port.actualRate = supplied;
        double tol = Math.max(1e-9, target*1e-3);
        if(target<=1e-12){
            port.status = NodePort.Status.OK;
            overallStatus = NodePort.Status.OK;
            throughputScale = 1;
        }else if(supplied<=1e-12){
            port.status = NodePort.Status.BOTTLENECKED;
            overallStatus = NodePort.Status.BOTTLENECKED;
            throughputScale = 0;
            diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR, "No supply (0 / "+getFormattedTargetRate()+")", PORT_ID));
        }else if(supplied<target-tol){
            port.status = NodePort.Status.UNDERFED;
            overallStatus = NodePort.Status.UNDERFED;
            throughputScale = supplied/target;
            double deficit = target-supplied;
            String defStr = "RF/t".equals(unit)?(RateUnit.formatNum(deficit)+" RF/t"):rateUnit.formatAmount(rateUnit.fromPerTick(deficit), unit);
            diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING, "Short by "+defStr, PORT_ID));
        }else{
            port.status = NodePort.Status.OK;
            overallStatus = NodePort.Status.OK;
            throughputScale = 1;
            if(supplied>target+tol){
                double surplus = supplied-target;
                String surStr = "RF/t".equals(unit)?(RateUnit.formatNum(surplus)+" RF/t"):rateUnit.formatAmount(rateUnit.fromPerTick(surplus), unit);
                port.tooltipExtra = "Surplus: +"+surStr;
            }
        }
    }
    @Override
    public FormattedText getDetailedTooltip(){
        FormattedText ft = new FormattedText();
        ft.addText(getTitle()+"\n");
        ft.addText("Target Rate: "+getFormattedTargetRate()+"\n");
        NodePort port = getInputPort(PORT_ID);
        if(port!=null){
            double actualDisplay = "RF/t".equals(unit)?port.actualRate:rateUnit.fromPerTick(port.actualRate);
            String actualStr = "RF/t".equals(unit)?(RateUnit.formatNum(actualDisplay)+" RF/t"):rateUnit.formatAmount(actualDisplay, unit);
            ft.addText("Current Supply: "+actualStr+"\n");
        }
        if(!diagnostics.isEmpty()){
            ft.addText("\n");
            for(NodeDiagnostic d : diagnostics){
                ft.addText("["+d.severity+"] "+d.message+"\n");
            }
        }
        return ft;
    }
}
