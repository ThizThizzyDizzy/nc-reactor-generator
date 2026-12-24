package net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import net.ncplanner.plannerator.multiblock.generator.lite.CompiledConfiguration;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.Electrolyte;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.ElectrolyzerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulElectrolyzerSettingsModule;
public class CompiledOverhaulElectrolyzerConfiguration implements CompiledConfiguration{
    public int minSize, maxSize, baseTime, basePower;
    public NCPFElementDefinition[] blockDefinition, recipeDefinition;
    public String[] blockDisplayName, recipeDisplayName;
    public Image[] blockTexture, blockDisplayTexture, recipeDisplayTexture;
    public boolean[] blockCasing, blockEdge, blockController, blockInputPort, blockOutputPort;
    public boolean[] blockCathodeTerminal, blockAnodeTerminal, blockCathode, blockAnode, blockDiaphragm, blockPlainCasing;
    public double[] cathodeEfficiency, anodeEfficiency, diaphragmEfficiency, diaphragmContact, recipeTime, recipePower, electrolyteEfficiency;
    public boolean[] recipeHasStats;
    public long[] recipeFluidInputAmount;
    public NCPFElementDefinition[] electrolyteDefinition;
    public String[] electrolyteDisplayName, electrolyteGroup, recipeGroup;
    public Image[] electrolyteDisplayTexture;
    public int cathodeTerminal = -1, anodeTerminal = -1, plainCasing = -1;

    public int[] recipeInputPorts, recipeOutputPorts;
    public static boolean matchesRecipe(NCPFElementDefinition a, NCPFElementDefinition b){
        return a==b||a!=null&&b!=null&&a.matches(b);
    }
    public static CompiledOverhaulElectrolyzerConfiguration compile(OverhaulElectrolyzerConfiguration config){
        CompiledOverhaulElectrolyzerConfiguration c = new CompiledOverhaulElectrolyzerConfiguration();
        OverhaulElectrolyzerSettingsModule s = config.settings==null?new OverhaulElectrolyzerSettingsModule():config.settings;
        c.minSize = s.minSize;
        c.maxSize = s.maxSize;
        c.baseTime = s.baseTime;
        c.basePower = s.basePower;
        int n = config.blocks.size();
        c.blockDefinition = new NCPFElementDefinition[n];
        c.blockDisplayName = new String[n];
        c.blockTexture = new Image[n];
        c.blockDisplayTexture = new Image[n];
        c.blockCasing = new boolean[n];
        c.blockEdge = new boolean[n];
        c.blockController = new boolean[n];
        c.blockInputPort = new boolean[n];
        c.blockOutputPort = new boolean[n];
        c.blockCathodeTerminal = new boolean[n];
        c.blockAnodeTerminal = new boolean[n];
        c.blockCathode = new boolean[n];
        c.blockAnode = new boolean[n];
        c.blockDiaphragm = new boolean[n];
        c.blockPlainCasing = new boolean[n];
        c.cathodeEfficiency = new double[n];
        c.anodeEfficiency = new double[n];
        c.diaphragmEfficiency = new double[n];
        c.diaphragmContact = new double[n];
        for(int i = 0; i<n; i++){
            BlockElement b = config.blocks.get(i);
            c.blockDefinition[i] = b.definition;
            c.blockDisplayName[i] = b.getDisplayName();
            c.blockTexture[i] = b.getTexture();
            c.blockDisplayTexture[i] = b.getDisplayTexture();
            c.blockEdge[i] = b.casing!=null&&b.casing.edge;
            c.blockController[i] = b.controller!=null;
            c.blockInputPort[i] = b.processPort!=null&&!b.processPort.output;
            c.blockOutputPort[i] = b.processPort!=null&&b.processPort.output;
            c.blockCathodeTerminal[i] = b.cathodeTerminal!=null;
            c.blockAnodeTerminal[i] = b.anodeTerminal!=null;
            c.blockCathode[i] = b.cathode!=null;
            c.blockAnode[i] = b.anode!=null;
            c.blockDiaphragm[i] = b.diaphragm!=null;
            c.blockCasing[i] = b.casing!=null||b.controller!=null||b.port!=null||b.powerPort!=null
                    ||b.processPort!=null||b.reservoirPort!=null||b.cathodeTerminal!=null||b.anodeTerminal!=null;
            c.blockPlainCasing[i] = b.casing!=null&&b.controller==null&&b.port==null&&b.powerPort==null
                    &&b.processPort==null&&b.reservoirPort==null&&b.cathodeTerminal==null&&b.anodeTerminal==null;
            if(b.cathode!=null)c.cathodeEfficiency[i] = b.cathode.efficiency;
            if(b.anode!=null)c.anodeEfficiency[i] = b.anode.efficiency;
            if(b.diaphragm!=null){c.diaphragmEfficiency[i] = b.diaphragm.efficiency;c.diaphragmContact[i] = b.diaphragm.contactFactor;}
            if(c.blockCathodeTerminal[i])c.cathodeTerminal = i;
            if(c.blockAnodeTerminal[i])c.anodeTerminal = i;
            if(c.blockPlainCasing[i]&&(c.plainCasing<0||!c.blockEdge[i]))c.plainCasing = i;

        }
        n = config.recipes.size();
        c.recipeDefinition = new NCPFElementDefinition[n];
        c.recipeDisplayName = new String[n];
        c.recipeDisplayTexture = new Image[n];
        c.recipeTime = new double[n];
        c.recipePower = new double[n];
        c.recipeGroup = new String[n];
        c.recipeHasStats = new boolean[n];
        c.recipeFluidInputAmount = new long[n];
        c.recipeInputPorts = new int[n];
        c.recipeOutputPorts = new int[n];
        for(int i = 0; i<n; i++){
            ElectrolyzerRecipe r = config.recipes.get(i);
            c.recipeDefinition[i] = r.definition;
            c.recipeDisplayName[i] = r.getDisplayName();
            c.recipeDisplayTexture[i] = r.getDisplayTexture();
            c.recipeHasStats[i] = r.stats!=null;
            c.recipeFluidInputAmount[i] = r.getFluidInputAmount();
            if(r.stats!=null){
                c.recipeTime[i] = r.stats.timeMult;
                c.recipePower[i] = r.stats.powerMult;
                c.recipeGroup[i] = r.stats.electrolyteGroup;
            }
            for(NCPFElementStack stack : r.getRecipeDefinition().inputs)if(stack.amount>0)c.recipeInputPorts[i]++;
            for(NCPFElementStack stack : r.getRecipeDefinition().outputs)if(stack.amount>0)c.recipeOutputPorts[i]++;
        }
        n = config.electrolytes.size();
        c.electrolyteDefinition = new NCPFElementDefinition[n];
        c.electrolyteDisplayName = new String[n];
        c.electrolyteDisplayTexture = new Image[n];
        c.electrolyteEfficiency = new double[n];
        c.electrolyteGroup = new String[n];
        for(int i = 0; i<n; i++){
            Electrolyte e = config.electrolytes.get(i);
            c.electrolyteDefinition[i] = e.definition;
            c.electrolyteDisplayName[i] = e.getDisplayName();
            c.electrolyteDisplayTexture[i] = e.getDisplayTexture();
            if(e.stats!=null){c.electrolyteEfficiency[i] = e.stats.efficiency;c.electrolyteGroup[i] = e.stats.group;}
        }
        return c;
    }
}
