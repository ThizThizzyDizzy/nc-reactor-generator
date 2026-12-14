package net.ncplanner.plannerator.ncpf.configuration;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFElement;
@Deprecated
public class NCPFOverhaulPBRConfiguration extends NCPFConfiguration{
    public List<NCPFElement> blocks = new ArrayList<>();
    public NCPFOverhaulPBRConfiguration(){
        super("nuclearcraft:overhaul_pbr");
        defineNCPFField(getClass(), "blocks", (c) -> c.blocks, (lst) -> blocks = lst);
    }
    @Override
    public String getName(){
        return "Overhaul PBR Configuration";
    }
}
