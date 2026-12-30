package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.module.NCPFMultipartModule;
import net.ncplanner.plannerator.planner.ncpf.configuration.BlockRecipesElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.BaffleModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.CasingModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.ControllerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.InletModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.OutletModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.PortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulHeatExchanger.TubeModule;
public class BlockElement extends BlockRecipesElement{
    public CasingModule casing;
    public ControllerModule controller;
    public InletModule inlet;
    public OutletModule outlet;
    public TubeModule tube;
    public BaffleModule baffle;
    public PortModule port;
    public NCPFMultipartModule multipart;
    public List<HeatExchangerRecipe> recipes = new ArrayList<>();
    public BlockElement(){
        definePlanneratorModule(() -> casing, (m) -> casing = m, CasingModule::new);
        definePlanneratorModule(() -> controller, (m) -> controller = m, ControllerModule::new);
        definePlanneratorModule(() -> inlet, (m) -> inlet = m, InletModule::new);
        definePlanneratorModule(() -> outlet, (m) -> outlet = m, OutletModule::new);
        definePlanneratorModule(() -> tube, (m) -> tube = m, TubeModule::new);
        definePlanneratorModule(() -> baffle, (m) -> baffle = m, BaffleModule::new);
        definePlanneratorModule(() -> port, (m) -> port = m, PortModule::new);
        definePlanneratorModule(() -> multipart, (m) -> multipart = m, NCPFMultipartModule::new);
        definePlanneratorRecipes(getClass(), () -> inlet, (b) -> b.recipes, () -> null, (b, lst) -> b.recipes = lst, HeatExchangerRecipe::new);
    }
    @Override
    public BlockElement getParent(){
        return null;
    }
    @Override
    public String getTitle(){
        return "Block";
    }
}
