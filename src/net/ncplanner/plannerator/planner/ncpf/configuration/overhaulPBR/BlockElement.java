package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.ncpf.configuration.BlockRecipesElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.CasingModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.ConductorModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.ControllerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.CoolantVentModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.CoolerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.FuelChamberModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.IrradiatorModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.ModeratorModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.NeutronShieldModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.NeutronSourceModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.PortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.RecipePortsModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulPBR.ReflectorModule;
public class BlockElement extends BlockRecipesElement{
    public ConductorModule conductor;
    public CasingModule casing;
    public ControllerModule controller;
    public CoolantVentModule coolantVent;
    public FuelChamberModule fuelChamber;
    public IrradiatorModule irradiator;
    public ReflectorModule reflector;
    public ModeratorModule moderator;
    public NeutronShieldModule neutronShield;
    public CoolerModule cooler;
    public NeutronSourceModule neutronSource;
    public PortModule port;
    public RecipePortsModule recipePorts;
    public List<Fuel> fuels = new ArrayList<>();
    public List<CoolerRecipe> coolerRecipes = new ArrayList<>();
    public List<IrradiatorRecipe> irradiatorRecipes = new ArrayList<>();

    public BlockElement parent;//not saved, the parent block for this port
    public BlockElement unToggled;//not saved, the untoggled version of this block
    public BlockElement toggled;//not saved, the toggled version of this block
    public BlockElement(){
        definePlanneratorModule(() -> conductor, (m) -> conductor = m, ConductorModule::new);
        definePlanneratorModule(() -> casing, (m) -> casing = m, CasingModule::new);
        definePlanneratorModule(() -> controller, (m) -> controller = m, ControllerModule::new);
        definePlanneratorModule(() -> coolantVent, (m) -> coolantVent = m, CoolantVentModule::new);
        definePlanneratorModule(() -> fuelChamber, (m) -> fuelChamber = m, FuelChamberModule::new);
        definePlanneratorModule(() -> irradiator, (m) -> irradiator = m, IrradiatorModule::new);
        definePlanneratorModule(() -> reflector, (m) -> reflector = m, ReflectorModule::new);
        definePlanneratorModule(() -> moderator, (m) -> moderator = m, ModeratorModule::new);
        definePlanneratorModule(() -> neutronShield, (m) -> neutronShield = m, NeutronShieldModule::new);
        definePlanneratorModule(() -> cooler, (m) -> cooler = m, CoolerModule::new);
        definePlanneratorModule(() -> neutronSource, (m) -> neutronSource = m, NeutronSourceModule::new);
        definePlanneratorModule(() -> port, (m) -> port = m, PortModule::new);
        definePlanneratorModule(() -> recipePorts, (m) -> recipePorts = m, RecipePortsModule::new);
        definePlanneratorRecipes(getClass(), () -> fuelChamber, (e) -> e.fuels, () -> recipePorts, (e, lst) -> e.fuels = lst, Fuel::new);
        definePlanneratorRecipes(getClass(), () -> cooler, (e) -> e.coolerRecipes, () -> recipePorts, (e, lst) -> e.coolerRecipes = lst, CoolerRecipe::new);
        definePlanneratorRecipes(getClass(), () -> irradiator, (e) -> e.irradiatorRecipes, () -> recipePorts, (e, lst) -> e.irradiatorRecipes = lst, IrradiatorRecipe::new);
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        // Ports and vents are face casing, even when their configuration omits the casing module.
        if((port!=null||coolantVent!=null)&&casing==null)casing = setModule(new CasingModule(false));
    }
    public boolean blocksLOS(){
        return fuelChamber!=null||irradiator!=null||reflector!=null;
    }
    public boolean createsCluster(){
        return fuelChamber!=null||irradiator!=null||neutronShield!=null;
    }
    @Override
    public BlockRecipesElement getParent(){
        return parent;
    }
}
