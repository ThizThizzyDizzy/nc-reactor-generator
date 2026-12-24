package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;
import java.util.LinkedHashSet;
import java.util.Set;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.HeatExchangerRecipe;
import org.joml.Vector3d;
public class TubeNetwork{
    public final int id;
    public final Set<BlockPos> tubePositions = new LinkedHashSet<>();
    public final Set<BlockPos> inletPositions = new LinkedHashSet<>();
    public final Set<BlockPos> outletPositions = new LinkedHashSet<>();
    public Block masterInlet;
    public HeatExchangerRecipe recipe;
    public int usefulTubeCount;
    public Vector3d tubeFlow = new Vector3d();
    public Vector3d shellFlow = new Vector3d();
    public double flowCosine;
    public double baseHeatingMultiplier;
    public double baseCoolingMultiplier;
    public boolean contraflow;
    public boolean active;
    public double absMeanTempDiff;
    public double heatTransferRate;
    public double tubeRecipeRate;
    public double shellRecipeRate;
    public double tubeInputRate;
    public double tubeOutputRate;
    public double shellInputRate;
    public double shellOutputRate;
    public String inactiveReason;
    public TubeNetwork(int id){
        this.id = id;
    }
    public double getHeatRetention(){
        return baseCoolingMultiplier>0?baseHeatingMultiplier/baseCoolingMultiplier:0;
    }
    public String getTooltip(){
        StringBuilder sb = new StringBuilder();
        if(recipe!=null){
            sb.append(recipe.getDisplayName());
            if(active){
                sb.append(" (").append(fmt(tubeInputRate)).append(" -> ").append(fmt(tubeOutputRate)).append(" mB/t)");
            }
        }else{
            sb.append("No Recipe");
        }
        if(active){
            sb.append("\nHeat Transfer: ").append(fmt(heatTransferRate)).append(" H/t (").append(fmt(baseCoolingMultiplier)).append(" H/K/t)");
            sb.append("\nHeat Retention: ").append(Math.round(getHeatRetention()*100)).append("%");
            sb.append("\nMean Temp Diff: ").append(fmt(absMeanTempDiff)).append(" K");
        }else{
            sb.append("\nHeat Transfer: ").append(fmt(baseCoolingMultiplier)).append(" H/K/t");
            if(baseCoolingMultiplier>0){
                sb.append("\nHeat Retention: ").append(Math.round(getHeatRetention()*100)).append("%");
            }
            sb.append("\nStatus: ").append(inactiveReason==null?"Inactive":inactiveReason);
        }
        if(usefulTubeCount>0){
            sb.append("\nFlow Type: ").append(contraflow?"Countercurrent":"Cocurrent");
        }
        int total = tubePositions.size();
        int pct = total>0?(int)Math.round(100.0*usefulTubeCount/total):0;
        sb.append("\nUseful Tubes: ").append(usefulTubeCount).append("/").append(total).append(" (").append(pct).append("%)");
        return sb.toString();
    }
    static String fmt(double v){
        double r = Math.round(v*10.0)/10.0;
        if(Math.abs(r-Math.rint(r))<1e-9)return Long.toString((long)Math.rint(r));
        return Double.toString(r);
    }
}
