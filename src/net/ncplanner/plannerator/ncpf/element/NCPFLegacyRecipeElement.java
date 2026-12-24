package net.ncplanner.plannerator.ncpf.element;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@Deprecated
@RegisterWith(module = CoreModule.class)
public class NCPFLegacyRecipeElement extends NCPFSettingsElement{
    public HashSet<NCPFElementStack> inputs = new HashSet<>();
    public HashSet<NCPFElementStack> outputs = new HashSet<>();
    public NCPFLegacyRecipeElement(){
        super("legacy_recipe");
        addElementStacks("inputs", () -> inputs, (elems) -> inputs = elems, "Inputs");
        addElementStacks("outputs", () -> outputs, (elems) -> outputs = elems, "Outputs");
    }
    @Override
    public boolean matches(NCPFElementDefinition definition){
        if(this==definition)return true;
        if(!(definition instanceof NCPFLegacyRecipeElement))return false;
        NCPFLegacyRecipeElement other = (NCPFLegacyRecipeElement)definition;
        return matchesStacks(inputs, other.inputs)&&matchesStacks(outputs, other.outputs);
    }
    private static boolean matchesStacks(Set<NCPFElementStack> first, Set<NCPFElementStack> second){
        if(first.size()!=second.size())return false;
        ArrayList<NCPFElementStack> remaining = new ArrayList<>(second);
        for(NCPFElementStack stack : first){
            int match = -1;
            for(int i = 0; i<remaining.size(); i++){
                NCPFElementStack other = remaining.get(i);
                if(stack.amount==other.amount&&stack.definition.matches(other.definition)){
                    match = i;
                    break;
                }
            }
            if(match<0)return false;
            remaining.remove(match);
        }
        return true;
    }
    @Override
    public String getName(){
        ArrayList<String> inputStrs = new ArrayList<>();
        ArrayList<String> outputStrs = new ArrayList<>();
        for(NCPFElementStack stack : inputs)inputStrs.add(stack.toString());
        for(NCPFElementStack stack : outputs)outputStrs.add(stack.toString());
        Collections.sort(inputStrs);
        Collections.sort(outputStrs);
        return "["+String.join(", ", inputStrs)+"]->["+String.join(", ", outputStrs)+"]";
    }
    @Override
    public String getTypeName(){
        return "Legacy Recipe";
    }
    public float getOutputRatio(){
        int input = 0;
        for(NCPFElementStack in : inputs)input += in.amount;
        int output = 0;
        for(NCPFElementStack out : outputs)output += out.amount;
        return (float)output/input;
    }
}
