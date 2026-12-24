package net.ncplanner.plannerator.ncpf.element;
import java.util.Objects;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@Deprecated
@RegisterWith(module = CoreModule.class)
public class NCPFLegacyFluidElement extends NCPFSettingsElement{
    public String name = "";
    public boolean gaseous;
    public NCPFLegacyFluidElement(){
        super("legacy_fluid");
        addString("name", () -> name, (v) -> name = v, "Name", Type.NAME);
        addBoolean("gaseous", () -> gaseous, (v) -> gaseous = Boolean.TRUE.equals(v), "Gas");
    }
    public NCPFLegacyFluidElement(String name){
        this();
        if(name.contains(":"))throw new IllegalArgumentException("NCPFLegacyFluidElement must not be namespaced!");
        this.name = name;
    }
    @Override
    public boolean matches(NCPFElementDefinition definition){
        if(this==definition)return true;
        if(!(definition instanceof NCPFLegacyFluidElement))return false;
        return Objects.equals(name, ((NCPFLegacyFluidElement)definition).name);
    }
    @Override
    public String getName(){
        return name;
    }
    @Override
    public String getTypeName(){
        return "Legacy Fluid";
    }
}
