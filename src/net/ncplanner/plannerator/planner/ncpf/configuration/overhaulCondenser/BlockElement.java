package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFMultipartModule;
import net.ncplanner.plannerator.planner.ncpf.configuration.BlockRecipesElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.CasingModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.ControllerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.InletModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.OutletModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.PortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.TubeModule;
public class BlockElement extends BlockRecipesElement{
    public CasingModule casing;
    public ControllerModule controller;
    public InletModule inlet;
    public OutletModule outlet;
    public PortModule port;
    public TubeModule tube;
    public NCPFMultipartModule multipart;
    public List<CondenserRecipe> recipes = new ArrayList<>();
    public BlockElement(){
        definePlanneratorModule(() -> casing, (m) -> casing = m, CasingModule::new);
        definePlanneratorModule(() -> controller, (m) -> controller = m, ControllerModule::new);
        definePlanneratorModule(() -> inlet, (m) -> inlet = m, InletModule::new);
        definePlanneratorModule(() -> outlet, (m) -> outlet = m, OutletModule::new);
        definePlanneratorModule(() -> port, (m) -> port = m, PortModule::new);
        definePlanneratorModule(() -> tube, (m) -> tube = m, TubeModule::new);
        definePlanneratorModule(() -> multipart, (m) -> multipart = m, NCPFMultipartModule::new);
        definePlanneratorRecipes(getClass(), () -> inlet, (e) -> e.recipes, () -> null, (e, lst) -> e.recipes = lst, CondenserRecipe::new);
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        if((controller!=null||inlet!=null||outlet!=null||port!=null)&&casing==null){
            casing = setModule(new CasingModule(false));
        }
    }
    @Override
    public BlockRecipesElement getParent(){
        return null;
    }
}
