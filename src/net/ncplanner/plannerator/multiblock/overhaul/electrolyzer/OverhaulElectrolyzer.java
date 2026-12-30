package net.ncplanner.plannerator.multiblock.overhaul.electrolyzer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.CuboidalMultiblock;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.PartCount;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.editor.EditorSpace;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksAction;
import net.ncplanner.plannerator.multiblock.editor.decal.BlockInvalidDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.BlockValidDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.MissingCasingDecal;
import net.ncplanner.plannerator.multiblock.generator.Priority;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.CompiledOverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulElectrolyzer.LiteOverhaulElectrolyzer;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFListElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestion;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestor;
import net.ncplanner.plannerator.planner.gui.Component;
import net.ncplanner.plannerator.planner.gui.menu.MenuEdit;
import net.ncplanner.plannerator.planner.gui.menu.component.editor.MenuComponentEditorGrid;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulElectrolyzerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.Electrolyte;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.ElectrolyzerRecipe;
import net.ncplanner.plannerator.planner.ncpf.design.OverhaulElectrolyzerDesign;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulElectrolyzerSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulElectrolyzer extends CuboidalMultiblock<Block>{
    private static final OverhaulElectrolyzerSettingsModule DEFAULT_SETTINGS = new OverhaulElectrolyzerSettingsModule();
    public ElectrolyzerRecipe recipe;
    public Electrolyte electrolyte;
    public int numControllers, missingCasings, regionCount;
    public double baseSpeedMultiplier, basePowerMultiplier, speedMultiplier, efficiencyMultiplier, electrolyteEfficiency, processTime, processPower, processEnergy;
    /**
     * Electrolyte reservoir fill fraction in [0, 1]; defaults to 1.0 (full steady-state reservoir) when unlinked.
     */
    public double electrolyteFillLevel = 1.0;
    public boolean structureValid;
    public final List<String> errors = new ArrayList<>();
    private LiteOverhaulElectrolyzer calculated;
    private Set<BlockPos> editedElectrodeColumns;
    public OverhaulElectrolyzer(){
        this(null);
    }
    public OverhaulElectrolyzer(NCPFConfigurationContainer configuration){
        this(configuration, 3, 3, 3, null);
    }
    public OverhaulElectrolyzer(NCPFConfigurationContainer configuration, int x, int y, int z, ElectrolyzerRecipe recipe){
        super(configuration, x, y, z);
        this.recipe = recipe==null?(exists()?(getSpecificConfiguration().recipes.isEmpty()?null:getSpecificConfiguration().recipes.get(0)):null):recipe;
        selectCompatibleElectrolyte();
    }
    private void selectCompatibleElectrolyte(){
        if(recipe==null||recipe.stats==null||getSpecificConfiguration()==null)return;
        if(electrolyte!=null&&electrolyte.stats!=null&&Objects.equals(recipe.stats.electrolyteGroup, electrolyte.stats.group))return;
        electrolyte = null;
        for(Electrolyte e : getSpecificConfiguration().electrolytes){
            if(e.stats!=null&&Objects.equals(recipe.stats.electrolyteGroup, e.stats.group)){electrolyte = e;break;}
        }
    }
    @Override
    public OverhaulElectrolyzer newInstance(NCPFConfigurationContainer configuration, int x, int y, int z){
        return new OverhaulElectrolyzer(configuration, x, y, z, null);
    }
    @Override
    public boolean canBePlacedWithinCasing(Block b){
        return !b.isCasing();
    }
    @Override
    public boolean canBePlacedInCasingEdge(Block b){
        return b.isCasing()&&b.template.casing!=null&&b.template.casing.edge;
    }
    @Override
    public boolean canBePlacedInCasingFace(Block b){
        return b.isCasing();
    }
    @Override
    public void setBlockExact(BlockPos pos, Block block){
        if(editedElectrodeColumns!=null&&pos.x>0&&pos.x<=x&&pos.y>0&&pos.y<=y&&pos.z>0&&pos.z<=z
                &&(isElectrode(block)||isElectrode(getBlock(pos)))){
            editedElectrodeColumns.add(new BlockPos(pos.x, 0, pos.z));
        }
        super.setBlockExact(pos, block);
    }
    @Override
    public void action(Action action, boolean calculate, boolean allowUndo){
        super.action(new Action<OverhaulElectrolyzer>(){
            private final Map<BlockPos, Block> previousCasing = new HashMap<>();

            @Override
            protected void doApply(OverhaulElectrolyzer multiblock, boolean allowUndo){
                Set<BlockPos> columns = new HashSet<>();
                multiblock.editedElectrodeColumns = columns;
                try{
                    action.apply(multiblock, allowUndo);
                }finally{
                    multiblock.editedElectrodeColumns = null;
                }
                previousCasing.clear();
                multiblock.updateTerminals(columns, allowUndo?previousCasing:null);
            }
            @Override
            protected void doUndo(OverhaulElectrolyzer multiblock){
                previousCasing.forEach(multiblock::setBlockExact);
                action.undo(multiblock);
            }
            @Override
            public void getAffectedBlocks(OverhaulElectrolyzer multiblock, ArrayList<AbstractBlock> blocks){
                // Electrode and terminal changes affect the whole electrolyzer.
            }
        }, calculate, allowUndo);
    }
    private static boolean isElectrode(Block block){
        return block!=null&&(block.template.anode!=null||block.template.cathode!=null);
    }
    private static boolean isTerminal(Block block){
        return block!=null&&(block.template.anodeTerminal!=null||block.template.cathodeTerminal!=null);
    }
    private void updateTerminals(Set<BlockPos> columns, Map<BlockPos, Block> previousCasing){
        if(columns.isEmpty()||getSpecificConfiguration()==null)return;
        BlockElement anodeTerminal = null, cathodeTerminal = null, casing = null, window = null;
        for(BlockElement template : getSpecificConfiguration().blocks){
            if(template.anodeTerminal!=null)anodeTerminal = template;
            if(template.cathodeTerminal!=null)cathodeTerminal = template;
            if(isPlainCasing(template)){
                if(template.casing.edge)casing = template;
                else window = template;
            }
        }
        for(BlockPos bottom : columns){
            BlockPos top = bottom.offset(0, getExternalHeight()-1, 0);
            Block electrode = null;
            for(int y = 1; y<=getInternalHeight(); y++){
                Block block = getBlock(bottom.offset(0, y, 0));
                if(isElectrode(block)){
                    electrode = block;
                    break;
                }
            }
            BlockElement replacement;
            if(electrode==null){
                replacement = window==null?casing:window;
            }else{
                replacement = electrode.template.cathode!=null?cathodeTerminal:anodeTerminal;
                if(replacement==null)continue;
            }
            for(BlockPos pos : new BlockPos[]{bottom, top}){
                Block old = getBlock(pos);
                if(electrode==null&&!isTerminal(old))continue;
                if(old!=null&&old.template==replacement)continue;
                if(previousCasing!=null)previousCasing.put(pos, old);
                setBlockExact(pos, replacement==null?null:new Block(getConfiguration(), pos, replacement));
            }
        }
    }
    @Override
    public void getEditorSpaces(ArrayList<EditorSpace<Block>> editorSpaces){
        ArrayList<EditorSpace<Block>> casingSpaces = new ArrayList<>();
        super.getEditorSpaces(casingSpaces);
        EditorSpace<Block> casingSpace = casingSpaces.get(0);
        editorSpaces.add(new EditorSpace<Block>(0, 0, 0, x+1, y+1, z+1){
            @Override
            public boolean isSpaceValid(Block block, BlockPos pos){
                if(block==null)return true;
                if(!casingSpace.isSpaceValid(block, pos))return false;
                if((block.template.cathodeTerminal!=null||block.template.anodeTerminal!=null)&&pos.y!=0&&pos.y!=getExternalHeight()-1)return false;
                return true;
            }
            @Override
            public void createComponents(MenuEdit editor, ArrayList<Component> comps, int cellSize){
                for(int y = 0; y<=OverhaulElectrolyzer.this.y+1; y++){
                    comps.add(new MenuComponentEditorGrid(0, 0, cellSize, editor, OverhaulElectrolyzer.this, this, 0, 0, OverhaulElectrolyzer.this.x+1, OverhaulElectrolyzer.this.z+1, Axis.Y, y));
                }
            }
        });
    }
    @Override
    public int getMinX(){
        return getSettings().minSize;
    }
    @Override
    public int getMinY(){
        return getSettings().minSize;
    }
    @Override
    public int getMinZ(){
        return getSettings().minSize;
    }
    @Override
    public int getMaxX(){
        return getSettings().maxSize;
    }
    @Override
    public int getMaxY(){
        return getSettings().maxSize;
    }
    @Override
    public int getMaxZ(){
        return getSettings().maxSize;
    }
    @Override
    public void buildDefaultCasing(){
        Block casing = null;
        Block window = null;
        Block controller = null;
        Block[] processPorts = new Block[4];
        Block powerPort = null;
        Block reservoirPort = null;
        for(BlockElement template : getSpecificConfiguration().blocks){
            if(isPlainCasing(template)){
                if(template.casing.edge)casing = new Block(getConfiguration(), null, template);
                else window = new Block(getConfiguration(), null, template);
            }
            if(template.controller!=null)controller = new Block(getConfiguration(), null, template);
            if(template.processPort!=null){
                processPorts[(template.processPort.fluid?0:2)+(template.processPort.output?1:0)] = new Block(getConfiguration(), null, template);
            }
            if(template.powerPort!=null)powerPort = new Block(getConfiguration(), null, template);
            if(template.reservoirPort!=null&&!template.reservoirPort.output)reservoirPort = new Block(getConfiguration(), null, template);
        }
        final Block theCasing = casing;
        final Block theWindow = window==null?casing:window;
        final Block theController = controller;
        final Block thePowerPort = powerPort;
        final Block theReservoirPort = reservoirPort;
        int[] ports = new int[4];
        boolean[] hasPowerPort = new boolean[1];
        boolean[] hasReservoirPort = new boolean[1];
        boolean[] hasPlacedTheController = new boolean[1];
        forEachCasingFacePosition((pos) -> {
            Block block = getBlock(pos);
            if(block==null)return;
            if(block.isController())hasPlacedTheController[0] = true;
            if(block.template.powerPort!=null)hasPowerPort[0] = true;
            if(block.template.reservoirPort!=null&&!block.template.reservoirPort.output)hasReservoirPort[0] = true;
            if(block.template.processPort!=null)ports[(block.template.processPort.fluid?0:2)+(block.template.processPort.output?1:0)]++;
        });
        forEachCasingFacePosition((pos) -> {
            if(pos.y==0||pos.y==getExternalHeight()-1)return;
            Block block = getBlock(pos);
            if(block!=null&&!isPlainCasing(block.template))return;
            if(!hasPlacedTheController[0]&&theController!=null){
                setBlock(pos, theController);
                hasPlacedTheController[0] = true;
                return;
            }
            if(!hasPowerPort[0]&&thePowerPort!=null){
                setBlock(pos, thePowerPort);
                hasPowerPort[0] = true;
                return;
            }
            if(!hasReservoirPort[0]&&theReservoirPort!=null){
                setBlock(pos, theReservoirPort);
                hasReservoirPort[0] = true;
                return;
            }
            for(int i = 0; i<processPorts.length; i++){
                if(ports[i]<getRequiredPorts(i%2==1, i<2)&&processPorts[i]!=null){
                    setBlock(pos, processPorts[i]);
                    ports[i]++;
                    return;
                }
            }
        });
        forEachCasingEdgePosition((pos) -> {
            if(getBlock(pos)!=null)return;
            setBlock(pos, theCasing);
        });
        forEachCasingFacePosition((pos) -> {
            if(getBlock(pos)!=null)return;
            setBlock(pos, theWindow);
        });
    }
    private static boolean isPlainCasing(BlockElement template){
        return template.casing!=null&&template.controller==null
                &&template.port==null&&template.powerPort==null&&template.processPort==null&&template.reservoirPort==null
                &&template.cathodeTerminal==null&&template.anodeTerminal==null;
    }
    @Override
    public String getDefinitionName(){
        return "Overhaul Electrolyzer";
    }
    @Override
    public Multiblock<Block> newInstance(NCPFConfigurationContainer configuration){
        return new OverhaulElectrolyzer(configuration);
    }
    @Override
    public void getAvailableBlocks(List<Block> blocks){
        if(getSpecificConfiguration()==null)return;
        for(BlockElement block : getSpecificConfiguration().blocks){
            blocks.add(new Block(getConfiguration(), null, block));
        }
    }
    @Override
    public void genCalcSubtasks(){}
    @Override
    public boolean doCalculationStep(List<Block> blocks, boolean addDecals){
        calculated = new LiteOverhaulElectrolyzer(CompiledOverhaulElectrolyzerConfiguration.compile(getSpecificConfiguration()));
        calculated.dims[0] = getInternalWidth();
        calculated.dims[1] = getInternalHeight();
        calculated.dims[2] = getInternalDepth();
        calculated.recipe = getSpecificConfiguration().recipes.indexOf(recipe);
        if(calculated.recipe<0&&recipe!=null)for(int i = 0; i<getSpecificConfiguration().recipes.size(); i++){
            if(CompiledOverhaulElectrolyzerConfiguration.matchesRecipe(recipe.definition, getSpecificConfiguration().recipes.get(i).definition)){calculated.recipe = i;break;}
        }
        calculated.electrolyte = getSpecificConfiguration().electrolytes.indexOf(electrolyte);
        if(calculated.electrolyte<0&&electrolyte!=null)for(int i = 0; i<getSpecificConfiguration().electrolytes.size(); i++){
            Electrolyte e = getSpecificConfiguration().electrolytes.get(i);
            if(e.definition.matches(electrolyte.definition)&&Objects.equals(e.stats.group, electrolyte.stats.group)){calculated.electrolyte = i;break;}
        }
        forEachPosition(pos -> {
            Block block = getBlock(pos);
            calculated.blocks[pos.x][pos.y][pos.z] = block==null?-1:getSpecificConfiguration().blocks.indexOf(block.template);
        });
        calculated.calculate();
        numControllers = calculated.numControllers;
        missingCasings = calculated.missingCasings;
        regionCount = calculated.regionCount;
        baseSpeedMultiplier = calculated.baseSpeedMultiplier;
        basePowerMultiplier = calculated.basePowerMultiplier;
        speedMultiplier = calculated.speedMultiplier;
        efficiencyMultiplier = calculated.efficiencyMultiplier;
        double fill = Math.max(0.0, Math.min(1.0, electrolyteFillLevel));
        electrolyteEfficiency = calculated.electrolyteEfficiency*fill;
        speedMultiplier = calculated.baseSpeedMultiplier*electrolyteEfficiency;
        processPower = calculated.processPower;
        if(speedMultiplier>0&&calculated.speedMultiplier>0){
            processTime = calculated.processTime*(calculated.speedMultiplier/speedMultiplier);
            processEnergy = processTime*processPower;
        }else{
            processTime = 0;
            processEnergy = 0;
        }
        structureValid = calculated.structureValid;
        errors.clear();errors.addAll(calculated.errors);
        forEachPosition(pos -> {
            Block block = getBlock(pos);
            if(block==null){
                if(addDecals&&(pos.x==0||pos.y==0||pos.z==0||pos.x==getExternalWidth()-1||pos.y==getExternalHeight()-1||pos.z==getExternalDepth()-1))decals.enqueue(new MissingCasingDecal(pos));
            }else{
                block.valid = calculated.blockValid[pos.x][pos.y][pos.z];
                if(addDecals)decals.enqueue(block.valid?new BlockValidDecal(pos):new BlockInvalidDecal(pos));
            }
        });
        return false;
    }
    private int getRequiredPorts(boolean output, boolean fluid){
        if(recipe==null)return 0;
        int count = 0;
        for(NCPFElementStack stack : output?recipe.getRecipeDefinition().outputs:recipe.getRecipeDefinition().inputs)if(stack.amount>0&&isFluid(stack.definition)==fluid)count++;
        return count;
    }
    private static boolean isFluid(NCPFElementDefinition definition){
        if(definition instanceof NCPFListElement){
            for(var element : ((NCPFListElement)definition).elements)if(isFluid(element))return true;
            return false;
        }
        return definition.type.equals("legacy_fluid")||definition.type.equals("fluid")||definition.type.equals("fluid_tag");
    }
    private OverhaulElectrolyzerSettingsModule getSettings(){
        return getSpecificConfiguration()==null||getSpecificConfiguration().settings==null?DEFAULT_SETTINGS:getSpecificConfiguration().settings;
    }
    @Override
    public void clearData(List<Block> blocks){
        super.clearData(blocks);
        numControllers = missingCasings = regionCount = 0;
        baseSpeedMultiplier = basePowerMultiplier = speedMultiplier = efficiencyMultiplier = electrolyteEfficiency = processTime = processPower = processEnergy = 0;
        structureValid = false;calculated = null;errors.clear();
    }
    @Override
    public FormattedText getTooltip(boolean full){
        FormattedText text = new FormattedText();
        for(String error : errors)text.addText(error+"\n", Core.theme.getTooltipInvalidTextColor());
        String tooltip = calculated==null?"Not calculated":calculated.getTooltip();
        if(!errors.isEmpty())tooltip = tooltip.substring(String.join("\n", errors).length()+1);
        text.addText(tooltip+getModuleTooltip(), Core.theme.getTooltipTextColor());
        return text;
    }
    @Override
    public boolean validate(){
        return false;
    }
    @Override
    public OverhaulElectrolyzer blankCopy(){
        OverhaulElectrolyzer copy = new OverhaulElectrolyzer(configuration, getInternalWidth(), getInternalHeight(), getInternalDepth(), recipe);
        copy.electrolyte = electrolyte;
        return copy;
    }
    @Override
    public OverhaulElectrolyzer doCopy(){
        OverhaulElectrolyzer copy = blankCopy();
        forEachPosition((pos) -> {
            copy.setBlock(pos, getBlock(pos));
        });
        copy.numControllers = numControllers;
        copy.missingCasings = missingCasings;
        copy.regionCount = regionCount;
        copy.baseSpeedMultiplier = baseSpeedMultiplier;copy.basePowerMultiplier = basePowerMultiplier;
        copy.speedMultiplier = speedMultiplier;copy.efficiencyMultiplier = efficiencyMultiplier;copy.electrolyteEfficiency = electrolyteEfficiency;copy.processTime = processTime;copy.processPower = processPower;copy.processEnergy = processEnergy;
        copy.structureValid = structureValid;copy.calculated = calculated;
        copy.errors.addAll(errors);
        return copy;
    }
    @Override
    public String getGeneralName(){
        return "Electrolyzer";
    }
    @Override
    protected boolean isCompatible(Multiblock<Block> other){
        return ((OverhaulElectrolyzer)other).recipe==recipe&&((OverhaulElectrolyzer)other).electrolyte==electrolyte;
    }
    @Override
    public OverhaulElectrolyzerConfiguration getSpecificConfiguration(){
        NCPFConfigurationContainer conf = getConfiguration();
        if(conf==null)return null;
        return conf.getConfiguration(OverhaulElectrolyzerConfiguration::new);
    }
    @Override
    protected void getExtraParts(ArrayList<PartCount> parts){
    }
    @Override
    public String getDescriptionTooltip(){
        return "NuclearCraft: Overhauled Multiblock Electrolyzer\nBuild uniform vertical electrode columns with paired terminals.\nSeparate cathodes and anodes with diaphragms, then choose a recipe and compatible electrolyte.";
    }
    @Override
    public void getSuggestors(ArrayList<Suggestor> suggestors){
        for(boolean efficiency : new boolean[]{false,true})suggestors.add(new Suggestor<OverhaulElectrolyzer>(efficiency?"Electrode Efficiency":"Electrode Speed", 100, 10000){
            @Override
            public String getDescription(){return "Suggests complete electrode or diaphragm columns with paired terminals, preserving vertical symmetry";}
            @Override
            public void generateSuggestions(OverhaulElectrolyzer multiblock, SuggestionAcceptor acceptor){
                ArrayList<Priority<OverhaulElectrolyzer>> priorities = new ArrayList<>();
                priorities.add(new Priority<OverhaulElectrolyzer>("Validity", true, true){
                    protected double doCompare(OverhaulElectrolyzer a, OverhaulElectrolyzer b){return b.errors.size()-a.errors.size();}
                });
                priorities.add(new Priority<OverhaulElectrolyzer>(efficiency?"Efficiency":"Speed", true, true){
                    protected double doCompare(OverhaulElectrolyzer a, OverhaulElectrolyzer b){
                        return efficiency?(a.processEnergy>0?1/a.processEnergy:0)-(b.processEnergy>0?1/b.processEnergy:0):a.speedMultiplier-b.speedMultiplier;
                    }
                });
                ArrayList<Block> available = new ArrayList<>();multiblock.getAvailableBlocks(available);
                Block cathodeTerminal = null, anodeTerminal = null, casing = null;
                for(Block block : available){
                    if(block.template.cathodeTerminal!=null)cathodeTerminal = block;
                    if(block.template.anodeTerminal!=null)anodeTerminal = block;
                    if(isPlainCasing(block.template)&&!block.template.casing.edge)casing = block;
                }
                available.add(null);
                for(int x = 1; x<=multiblock.getInternalWidth(); x++)for(int z = 1; z<=multiblock.getInternalDepth(); z++){
                    for(Block block : available){
                        if(!acceptor.acceptingSuggestions())return;
                        if(block!=null&&block.isCasing())continue;
                        for(boolean cathode : new boolean[]{true,false}){
                            if(block==null&&cathode)continue;
                            if(block!=null&&!((cathode&&block.template.cathode!=null)||(!cathode&&block.template.anode!=null)||(!cathode&&block.template.diaphragm!=null)))continue;
                            Block terminal = block==null||block.template.diaphragm!=null?casing:cathode?cathodeTerminal:anodeTerminal;
                            if(terminal==null)continue;
                            ArrayList<Action<OverhaulElectrolyzer>> actions = new ArrayList<>();
                            SetblocksAction column = new SetblocksAction(block);
                            for(int y = 1; y<=multiblock.getInternalHeight(); y++)column.add(new BlockPos(x,y,z));
                            actions.add((Action)column);
                            SetblocksAction terminals = new SetblocksAction(terminal);
                            boolean protectedPort = false;
                            for(int y : new int[]{0, multiblock.getExternalHeight()-1}){
                                Block existing = multiblock.getBlock(new BlockPos(x,y,z));
                                if(existing!=null&&!isPlainCasing(existing.template)&&existing.template.cathodeTerminal==null&&existing.template.anodeTerminal==null){protectedPort = true;break;}
                                terminals.add(new BlockPos(x,y,z));
                            }
                            if(protectedPort)continue;
                            actions.add((Action)terminals);
                            acceptor.suggest(new Suggestion<OverhaulElectrolyzer>("Column ("+x+", "+z+"): "+(block==null?"Air":block.getName()), actions, priorities));
                        }
                    }
                }
            }
        });
    }
    @Override
    public String getPreviewTexture(){
        return "multiblocks/overhaul_electrolyzer";
    }
    @Override
    public boolean supportsGeneration(){
        return true;
    }
    @Override
    public LiteOverhaulElectrolyzer compile(){
        LiteOverhaulElectrolyzer electrolyzer = new LiteOverhaulElectrolyzer(CompiledOverhaulElectrolyzerConfiguration.compile(getSpecificConfiguration()));
        electrolyzer.importAndConvert(this);
        return electrolyzer;
    }
    @Override
    public OverhaulElectrolyzerDesign convertToDesign(){
        OverhaulElectrolyzerDesign design = new OverhaulElectrolyzerDesign(Core.project, x, y, z);
        forEachPosition((pos) -> {
            Block block = getBlock(pos);
            design.design[pos.x][pos.y][pos.z] = block==null?null:block.template;
        });
        design.recipe = recipe;
        design.electrolyte = electrolyte;
        return design;
    }
    @Override
    public NCPFElement[] getMultiblockRecipes(){
        return new NCPFElement[]{recipe, electrolyte};
    }
    @Override
    public void setMultiblockRecipe(int recipeType, NCPFElement recipe){
        if(recipeType==0)this.recipe = (ElectrolyzerRecipe)recipe;
        else electrolyte = (Electrolyte)recipe;
    }
    @Override
    public void applyMultiblockSymmetry(BlockPos pos, Consumer<BlockPos> consumer){
        if(pos.x==0||pos.y==0||pos.z==0||pos.x==getExternalWidth()-1||pos.y==getExternalHeight()-1||pos.z==getExternalDepth()-1)return;
        for(int Y = 1; Y<getExternalHeight()-1; Y++){
            if(pos.y!=Y)consumer.accept(new BlockPos(pos.x, Y, pos.z));
        }
    }
}
