package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class FuelStatsModule extends NCPFStatsModule{
    public float efficiency;
    public int heat;
    public float time;
    public int criticality;
    public int intrinsicFlux;
    public boolean selfPriming;
    public FuelStatsModule(){
        super("nuclearcraft:overhaul_pbr:fuel_stats");
        addFloat("efficiency", () -> efficiency, (v) -> efficiency = v, "Efficiency");
        addInteger("heat", () -> heat, (v) -> heat = v, "Heat");
        addFloat("time", () -> time, (v) -> time = v, "Time");
        addInteger("criticality", () -> criticality, (v) -> criticality = v, "Criticality");
        addInteger("intrinsic_flux", () -> intrinsicFlux, (v) -> intrinsicFlux = v, "Intrinsic Flux");
        addBoolean("self_priming", () -> selfPriming, (v) -> selfPriming = v, "Self-Priming");
    }
    @Override
    public String getFriendlyName(){
        return "Fuel Stats";
    }
}
