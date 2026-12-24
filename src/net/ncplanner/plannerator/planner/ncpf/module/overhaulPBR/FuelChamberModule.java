package net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR;
import java.util.function.Supplier;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.Fuel;
import net.ncplanner.plannerator.planner.ncpf.module.BlockFunctionModule;
import net.ncplanner.plannerator.planner.ncpf.module.RecipesBlockModule;
@RegisterWith(module = OverhaulModule.class)
public class FuelChamberModule extends BlockFunctionModule implements RecipesBlockModule{
    public FuelChamberModule(){
        super("nuclearcraft:overhaul_pbr:fuel_chamber");
    }
    @Override
    public String getFunctionName(){
        return "Fuel Chamber";
    }
    @Override
    public Supplier<NCPFElement> getRecipeElement(){
        return Fuel::new;
    }
}
