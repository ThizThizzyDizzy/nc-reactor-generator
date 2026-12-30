package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.Map;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
/**
 * Fixed-rate external supply / raw input node.
 * Useful both to mark an input as a raw imported material (stopping upstream expansion)
 * and to feed a fixed quantity (e.g. Steam into a Turbine) without building a producer.
 */
public class InputGraphNode extends GraphNode{
    public static final String PORT_ID = "out:supply";
    public NCPFElementDefinition resource;
    public String displayName;
    public String unit;
    public double supplyAmount;
    public RateUnit rateUnit;
    private Image cachedTexture;
    private boolean textureResolved = false;
    public InputGraphNode(NCPFElementDefinition resource, String displayName, String unit, double supplyAmount, RateUnit rateUnit){
        super();
        this.resource = resource;
        this.displayName = displayName!=null&&!displayName.isEmpty()?displayName:(resource!=null?resource.getName():"Input");
        this.unit = unit!=null&&!unit.isEmpty()?unit:"items/t";
        this.supplyAmount = Math.max(0, supplyAmount);
        this.rateUnit = "RF/t".equals(this.unit)?RateUnit.PER_TICK:(rateUnit!=null?rateUnit:RateUnit.defaultForUnit(this.unit));
    }
    public double getSupplyRatePerTick(){
        if("RF/t".equals(unit))return Math.max(0, supplyAmount);
        return Math.max(0, rateUnit.toPerTick(supplyAmount));
    }
    public void setSupplyRatePerTick(double perTick){
        if("RF/t".equals(unit)){
            supplyAmount = Math.max(0, perTick);
        }else{
            supplyAmount = Math.max(0, rateUnit.fromPerTick(perTick));
        }
    }
    public String getFormattedSupplyRate(){
        if("RF/t".equals(unit))return RateUnit.formatNum(supplyAmount)+" RF/t";
        return rateUnit.formatAmount(supplyAmount, unit);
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
        return "Input: "+displayName;
    }
    @Override
    public String getSubtitle(){
        return "Supply: "+getFormattedSupplyRate();
    }
    @Override
    public Image getIcon(){
        return resolveTexture();
    }
    @Override
    public void refreshPorts(){
        inputPorts.clear();
        outputPorts.clear();
        double rate = getSupplyRatePerTick();
        Image tex = resolveTexture();
        NodePort port = new NodePort(PORT_ID, NodePort.Direction.OUTPUT, resource, displayName, unit, rate, rate, tex);
        port.connectable = true;
        if("RF/t".equals(unit)){
            port.color = new Color(210, 120, 45, 255);
        }
        outputPorts.add(port);
    }
    @Override
    public void evaluate(Map<String, Double> linkedInputRates){
        NodePort port = getOutputPort(PORT_ID);
        if(port==null)return;
        double rate = getSupplyRatePerTick();
        port.rate = rate;
        port.maxRate = rate;
        port.actualRate = rate;
        throughputScale = 1.0;
        if("RF/t".equals(unit)){
            powerOutputRF = rate;
        }
        overallStatus = rate>1e-12?NodePort.Status.OK:NodePort.Status.BOTTLENECKED;
    }
    @Override
    public FormattedText getDetailedTooltip(){
        FormattedText ft = new FormattedText();
        ft.addText(getTitle()+"\n");
        ft.addText("Fixed Supply: "+getFormattedSupplyRate()+"\n");
        NodePort port = getOutputPort(PORT_ID);
        if(port!=null&&port.usedRate>0){
            double usedDisplay = "RF/t".equals(unit)?port.usedRate:rateUnit.fromPerTick(port.usedRate);
            String usedStr = "RF/t".equals(unit)?(RateUnit.formatNum(usedDisplay)+" RF/t"):rateUnit.formatAmount(usedDisplay, unit);
            ft.addText("Used: "+usedStr+"\n");
        }
        return ft;
    }
}
