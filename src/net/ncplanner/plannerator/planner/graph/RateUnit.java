package net.ncplanner.plannerator.planner.graph;
/**
 * Time unit for Target and Input node rates, converting to/from the graph's
 * internal per-tick rate representation.
 */
public enum RateUnit{
    PER_TICK("/t", "Per Tick (/t)", 1.0),
    PER_SECOND("/s", "Per Second (/s)", 20.0),
    PER_MINUTE("/m", "Per Minute (/m)", 1200.0),
    PER_HOUR("/h", "Per Hour (/h)", 72000.0);
    public final String suffix;
    public final String label;
    public final double ticksPerUnit;
    RateUnit(String suffix, String label, double ticksPerUnit){
        this.suffix = suffix;
        this.label = label;
        this.ticksPerUnit = ticksPerUnit;
    }
    public double toPerTick(double amountInUnit){
        return amountInUnit/ticksPerUnit;
    }
    public double fromPerTick(double perTick){
        return perTick*ticksPerUnit;
    }
    public String formatAmount(double amountInUnit, String portUnit){
        String base = baseUnit(portUnit);
        if("RF/t".equals(portUnit)){
            return formatNum(toPerTick(amountInUnit))+" RF/t";
        }
        return formatNum(amountInUnit)+(base.isEmpty()?"":" "+base)+suffix;
    }
    public static String baseUnit(String portUnit){
        if(portUnit==null||portUnit.isEmpty())return "";
        if(portUnit.endsWith("/t"))return portUnit.substring(0, portUnit.length()-2);
        return portUnit;
    }
    public static RateUnit fromName(String name){
        if(name!=null){
            for(RateUnit u : values()){
                if(u.name().equalsIgnoreCase(name)||u.suffix.equalsIgnoreCase(name))return u;
            }
        }
        return PER_MINUTE;
    }
    public static RateUnit defaultForUnit(String portUnit){
        if("RF/t".equals(portUnit)||"mb/t".equals(portUnit))return PER_TICK;
        return PER_MINUTE;
    }
    public static String formatNum(double value){
        double abs = Math.abs(value);
        if(abs<1e-9)return "0";
        if(abs<0.001)return trimZeros(String.format("%.5f", value));
        if(abs<0.1)return trimZeros(String.format("%.4f", value));
        if(abs<10&&Math.abs(value-Math.round(value))>=0.005)return trimZeros(String.format("%.2f", value));
        if(Math.abs(value-Math.round(value))<0.05)return String.format("%,d", Math.round(value));
        return String.format("%,.1f", value);
    }
    private static String trimZeros(String s){
        if(!s.contains("."))return s;
        int end = s.length();
        while(end>0&&s.charAt(end-1)=='0')end--;
        if(end>0&&s.charAt(end-1)=='.')end--;
        return s.substring(0, end);
    }
}
