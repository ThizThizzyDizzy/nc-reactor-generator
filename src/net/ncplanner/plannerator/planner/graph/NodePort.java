package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
public class NodePort{
    public enum Direction{
        INPUT,
        OUTPUT
    }
    public enum Status{
        UNLINKED,
        OK,
        UNDERFED,
        OVERLOADED,
        BOTTLENECKED
    }
    public final String id;
    public final Direction direction;
    public final NCPFElementDefinition resource;
    public final String displayName;
    public final String unit;
    /**
     * For OUTPUT ports: nominal/produced rate (e.g. mb/t or RF/t).
     * For INPUT ports: nominal/safe target intake rate (e.g. turbine maxInput).
     */
    public double rate;
    /**
     * Optional upper bound above nominal rate (e.g. turbine maxUnsafeInput).
     * If <= rate, nominal rate is also the hard cap.
     */
    public double maxRate;
    /**
     * Computed actual flow rate during graph evaluation.
     */
    public double actualRate;
    /**
     * For connectable OUTPUT ports: how much of {@link #actualRate} is consumed by downstream linked nodes.
     */
    public double usedRate;
    /**
     * Whether this input port is optional when unlinked (assumes infinite external supply).
     */
    public boolean optional = true;
    /**
     * Whether this port exposes a connection socket on the node edge (false for display-only outputs like Power).
     */
    public boolean connectable = true;
    public Image texture;
    public Color color;
    public String tooltipExtra;
    public Status status = Status.UNLINKED;
    public NodePort(String id, Direction direction, NCPFElementDefinition resource, String displayName, String unit, double rate){
        this(id, direction, resource, displayName, unit, rate, rate, null);
    }
    public NodePort(String id, Direction direction, NCPFElementDefinition resource, String displayName, String unit, double rate, double maxRate, Image texture){
        this.id = id;
        this.direction = direction;
        this.resource = resource;
        this.displayName = displayName!=null?displayName:(resource!=null?resource.toString():id);
        this.unit = unit!=null?unit:"";
        this.rate = rate;
        this.maxRate = Math.max(rate, maxRate);
        this.texture = texture;
        this.color = computeTextureColor(texture);
    }
    public boolean canConnectTo(NodePort other){
        if(other==null||!this.connectable||!other.connectable||this.direction==other.direction)return false;
        if(!this.unit.equals(other.unit))return false;
        if(this.resource==null||other.resource==null)return false;
        if(this.resource.matches(other.resource)||other.resource.matches(this.resource))return true;
        String a = this.resource.getName();
        String b = other.resource.getName();
        return a!=null&&b!=null&&a.equalsIgnoreCase(b);
    }
    public double getSaturation(){
        if(rate<=0)return actualRate>0?1.0:0.0;
        return Math.max(0.0, actualRate/rate);
    }
    /**
     * Bar fill ratio in [0..1+]:
     * - INPUT ports: input saturation (actualRate / rate)
     * - OUTPUT ports: downstream usage (usedRate / actualRate)
     */
    public double getBarRatio(){
        if(direction==Direction.OUTPUT){
            if(actualRate<=0)return 0.0;
            return Math.max(0.0, usedRate/actualRate);
        }
        return getSaturation();
    }
    public String formatRate(double value){
        if(Math.abs(value-Math.round(value))<0.05)return String.format("%,d", Math.round(value));
        return String.format("%,.1f", value);
    }
    public static Color computeTextureColor(Image img){
        if(img==null)return null;
        long rSum = 0, gSum = 0, bSum = 0, count = 0;
        int w = img.getWidth();
        int h = img.getHeight();
        for(int x = 0; x<w; x++){
            for(int y = 0; y<h; y++){
                int a = img.getAlpha(x, y);
                if(a<64)continue;
                rSum += img.getRed(x, y);
                gSum += img.getGreen(x, y);
                bSum += img.getBlue(x, y);
                count++;
            }
        }
        if(count==0)return null;
        int r = (int)(rSum/count);
        int g = (int)(gSum/count);
        int b = (int)(bSum/count);
        return new Color(r, g, b, 255);
    }
}
