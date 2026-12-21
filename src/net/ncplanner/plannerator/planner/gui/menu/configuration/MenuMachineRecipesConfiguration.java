package net.ncplanner.plannerator.planner.gui.menu.configuration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.NCPFModuleContainer;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyItemElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyRecipeElement;
import net.ncplanner.plannerator.ncpf.element.NCPFOredictElement;
import net.ncplanner.plannerator.ncpf.element.NCPFRecipeElement;
import net.ncplanner.plannerator.ncpf.module.NCPFMachineRecipesModule;
import net.ncplanner.plannerator.ncpf.module.NCPFRecipeProcessingModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.graph.MachineGraphNode;
import net.ncplanner.plannerator.planner.gui.Menu;
import net.ncplanner.plannerator.planner.gui.menu.component.Button;
import net.ncplanner.plannerator.planner.gui.menu.component.Label;
import net.ncplanner.plannerator.planner.gui.menu.component.SingleColumnList;
import net.ncplanner.plannerator.planner.gui.menu.component.TextBox;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.BorderLayout;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.GridLayout;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.SplitLayout;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuInputDialog;
import net.ncplanner.plannerator.planner.ncpf.Configuration;
import net.ncplanner.plannerator.planner.ncpf.module.DisplayNameModule;
/**
 * Configuration menu for editing global {@link NCPFMachineRecipesModule} entries
 * (on either a base {@link Configuration} or an {@link net.ncplanner.plannerator.planner.ncpf.Addon}).
 */
