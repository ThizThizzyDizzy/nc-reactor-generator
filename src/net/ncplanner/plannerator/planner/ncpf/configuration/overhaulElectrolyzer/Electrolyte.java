package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.ncpf.configuration.MultiblockRecipeElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.NamedTexturedNCPFElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.ElectrolyteModule;
public class Electrolyte extends NamedTexturedNCPFElement implements MultiblockRecipeElement{
    public ElectrolyteModule stats = new ElectrolyteModule();
    public Electrolyte(){definePlanneratorModule(() -> stats, (m) -> stats = m, ElectrolyteModule::new);}
    @Override
    public String getTitle(){return "Electrolyte";}
}
