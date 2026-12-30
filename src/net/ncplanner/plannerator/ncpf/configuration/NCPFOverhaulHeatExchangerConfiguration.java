package net.ncplanner.plannerator.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFElement;
public class NCPFOverhaulHeatExchangerConfiguration extends NCPFConfiguration{
    public List<NCPFElement> blocks = new ArrayList<>();
    public NCPFOverhaulHeatExchangerConfiguration(){
        super("nuclearcraft:overhaul_heat_exchanger");
        defineNCPFField(getClass(), "blocks", (config) -> config.blocks, (lst) -> blocks = lst);
    }
    @Override
    public String getName(){
        return "Overhaul Heat Exchanger Configuration";
    }
}
