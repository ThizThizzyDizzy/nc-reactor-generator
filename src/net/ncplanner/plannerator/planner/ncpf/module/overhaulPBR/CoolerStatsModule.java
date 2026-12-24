package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.module.NCPFStatsModule;
@RegisterWith(module = OverhaulModule.class)
public class CoolerStatsModule extends NCPFStatsModule{
    public int cooling;
    public CoolerStatsModule(){
        super("nuclearcraft:overhaul_pbr:cooler_stats");
        addInteger("cooling", () -> cooling, (v) -> cooling = v, "Cooling");
    }
    @Override
    public String getFriendlyName(){
        return "Cooler Stats";
    }
}
