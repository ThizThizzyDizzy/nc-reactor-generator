package net.ncplanner.plannerator.ncpf.module;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = CoreModule.class)
public class NCPFRecipeProcessingModule extends NCPFModule{
    public ArrayList<NCPFElementStack> inputs;
    public ArrayList<NCPFElementStack> outputs;
    public Float time;
    public Float power;
    public NCPFRecipeProcessingModule(){
        super("ncpf:recipe_processing");
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        inputs = ncpf.containsKey("inputs")?ncpf.getDefinedNCPFList("inputs", NCPFElementStack::new):null;
        outputs = ncpf.containsKey("outputs")?ncpf.getDefinedNCPFList("outputs", NCPFElementStack::new):null;
        time = ncpf.getFloat("time");
        power = ncpf.getFloat("power");
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        if(inputs!=null&&!inputs.isEmpty())ncpf.setDefinedNCPFList("inputs", inputs);
        if(outputs!=null&&!outputs.isEmpty())ncpf.setDefinedNCPFList("outputs", outputs);
        if(time!=null)ncpf.setFloat("time", time);
        if(power!=null)ncpf.setFloat("power", power);
    }
    @Override
    public void conglomerate(NCPFModule addon){
        if(!(addon instanceof NCPFRecipeProcessingModule))return;
        NCPFRecipeProcessingModule other = (NCPFRecipeProcessingModule)addon;
        if(other.inputs!=null&&!other.inputs.isEmpty())inputs = new ArrayList<>(other.inputs);
        if(other.outputs!=null&&!other.outputs.isEmpty())outputs = new ArrayList<>(other.outputs);
        if(other.time!=null)time = other.time;
        if(other.power!=null)power = other.power;
    }
    @Override
    public boolean exists(){
        return (inputs!=null&&!inputs.isEmpty())||(outputs!=null&&!outputs.isEmpty())||time!=null||power!=null;
    }
    @Override
    public String getFriendlyName(){
        return "Recipe Processing";
    }
    public List<NCPFElementStack> getInputs(){
        return inputs;
    }
    public List<NCPFElementStack> getOutputs(){
        return outputs;
    }
}
