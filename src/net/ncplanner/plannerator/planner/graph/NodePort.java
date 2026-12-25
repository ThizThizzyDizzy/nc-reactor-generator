package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.Objects;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyBlockElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyItemElement;
import net.ncplanner.plannerator.ncpf.element.NCPFListElement;
import net.ncplanner.plannerator.ncpf.element.NCPFOredictElement;
import net.ncplanner.plannerator.ncpf.element.NCPFRecipeElement;
import net.ncplanner.plannerator.ncpf.element.NCPFStackListElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.ncpf.module.TagsModule;
public class NodePort{
    public static final NCPFElementDefinition RF_RESOURCE = new NCPFRecipeElement("ncpf:rf");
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
     * Downstream demand propagated backward from targets/consumers during graph evaluation.
     */
    public double demandedRate;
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
        if("RF/t".equals(this.unit))return true;
        if(this.resource==null||other.resource==null)return false;
        return resourcesMatch(this.resource, other.resource);
    }
    public static boolean resourcesMatch(NCPFElementDefinition a, NCPFElementDefinition b){
        if(a==null||b==null)return false;
        if(a.matches(b)||b.matches(a))return true;
        if(a instanceof NCPFListElement){
            for(NCPFElementDefinition sub : ((NCPFListElement)a).elements){
                if(resourcesMatch(sub, b))return true;
            }
        }
        if(b instanceof NCPFListElement){
            for(NCPFElementDefinition sub : ((NCPFListElement)b).elements){
                if(resourcesMatch(a, sub))return true;
            }
        }
        if(a instanceof NCPFStackListElement){
            for(NCPFElementStack sub : ((NCPFStackListElement)a).elements){
                if(resourcesMatch(sub.definition, b))return true;
            }
        }
        if(b instanceof NCPFStackListElement){
            for(NCPFElementStack sub : ((NCPFStackListElement)b).elements){
                if(resourcesMatch(a, sub.definition))return true;
            }
        }
        if(a instanceof NCPFOredictElement&&matchesOredictTag(((NCPFOredictElement)a).oredict, b))return true;
        if(b instanceof NCPFOredictElement&&matchesOredictTag(((NCPFOredictElement)b).oredict, a))return true;
        if(isLegacyItemOrBlock(a)&&isLegacyItemOrBlock(b)){
            Integer metaA = extractLegacyMetadata(a);
            Integer metaB = extractLegacyMetadata(b);
            boolean wildcardA = metaA!=null&&metaA==32767;
            boolean wildcardB = metaB!=null&&metaB==32767;
            if(!wildcardA&&!wildcardB&&!Objects.equals(metaA, metaB))return false;
        }
        if(a instanceof NCPFLegacyBlockElement ba&&b instanceof NCPFLegacyBlockElement bb
                &&!ba.blockstate.isEmpty()&&!bb.blockstate.isEmpty()
                &&!ba.blockstate.equals(bb.blockstate))return false;
        String nbtA = extractLegacyNbt(a);
        String nbtB = extractLegacyNbt(b);
        if(!Objects.equals(nbtA, nbtB))return false;
        String na = a.getName();
        String nb = b.getName();
        return na!=null&&nb!=null&&na.equalsIgnoreCase(nb);
    }
    private static boolean isLegacyItemOrBlock(NCPFElementDefinition def){
        return def instanceof NCPFLegacyItemElement||def instanceof NCPFLegacyBlockElement;
    }
    private static Integer extractLegacyMetadata(NCPFElementDefinition def){
        if(def instanceof NCPFLegacyItemElement item)return item.metadata;
        if(def instanceof NCPFLegacyBlockElement block)return block.metadata;
        return null;
    }
    private static String extractLegacyNbt(NCPFElementDefinition def){
        if(def instanceof NCPFLegacyItemElement item)return item.nbt;
        if(def instanceof NCPFLegacyBlockElement block)return block.nbt;
        return null;
    }
    private static boolean matchesOredictTag(String oredict, NCPFElementDefinition def){
        if(oredict==null||oredict.isEmpty()||def==null||Core.project==null)return false;
        for(NCPFConfiguration cfg : Core.project.conglomeration.configurations.values()){
            NCPFElement elem = cfg.tryFindElementDetails(def);
            if(elem!=null){
                TagsModule tags = elem.getModule(TagsModule::new);
                if(tags!=null&&tags.tags!=null&&tags.tags.contains(oredict))return true;
            }
        }
        return false;
    }
    public double getSaturation(){
        if(rate<=0){
            if("RF/t".equals(unit)&&status==Status.OK)return 1.0;
            return actualRate>0?1.0:0.0;
        }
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
        double abs = Math.abs(value);
        if(abs<1e-9)return "0";
        if(abs<0.001)return trimZeros(String.format("%.5f", value));
        if(abs<0.1)return trimZeros(String.format("%.4f", value));
        if(abs<10&&Math.abs(value-Math.round(value))>=0.005)return trimZeros(String.format("%.2f", value));
        if(Math.abs(value-Math.round(value))<0.05)return String.format("%,d", Math.round(value));
        return String.format("%,.1f", value);
    }
    /**
     * Formats a rate with the shortest time unit (/t, /s, /m, /h) that makes the value >= 1
     * (keeping RF/t unchanged).
     */
    public String formatRateWithUnit(double value){
        return formatAdaptive(value, unit);
    }
    /**
     * Formats a pair of rates (e.g. actual / nominal) sharing the shortest time unit
     * (/t, /s, /m, /h) that makes the reference rate >= 1.
     */
    public String formatRatePairWithUnit(double a, double b){
        if(unit==null||!unit.endsWith("/t")||"RF/t".equals(unit)){
            return formatRate(a)+" / "+formatRate(b)+(unit!=null&&!unit.isEmpty()?" "+unit:"");
        }
        String base = unit.substring(0, unit.length()-2);
        double ref = Math.max(Math.abs(a), Math.abs(b));
        double mult = chooseTimeMultiplier(ref);
        String suffix = timeSuffix(mult);
        return formatRate(a*mult)+" / "+formatRate(b*mult)+" "+base+suffix;
    }
    public String formatAdaptive(double value, String u){
        if(u==null||!u.endsWith("/t")||"RF/t".equals(u)){
            return formatRate(value)+(u!=null&&!u.isEmpty()?" "+u:"");
        }
        String base = u.substring(0, u.length()-2);
        double mult = chooseTimeMultiplier(Math.abs(value));
        String suffix = timeSuffix(mult);
        return formatRate(value*mult)+" "+base+suffix;
    }
    private static double chooseTimeMultiplier(double absPerTick){
        if(absPerTick<=1e-12||absPerTick>=1.0)return 1.0;
        if(absPerTick*20.0>=1.0)return 20.0;
        if(absPerTick*1200.0>=1.0)return 1200.0;
        return 72000.0;
    }
    private static String timeSuffix(double mult){
        if(mult==1.0)return "/t";
        if(mult==20.0)return "/s";
        if(mult==1200.0)return "/m";
        return "/h";
    }
    private static String trimZeros(String s){
        if(!s.contains("."))return s;
        int end = s.length();
        while(end>0&&s.charAt(end-1)=='0')end--;
        if(end>0&&s.charAt(end-1)=='.')end--;
        return s.substring(0, end);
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
