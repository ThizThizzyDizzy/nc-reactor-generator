package net.ncplanner.plannerator.planner.ncpf.configuration.builder;
import java.util.Arrays;
import net.ncplanner.plannerator.multiblock.configuration.TextureManager;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyBlockElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyRecipeElement;
import net.ncplanner.plannerator.ncpf.module.NCPFMultipartModule;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulCondenserConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.DissipationFluid;
import net.ncplanner.plannerator.planner.ncpf.module.LegacyNamesModule;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulCondenserSettingsModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.CasingModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.ControllerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.DissipationFluidModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.InletModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.OutletModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.PortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulCondenser.TubeModule;
public class OverhaulCondenserConfigurationBuilder extends ConfigurationBuilder<OverhaulCondenserConfiguration>{
    public OverhaulCondenserSettingsModule settings;
    public OverhaulCondenserConfigurationBuilder(String name, String version){
        super(new OverhaulCondenserConfiguration(), name, version);
        settings = configuration.settings;
    }
    public BlockBuilder block(String name, String displayName, String texture){
        return block(new NCPFLegacyBlockElement(name), displayName, texture);
    }
    public BlockBuilder block(NCPFElementDefinition definition, String displayName, String texture){
        BlockElement block = new BlockElement();
        block.definition = definition;
        block.names.displayName = displayName;
        if(texture!=null)block.texture.texture = TextureManager.getImage(texture);
        configuration.blocks.add(block);
        return new BlockBuilder(block);
    }
    public CondenserRecipe recipe(BlockElement inlet, String inputFluid, int inputAmount, String inputName, String inputTexture, String outputFluid, int outputAmount, String outputName, String outputTexture, double coolingRequired, int inputTemp, int outputTemp, int preferredFlowDirection, double flowDirectionBonus){
        NCPFElementDefinition inDef = globalElement(new NCPFLegacyFluidElement(inputFluid), inputName, inputTexture).build().definition;
        NCPFElementDefinition outDef = globalElement(new NCPFLegacyFluidElement(outputFluid), outputName, outputTexture).build().definition;
        CondenserRecipe recipe = new CondenserRecipe();
        NCPFLegacyRecipeElement def = new NCPFLegacyRecipeElement();
        def.inputs.add(new NCPFElementStack(inDef, inputAmount));
        def.outputs.add(new NCPFElementStack(outDef, outputAmount));
        recipe.definition = def;
        recipe.names.displayName = inputName+" -> "+outputName;
        if(inputTexture!=null)recipe.texture.texture = TextureManager.getImage(inputTexture);
        recipe.stats.coolingRequired = coolingRequired;
        recipe.stats.inputTemperature = inputTemp;
        recipe.stats.outputTemperature = outputTemp;
        recipe.stats.preferredFlowDirection = preferredFlowDirection;
        recipe.stats.flowDirectionBonus = flowDirectionBonus;
        inlet.recipes.add(recipe);
        return recipe;
    }
    public DissipationFluid dissipationFluid(String fluidName, String displayName, String texture, int temperature){
        DissipationFluid fluid = new DissipationFluid();
        fluid.definition = new NCPFLegacyFluidElement(fluidName);
        fluid.names.displayName = displayName;
        if(texture!=null)fluid.texture.texture = TextureManager.getImage(texture);
        fluid.stats = new DissipationFluidModule(temperature);
        configuration.dissipationFluids.add(fluid);
        return fluid;
    }
    public class BlockBuilder{
        public final BlockElement block;
        public BlockBuilder(BlockElement block){
            this.block = block;
        }
        public BlockBuilder blockstate(String key, Object value){
            ((NCPFLegacyBlockElement)block.definition).blockstate.put(key, value);
            return this;
        }
        public BlockBuilder legacy(String... legacyNames){
            LegacyNamesModule module = block.getOrCreateModule(LegacyNamesModule::new);
            module.legacyNames.addAll(Arrays.asList(legacyNames));
            return this;
        }
        public BlockBuilder casing(boolean edge){
            block.casing = new CasingModule(edge);
            return this;
        }
        public BlockBuilder controller(){
            block.controller = new ControllerModule();
            return casing(false);
        }
        public BlockBuilder inlet(){
            block.inlet = new InletModule();
            return casing(false);
        }
        public BlockBuilder outlet(){
            block.outlet = new OutletModule();
            return casing(false);
        }
        public BlockBuilder port(){
            block.port = new PortModule();
            return casing(false);
        }
        public BlockBuilder tube(double heatTransferCoefficient){
            block.tube = new TubeModule(heatTransferCoefficient);
            block.multipart = NCPFMultipartModule.createTubeMultipart();
            return this;
        }
    }
}
