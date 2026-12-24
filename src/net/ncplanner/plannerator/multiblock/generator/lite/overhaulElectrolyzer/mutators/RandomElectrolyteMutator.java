package net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.mutators;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Random;
import net.ncplanner.plannerator.multiblock.generator.lite.mutator.Mutator;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.LiteOverhaulElectrolyzer;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.setting.Setting;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.setting.SettingIndicies;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = OverhaulModule.class)
public class RandomElectrolyteMutator extends Mutator<LiteOverhaulElectrolyzer>{
    public SettingIndicies indicies = new SettingIndicies("Electrolytes");
    public RandomElectrolyteMutator(){
        super("nuclearcraft:overhaul_electrolyzer:random_electrolyte");
    }
    @Override
    public String getTitle(){
        return "Random Electrolyte Mutator";
    }
    @Override
    public String getTooltip(){
        return "Changes the electrolyzer's electrolyte to a random compatible electrolyte from the allowed list";
    }
    @Override
    public void run(LiteOverhaulElectrolyzer multiblock, Random rand){
        ArrayList<Integer> compatible = new ArrayList<>();
        for(int i : indicies.get())if(multiblock.recipe>=0&&Objects.equals(multiblock.configuration.recipeGroup[multiblock.recipe], multiblock.configuration.electrolyteGroup[i]))compatible.add(i);
        if(!compatible.isEmpty())multiblock.electrolyte = compatible.get(rand.nextInt(compatible.size()));
    }
    @Override
    public int getSettingCount(){
        return 1;
    }
    @Override
    public Setting getSetting(int i){
        return indicies;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        indicies.set(ncpf.getIntArray("indicies"));
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        ncpf.setIntArray("indicies", indicies.get());
    }
    @Override
    public void setIndicies(LiteOverhaulElectrolyzer multiblock){
        indicies.init(multiblock.configuration.electrolyteDisplayName, multiblock.configuration.electrolyteDisplayTexture);
    }
    @Override
    public void init(LiteOverhaulElectrolyzer multiblock){
    }
}
