package net.ncplanner.plannerator.planner.ncpf.configuration.builder;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.Arrays;
import net.ncplanner.plannerator.multiblock.configuration.TextureManager;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyBlockElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.NamedTexturedNCPFElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.Electrolyte;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.ElectrolyzerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.GlobalElementsModule;
import net.ncplanner.plannerator.planner.ncpf.module.LegacyNamesModule;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulElectrolyzerSettingsModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.AnodeModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.AnodeTerminalModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.CasingModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.CathodeModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.CathodeTerminalModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.ControllerModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.DiaphragmModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.PortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.PowerPortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.ProcessPortModule;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.ReservoirPortModule;
public class OverhaulElectrolyzerConfigurationBuilder extends ConfigurationBuilder<OverhaulElectrolyzerConfiguration>{
    public OverhaulElectrolyzerSettingsModule settings;
    public OverhaulElectrolyzerConfigurationBuilder(String name, String version){
        super(new OverhaulElectrolyzerConfiguration(), name, version);
        settings = configuration.settings;
    }
    public BlockBuilder block(String name, String displayName, String texture){
        return block(new NCPFLegacyBlockElement(name), displayName, texture);
    }
    public BlockBuilder block(NCPFElementDefinition definition, String displayName, String texture){
        BlockElement block = new BlockElement();
        block.definition = definition;
        block.names.displayName = displayName;
        block.texture.texture = TextureManager.getImage(texture);
        configuration.blocks.add(block);
        return new BlockBuilder(block);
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
        public BlockBuilder nbt(String tag){
            ((NCPFLegacyBlockElement)block.definition).nbt = tag;
            return this;
        }
        public BlockBuilder legacy(String... legacyNames){
            LegacyNamesModule module = block.getOrCreateModule(LegacyNamesModule::new);
            module.legacyNames.addAll(Arrays.asList(legacyNames));
            return this;
        }
        public BlockBuilder controller(){
            block.controller = new ControllerModule();
            return casing(false);
        }
        public BlockBuilder casing(boolean edge){
            block.casing = new CasingModule(edge);
            return this;
        }
        public BlockBuilder powerPort(){
            block.powerPort = new PowerPortModule();
            return casing(false);
        }
        public BlockBuilder port(){
            block.port = new PortModule();
            return casing(false);
        }
        public BlockBuilder processPort(boolean output){
            return processPort(output, true);
        }
        public BlockBuilder processPort(boolean output, boolean fluid){
            block.processPort = new ProcessPortModule();
            block.processPort.output = output;
            block.processPort.fluid = fluid;
            return casing(false);
        }
        public BlockBuilder reservoirPort(boolean output){block.reservoirPort = new ReservoirPortModule(output);return casing(false);}
        public BlockBuilder cathodeTerminal(){block.cathodeTerminal = new CathodeTerminalModule();return casing(false);}
        public BlockBuilder anodeTerminal(){block.anodeTerminal = new AnodeTerminalModule();return casing(false);}
        public BlockBuilder cathode(double efficiency){block.cathode = new CathodeModule();block.cathode.efficiency = efficiency;return this;}
        public BlockBuilder anode(double efficiency){block.anode = new AnodeModule();block.anode.efficiency = efficiency;return this;}
        public BlockBuilder diaphragm(double efficiency, double contact){block.diaphragm = new DiaphragmModule();block.diaphragm.efficiency = efficiency;block.diaphragm.contactFactor = contact;return this;}
    }
    public void electrolyte(String fluid, String displayName, String group, double efficiency){
        Electrolyte e = new Electrolyte();
        e.definition = new NCPFLegacyFluidElement(fluid);
        e.names.displayName = displayName;
        e.texture.texture = fluidTexture(fluid);
        e.stats.group = group;e.stats.efficiency = efficiency;
        configuration.electrolytes.add(e);
    }
    public void recipe(String input, String displayName, String group, String[] outputs, int[] amounts){
        ElectrolyzerRecipe r = new ElectrolyzerRecipe();
        r.names.displayName = displayName;
        r.texture.texture = fluidTexture(input);
        r.stats.electrolyteGroup = group;
        r.getRecipeDefinition().inputs.add(new NCPFElementStack(new NCPFLegacyFluidElement(input), input.equals("hydrofluoric_acid")?250:500));
        for(int i = 0; i<outputs.length; i++)r.getRecipeDefinition().outputs.add(new NCPFElementStack(new NCPFLegacyFluidElement(outputs[i]), amounts[i]));
        configuration.recipes.add(r);
        addFluidDetails(input);
        for(String output : outputs)addFluidDetails(output);
    }
    private void addFluidDetails(String fluid){
        GlobalElementsModule globals = configuration.getOrCreateModule(GlobalElementsModule::new);
        NCPFLegacyFluidElement definition = new NCPFLegacyFluidElement(fluid);
        for(NCPFElement element : globals.elements)if(element.definition.matches(definition))return;
        NamedTexturedNCPFElement element = new NamedTexturedNCPFElement(){};
        element.definition = definition;
        String name = fluid.replace('_', ' ');
        element.names.displayName = Character.toUpperCase(name.charAt(0))+name.substring(1);
        element.texture.texture = fluidTexture(fluid);
        globals.elements.add(element);
    }
    private Image fluidTexture(String fluid){
        if(fluid.equals("water"))return TextureManager.getImage("fluids/water");
        if(fluid.equals("le_water")||fluid.equals("he_water")||fluid.equals("heavy_water"))return TextureManager.getImage("fluids/"+fluid);
        // NCFluids.init(), including ColorHelper.waterBlend(solute, 0.5F) for electrolytes.
        int color = switch(fluid){
            case "hydrogen" -> 0xB37AC4;
            case "oxygen" -> 0x7E8CC8;
            case "deuterium" -> 0x9E6FEF;
            case "fluorine" -> 0xD3C75D;
            case "hydrofluoric_acid" -> 0x004C05;
            case "sodium_hydroxide_solution" -> 0x787DD7;
            case "potassium_hydroxide_solution" -> 0x7384D2;
            case "sodium_fluoride_solution" -> 0x787ACA;
            case "potassium_fluoride_solution" -> 0x7886C8;
            default -> throw new IllegalArgumentException("Unknown electrolyzer fluid: "+fluid);
        };
        boolean gas = fluid.equals("hydrogen")||fluid.equals("oxygen")||fluid.equals("deuterium")||fluid.equals("fluorine");
        return TextureManager.generateTexture(gas?TextureManager.GAS:TextureManager.LIQUID, new Color(color));
    }
    public void defaultRecipes(){
        recipe("water", "Water Electrolysis", "hydroxide_solution", new String[]{"hydrogen", "oxygen"}, new int[]{500,250});
        recipe("le_water", "Lightly Enriched Water Electrolysis", "hydroxide_solution", new String[]{"hydrogen", "deuterium", "oxygen"}, new int[]{375,125,250});
        recipe("he_water", "Highly Enriched Water Electrolysis", "hydroxide_solution", new String[]{"hydrogen", "deuterium", "oxygen"}, new int[]{250,250,250});
        recipe("heavy_water", "Heavy Water Electrolysis", "hydroxide_solution", new String[]{"deuterium", "oxygen"}, new int[]{500,250});
        recipe("hydrofluoric_acid", "Hydrofluoric Acid Electrolysis", "fluoride_solution", new String[]{"hydrogen", "fluorine"}, new int[]{250,250});
        for(String group : new String[]{"hydroxide_solution", "fluoride_solution"}){
            electrolyte("sodium_"+group, "Sodium "+(group.startsWith("hydroxide")?"Hydroxide":"Fluoride")+" Solution", group, .9);
            electrolyte("potassium_"+group, "Potassium "+(group.startsWith("hydroxide")?"Hydroxide":"Fluoride")+" Solution", group, 1);
        }
    }
}