public class MenuMachineRecipesConfiguration extends ConfigurationMenu{
    private final NCPFModuleContainer moduleContainer;
    private final SingleColumnList machinesList;
    private final SingleColumnList recipesList;
    private final Label recipesHeader;
    private final TextBox machineDisplayName;
    private final Button addRecipeBtn;
    private String selectedMachineId = null;
    public MenuMachineRecipesConfiguration(Menu parent, Configuration cnfg, NCPFModuleContainer moduleContainer, String title){
        super(parent, cnfg.configuration, title, new SplitLayout(SplitLayout.X_AXIS, 0.35f, 220, 300).setBorder(6, Core.theme::getConfigurationDividerColor));
        this.moduleContainer = moduleContainer;
        BorderLayout leftPanel = add(new BorderLayout());
        leftPanel.add(new Label("Machines", true), BorderLayout.TOP, 40);
        machinesList = leftPanel.add(new SingleColumnList(16), BorderLayout.CENTER);
        Button addMachine = leftPanel.add(new Button("Add Machine", true), BorderLayout.BOTTOM, 44);
        addMachine.addAction(() -> {
            new MenuInputDialog(gui, this, "", "Machine ID (e.g. nuclearcraft:alloy_furnace, minecraft:crafting, immersiveengineering:crusher)")
                    .addButton("Add", (id) -> {
                        if(id==null||id.trim().isEmpty())return;
                        String trimmed = id.trim();
                        NCPFMachineRecipesModule mod = moduleContainer.getOrCreateModule(NCPFMachineRecipesModule::new);
                        mod.getOrCreateMachine(trimmed);
                        selectedMachineId = trimmed;
                        refresh();
                    })
                    .addButton("Cancel")
                    .open();
        });
        BorderLayout rightPanel = add(new BorderLayout());
        GridLayout rightTop = rightPanel.add(new GridLayout(1, 2), BorderLayout.TOP, 84);
        recipesHeader = rightTop.add(new Label("Select a Machine", true));
        machineDisplayName = rightTop.add(new TextBox("", true, "Display Name").onChange((str) -> {
            NCPFMachineRecipesModule.MachineEntry entry = getSelectedMachine();
            if(entry!=null){
                entry.setDisplayName(str);
                refreshMachinesOnly();
            }
        }));
        recipesList = rightPanel.add(new SingleColumnList(16), BorderLayout.CENTER);
        addRecipeBtn = rightPanel.add(new Button("Add Recipe", false), BorderLayout.BOTTOM, 44);
        addRecipeBtn.addAction(() -> {
            NCPFMachineRecipesModule.MachineEntry entry = getSelectedMachine();
            if(entry==null)return;
            gui.open(new MenuEditMachineRecipe(this, cnfg, selectedMachineId, entry, null));
        });
        onOpen(this::refresh);
    }
    private NCPFMachineRecipesModule getModule(){
        return moduleContainer.getModule(NCPFMachineRecipesModule::new);
    }
    private NCPFMachineRecipesModule.MachineEntry getSelectedMachine(){
        NCPFMachineRecipesModule mod = getModule();
        if(mod==null||selectedMachineId==null)return null;
        return mod.machines.get(selectedMachineId);
    }
    @Override
    public void refresh(){
        NCPFMachineRecipesModule mod = getModule();
        if(mod!=null&&!mod.machines.isEmpty()){
            if(selectedMachineId==null||!mod.machines.containsKey(selectedMachineId)){
                selectedMachineId = mod.machines.keySet().iterator().next();
            }
        }else{
            selectedMachineId = null;
        }
        refreshMachinesOnly();
        refreshRecipesOnly();
    }
    private void refreshMachinesOnly(){
        machinesList.components.clear();
        NCPFMachineRecipesModule mod = getModule();
        if(mod==null)return;
        for(Map.Entry<String, NCPFMachineRecipesModule.MachineEntry> e : mod.machines.entrySet()){
            String id = e.getKey();
            NCPFMachineRecipesModule.MachineEntry entry = e.getValue();
            SplitLayout row = machinesList.add(new SplitLayout(SplitLayout.X_AXIS, 0.78f));
            row.height = 48;
            String label = entry.getDisplayName(id)+" ("+entry.recipes.size()+")";
            Button selectBtn = row.add(new Button(label, true));
            selectBtn.setTooltip(id);
            selectBtn.addAction(() -> {
                selectedMachineId = id;
                refreshRecipesOnly();
            });
            row.add(new Button("X", false){
                @Override
                public void render2d(double deltaTime){
                    enabled = Core.isShiftPressed();
                    super.render2d(deltaTime);
                }
            }.setTooltip("Hold Shift to delete machine").addAction(() -> {
                mod.machines.remove(id);
                if(id.equals(selectedMachineId))selectedMachineId = null;
                refresh();
            }));
        }
    }
    private void refreshRecipesOnly(){
        recipesList.components.clear();
        NCPFMachineRecipesModule.MachineEntry entry = getSelectedMachine();
        if(entry==null){
            recipesHeader.text = "Select a Machine";
            machineDisplayName.text = "";
            addRecipeBtn.enabled = false;
            return;
        }
        recipesHeader.text = entry.getDisplayName(selectedMachineId)+" ["+selectedMachineId+"]";
        DisplayNameModule dn = entry.getModule(DisplayNameModule::new);
        machineDisplayName.text = dn!=null&&dn.displayName!=null?dn.displayName:"";
        addRecipeBtn.enabled = true;
        for(int i = 0; i<entry.recipes.size(); i++){
            final int idx = i;
            NCPFElement recipe = entry.recipes.get(i);
            SplitLayout row = recipesList.add(new SplitLayout(SplitLayout.X_AXIS, 0.76f));
            row.height = 48;
            String summary = formatRecipeSummary(recipe);
            row.add(new Label(summary, true));
            GridLayout btns = row.add(new GridLayout(2, 1));
            btns.add(new Button("Edit", true).addAction(() -> {
                gui.open(new MenuEditMachineRecipe(this, null, selectedMachineId, entry, recipe));
            }));
            btns.add(new Button("Del", false){
                @Override
                public void render2d(double deltaTime){
                    enabled = Core.isShiftPressed();
                    super.render2d(deltaTime);
                }
            }.setTooltip("Hold Shift to delete recipe").addAction(() -> {
                entry.recipes.remove(idx);
                refresh();
            }));
        }
    }
    private static String formatRecipeSummary(NCPFElement recipe){
        String name = MachineGraphNode.getRecipeDisplayName(recipe);
        float time = MachineGraphNode.getRecipeTime(recipe);
        float power = MachineGraphNode.getRecipePower(recipe);
        StringBuilder sb = new StringBuilder(name);
        if(time>0)sb.append(" (").append((int)Math.round(time)).append("t");
        else sb.append(" (instant");
        if(power>0)sb.append(", ").append((int)Math.round(power)).append(" RF/t");
        sb.append(")");
        return sb.toString();
    }
    /**
     * Simple editor for adding or editing a single machine recipe using standard NCPF
     * {@code legacy_recipe} or {@code recipe} + {@code ncpf:recipe_processing}.
     */
    private static class MenuEditMachineRecipe extends ConfigurationMenu{
        private final TextBox nameBox;
        private final TextBox inputsBox;
        private final TextBox outputsBox;
        private final TextBox timeBox;
        private final TextBox powerBox;
        private final TextBox recipeIdBox;
        MenuEditMachineRecipe(Menu parent, Configuration cnfg, String machineId, NCPFMachineRecipesModule.MachineEntry entry, NCPFElement existing){
            super(parent, cnfg!=null?cnfg.configuration:null, (existing==null?"Add":"Edit")+" Recipe ("+machineId+")", new BorderLayout());
            BorderLayout layout = (BorderLayout)content;
            SingleColumnList form = layout.add(new SingleColumnList(16), BorderLayout.CENTER);
            String initName = "";
            String initRecipeId = "";
            String initInputs = "";
            String initOutputs = "";
            String initTime = "";
            String initPower = "";
            if(existing!=null){
                DisplayNameModule dn = existing.getModule(DisplayNameModule::new);
                if(dn!=null&&dn.displayName!=null)initName = dn.displayName;
                if(existing.definition instanceof NCPFRecipeElement){
                    initRecipeId = ((NCPFRecipeElement)existing.definition).name;
                }
                initInputs = stacksToText(MachineGraphNode.getRecipeInputs(existing));
                initOutputs = stacksToText(MachineGraphNode.getRecipeOutputs(existing));
                float t = MachineGraphNode.getRecipeTime(existing);
                float p = MachineGraphNode.getRecipePower(existing);
                if(t>0)initTime = Float.toString(t);
                if(p>0)initPower = Float.toString(p);
            }
            nameBox = form.add(new TextBox(0, 0, 0, 48, initName, true, "Display Name (optional)"));
            recipeIdBox = form.add(new TextBox(0, 0, 0, 48, initRecipeId, true, "Named Recipe ID (leave empty for legacy_recipe)"));
            inputsBox = form.add(new TextBox(0, 0, 0, 48, initInputs, true, "Inputs (e.g. 1x nuclearcraft:uranium@5, 250x fluid:water)"));
            outputsBox = form.add(new TextBox(0, 0, 0, 48, initOutputs, true, "Outputs (e.g. 1x nuclearcraft:fuel_uranium@0)"));
            timeBox = form.add(new TextBox(0, 0, 0, 48, initTime, true, "Time in ticks (0 or empty = instant)").setFloatFilter(0f, Float.MAX_VALUE));
            powerBox = form.add(new TextBox(0, 0, 0, 48, initPower, true, "Power in RF/t (0 or empty = unpowered)").setFloatFilter(0f, Float.MAX_VALUE));
            GridLayout footer = layout.add(new GridLayout(2, 1), BorderLayout.BOTTOM, 48);
            footer.add(new Button("Save Recipe", true).addAction(() -> {
                List<NCPFElementStack> ins = parseStacks(inputsBox.text);
                List<NCPFElementStack> outs = parseStacks(outputsBox.text);
                Float timeVal = parseOptionalFloat(timeBox.text);
                Float powerVal = parseOptionalFloat(powerBox.text);
                NCPFElement target = existing!=null?existing:new NCPFElement();
                String rid = recipeIdBox.text==null?"":recipeIdBox.text.trim();
                if(!rid.isEmpty()){
                    target.definition = new NCPFRecipeElement(rid);
                    NCPFRecipeProcessingModule proc = target.getOrCreateModule(NCPFRecipeProcessingModule::new);
                    proc.inputs = new ArrayList<>(ins);
                    proc.outputs = new ArrayList<>(outs);
                    proc.time = timeVal;
                    proc.power = powerVal;
                }else{
                    NCPFLegacyRecipeElement leg = new NCPFLegacyRecipeElement();
                    leg.inputs.addAll(ins);
                    leg.outputs.addAll(outs);
                    target.definition = leg;
                    if(timeVal!=null||powerVal!=null){
                        NCPFRecipeProcessingModule proc = target.getOrCreateModule(NCPFRecipeProcessingModule::new);
                        proc.inputs = null;
                        proc.outputs = null;
                        proc.time = timeVal;
                        proc.power = powerVal;
                    }else{
                        target.modules.modules.remove("ncpf:recipe_processing");
                    }
                }
                if(nameBox.text!=null&&!nameBox.text.trim().isEmpty()){
                    target.getOrCreateModule(DisplayNameModule::new).displayName = nameBox.text.trim();
                }else{
                    target.modules.modules.remove("plannerator:display_name");
                }
                if(existing==null)entry.recipes.add(target);
                gui.open(parent);
            }));
            footer.add(new Button("Cancel", true).addAction(() -> gui.open(parent)));
        }
        private static Float parseOptionalFloat(String s){
            if(s==null||s.trim().isEmpty())return null;
            try{
                float v = Float.parseFloat(s.trim());
                return v>0?v:null;
            }catch(NumberFormatException ex){
                return null;
            }
        }
        private static String stacksToText(List<NCPFElementStack> stacks){
            List<String> parts = new ArrayList<>();
            for(NCPFElementStack st : stacks){
                if(st==null||st.definition==null)continue;
                String defStr;
                if(st.definition instanceof NCPFLegacyFluidElement){
                    defStr = "fluid:"+((NCPFLegacyFluidElement)st.definition).name;
                }else if(st.definition instanceof NCPFOredictElement){
                    defStr = "oredict:"+((NCPFOredictElement)st.definition).oredict;
                }else if(st.definition instanceof NCPFLegacyItemElement){
                    NCPFLegacyItemElement it = (NCPFLegacyItemElement)st.definition;
                    defStr = it.name+(it.metadata!=null?"@"+it.metadata:"");
                }else{
                    defStr = st.definition.getName();
                }
                parts.add(st.amount+"x "+defStr);
            }
            return String.join(", ", parts);
        }
        private static List<NCPFElementStack> parseStacks(String text){
            List<NCPFElementStack> result = new ArrayList<>();
            if(text==null||text.trim().isEmpty())return result;
            for(String raw : text.split(",")){
                String token = raw.trim();
                if(token.isEmpty())continue;
                int amount = 1;
                int xIdx = token.indexOf("x ");
                if(xIdx>0){
                    try{
                        amount = Integer.parseInt(token.substring(0, xIdx).trim());
                        token = token.substring(xIdx+2).trim();
                    }catch(NumberFormatException ignored){}
                }
                NCPFElementDefinition def;
                if(token.startsWith("fluid:")){
                    def = new NCPFLegacyFluidElement(token.substring("fluid:".length()).trim());
                }else if(token.startsWith("oredict:")){
                    def = new NCPFOredictElement(token.substring("oredict:".length()).trim());
                }else{
                    Integer meta = null;
                    int atIdx = token.lastIndexOf('@');
                    if(atIdx>0){
                        try{
                            meta = Integer.parseInt(token.substring(atIdx+1).trim());
                            token = token.substring(0, atIdx).trim();
                        }catch(NumberFormatException ignored){}
                    }
                    NCPFLegacyItemElement item = new NCPFLegacyItemElement(token);
                    item.metadata = meta;
                    def = item;
                }
                result.add(new NCPFElementStack(def, Math.max(1, amount)));
            }
            return result;
        }
    }
}
