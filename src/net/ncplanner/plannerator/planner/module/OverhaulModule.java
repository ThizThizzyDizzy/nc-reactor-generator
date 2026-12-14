package net.ncplanner.plannerator.planner.module;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.function.Supplier;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.CuboidalMultiblock;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.editor.Decal;
import net.ncplanner.plannerator.multiblock.editor.decal.CellFluxDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceLineDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceTargetDecal;
import net.ncplanner.plannerator.multiblock.generator.lite.LiteMultiblock;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulSFR.LiteOverhaulSFR;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulDistiller.LiteOverhaulDistiller;
import net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.OverhaulMSR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.OverhaulSFR;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.OverhaulHeatExchanger;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.Task;
import net.ncplanner.plannerator.planner.editor.overlay.EditorOverlay;
import net.ncplanner.plannerator.planner.tutorial.Tutorial;
import net.ncplanner.plannerator.planner.tutorial.TutorialFileReader;
public class OverhaulModule extends Module<Object>{
    public OverhaulModule(){
        super("overhaul", true);
    }
    @Override
    public String getDisplayName(){
        return "Overhaul";
    }
    @Override
    public String getDescription(){
        return "All the base NuclearCraft: Overhauled multiblocks";
    }
    @Override
    public void addTutorials(){
        Tutorial.addTutorials("Overhaul",
                TutorialFileReader.read("tutorials/overhaul/sfr.ncpt"),
                TutorialFileReader.read("tutorials/overhaul/msr.ncpt"),
                TutorialFileReader.read("tutorials/overhaul/turbine.ncpt"));
    }
    @Override
    public void addConfigurations(Task t){
        addConfigurationTask(t, "E2EE", "configurations/enigmatica_2_expert_extended.ncpf.json", "https://www.curseforge.com/minecraft/modpacks/enigmatica-2-expert-extended", "krutoy242", "E2EE", "E2E:E");
        addConfigurationTask(t, "Quanta", "configurations/quanta.ncpf.json", "https://www.curseforge.com/minecraft/modpacks/quanta", "lach_01298");
        addAddonTask(t, "Extreme Reactors", "configurations/addons/extreme_reactors.ncpf.json", "https://www.curseforge.com/minecraft/mc-mods/extreme-reactors", "ZeroNoRyouki");
        addAddonTask(t, "IC2", "configurations/addons/ic2.ncpf.json", "https://www.curseforge.com/minecraft/mc-mods/ic2-classic", "Speiger");
        addAddonTask(t, "QMD", "configurations/addons/qmd.ncpf.json", "https://www.curseforge.com/minecraft/mc-mods/qmd", "Lach_01298");
        addAddonTask(t, "Trinity", "configurations/addons/trinity.ncpf.json", "https://www.curseforge.com/minecraft/mc-mods/trinity", "Pu-238");
        addAddonTask(t, "New Turbine Parts", "configurations/addons/new_turbine_parts.ncpf.json", "https://www.curseforge.com/minecraft/customization/nuclearcraft-overhauled-unrealistic-turbine", "Thalzamar and FishingPole");
        addAddonTask(t, "NCOUTO", "configurations/addons/ncouto.ncpf.json", "https://www.curseforge.com/minecraft/customization/nuclearcraft-overhauled-unrealistic-turbine", "Thalzamar and FishingPole");
        addAddonTask(t, "Moar Heat Sinks", "configurations/addons/moar_heat_sinks.ncpf.json", "https://www.curseforge.com/minecraft/customization/moar-heat-sinks", "QuantumTraverse");
        addAddonTask(t, "Moar Fuels", "configurations/addons/moar_fuels.ncpf.json", "https://www.curseforge.com/minecraft/customization/moarfuels", "QuantumTraverse");
        addAddonTask(t, "Moar Fuels Compat (Moar Reactor Functionality)", "configurations/addons/moar_fuels_mrf.ncpf.json", "https://www.curseforge.com/minecraft/customization/moarfuels", "QuantumTraverse");
        addAddonTask(t, "Moar Fuels Lite", "configurations/addons/moar_fuels_lite.ncpf.json", "https://www.curseforge.com/minecraft/customization/moarfuels", "QuantumTraverse");
        addAddonTask(t, "Moar Fuels Lite Compat (Moar Reactor Functionality)", "configurations/addons/moar_fuels_lite_mrf.ncpf.json", "https://www.curseforge.com/minecraft/customization/moarfuels", "QuantumTraverse");
        addAddonTask(t, "Moar Fuels Ultra Lite", "configurations/addons/moar_fuels_ultra_lite.ncpf.json", "https://www.curseforge.com/minecraft/customization/moarfuels", "QuantumTraverse");
        addAddonTask(t, "Moar Fuels Ultra Lite Compat (Moar Reactor Functionality)", "configurations/addons/moar_fuels_ultra_lite_mrf.ncpf.json", "https://www.curseforge.com/minecraft/customization/moarfuels", "QuantumTraverse");
        addAddonTask(t, "Moar Reactor Functionality", "configurations/addons/moar_reactor_functionality.ncpf.json", "https://www.curseforge.com/minecraft/customization/moar-reactor-functionality", "QuantumTraverse");
        addAddonTask(t, "Moar Reactor Components", "configurations/addons/moar_reactor_components.ncpf.json", "https://www.curseforge.com/minecraft/customization/moar-reactor-components", "QuantumTraverse");
        addAddonTask(t, "Nuclear Oil Refining", "configurations/addons/nuclear_oil_refining.ncpf.json", "https://www.curseforge.com/minecraft/customization/nuclear-oil-refining", "Thalzamar");
        addAddonTask(t, "Nuclear Tree Factory", "configurations/addons/nuclear_tree_factory.ncpf.json", "https://www.curseforge.com/minecraft/customization/nuclear-tree-factory", "joendter");
        addAddonTask(t, "Binary's Extra Stuff", "configurations/addons/binarys_extra_stuff.ncpf.json", "https://www.curseforge.com/minecraft/customization/binarys-extra-stuff-bes", "binary_nexus");
        addAddonTask(t, "Alternative Ore Processing", "configurations/addons/alternative_ore_processing.ncpf.json", "https://www.curseforge.com/minecraft/customization/aop", "Thalzamar");
        addAddonTask(t, "Crazy Ore Processing", "configurations/addons/crazy_ore_processing.ncpf.json", "https://www.curseforge.com/minecraft/customization/crazy-ore-processing", "QuantumTraverse");
        addAddonTask(t, "NCO Confectionery", "configurations/addons/nco_confectionery.ncpf.json", "https://www.curseforge.com/minecraft/customization/nco-confectionery", "FishingPole");
        addAddonTask(t, "Thorium Mixed Fuels", "configurations/addons/thorium_mixed_fuels.ncpf.json", "https://www.curseforge.com/minecraft/customization/thorium-mixed-fuels", "Thalzamar");
        addAddonTask(t, "Inert Matrix Fuels", "configurations/addons/inert_matrix_fuels.ncpf.json", "https://www.curseforge.com/minecraft/customization/inert-matrix-fuels", "Cassandra");
        addAddonTask(t, "Alloy Heat Sinks", "configurations/addons/alloy_heat_sinks.ncpf.json", "https://www.curseforge.com/minecraft/customization/alloy-heat-sinks", "Cn-285");
        addAddonTask(t, "Spicy Heat Sinks (Stable)", "configurations/addons/spicy_heat_sinks_stable.ncpf.json", "https://www.curseforge.com/minecraft/customization/spicy-heat-sinks", "Cn-285");
        addAddonTask(t, "Spicy Heat Sinks (Unstable)", "configurations/addons/spicy_heat_sinks_unstable.ncpf.json", "https://www.curseforge.com/minecraft/customization/spicy-heat-sinks", "Cn-285");
        addAddonTask(t, "Nuclear Additions", "configurations/addons/nuclear_additions.ncpf.json", "https://www.curseforge.com/minecraft/customization/nuclear-additions", "john_shepard22");
        runTasks();
    }
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> sfrActiveModeratorOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block>("Active Moderators", "Highlights active moderators with a green outline", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block block, Multiblock multiblock){
            if(block.isModeratorActive()){
                block.drawOutline(renderer, x, y, width, height, Core.theme.getBlockColorOutlineActive());
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> msrActiveModeratorOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block>("Active Moderators", "Highlights active moderators with a green outline", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block block, Multiblock multiblock){
            if(block.isModeratorActive()){
                block.drawOutline(renderer, x, y, width, height, Core.theme.getBlockColorOutlineActive());
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.turbine.Block> validCoilOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.turbine.Block>("Valid Coils", "Highlights valid coils with a green outline", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.turbine.Block block, Multiblock multiblock){
            if(block.isActive()&&block.isCoil()){
                block.drawOutline(renderer, x, y, width, height, Core.theme.getBlockColorOutlineActive());
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> sfrBlockRecipeOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block>("Block Recipes", "Shows the chosen recipe on blocks that have multiple recipes", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block block, Multiblock multiblock){
            net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block)block;
            if(b.fuel!=null&&(b.template.parent==null?b.template.getBlockRecipes():b.template.parent.getBlockRecipes()).size()>1){
                renderer.setWhite(b.template.parent==null?1:0.75f);
                renderer.drawImage(b.fuel.getDisplayTexture(), x+width*.125f, y+height*.125f, x+width*.875f, y+height*.875f);
            }
            if(b.irradiatorRecipe!=null&&(b.template.parent==null?b.template.getBlockRecipes():b.template.parent.getBlockRecipes()).size()>1){
                renderer.setWhite(b.template.parent==null?1:0.75f);
                renderer.drawImage(b.irradiatorRecipe.getDisplayTexture(), x+width*.125f, y+height*.125f, x+width*.875f, y+height*.875f);
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> msrBlockRecipeOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block>("Block Recipes", "Shows the chosen recipe on blocks that have multiple recipes", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block block, Multiblock multiblock){
            net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block)block;
            if(b.fuel!=null&&(b.template.parent==null?b.template.getBlockRecipes():b.template.parent.getBlockRecipes()).size()>1){
                renderer.setWhite(b.template.parent==null?1:.75f);
                renderer.drawImage(b.fuel.getDisplayTexture(), x+width*.25f, y+height*.25f, x+width*.75f, y+height*.75f);
            }
            if(b.irradiatorRecipe!=null&&(b.template.parent==null?b.template.getBlockRecipes():b.template.parent.getBlockRecipes()).size()>1){
                renderer.setWhite(b.template.parent==null?1:.75f);
                renderer.drawImage(b.irradiatorRecipe.getDisplayTexture(), x+width*.25f, y+height*.25f, x+width*.75f, y+height*.75f);
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> sfrPrimedCellOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block>("Primed Cells", "Shows which cells are primed", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block block, Multiblock multiblock){
            if(mode==1)return;
            net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block)block;
            if(b.template.fuelCell!=null&&b.fuel!=null){
                boolean self = b.fuel.stats.selfPriming;
                net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block src = b.source;
                if(src!=null||self){
                    b.drawCircle(renderer, x, y, width, height, Core.theme.getBlockColorSourceCircle(src==null?1:src.template.neutronSource.efficiency, self));
                }
            }
        }
        @Override
        public void refresh(Multiblock multiblock){
            decals.clear();
            if(mode==0)return;
            ((CuboidalMultiblock)multiblock).forEachInternalPosition((ps) -> {
                BlockPos pos = (BlockPos)ps;
                net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block)multiblock.getBlock(pos);
                if(b!=null){
                    net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block s = b.source;
                    if(s!=null){
                        Direction d = Direction.get(s.pos,b.pos);
                        if(d==null)return;//wat
                        int dist = s.pos.taxicab(b.pos);
                        decals.enqueue(new NeutronSourceTargetDecal(s.pos, d));
                        for(int i = 1; i<dist; i++){
                            decals.enqueue(new NeutronSourceLineDecal(b.pos.offset(d, -i), d));
                        }
                        decals.enqueue(new NeutronSourceDecal(b.pos, d.getOpposite()));
                    }
                }
            });
        }
    }.addMode("Circle", "Shows a marker on primed cells.").addMode("Decal", "Draws a line from neutron sources to the cells they are priming").addMode("Both", "Shows a marker on primed cells and a line to the neutron source priming them");
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> msrPrimedVesselOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block>("Primed Vessels", "Shows which cells are primed", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block block, Multiblock multiblock){
            if(mode==1)return;
            net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block)block;
            if(b.template.fuelVessel!=null&&b.fuel!=null){
                boolean self = b.fuel.stats.selfPriming;
                net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block src = b.source;
                if(src!=null||self){
                    b.drawCircle(renderer, x, y, width, height, Core.theme.getBlockColorSourceCircle(src==null?1:src.template.neutronSource.efficiency, self));
                }
            }
        }
        @Override
        public void refresh(Multiblock multiblock){
            decals.clear();
            if(mode==0)return;
            ((CuboidalMultiblock)multiblock).forEachInternalPosition((ps) -> {
                BlockPos pos = (BlockPos)ps;
                net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block)multiblock.getBlock(pos);
                if(b!=null){
                    net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block s = b.source;
                    if(s!=null){
                        Direction d = Direction.get(s.pos,b.pos);
                        int dist = s.pos.taxicab(b.pos);
                        decals.enqueue(new NeutronSourceTargetDecal(s.pos, d));
                        for(int i = 1; i<dist; i++){
                            decals.enqueue(new NeutronSourceLineDecal(b.pos.offset(d, -i), d));
                        }
                        decals.enqueue(new NeutronSourceDecal(b.pos, d.getOpposite()));
                    }
                }
            });
        }
    }.addMode("Circle", "Shows a marker on primed vessels.").addMode("Decal", "Draws a line from neutron sources to the vessels they are priming").addMode("Both", "Shows a marker on primed vessels and a line to the neutron source priming them");
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> sfrClusterOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block>("Clusters", "Outlines clusters in the reactor", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block block, Multiblock multiblock){
            net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block)block;
            OverhaulSFR.Cluster cluster = b.cluster;
            if(cluster!=null){
                Color primaryColor = null;
                if(cluster.netHeat>0){
                    primaryColor = Core.theme.getClusterOverheatingColor();
                }
                if(cluster.coolingPenaltyMult<1){
                    primaryColor = Core.theme.getClusterOvercoolingColor();
                }
                if(primaryColor!=null){
                    renderer.setColor(primaryColor, .125f);
                    renderer.fillRect(x, y, x+width, y+height);
                    renderer.setColor(primaryColor, .75f);
                    float border = width/8;
                    boolean top = cluster.contains(b.pos.offset(Direction.NZ));
                    boolean right = cluster.contains(b.pos.offset(Direction.PX));
                    boolean bottom = cluster.contains(b.pos.offset(Direction.PZ));
                    boolean left = cluster.contains(b.pos.offset(Direction.NX));
                    if(!top||!left||!cluster.contains(b.pos.offset(-1, 0, -1))){//top left
                        renderer.fillRect(x, y, x+border, y+border);
                    }
                    if(!top){//top
                        renderer.fillRect(x+width/2-border, y, x+width/2+border, y+border);
                    }
                    if(!top||!right||!cluster.contains(b.pos.offset(1, 0, -1))){//top right
                        renderer.fillRect(x+width-border, y, x+width, y+border);
                    }
                    if(!right){//right
                        renderer.fillRect(x+width-border, y+height/2-border, x+width, y+height/2+border);
                    }
                    if(!bottom||!right||!cluster.contains(b.pos.offset(1, 0, 1))){//bottom right
                        renderer.fillRect(x+width-border, y+height-border, x+width, y+height);
                    }
                    if(!bottom){//bottom
                        renderer.fillRect(x+width/2-border, y+height-border, x+width/2+border, y+height);
                    }
                    if(!bottom||!left||!cluster.contains(b.pos.offset(-1, 0, 1))){//bottom left
                        renderer.fillRect(x, y+height-border, x+border, y+height);
                    }
                    if(!left){//left
                        renderer.fillRect(x, y+height/2-border, x+border, y+height/2+border);
                    }
                }
                Color secondaryColor = null;
                if(!cluster.isConnectedToWall){
                    secondaryColor = Core.theme.getClusterDisconnectedColor();
                }
                if(!cluster.isCreated()){
                    secondaryColor = Core.theme.getClusterInvalidColor();
                }
                if(secondaryColor!=null){
                    renderer.setColor(secondaryColor, .75f);
                    float border = width/8;
                    boolean top = cluster.contains(b.pos.offset(Direction.NZ));
                    boolean right = cluster.contains(b.pos.offset(Direction.PX));
                    boolean bottom = cluster.contains(b.pos.offset(Direction.PZ));
                    boolean left = cluster.contains(b.pos.offset(Direction.NX));
                    if(!top){//top
                        renderer.fillRect(x+border, y, x+width/2-border, y+border);
                        renderer.fillRect(x+width/2+border, y, x+width-border, y+border);
                    }
                    if(!right){//right
                        renderer.fillRect(x+width-border, y+border, x+width, y+height/2-border);
                        renderer.fillRect(x+width-border, y+height/2+border, x+width, y+height-border);
                    }
                    if(!bottom){//bottom
                        renderer.fillRect(x+border, y+height-border, x+width/2-border, y+height);
                        renderer.fillRect(x+width/2+border, y+height-border, x+width-border, y+height);
                    }
                    if(!left){//left
                        renderer.fillRect(x, y+border, x+border, y+height/2-border);
                        renderer.fillRect(x, y+height/2+border, x+border, y+height-border);
                    }
                }
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> msrClusterOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block>("Clusters", "Outlines clusters in the reactor", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block block, Multiblock multiblock){
            net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block)block;
            OverhaulMSR.Cluster cluster = b.cluster;
            if(cluster!=null){
                Color primaryColor = null;
                if(cluster.netHeat>0){
                    primaryColor = Core.theme.getClusterOverheatingColor();
                }
                if(cluster.coolingPenaltyMult<1){
                    primaryColor = Core.theme.getClusterOvercoolingColor();
                }
                if(primaryColor!=null){
                    renderer.setColor(primaryColor, .125f);
                    renderer.fillRect(x, y, x+width, y+height);
                    renderer.setColor(primaryColor, .75f);
                    float border = width/8;
                    boolean top = cluster.contains(b.pos.offset(Direction.NZ));
                    boolean right = cluster.contains(b.pos.offset(Direction.PX));
                    boolean bottom = cluster.contains(b.pos.offset(Direction.PZ));
                    boolean left = cluster.contains(b.pos.offset(Direction.NX));
                    if(!top||!left||!cluster.contains(b.pos.offset(-1, 0, -1))){//top left
                        renderer.fillRect(x, y, x+border, y+border);
                    }
                    if(!top){//top
                        renderer.fillRect(x+width/2-border, y, x+width/2+border, y+border);
                    }
                    if(!top||!right||!cluster.contains(b.pos.offset(1, 0, -1))){//top right
                        renderer.fillRect(x+width-border, y, x+width, y+border);
                    }
                    if(!right){//right
                        renderer.fillRect(x+width-border, y+height/2-border, x+width, y+height/2+border);
                    }
                    if(!bottom||!right||!cluster.contains(b.pos.offset(1, 0, 1))){//bottom right
                        renderer.fillRect(x+width-border, y+height-border, x+width, y+height);
                    }
                    if(!bottom){//bottom
                        renderer.fillRect(x+width/2-border, y+height-border, x+width/2+border, y+height);
                    }
                    if(!bottom||!left||!cluster.contains(b.pos.offset(-1, 0, 1))){//bottom left
                        renderer.fillRect(x, y+height-border, x+border, y+height);
                    }
                    if(!left){//left
                        renderer.fillRect(x, y+height/2-border, x+border, y+height/2+border);
                    }
                }
                Color secondaryColor = null;
                if(!cluster.isConnectedToWall){
                    secondaryColor = Core.theme.getClusterDisconnectedColor();
                }
                if(!cluster.isCreated()){
                    secondaryColor = Core.theme.getClusterInvalidColor();
                }
                if(secondaryColor!=null){
                    renderer.setColor(secondaryColor, .75f);
                    float border = width/8;
                    boolean top = cluster.contains(b.pos.offset(Direction.NZ));
                    boolean right = cluster.contains(b.pos.offset(Direction.PX));
                    boolean bottom = cluster.contains(b.pos.offset(Direction.PZ));
                    boolean left = cluster.contains(b.pos.offset(Direction.NX));
                    if(!top){//top
                        renderer.fillRect(x+border, y, x+width/2-border, y+border);
                        renderer.fillRect(x+width/2+border, y, x+width-border, y+border);
                    }
                    if(!right){//right
                        renderer.fillRect(x+width-border, y+border, x+width, y+height/2-border);
                        renderer.fillRect(x+width-border, y+height/2+border, x+width, y+height-border);
                    }
                    if(!bottom){//bottom
                        renderer.fillRect(x+border, y+height-border, x+width/2-border, y+height);
                        renderer.fillRect(x+width/2+border, y+height-border, x+width-border, y+height);
                    }
                    if(!left){//left
                        renderer.fillRect(x, y+border, x+border, y+height/2-border);
                        renderer.fillRect(x, y+height/2+border, x+border, y+height-border);
                    }
                }
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> sfrFluxOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block>("Neutron Flux Propogation", "Shows the neutron flux propogation through the reactor", false){
        @Override
        public void refresh(Multiblock<net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block> multiblock){
            decals.clear();
            OverhaulSFR sfr = (OverhaulSFR)multiblock;
            switch(mode){
                case 0:
                    for(Decal d : sfr.initialFluxDecals)decals.enqueue(d);
                    break;
                case 1:
                    for(Decal d : sfr.finalFluxDecals)decals.enqueue(d);
                    break;
                case 3:
                    for(Decal d : sfr.shutdownFluxDecals)decals.enqueue(d);
                    break;
            }
            ArrayList<Decal> cellFluxes = new ArrayList<>();
            HashSet<Decal> badCellFluxes = new HashSet<>();
            HashSet<Decal> zeroCellFluxes = new HashSet<>();
            for(Decal d : decals){
                if(d instanceof CellFluxDecal){
                    if(((CellFluxDecal)d).flux==0){
                        zeroCellFluxes.add(d);
                        continue;
                    }
                    for(Decal d2 : cellFluxes){
                        if(d2.pos.equals(d.pos)){
                            badCellFluxes.add(d2);
                        }
                    }
                    cellFluxes.add(d);
                }
            }
            for(Decal d : zeroCellFluxes){
                if(d instanceof CellFluxDecal){
                    for(Decal d2 : cellFluxes){
                        if(d2.pos.equals(d.pos)){
                            badCellFluxes.add(d);
                        }
                    }
                }
            }
            for(Iterator<Decal> it = decals.iterator(); it.hasNext();){
                Decal next = it.next();
                if(badCellFluxes.contains(next))it.remove();
            }
        }
    }.addMode("Initial", "Shows the first flux propogation, before inactive cells are excluded").addMode("Final", "Shows the final flux propogation, after inactive cells are excluded and calculation is complete").addMode("Shutdown", "Shows the flux propogation after all neutron shields are closed");
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> msrFluxOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block>("Neutron Flux Propogation", "Shows the neutron flux propogation through the reactor", false){
        @Override
        public void refresh(Multiblock<net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block> multiblock){
            decals.clear();
            OverhaulMSR msr = (OverhaulMSR)multiblock;
            switch(mode){
                case 0:
                    for(Decal d : msr.initialFluxDecals)decals.enqueue(d);
                    break;
                case 1:
                    for(Decal d : msr.finalFluxDecals)decals.enqueue(d);
                    break;
                case 3:
                    for(Decal d : msr.shutdownFluxDecals)decals.enqueue(d);
                    break;
            }
            ArrayList<Decal> cellFluxes = new ArrayList<>();
            HashSet<Decal> badCellFluxes = new HashSet<>();
            HashSet<Decal> zeroCellFluxes = new HashSet<>();
            for(Decal d : decals){
                if(d instanceof CellFluxDecal){
                    if(((CellFluxDecal)d).flux==0){
                        zeroCellFluxes.add(d);
                        continue;
                    }
                    for(Decal d2 : cellFluxes){
                        if(d2.pos.equals(d.pos)){
                            badCellFluxes.add(d2);
                        }
                    }
                    cellFluxes.add(d);
                }
            }
            for(Decal d : zeroCellFluxes){
                if(d instanceof CellFluxDecal){
                    for(Decal d2 : cellFluxes){
                        if(d2.pos.equals(d.pos)){
                            badCellFluxes.add(d);
                        }
                    }
                }
            }
            for(Iterator<Decal> it = decals.iterator(); it.hasNext();){
                Decal next = it.next();
                if(badCellFluxes.contains(next))it.remove();
            }
        }
    }.addMode("Initial", "Shows the first flux propogation, before inactive cells are excluded").addMode("Final", "Shows the final flux propogation, after inactive cells are excluded and calculation is complete").addMode("Shutdown", "Shows the flux propogation after all neutron shields are closed");
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> pbrActiveModeratorOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block>("Active Moderators", "Highlights active moderators with a green outline", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block block, Multiblock multiblock){
            if(block.isModeratorActive()){
                block.drawOutline(renderer, x, y, width, height, Core.theme.getBlockColorOutlineActive());
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> pbrBlockRecipeOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block>("Block Recipes", "Shows the chosen recipe on blocks that have multiple recipes", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block block, Multiblock multiblock){
            if(block.fuel!=null&&(block.template.parent==null?block.template.getBlockRecipes():block.template.parent.getBlockRecipes()).size()>1){
                renderer.setWhite(block.template.parent==null?1:.75f);
                renderer.drawImage(block.fuel.getDisplayTexture(), x+width*.25f, y+height*.25f, x+width*.75f, y+height*.75f);
            }
            if(block.irradiatorRecipe!=null&&(block.template.parent==null?block.template.getBlockRecipes():block.template.parent.getBlockRecipes()).size()>1){
                renderer.setWhite(block.template.parent==null?1:.75f);
                renderer.drawImage(block.irradiatorRecipe.getDisplayTexture(), x+width*.25f, y+height*.25f, x+width*.75f, y+height*.75f);
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> pbrPrimedChamberOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block>("Primed Chambers", "Shows which chambers are primed", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block block, Multiblock multiblock){
            if(mode==1)return;
            if(block.template.fuelChamber!=null&&block.fuel!=null){
                boolean self = block.fuel.stats.selfPriming;
                net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block src = block.source;
                if(src!=null||self){
                    block.drawCircle(renderer, x, y, width, height, Core.theme.getBlockColorSourceCircle(src==null?1:src.template.neutronSource.efficiency, self));
                }
            }
        }
        @Override
        public void refresh(Multiblock multiblock){
            decals.clear();
            if(mode==0)return;
            ((CuboidalMultiblock)multiblock).forEachInternalPosition((ps) -> {
                BlockPos pos = (BlockPos)ps;
                net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block)multiblock.getBlock(pos);
                if(b!=null){
                    net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block s = b.source;
                    if(s!=null){
                        Direction d = Direction.get(s.pos, b.pos);
                        if(d==null)return;
                        int dist = s.pos.taxicab(b.pos);
                        decals.enqueue(new NeutronSourceTargetDecal(s.pos, d));
                        for(int i = 1; i<dist; i++){
                            decals.enqueue(new NeutronSourceLineDecal(b.pos.offset(d, -i), d));
                        }
                        decals.enqueue(new NeutronSourceDecal(b.pos, d.getOpposite()));
                    }
                }
            });
        }
    }.addMode("Circle", "Shows a marker on primed chambers.").addMode("Decal", "Draws a line from neutron sources to the chambers they are priming").addMode("Both", "Shows a marker on primed chambers and a line to the neutron source priming them");
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> pbrClusterOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block>("Clusters", "Outlines clusters in the reactor", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block block, Multiblock multiblock){
            OverhaulPBR.Cluster cluster = block.cluster;
            if(cluster!=null){
                Color primaryColor = null;
                if(cluster.netHeat>0){
                    primaryColor = Core.theme.getClusterOverheatingColor();
                }
                if(cluster.coolingPenaltyMult<1){
                    primaryColor = Core.theme.getClusterOvercoolingColor();
                }
                if(primaryColor!=null){
                    renderer.setColor(primaryColor, .125f);
                    renderer.fillRect(x, y, x+width, y+height);
                    renderer.setColor(primaryColor, .75f);
                    float border = width/8;
                    boolean top = cluster.contains(block.pos.offset(Direction.NZ));
                    boolean right = cluster.contains(block.pos.offset(Direction.PX));
                    boolean bottom = cluster.contains(block.pos.offset(Direction.PZ));
                    boolean left = cluster.contains(block.pos.offset(Direction.NX));
                    if(!top||!left||!cluster.contains(block.pos.offset(-1, 0, -1))){
                        renderer.fillRect(x, y, x+border, y+border);
                    }
                    if(!top){
                        renderer.fillRect(x+width/2-border, y, x+width/2+border, y+border);
                    }
                    if(!top||!right||!cluster.contains(block.pos.offset(1, 0, -1))){
                        renderer.fillRect(x+width-border, y, x+width, y+border);
                    }
                    if(!right){
                        renderer.fillRect(x+width-border, y+height/2-border, x+width, y+height/2+border);
                    }
                    if(!bottom||!right||!cluster.contains(block.pos.offset(1, 0, 1))){
                        renderer.fillRect(x+width-border, y+height-border, x+width, y+height);
                    }
                    if(!bottom){
                        renderer.fillRect(x+width/2-border, y+height-border, x+width/2+border, y+height);
                    }
                    if(!bottom||!left||!cluster.contains(block.pos.offset(-1, 0, 1))){
                        renderer.fillRect(x, y+height-border, x+border, y+height);
                    }
                    if(!left){
                        renderer.fillRect(x, y+height/2-border, x+border, y+height/2+border);
                    }
                }
                Color secondaryColor = null;
                if(!cluster.isConnectedToWall){
                    secondaryColor = Core.theme.getClusterDisconnectedColor();
                }
                if(!cluster.isCreated()){
                    secondaryColor = Core.theme.getClusterInvalidColor();
                }
                if(secondaryColor!=null){
                    renderer.setColor(secondaryColor, .75f);
                    float border = width/8;
                    boolean top = cluster.contains(block.pos.offset(Direction.NZ));
                    boolean right = cluster.contains(block.pos.offset(Direction.PX));
                    boolean bottom = cluster.contains(block.pos.offset(Direction.PZ));
                    boolean left = cluster.contains(block.pos.offset(Direction.NX));
                    if(!top){
                        renderer.fillRect(x+border, y, x+width/2-border, y+border);
                        renderer.fillRect(x+width/2+border, y, x+width-border, y+border);
                    }
                    if(!right){
                        renderer.fillRect(x+width-border, y+border, x+width, y+height/2-border);
                        renderer.fillRect(x+width-border, y+height/2+border, x+width, y+height-border);
                    }
                    if(!bottom){
                        renderer.fillRect(x+border, y+height-border, x+width/2-border, y+height);
                        renderer.fillRect(x+width/2+border, y+height-border, x+width-border, y+height);
                    }
                    if(!left){
                        renderer.fillRect(x, y+border, x+border, y+height/2-border);
                        renderer.fillRect(x, y+height/2+border, x+border, y+height-border);
                    }
                }
            }
        }
    };
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> pbrFluxOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block>("Neutron Flux Propogation", "Shows the neutron flux propogation through the reactor", false){
        @Override
        public void refresh(Multiblock<net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block> multiblock){
            decals.clear();
            OverhaulPBR pbr = (OverhaulPBR)multiblock;
            switch(mode){
                case 0:
                    for(Decal d : pbr.initialFluxDecals)decals.enqueue(d);
                    break;
                case 1:
                    for(Decal d : pbr.finalFluxDecals)decals.enqueue(d);
                    break;
                case 2:
                    for(Decal d : pbr.shutdownFluxDecals)decals.enqueue(d);
                    break;
            }
            ArrayList<Decal> cellFluxes = new ArrayList<>();
            HashSet<Decal> badCellFluxes = new HashSet<>();
            HashSet<Decal> zeroCellFluxes = new HashSet<>();
            for(Decal d : decals){
                if(d instanceof CellFluxDecal){
                    if(((CellFluxDecal)d).flux==0){
                        zeroCellFluxes.add(d);
                        continue;
                    }
                    for(Decal d2 : cellFluxes){
                        if(d2.pos.equals(d.pos)){
                            badCellFluxes.add(d2);
                        }
                    }
                    cellFluxes.add(d);
                }
            }
            for(Decal d : zeroCellFluxes){
                if(d instanceof CellFluxDecal){
                    for(Decal d2 : cellFluxes){
                        if(d2.pos.equals(d.pos)){
                            badCellFluxes.add(d);
                        }
                    }
                }
            }
            for(Iterator<Decal> it = decals.iterator(); it.hasNext();){
                Decal next = it.next();
                if(badCellFluxes.contains(next))it.remove();
            }
        }
    }.addMode("Initial", "Shows the first flux propogation, before inactive chambers are excluded").addMode("Final", "Shows the final flux propogation, after inactive chambers are excluded and calculation is complete").addMode("Shutdown", "Shows the flux propogation after all neutron shields are closed");
    @Override
    public void getEditorOverlays(Multiblock multiblock, ArrayList overlays){
        if(multiblock instanceof OverhaulSFR){
            overlays.add(sfrActiveModeratorOverlay);
            overlays.add(sfrBlockRecipeOverlay);
            overlays.add(sfrPrimedCellOverlay);
            overlays.add(sfrClusterOverlay);
            overlays.add(sfrFluxOverlay);
        }
        if(multiblock instanceof OverhaulMSR){
            overlays.add(msrActiveModeratorOverlay);
            overlays.add(msrBlockRecipeOverlay);
            overlays.add(msrPrimedVesselOverlay);
            overlays.add(msrClusterOverlay);
            overlays.add(msrFluxOverlay);
        }
        if(multiblock instanceof OverhaulPBR){
            overlays.add(pbrActiveModeratorOverlay);
            overlays.add(pbrBlockRecipeOverlay);
            overlays.add(pbrPrimedChamberOverlay);
            overlays.add(pbrClusterOverlay);
            overlays.add(pbrFluxOverlay);
        }
        if(multiblock instanceof OverhaulTurbine)overlays.add(validCoilOverlay);
        if(multiblock instanceof OverhaulHeatExchanger)overlays.add(hxFlowOverlay);
    }
    private final EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block> hxFlowOverlay = new EditorOverlay<net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block>("Heat Exchanger Flow & Activity", "Highlights active/contraflow tubes and visualizes tube & shell flow directions", true){
        @Override
        public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.Block block, Multiblock multiblock){
            if(!block.isTube())return;
            if(block.active){
                Color tint = (block.network!=null&&block.network.contraflow)
                        ?new Color(70, 235, 130)
                        :new Color(220, 225, 70);
                renderer.setColor(tint, 0.25f);
                renderer.fillRect(x, y, x+width, y+height);
                // Draw flow direction indicator dot offset along projected tubeFlow
                if(block.tubeFlow!=null){
                    double dx = block.tubeFlow.x;
                    double dy = block.tubeFlow.z;
                    double len = Math.hypot(dx, dy);
                    if(len>0.15){
                        float cx = x+width*0.5f;
                        float cy = y+height*0.5f;
                        float ux = (float)(dx/len);
                        float uy = (float)(dy/len);
                        float tipX = cx+ux*width*0.32f;
                        float tipY = cy+uy*height*0.32f;
                        float r = Math.max(2f, width*0.09f);
                        boolean heating = block.network!=null&&block.network.recipe!=null&&block.network.recipe.stats!=null&&block.network.recipe.stats.isHeating();
                        renderer.setColor(heating?new Color(80, 195, 255):new Color(255, 130, 60), 0.95f);
                        renderer.fillRect(tipX-r, tipY-r, tipX+r, tipY+r);
                    }
                }
                if(block.shellFlow!=null){
                    double dx = block.shellFlow.x;
                    double dy = block.shellFlow.z;
                    double len = Math.hypot(dx, dy);
                    if(len>0.15){
                        float cx = x+width*0.5f;
                        float cy = y+height*0.5f;
                        float ux = (float)(dx/len);
                        float uy = (float)(dy/len);
                        float tipX = cx+ux*width*0.38f;
                        float tipY = cy+uy*height*0.38f;
                        float r = Math.max(1.5f, width*0.07f);
                        renderer.setColor(new Color(250, 225, 90), 0.95f);
                        renderer.fillRect(tipX-r, tipY-r, tipX+r, tipY+r);
                    }
                }
            }else if(!block.valid){
                renderer.setColor(Core.theme.getBlockColorOutlineInvalid(), 0.35f);
                renderer.fillRect(x, y, x+width, y+height);
            }else if(block.useful){
                renderer.setColor(new Color(140, 175, 215), 0.18f);
                renderer.fillRect(x, y, x+width, y+height);
            }
            renderer.setWhite();
        }
    };
    @Override
    public void getGenerators(LiteMultiblock multiblock, ArrayList<Supplier<InputStream>> generators){
        if(multiblock instanceof net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.LiteOverhaulElectrolyzer){
            generators.add(()-> Core.getInputStream("configurations/generators/overhaul_electrolyzer/speed.ncpf.json"));
            generators.add(()-> Core.getInputStream("configurations/generators/overhaul_electrolyzer/efficiency.ncpf.json"));
        }
        if(multiblock instanceof LiteOverhaulDistiller){
            generators.add(()-> Core.getInputStream("configurations/generators/overhaul_distiller/speed.ncpf.json"));
            generators.add(()-> Core.getInputStream("configurations/generators/overhaul_distiller/efficiency.ncpf.json"));
        }
        if(multiblock instanceof LiteOverhaulSFR){
            generators.add(()-> Core.getInputStream("configurations/generators/overhaul_sfr/output.ncpf.json"));
            generators.add(()-> Core.getInputStream("configurations/generators/overhaul_sfr/efficiency.ncpf.json"));
        }
    }
}
