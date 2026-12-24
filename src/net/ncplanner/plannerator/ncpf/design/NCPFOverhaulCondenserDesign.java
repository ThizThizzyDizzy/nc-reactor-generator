package net.ncplanner.plannerator.ncpf.design;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFFile;
import net.ncplanner.plannerator.ncpf.configuration.NCPFOverhaulCondenserConfiguration;
import net.ncplanner.plannerator.ncpf.io.NCPFList;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = OverhaulModule.class)
public class NCPFOverhaulCondenserDesign extends NCPFCuboidalMultiblockDesign{
    public NCPFElement dissipationFluid;
    public NCPFElement[][][] blockRecipes;
    public byte[][][][] tubeSettings;
    public NCPFOverhaulCondenserDesign(){
        super("nuclearcraft:overhaul_condenser");
    }
    public NCPFOverhaulCondenserDesign(NCPFFile file){
        this();
        this.file = file;
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        super.convertFromObject(ncpf);
        blockRecipes = new NCPFElement[design.length][design[0].length][design[0][0].length];
        tubeSettings = new byte[design.length][design[0].length][design[0][0].length][];
        NCPFOverhaulCondenserConfiguration config = getConfiguration();
        ncpf.getDefined3DArray("design", design, config.blocks);
        ncpf.getRecipe3DArray("block_recipes", blockRecipes, design);
        dissipationFluid = ncpf.getIndex("dissipation_fluid", config.dissipationFluids);
        NCPFList settingsList = ncpf.getNCPFList("tube_settings");
        if(settingsList!=null){
            for(int i = 0; i<settingsList.size(); i++){
                NCPFObject entry = settingsList.getNCPFObject(i);
                if(entry==null)continue;
                NCPFList pos = entry.getNCPFList("pos");
                NCPFList vals = entry.getNCPFList("settings");
                if(pos==null||vals==null||pos.size()<3||vals.size()<6)continue;
                int x = pos.getInteger(0);
                int y = pos.getInteger(1);
                int z = pos.getInteger(2);
                if(x<0||y<0||z<0||x>=design.length||y>=design[0].length||z>=design[0][0].length)continue;
                byte[] arr = new byte[6];
                for(int d = 0; d<6; d++){
                    Integer v = vals.getInteger(d);
                    arr[d] = v==null?0:v.byteValue();
                }
                tubeSettings[x][y][z] = arr;
            }
        }
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        super.convertToObject(ncpf);
        NCPFOverhaulCondenserConfiguration config = getConfiguration();
        ncpf.setDefined3DArray("design", design, config.blocks);
        ncpf.setRecipe3DArray("block_recipes", blockRecipes, design);
        ncpf.setIndex("dissipation_fluid", dissipationFluid, config.dissipationFluids);
        if(tubeSettings!=null){
            NCPFList<NCPFObject> settingsList = new NCPFList<>();
            for(int x = 0; x<tubeSettings.length; x++){
                for(int y = 0; y<tubeSettings[x].length; y++){
                    for(int z = 0; z<tubeSettings[x][y].length; z++){
                        byte[] arr = tubeSettings[x][y][z];
                        if(arr==null||arr.length<6)continue;
                        boolean anyNonZero = false;
                        for(int d = 0; d<6; d++){
                            if(arr[d]!=0){
                                anyNonZero = true;
                                break;
                            }
                        }
                        if(!anyNonZero)continue;
                        NCPFObject entry = new NCPFObject();
                        NCPFList<Integer> pos = new NCPFList<>();
                        pos.add(x);
                        pos.add(y);
                        pos.add(z);
                        NCPFList<Integer> vals = new NCPFList<>();
                        for(int d = 0; d<6; d++)vals.add((int)arr[d]);
                        entry.setNCPFList("pos", pos);
                        entry.setNCPFList("settings", vals);
                        settingsList.add(entry);
                    }
                }
            }
            if(!settingsList.isEmpty())ncpf.setNCPFList("tube_settings", settingsList);
        }
    }
}
