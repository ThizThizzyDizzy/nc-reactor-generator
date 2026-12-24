package net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.mutators;
import java.util.ArrayList;
import java.util.Random;
import net.ncplanner.plannerator.multiblock.generator.lite.mutator.Mutator;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.LiteOverhaulElectrolyzer;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.setting.Setting;
import net.ncplanner.plannerator.multiblock.generator.lite.variable.setting.SettingIndicies;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = OverhaulModule.class)
public class RandomColumnMutator extends Mutator<LiteOverhaulElectrolyzer>{
    public SettingIndicies indicies = new SettingIndicies("Columns");
    public RandomColumnMutator(){super("nuclearcraft:overhaul_electrolyzer:random_column");}
    @Override
    public String getTitle(){return "Random Column Mutator";}
    @Override
    public String getTooltip(){return "Changes complete vertical columns and their paired electrode terminals; seeds separated electrode regions for an empty design";}
    @Override
    public void run(LiteOverhaulElectrolyzer d, Random rand){
        ArrayList<Integer> allowed = new ArrayList<>(), cathodes = new ArrayList<>(), anodes = new ArrayList<>(), diaphragms = new ArrayList<>();
        for(int index : indicies.get()){
            int b = index-1;
            if(b<0||d.configuration.blockCathode[b]||d.configuration.blockAnode[b]||d.configuration.blockDiaphragm[b])allowed.add(b);
            if(b>=0&&d.configuration.blockCathode[b])cathodes.add(b);
            if(b>=0&&d.configuration.blockAnode[b])anodes.add(b);
            if(b>=0&&d.configuration.blockDiaphragm[b])diaphragms.add(b);
        }
        if(allowed.isEmpty())return;
        if(d.speedMultiplier<=0&&!cathodes.isEmpty()&&!anodes.isEmpty()&&!diaphragms.isEmpty()&&(d.dims[0]>=3||d.dims[2]>=3)){
            boolean alongX = d.dims[0]>=3;
            int split = (alongX?d.dims[0]:d.dims[2])/2+1;
            int cathode = cathodes.get(rand.nextInt(cathodes.size())), anode = anodes.get(rand.nextInt(anodes.size())), diaphragm = diaphragms.get(rand.nextInt(diaphragms.size()));
            for(int x = 1; x<=d.dims[0]; x++)for(int z = 1; z<=d.dims[2]; z++){
                int axis = alongX?x:z;
                d.setColumn(x, z, axis==split?diaphragm:axis<split?cathode:anode, axis<split);
            }
        }else{
            int b = allowed.get(rand.nextInt(allowed.size()));
            d.setColumn(1+rand.nextInt(d.dims[0]), 1+rand.nextInt(d.dims[2]), b, b>=0&&d.configuration.blockCathode[b]&&(!d.configuration.blockAnode[b]||rand.nextBoolean()));
        }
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
    public void setIndicies(LiteOverhaulElectrolyzer d){indicies.init(d.configuration.blockDisplayName, d.configuration.blockDisplayTexture, "Air");}
    @Override
    public void init(LiteOverhaulElectrolyzer d){}
    @Override
    public void importFrom(LiteOverhaulElectrolyzer d, NCPFConfigurationContainer container){
        setIndicies(d);
        ArrayList<Integer> allowed = new ArrayList<>();
        allowed.add(0);
        for(int i = 0; i<d.configuration.blockDefinition.length; i++)if(d.configuration.blockCathode[i]||d.configuration.blockAnode[i]||d.configuration.blockDiaphragm[i])allowed.add(i+1);
        indicies.set(allowed.stream().mapToInt(Integer::intValue).toArray());
    }
}
