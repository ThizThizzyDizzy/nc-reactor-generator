package net.ncplanner.plannerator.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFElement;
public class NCPFOverhaulCondenserConfiguration extends NCPFConfiguration{
    public List<NCPFElement> blocks = new ArrayList<>();
    public List<NCPFElement> dissipationFluids = new ArrayList<>();
    public NCPFOverhaulCondenserConfiguration(){
        super("nuclearcraft:overhaul_condenser");
        defineNCPFField(getClass(), "blocks", (config) -> config.blocks, (lst) -> blocks = lst);
        defineNCPFField(getClass(), "dissipation_fluids", (config) -> config.dissipationFluids, (lst) -> dissipationFluids = lst);
    }
    @Override
    public String getName(){
        return "Overhaul Condenser Configuration";
    }
}
