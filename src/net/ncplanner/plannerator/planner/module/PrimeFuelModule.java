package net.ncplanner.plannerator.planner.module;
import java.util.ArrayList;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.OverhaulMSR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.OverhaulSFR;
import net.ncplanner.plannerator.multiblock.underhaul.fissionsfr.UnderhaulSFR;
import net.ncplanner.plannerator.planner.MathUtil;
public class PrimeFuelModule extends Module<Integer>{
    public PrimeFuelModule(){
        super("prime_fuel");
    }
    @Override
    public String getDisplayName(){
        return "Prime Fuels";
    }
    @Override
    public String getDescription(){
        return "Highlights the number of cells/vessels in a multiblock, and shows if it's a prime number";
    }
    @Override
    public Integer calculateMultiblock(Multiblock m){
        if(m instanceof UnderhaulSFR){
            int totalCells = 0;
            ArrayList<net.ncplanner.plannerator.multiblock.underhaul.fissionsfr.Block> blocks = m.getBlocks();
            for(net.ncplanner.plannerator.multiblock.underhaul.fissionsfr.Block b : blocks){
                if(b.template.fuelCell!=null)totalCells++;
            }
            return totalCells;
        }
        if(m instanceof OverhaulSFR){
            int totalCells = 0;
            ArrayList<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> blocks = m.getBlocks();
            for(net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b : blocks){
                if(b.template.fuelCell!=null)totalCells++;
            }
            return totalCells;
        }
        if(m instanceof OverhaulMSR){
            int totalVessels = 0;
            ArrayList<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> blocks = m.getBlocks();
            for(net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b : blocks){
                if(b.template.fuelVessel!=null)totalVessels++;
            }
            return totalVessels;
        }
        if(m instanceof OverhaulPBR){
            int totalChambers = 0;
            ArrayList<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> blocks = m.getBlocks();
            for(net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block b : blocks){
                if(b.template.fuelChamber!=null)totalChambers++;
            }
            return totalChambers;
        }
        return null;
    }
    @Override
    public String getTooltip(Multiblock m, Integer o){
        if(m instanceof UnderhaulSFR||m instanceof OverhaulSFR||m instanceof OverhaulMSR||m instanceof OverhaulPBR){
            return (o>2?"Previous Prime: "+MathUtil.nextPrime(o, -1)+"\n":"")+"Fuels: "+o+(MathUtil.isPrime(o)?" (Prime)":"")+"\nNext prime: "+MathUtil.nextPrime(o, 1);
        }
        return "Rainbow Score: "+MathUtil.percent(o, 2);
    }
}
