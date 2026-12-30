package net.ncplanner.plannerator.multiblock.generator.lite.overhaulCondenser.mutators;
import java.util.ArrayList;
import java.util.Random;
import net.ncplanner.plannerator.multiblock.generator.lite.mutator.Mutator;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulCondenser.LiteOverhaulCondenser;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.setting.Setting;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.setting.SettingIndicies;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = OverhaulModule.class)
public class RandomTubeMutator extends Mutator<LiteOverhaulCondenser>{
    public SettingIndicies indicies = new SettingIndicies("Tubes");
    public RandomTubeMutator(){
        super("nuclearcraft:overhaul_condenser:random_tube");
    }
    @Override
    public String getTitle(){return "Random Tube Mutator";}
    @Override
    public String getTooltip(){return "Places or replaces a condenser tube in the interior and updates tube connections";}
    @Override
    public void run(LiteOverhaulCondenser c, Random rand){
        int[] allowed = indicies.get();
        if(allowed.length==0)return;
        int x = 1+rand.nextInt(c.dims[0]);
        int y = 1+rand.nextInt(c.dims[1]);
        int z = 1+rand.nextInt(c.dims[2]);
        c.blocks[x][y][z] = allowed[rand.nextInt(allowed.length)];
        c.autoConnectTubes();
    }
    @Override
    public int getSettingCount(){return 1;}
    @Override
    public Setting getSetting(int i){return indicies;}
    @Override
    public void convertFromObject(NCPFObject ncpf){indicies.set(ncpf.getIntArray("indicies"));}
    @Override
    public void convertToObject(NCPFObject ncpf){ncpf.setIntArray("indicies", indicies.get());}
    @Override
    public void setIndicies(LiteOverhaulCondenser c){indicies.init(c.configuration.blockDisplayName, c.configuration.blockDisplayTexture);}
    @Override
    public void init(LiteOverhaulCondenser c){}
    @Override
    public void importFrom(LiteOverhaulCondenser c, NCPFConfigurationContainer container){
        setIndicies(c);
        ArrayList<Integer> allowed = new ArrayList<>();
        for(int i = 0; i<c.configuration.blockDefinition.length; i++){
            if(c.configuration.blockTube[i])allowed.add(i);
        }
        indicies.set(allowed.stream().mapToInt(Integer::intValue).toArray());
    }
}
