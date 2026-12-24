package net.ncplanner.plannerator.multiblock.generator.lite.overhaulCondenser;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import net.ncplanner.plannerator.multiblock.generator.lite.CompiledConfiguration;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulCondenserConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.DissipationFluid;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulCondenserSettingsModule;
public class CompiledOverhaulCondenserConfiguration implements CompiledConfiguration{
    public int minSize, maxSize;
    public boolean lmtd;
    public NCPFElementDefinition[] blockDefinition, fluidDefinition;
    public String[] blockDisplayName, fluidDisplayName;
    public Image[] blockTexture, blockDisplayTexture, fluidDisplayTexture;
    public boolean[] blockCasing, blockEdge, blockController, blockInlet, blockOutlet, blockPort, blockTube, blockPlainCasing;
    public double[] blockHeatTransferCoeff;
    public int[] fluidTemperature;
    public boolean[] fluidHasStats;
    // Inlet recipes (indexed by [blockIdx][recipeIdx])
    public NCPFElementDefinition[][] blockRecipeDefinition;
    public String[][] blockRecipeDisplayName;
    public double[][] blockRecipeCoolingRequired, blockRecipeFlowBonus;
    public int[][] blockRecipeInputTemp, blockRecipeOutputTemp, blockRecipePrefDir, blockRecipeInputAmount, blockRecipeOutputAmount;
    public static CompiledOverhaulCondenserConfiguration compile(OverhaulCondenserConfiguration config){
        CompiledOverhaulCondenserConfiguration c = new CompiledOverhaulCondenserConfiguration();
        OverhaulCondenserSettingsModule s = config.settings==null?new OverhaulCondenserSettingsModule():config.settings;
        c.minSize = s.minSize;
        c.maxSize = s.maxSize;
        c.lmtd = s.lmtd;
        int n = config.blocks.size();
        c.blockDefinition = new NCPFElementDefinition[n];
        c.blockDisplayName = new String[n];
        c.blockTexture = new Image[n];
        c.blockDisplayTexture = new Image[n];
        c.blockCasing = new boolean[n];
        c.blockEdge = new boolean[n];
        c.blockController = new boolean[n];
        c.blockInlet = new boolean[n];
        c.blockOutlet = new boolean[n];
        c.blockPort = new boolean[n];
        c.blockTube = new boolean[n];
        c.blockPlainCasing = new boolean[n];
        c.blockHeatTransferCoeff = new double[n];
        c.blockRecipeDefinition = new NCPFElementDefinition[n][];
        c.blockRecipeDisplayName = new String[n][];
        c.blockRecipeCoolingRequired = new double[n][];
        c.blockRecipeFlowBonus = new double[n][];
        c.blockRecipeInputTemp = new int[n][];
        c.blockRecipeOutputTemp = new int[n][];
        c.blockRecipePrefDir = new int[n][];
        c.blockRecipeInputAmount = new int[n][];
        c.blockRecipeOutputAmount = new int[n][];
        for(int i = 0; i<n; i++){
            BlockElement b = config.blocks.get(i);
            c.blockDefinition[i] = b.definition;
            c.blockDisplayName[i] = b.getDisplayName();
            c.blockTexture[i] = b.getTexture();
            c.blockDisplayTexture[i] = b.getDisplayTexture();
            c.blockEdge[i] = b.casing!=null&&b.casing.edge;
            c.blockController[i] = b.controller!=null;
            c.blockInlet[i] = b.inlet!=null;
            c.blockOutlet[i] = b.outlet!=null;
            c.blockPort[i] = b.port!=null;
            c.blockTube[i] = b.tube!=null;
            c.blockCasing[i] = b.casing!=null||b.controller!=null||b.inlet!=null||b.outlet!=null||b.port!=null;
            c.blockPlainCasing[i] = b.casing!=null&&b.controller==null&&b.inlet==null&&b.outlet==null&&b.port==null;
            c.blockHeatTransferCoeff[i] = b.tube==null?0:b.tube.heatTransferCoefficient;
            int rn = b.recipes.size();
            c.blockRecipeDefinition[i] = new NCPFElementDefinition[rn];
            c.blockRecipeDisplayName[i] = new String[rn];
            c.blockRecipeCoolingRequired[i] = new double[rn];
            c.blockRecipeFlowBonus[i] = new double[rn];
            c.blockRecipeInputTemp[i] = new int[rn];
            c.blockRecipeOutputTemp[i] = new int[rn];
            c.blockRecipePrefDir[i] = new int[rn];
            c.blockRecipeInputAmount[i] = new int[rn];
            c.blockRecipeOutputAmount[i] = new int[rn];
            for(int r = 0; r<rn; r++){
                CondenserRecipe rec = b.recipes.get(r);
                c.blockRecipeDefinition[i][r] = rec.definition;
                c.blockRecipeDisplayName[i][r] = rec.getDisplayName();
                if(rec.stats!=null){
                    c.blockRecipeCoolingRequired[i][r] = rec.stats.coolingRequired;
                    c.blockRecipeInputTemp[i][r] = rec.stats.inputTemperature;
                    c.blockRecipeOutputTemp[i][r] = rec.stats.outputTemperature;
                    c.blockRecipePrefDir[i][r] = rec.stats.preferredFlowDirection;
                    c.blockRecipeFlowBonus[i][r] = rec.stats.flowDirectionBonus;
                }
                for(NCPFElementStack st : rec.getRecipeDefinition().inputs){
                    if(st.amount>0){
                        c.blockRecipeInputAmount[i][r] = st.amount;
                        break;
                    }
                }
                for(NCPFElementStack st : rec.getRecipeDefinition().outputs){
                    if(st.amount>0){
                        c.blockRecipeOutputAmount[i][r] = st.amount;
                        break;
                    }
                }
            }
        }
        int fn = config.dissipationFluids.size();
        c.fluidDefinition = new NCPFElementDefinition[fn];
        c.fluidDisplayName = new String[fn];
        c.fluidDisplayTexture = new Image[fn];
        c.fluidTemperature = new int[fn];
        c.fluidHasStats = new boolean[fn];
        for(int i = 0; i<fn; i++){
            DissipationFluid f = config.dissipationFluids.get(i);
            c.fluidDefinition[i] = f.definition;
            c.fluidDisplayName[i] = f.getDisplayName();
            c.fluidDisplayTexture[i] = f.getDisplayTexture();
            c.fluidHasStats[i] = f.stats!=null;
            c.fluidTemperature[i] = f.stats==null?300:f.stats.temperature;
        }
        return c;
    }
}
