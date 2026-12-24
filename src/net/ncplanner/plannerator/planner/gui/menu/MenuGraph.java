package net.ncplanner.plannerator.planner.gui.menu;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.module.NCPFMachineRecipesModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.graph.GraphLink;
import net.ncplanner.plannerator.planner.graph.GraphNode;
import net.ncplanner.plannerator.planner.graph.MachineGraphNode;
import net.ncplanner.plannerator.planner.graph.MultiblockGraphNode;
import net.ncplanner.plannerator.planner.graph.NodeDiagnostic;
import net.ncplanner.plannerator.planner.graph.NodePort;
import net.ncplanner.plannerator.planner.graph.ProcessingGraph;
import net.ncplanner.plannerator.planner.gui.Component;
import net.ncplanner.plannerator.planner.gui.GUI;
import net.ncplanner.plannerator.planner.gui.Menu;
import net.ncplanner.plannerator.planner.gui.menu.component.Button;
import net.ncplanner.plannerator.planner.gui.menu.component.IconButton;
import net.ncplanner.plannerator.planner.gui.menu.component.Label;
import net.ncplanner.plannerator.planner.gui.menu.component.SingleColumnList;
import net.ncplanner.plannerator.planner.gui.menu.component.TextBox;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuDialog;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuInputDialog;
import static org.lwjgl.glfw.GLFW.*;
public class MenuGraph extends Menu{
    private final ProcessingGraph graph;
    private final Button back = add(new Button("Back", true).setTooltip("Return to the main menu"));
    private final Button autoLayout = add(new Button("Auto Layout", true).setTooltip("Arrange nodes left-to-right by flow order"));
    private final Button recalculate = add(new Button("Recalculate", true).setTooltip("Recalculate all multiblocks and graph flows"));
    private final Component palettePanel;
    private final Button tabMultiblocks;
    private final Button tabMachines;
    private final TextBox machineSearch;
    private final Button machineBackBtn;
    private final SingleColumnList paletteList;
    private final GraphCanvas canvas;
    public GraphNode selectedNode = null;
    public GraphLink selectedLink = null;
    private boolean showMachinesPalette = false;
    private String selectedPaletteMachineId = null;
    private Multiblock draggingPaletteMultiblock = null;
    private String draggingMachineId = null;
    private int draggingRecipeIndex = -1;
    private NCPFElement draggingRecipe = null;
    private double globalMouseX, globalMouseY;
    private boolean fitViewOnNextRender = false;
    public MenuGraph(GUI gui, Menu parent){
        super(gui, parent);
        this.graph = Core.graph;
        this.canvas = add(new GraphCanvas());
        this.palettePanel = add(new Component(0, 0, 0, 0){
            @Override
            public void draw(double deltaTime){
                PlanneratorRenderer renderer = new PlanneratorRenderer();
                renderer.setColor(Core.theme.getSettingsSidebarColor());
                renderer.fillRect(x, y, x+width, y+height);
                renderer.setColor(Core.theme.getMultiblockDisplayBorderColor());
                renderer.fillRect(x+width-2, y, x+width, y+height);
            }
            @Override
            public void onFocusLost(){
                if(focusedComponent!=null){
                    focusedComponent.isFocused = false;
                    focusedComponent.onFocusLost();
                    focusedComponent = null;
                }
            }
        });
        this.tabMultiblocks = palettePanel.add(new Button("Multiblocks", true));
        this.tabMachines = palettePanel.add(new Button("Machines", true));
        this.machineSearch = palettePanel.add(new TextBox(0, 0, 0, 0, "", true, "Search"){
            @Override
            public void onCharTyped(char c){
                super.onCharTyped(c);
                refreshPalette();
            }
            @Override
            public void onKeyEvent(int key, int scancode, int action, int mods){
                super.onKeyEvent(key, scancode, action, mods);
                refreshPalette();
            }
            @Override
            public void onMouseButton(double x, double y, int button, int action, int mods){
                super.onMouseButton(x, y, button, action, mods);
                if(button==GLFW_MOUSE_BUTTON_RIGHT&&action==GLFW_PRESS){
                    text = "";
                    refreshPalette();
                    palettePanel.focusedComponent = this;
                    isFocused = true;
                }
            }
        });
        this.machineBackBtn = palettePanel.add(new Button("< All Machines", true));
        this.paletteList = palettePanel.add(new SingleColumnList(0, 0, 0, 0, 24));
        tabMultiblocks.addAction(() -> {
            showMachinesPalette = false;
            refreshPalette();
        });
        tabMachines.addAction(() -> {
            showMachinesPalette = true;
            refreshPalette();
        });
        machineBackBtn.addAction(() -> {
            selectedPaletteMachineId = null;
            machineSearch.text = "";
            refreshPalette();
        });
        back.addAction(() -> {
            gui.open(new MenuTransition(gui, this, parent, MenuTransition.SplitTransitionX.slideOut(palettePanel.width/gui.getWidth()), 5));
        });
        autoLayout.addAction(() -> {
            graph.evaluate();
            graph.autoLayout();
            Core.saved = false;
            fitViewOnNextRender = true;
        });
        recalculate.addAction(() -> {
            for(GraphNode node : graph.nodes){
                if(node instanceof MultiblockGraphNode){
                    ((MultiblockGraphNode)node).multiblock.recalculate();
                }
            }
            graph.evaluate();
        });
    }
    @Override
    public void onOpened(){
        super.onOpened();
        graph.syncWithMultiblocks(Core.multiblocks);
        graph.evaluate();
        refreshPalette();
        if(!graph.nodes.isEmpty())fitViewOnNextRender = true;
    }
    private void refreshPalette(){
        paletteList.components.clear();
        if(!showMachinesPalette){
            for(Multiblock mb : Core.multiblocks){
                paletteList.add(new PaletteItem(mb));
            }
            return;
        }
        NCPFMachineRecipesModule mr = Core.project!=null?Core.project.getMachineRecipes():null;
        if(mr==null||mr.machines.isEmpty()){
            paletteList.add(new Label(0, 0, 0, 48, "No machine recipes", true));
            return;
        }
        String query = machineSearch.text==null?"":machineSearch.text.trim().toLowerCase();
        if(selectedPaletteMachineId!=null&&mr.machines.containsKey(selectedPaletteMachineId)){
            NCPFMachineRecipesModule.MachineEntry entry = mr.machines.get(selectedPaletteMachineId);
            for(int i = 0; i<entry.recipes.size(); i++){
                NCPFElement recipe = entry.recipes.get(i);
                if(!query.isEmpty()&&!recipeMatchesQuery(selectedPaletteMachineId, entry, recipe, query))continue;
                paletteList.add(new MachineRecipePaletteItem(selectedPaletteMachineId, i, recipe, false));
            }
        }else if(!query.isEmpty()){
            // Search across all machines AND all recipes (name, inputs, outputs)
            int shown = 0;
            for(Map.Entry<String, NCPFMachineRecipesModule.MachineEntry> e : mr.machines.entrySet()){
                String id = e.getKey();
                NCPFMachineRecipesModule.MachineEntry entry = e.getValue();
                String dn = entry.getDisplayName(id);
                if(dn.toLowerCase().contains(query)||id.toLowerCase().contains(query)){
                    paletteList.add(new MachineCategoryPaletteItem(id, entry));
                }
            }
            for(Map.Entry<String, NCPFMachineRecipesModule.MachineEntry> e : mr.machines.entrySet()){
                String id = e.getKey();
                NCPFMachineRecipesModule.MachineEntry entry = e.getValue();
                for(int i = 0; i<entry.recipes.size(); i++){
                    NCPFElement recipe = entry.recipes.get(i);
                    if(recipeMatchesQuery(id, entry, recipe, query)){
                        paletteList.add(new MachineRecipePaletteItem(id, i, recipe, true));
                        if(++shown>=150)break;
                    }
                }
                if(shown>=150)break;
            }
        }else{
            selectedPaletteMachineId = null;
            for(Map.Entry<String, NCPFMachineRecipesModule.MachineEntry> e : mr.machines.entrySet()){
                String id = e.getKey();
                NCPFMachineRecipesModule.MachineEntry entry = e.getValue();
                paletteList.add(new MachineCategoryPaletteItem(id, entry));
            }
        }
    }
    private boolean recipeMatchesQuery(String machineId, NCPFMachineRecipesModule.MachineEntry entry, NCPFElement recipe, String query){
        String name = MachineGraphNode.getRecipeDisplayName(recipe);
        if(name!=null&&name.toLowerCase().contains(query))return true;
        for(net.ncplanner.plannerator.ncpf.NCPFElementStack st : MachineGraphNode.getRecipeInputs(recipe)){
            if(st!=null&&st.definition!=null){
                String dn = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.findElementDisplayName(
                        Core.project!=null?Core.project.conglomeration:null, st.definition);
                if(dn!=null&&dn.toLowerCase().contains(query))return true;
                String raw = st.definition.getName();
                if(raw!=null&&raw.toLowerCase().contains(query))return true;
            }
        }
        for(net.ncplanner.plannerator.ncpf.NCPFElementStack st : MachineGraphNode.getRecipeOutputs(recipe)){
            if(st!=null&&st.definition!=null){
                String dn = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.findElementDisplayName(
                        Core.project!=null?Core.project.conglomeration:null, st.definition);
                if(dn!=null&&dn.toLowerCase().contains(query))return true;
                String raw = st.definition.getName();
                if(raw!=null&&raw.toLowerCase().contains(query))return true;
            }
        }
        return false;
    }
    private void openMachineConfigDialog(MachineGraphNode mNode){
        MenuDialog dialog = new MenuDialog(gui, this);
        boolean upgrades = mNode.supportsUpgrades();
        SingleColumnList list = new SingleColumnList(0, 0, 384, upgrades?192:64, 0);
        TextBox countBox = list.add(new TextBox(0, 0, 384, 60, Integer.toString(mNode.machineCount), true, "Machine Count").setIntFilter(1, 10000));
        TextBox speedBox = upgrades?list.add(new TextBox(0, 0, 384, 60, Integer.toString(mNode.speedUpgrades), true, "Speed Upgrades (0-64)").setIntFilter(0, 64)):null;
        TextBox energyBox = upgrades?list.add(new TextBox(0, 0, 384, 60, Integer.toString(mNode.energyUpgrades), true, "Energy Upgrades (0-64)").setIntFilter(0, 64)):null;
        dialog.setContent(list);
        dialog.addButton("Apply", () -> {
            try{
                int c = Integer.parseInt(countBox.text.trim());
                if(c>0)mNode.machineCount = c;
            }catch(NumberFormatException ignored){}
            if(upgrades){
                try{
                    mNode.speedUpgrades = Math.max(0, Math.min(64, Integer.parseInt(speedBox.text.trim())));
                }catch(NumberFormatException ignored){}
                try{
                    mNode.energyUpgrades = Math.max(0, Math.min(64, Integer.parseInt(energyBox.text.trim())));
                }catch(NumberFormatException ignored){}
            }
            graph.evaluate();
            Core.saved = false;
        }, true);
        dialog.addButton("Cancel", true);
        dialog.open();
    }
    private void deleteSelection(){
        if(selectedLink!=null){
            graph.removeLink(selectedLink);
            selectedLink = null;
            Core.saved = false;
        }else if(selectedNode!=null){
            graph.removeNode(selectedNode);
            selectedNode = null;
            Core.saved = false;
        }
    }
    public void fitView(){
        if(canvas.width<=0||canvas.height<=0)return;
        if(graph.nodes.isEmpty()){
            canvas.zoom = 1f;
            canvas.panX = 40;
            canvas.panY = 40;
            return;
        }
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for(GraphNode n : graph.nodes){
            minX = Math.min(minX, n.x);
            minY = Math.min(minY, n.y);
            maxX = Math.max(maxX, n.x+n.width);
            maxY = Math.max(maxY, n.y+n.height);
        }
        float pad = 60;
        float contentW = Math.max(100, (maxX-minX)+pad*2);
        float contentH = Math.max(100, (maxY-minY)+pad*2);
        float zx = canvas.width/contentW;
        float zy = canvas.height/contentH;
        canvas.zoom = Math.max(0.45f, Math.min(1.25f, Math.min(zx, zy)));
        float cx = (minX+maxX)/2f;
        float cy = (minY+maxY)/2f;
        canvas.panX = canvas.width/2f-cx*canvas.zoom;
        canvas.panY = canvas.height/2f-cy*canvas.zoom;
    }
    @Override
    public void drawBackground(double deltaTime){
        super.drawBackground(deltaTime);
        float topH = gui.getHeight()/16f;
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        renderer.setColor(Core.theme.getMultiblocksListHeaderColor());
        renderer.fillRect(0, 0, gui.getWidth(), topH);
    }
    @Override
    public void render2d(double deltaTime){
        float topH = gui.getHeight()/16f;
        float sidebarW = Math.max(200, Math.min(270, gui.getWidth()*0.2f));
        float rightBtnW = Math.min(150, gui.getWidth()/8f);
        // Top-left: Back
        back.x = 0;
        back.y = 0;
        back.width = sidebarW;
        back.height = topH;
        // Top-right: Auto Layout
        autoLayout.width = rightBtnW;
        autoLayout.height = topH;
        autoLayout.x = gui.getWidth()-autoLayout.width;
        autoLayout.y = 0;
        // Bottom-left footer: Recalculate
        recalculate.x = 0;
        recalculate.width = sidebarW;
        recalculate.height = topH;
        recalculate.y = gui.getHeight()-recalculate.height;
        // Left sidebar: Multiblocks palette
        palettePanel.x = 0;
        palettePanel.y = topH;
        palettePanel.width = sidebarW;
        palettePanel.height = gui.getHeight()-topH-recalculate.height;
        float headerH = Math.max(30, topH*0.85f);
        float halfW = (sidebarW-2)/2f;
        tabMultiblocks.x = 0;
        tabMultiblocks.y = 0;
        tabMultiblocks.width = halfW;
        tabMultiblocks.height = headerH;
        tabMultiblocks.enabled = showMachinesPalette;
        tabMachines.x = halfW;
        tabMachines.y = 0;
        tabMachines.width = sidebarW-2-halfW;
        tabMachines.height = headerH;
        tabMachines.enabled = !showMachinesPalette;
        float listTop = headerH;
        if(showMachinesPalette){
            float btnH = 36;
            float searchH = 48;
            if(selectedPaletteMachineId!=null){
                machineBackBtn.x = 0;
                machineBackBtn.y = listTop;
                machineBackBtn.width = sidebarW-2;
                machineBackBtn.height = btnH;
                listTop += btnH;
            }else{
                machineBackBtn.width = 0;
                machineBackBtn.height = 0;
            }
            machineSearch.x = 0;
            machineSearch.y = listTop;
            machineSearch.width = sidebarW-2;
            machineSearch.height = searchH;
            listTop += searchH;
        }else{
            machineBackBtn.width = 0;
            machineBackBtn.height = 0;
            machineSearch.width = 0;
            machineSearch.height = 0;
        }
        paletteList.x = 0;
        paletteList.y = listTop;
        paletteList.width = sidebarW-2;
        paletteList.height = Math.max(0, palettePanel.height-listTop);
        for(Component c : paletteList.components){
            c.width = paletteList.width-(paletteList.hasVertScrollbar()?paletteList.vertScrollbarWidth:0);
        }
        // Main graph canvas
        canvas.x = sidebarW;
        canvas.y = topH;
        canvas.width = gui.getWidth()-sidebarW;
        canvas.height = gui.getHeight()-topH;
        if(fitViewOnNextRender){
            fitViewOnNextRender = false;
            fitView();
        }
        canvas.clampPan();
        super.render2d(deltaTime);
    }
    @Override
    public void drawForeground(double deltaTime){
        super.drawForeground(deltaTime);
        // Draw dragged palette node ghost preview snapped to the canvas grid
        if(draggingPaletteMultiblock!=null||draggingRecipe!=null){
            PlanneratorRenderer renderer = new PlanneratorRenderer();
            boolean overCanvas = globalMouseX>=canvas.x&&globalMouseY>=canvas.y
                    &&globalMouseX<=canvas.x+canvas.width&&globalMouseY<=canvas.y+canvas.height;
            float gx, gy, gw, gh;
            if(overCanvas){
                float wx = GraphNode.snapToGrid(canvas.toWorldX(globalMouseX-canvas.x)-GraphNode.GRID_SIZE*7);
                float wy = GraphNode.snapToGrid(canvas.toWorldY(globalMouseY-canvas.y)-GraphNode.HEADER_HEIGHT/2f);
                gx = canvas.x+canvas.toScreenX(wx);
                gy = canvas.y+canvas.toScreenY(wy);
                gw = GraphNode.GRID_SIZE*14*canvas.zoom;
                gh = GraphNode.GRID_SIZE*8*canvas.zoom;
            }else{
                gw = 200;
                gh = 44;
                gx = (float)globalMouseX-gw/2f;
                gy = (float)globalMouseY-gh/2f;
            }
            renderer.setColor(Core.theme.getSelectionColor(), 0.35f);
            renderer.fillRect(gx, gy, gx+gw, gy+gh);
            renderer.setColor(Core.theme.getSelectionColor());
            renderer.fillRect(gx, gy, gx+gw, gy+2);
            renderer.fillRect(gx, gy+gh-2, gx+gw, gy+gh);
            renderer.fillRect(gx, gy, gx+2, gy+gh);
            renderer.fillRect(gx+gw-2, gy, gx+gw, gy+gh);
            String title;
            if(draggingPaletteMultiblock!=null){
                title = draggingPaletteMultiblock.getName();
                if(title==null||title.trim().isEmpty())title = draggingPaletteMultiblock.getDefinitionName();
            }else{
                title = NCPFMachineRecipesModule.formatMachineId(draggingMachineId)+": "+MachineGraphNode.getRecipeDisplayName(draggingRecipe);
            }
            renderer.setColor(Core.theme.getComponentTextColor(0));
            renderer.drawCenteredText(gx+6, gy+6, gx+gw-6, gy+Math.min(gh-6, 26), title);
        }else if(canvas.hoverTooltip!=null){
            drawFloatingTooltip(canvas.hoverTooltip, (float)globalMouseX+14, (float)globalMouseY+14);
        }
    }
    private void drawFloatingTooltip(String text, float tx, float ty){
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        float textH = 16;
        float spacing = 2;
        float pad = 5;
        float border = 2;
        String[] lines = text.split("\n");
        float maxW = 0;
        for(String line : lines){
            maxW = Math.max(maxW, renderer.getStringWidth(line, textH));
        }
        float w = border*2+pad*2+maxW;
        float h = border*2+pad*2+lines.length*textH+(lines.length-1)*spacing;
        if(tx+w>gui.getWidth())tx = Math.max(0, gui.getWidth()-w-4);
        if(ty+h>gui.getHeight())ty = Math.max(0, gui.getHeight()-h-4);
        renderer.setColor(Core.theme.getTooltipBorderColor());
        renderer.fillRect(tx, ty, tx+w, ty+h);
        renderer.setColor(Core.theme.getTooltipBackgroundColor());
        renderer.fillRect(tx+border, ty+border, tx+w-border, ty+h-border);
        renderer.setColor(Core.theme.getTooltipTextColor());
        for(int i = 0; i<lines.length; i++){
            float ly = ty+border+pad+i*(textH+spacing);
            renderer.drawText(tx+border+pad, ly, tx+w+4, ly+textH, lines[i]);
        }
    }
    @Override
    public void onCursorMoved(double xpos, double ypos){
        globalMouseX = xpos;
        globalMouseY = ypos;
        super.onCursorMoved(xpos, ypos);
    }
    @Override
    public void onMouseButton(double x, double y, int button, int action, int mods){
        globalMouseX = x;
        globalMouseY = y;
        if(button==GLFW_MOUSE_BUTTON_LEFT&&action==GLFW_RELEASE&&draggingPaletteMultiblock!=null){
            Multiblock mb = draggingPaletteMultiblock;
            draggingPaletteMultiblock = null;
            boolean overCanvas = x>=canvas.x&&y>=canvas.y&&x<=canvas.x+canvas.width&&y<=canvas.y+canvas.height;
            if(overCanvas&&graph.findNode(mb)==null){
                MultiblockGraphNode node = graph.addMultiblock(mb);
                node.x = GraphNode.snapToGrid(canvas.toWorldX(x-canvas.x)-node.width/2f);
                node.y = GraphNode.snapToGrid(canvas.toWorldY(y-canvas.y)-GraphNode.HEADER_HEIGHT/2f);
                selectedNode = node;
                selectedLink = null;
                Core.saved = false;
            }else if(!overCanvas&&graph.findNode(mb)==null){
                // Simple click on palette item: add cleanly to graph
                MultiblockGraphNode node = graph.addMultiblock(mb);
                selectedNode = node;
                selectedLink = null;
                Core.saved = false;
            }else if(graph.findNode(mb)!=null){
                selectedNode = graph.findNode(mb);
                selectedLink = null;
            }
            return;
        }
        if(button==GLFW_MOUSE_BUTTON_LEFT&&action==GLFW_RELEASE&&draggingRecipe!=null){
            String mid = draggingMachineId;
            int rIdx = draggingRecipeIndex;
            NCPFElement rec = draggingRecipe;
            draggingMachineId = null;
            draggingRecipeIndex = -1;
            draggingRecipe = null;
            boolean overCanvas = x>=canvas.x&&y>=canvas.y&&x<=canvas.x+canvas.width&&y<=canvas.y+canvas.height;
            MachineGraphNode node = graph.addMachine(mid, rIdx, rec);
            if(overCanvas){
                node.x = GraphNode.snapToGrid(canvas.toWorldX(x-canvas.x)-node.width/2f);
                node.y = GraphNode.snapToGrid(canvas.toWorldY(y-canvas.y)-GraphNode.HEADER_HEIGHT/2f);
            }
            selectedNode = node;
            selectedLink = null;
            Core.saved = false;
            return;
        }
        super.onMouseButton(x, y, button, action, mods);
    }
    private class PaletteItem extends Component{
        private final Multiblock multiblock;
        PaletteItem(Multiblock multiblock){
            super(0, 0, 0, 56);
            this.multiblock = multiblock;
        }
        @Override
        public void draw(double deltaTime){
            PlanneratorRenderer renderer = new PlanneratorRenderer();
            boolean placed = graph.findNode(multiblock)!=null;
            if(placed){
                renderer.setColor(Core.theme.getComponentDisabledColor(0));
            }else if(isMouseFocused){
                renderer.setColor(Core.theme.getMouseoverComponentColor(0));
            }else{
                renderer.setColor(Core.theme.getComponentColor(0));
            }
            renderer.fillRect(x, y, x+width, y+height);
            renderer.setColor(Core.theme.getEditorGridColor(), 0.5f);
            renderer.fillRect(x, y+height-1, x+width, y+height);
            String title = multiblock.getName();
            if(title==null||title.trim().isEmpty())title = multiblock.getDefinitionName();
            String sub = multiblock.getDefinitionName()+(placed?" (In Graph)":"");
            renderer.setColor(Core.theme.getComponentTextColor(0), placed?0.55f:1f);
            renderer.drawText(x+8, y+6, x+width-8, y+26, title);
            renderer.setColor(Core.theme.getComponentTextColor(0), placed?0.45f:0.75f);
            renderer.drawText(x+8, y+30, x+width-8, y+46, sub);
        }
        @Override
        public void onMouseButton(double mx, double my, int button, int action, int mods){
            super.onMouseButton(mx, my, button, action, mods);
            if(button==GLFW_MOUSE_BUTTON_LEFT&&action==GLFW_PRESS){
                if(graph.findNode(multiblock)==null){
                    draggingPaletteMultiblock = multiblock;
                }else{
                    selectedNode = graph.findNode(multiblock);
                    selectedLink = null;
                }
            }
        }
    }
    private class MachineCategoryPaletteItem extends Component{
        private final String machineId;
        private final NCPFMachineRecipesModule.MachineEntry entry;
        MachineCategoryPaletteItem(String machineId, NCPFMachineRecipesModule.MachineEntry entry){
            super(0, 0, 0, 52);
            this.machineId = machineId;
            this.entry = entry;
        }
        @Override
        public void draw(double deltaTime){
            PlanneratorRenderer renderer = new PlanneratorRenderer();
            renderer.setColor(isMouseFocused?Core.theme.getMouseoverComponentColor(0):Core.theme.getComponentColor(0));
            renderer.fillRect(x, y, x+width, y+height);
            renderer.setColor(Core.theme.getEditorGridColor(), 0.5f);
            renderer.fillRect(x, y+height-1, x+width, y+height);
            String title = entry.getDisplayName(machineId);
            String sub = entry.recipes.size()+" recipe"+(entry.recipes.size()==1?"":"s")+" >";
            Image icon = entry.getTexture();
            float textLeft = x+8;
            if(icon!=null){
                float iconSize = height-14;
                float iconY = y+(height-iconSize)/2f;
                renderer.setWhite();
                renderer.drawImage(icon, x+8, iconY, x+8+iconSize, iconY+iconSize);
                textLeft = x+8+iconSize+8;
            }
            renderer.setColor(Core.theme.getComponentTextColor(0));
            renderer.drawText(textLeft, y+6, x+width-8, y+25, title);
            renderer.setColor(Core.theme.getComponentTextColor(0), 0.72f);
            renderer.drawText(textLeft, y+28, x+width-8, y+44, sub);
        }
        @Override
        public void onMouseButton(double mx, double my, int button, int action, int mods){
            super.onMouseButton(mx, my, button, action, mods);
            if(button==GLFW_MOUSE_BUTTON_LEFT&&action==GLFW_PRESS){
                selectedPaletteMachineId = machineId;
                machineSearch.text = "";
                refreshPalette();
            }
        }
    }
    private class MachineRecipePaletteItem extends Component{
        private final String machineId;
        private final int recipeIndex;
        private final NCPFElement recipe;
        private final boolean showMachineName;
        private String cachedTooltip;
        MachineRecipePaletteItem(String machineId, int recipeIndex, NCPFElement recipe, boolean showMachineName){
            super(0, 0, 0, 52);
            this.machineId = machineId;
            this.recipeIndex = recipeIndex;
            this.recipe = recipe;
            this.showMachineName = showMachineName;
        }
        @Override
        public String getTooltip(){
            if(cachedTooltip==null){
                StringBuilder sb = new StringBuilder();
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> ins = MachineGraphNode.getRecipeInputs(recipe);
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> outs = MachineGraphNode.getRecipeOutputs(recipe);
                if(!ins.isEmpty()){
                    sb.append("Inputs:");
                    for(net.ncplanner.plannerator.ncpf.NCPFElementStack st : ins){
                        if(st==null||st.definition==null)continue;
                        String dn = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.findElementDisplayName(
                                Core.project!=null?Core.project.conglomeration:null, st.definition);
                        boolean fluid = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.isFluidDefinition(st.definition);
                        sb.append("\n  ").append(st.amount).append(fluid?" mB ":"x ").append(dn);
                    }
                }
                if(!outs.isEmpty()){
                    if(sb.length()>0)sb.append("\n");
                    sb.append("Outputs:");
                    for(net.ncplanner.plannerator.ncpf.NCPFElementStack st : outs){
                        if(st==null||st.definition==null)continue;
                        String dn = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.findElementDisplayName(
                                Core.project!=null?Core.project.conglomeration:null, st.definition);
                        boolean fluid = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.isFluidDefinition(st.definition);
                        sb.append("\n  ").append(st.amount).append(fluid?" mB ":"x ").append(dn);
                    }
                }
                cachedTooltip = sb.length()>0?sb.toString():null;
            }
            return cachedTooltip;
        }
        @Override
        public void draw(double deltaTime){
            PlanneratorRenderer renderer = new PlanneratorRenderer();
            renderer.setColor(isMouseFocused?Core.theme.getMouseoverComponentColor(0):Core.theme.getComponentColor(0));
            renderer.fillRect(x, y, x+width, y+height);
            renderer.setColor(Core.theme.getEditorGridColor(), 0.5f);
            renderer.fillRect(x, y+height-1, x+width, y+height);
            String title = MachineGraphNode.getRecipeDisplayName(recipe);
            String sub;
            float textLeft = x+8;
            if(showMachineName){
                NCPFMachineRecipesModule mr = Core.project!=null?Core.project.getMachineRecipes():null;
                NCPFMachineRecipesModule.MachineEntry entry = mr!=null?mr.machines.get(machineId):null;
                Image icon = entry!=null?entry.getTexture():null;
                if(icon!=null){
                    float iconSize = height-16;
                    float iconY = y+(height-iconSize)/2f;
                    renderer.setWhite();
                    renderer.drawImage(icon, x+8, iconY, x+8+iconSize, iconY+iconSize);
                    textLeft = x+8+iconSize+8;
                }
                sub = entry!=null?entry.getDisplayName(machineId):NCPFMachineRecipesModule.formatMachineId(machineId);
            }else{
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> ins = MachineGraphNode.getRecipeInputs(recipe);
                StringBuilder sb = new StringBuilder();
                for(net.ncplanner.plannerator.ncpf.NCPFElementStack st : ins){
                    if(st==null||st.definition==null)continue;
                    if(sb.length()>0)sb.append(" + ");
                    String dn = net.ncplanner.plannerator.planner.graph.MultiblockIOAdapter.findElementDisplayName(
                            Core.project!=null?Core.project.conglomeration:null, st.definition);
                    sb.append(dn);
                }
                sub = sb.toString();
            }
            renderer.setColor(Core.theme.getComponentTextColor(0));
            renderer.drawText(textLeft, y+6, x+width-8, y+25, title);
            renderer.setColor(Core.theme.getComponentTextColor(0), 0.72f);
            renderer.drawText(textLeft, y+28, x+width-8, y+44, sub);
        }
        @Override
        public void onMouseButton(double mx, double my, int button, int action, int mods){
            super.onMouseButton(mx, my, button, action, mods);
            if(button==GLFW_MOUSE_BUTTON_LEFT&&action==GLFW_PRESS){
                draggingMachineId = machineId;
                draggingRecipeIndex = recipeIndex;
                draggingRecipe = recipe;
            }
        }
    }
    @Override
    public void onKeyEvent(int key, int scancode, int action, int mods){
        boolean searchFocused = focusedComponent==palettePanel&&palettePanel.focusedComponent==machineSearch&&machineSearch.isFocused;
        if(searchFocused){
            if(action==GLFW_PRESS&&key==GLFW_KEY_ESCAPE){
                machineSearch.isFocused = false;
                palettePanel.focusedComponent = null;
                focusedComponent = null;
                return;
            }
            super.onKeyEvent(key, scancode, action, mods);
            return;
        }
        if(action==GLFW_PRESS){
            if(key==GLFW_KEY_ESCAPE){
                if(canvas.draggingFromPort!=null){
                    canvas.draggingFromNode = null;
                    canvas.draggingFromPort = null;
                    return;
                }
            }
            if(key==GLFW_KEY_DELETE||key==GLFW_KEY_BACKSPACE){
                deleteSelection();
                return;
            }
        }
        super.onKeyEvent(key, scancode, action, mods);
    }
    private Color getStatusColor(NodePort.Status status){
        switch(status){
            case OK:return Core.theme.getDecalColorBlockValid();
            case UNDERFED:return Core.theme.getValidatorWarningTextColor();
            case OVERLOADED:
            case BOTTLENECKED:return Core.theme.getTooltipInvalidTextColor();
            default:return Core.theme.getMultiblockDisplayBorderColor();
        }
    }
    private Color getLinkColor(GraphLink.Status status){
        switch(status){
            case OK:return Core.theme.getMultiblockSelectedInputColor();
            case UNDERFED:return Core.theme.getValidatorWarningTextColor();
            case OVERLOADED:
            case BOTTLENECKED:
            case INCOMPATIBLE:return Core.theme.getTooltipInvalidTextColor();
            default:return Core.theme.getMultiblockDisplayBorderColor();
        }
    }
    private class GraphCanvas extends Component{
        float panX = 40;
        float panY = 40;
        float zoom = 1f;
        private static final float MIN_ZOOM = 0.4f;
        private static final float MAX_ZOOM = 2.5f;
        private double mouseX, mouseY;
        private boolean panning = false;
        private double panStartMouseX, panStartMouseY;
        private float panStartX, panStartY;
        private GraphNode draggingNode = null;
        private float dragOffsetWorldX, dragOffsetWorldY;
        GraphNode draggingFromNode = null;
        NodePort draggingFromPort = null;
        PortHit hoveredPort = null;
        String hoverTooltip = null;
        private final Map<GraphNode, NodeButtons> nodeButtonsMap = new IdentityHashMap<>();
        private class NodeButtons{
            IconButton editBtn;
            IconButton removeBtn;
        }
        private void syncNodeButtons(){
            // Remove buttons for nodes no longer in graph
            for(Iterator<Map.Entry<GraphNode, NodeButtons>> it = nodeButtonsMap.entrySet().iterator(); it.hasNext();){
                Map.Entry<GraphNode, NodeButtons> entry = it.next();
                if(!graph.nodes.contains(entry.getKey())){
                    NodeButtons nb = entry.getValue();
                    if(nb.editBtn!=null)components.remove(nb.editBtn);
                    if(nb.removeBtn!=null)components.remove(nb.removeBtn);
                    it.remove();
                }
            }
            // Add & position real embedded IconButtons for every node
            float hBtnSize = 22*zoom;
            for(GraphNode node : graph.nodes){
                NodeButtons nb = nodeButtonsMap.get(node);
                if(nb==null){
                    nb = new NodeButtons();
                    if(node instanceof MultiblockGraphNode){
                        Multiblock mb = ((MultiblockGraphNode)node).multiblock;
                        nb.editBtn = add(new IconButton("pencil", true, true));
                        nb.editBtn.setTooltip("Edit multiblock");
                        nb.editBtn.addAction(() -> {
                            if(Core.multiblocks.contains(mb)){
                                gui.open(new MenuTransition(gui, MenuGraph.this, new MenuEdit(gui, MenuGraph.this, mb),
                                        MenuTransition.SplitTransitionX.slideIn((MenuEdit.partSize+MenuEdit.partSize/4f+MenuEdit.partsWide*MenuEdit.partSize)/gui.getWidth()), 5));
                            }
                        });
                    }else if(node instanceof MachineGraphNode){
                        MachineGraphNode mNode = (MachineGraphNode)node;
                        if(MachineGraphNode.getRecipeTime(mNode.recipe)>0){
                            nb.editBtn = add(new IconButton("pencil", true, true));
                            nb.editBtn.setTooltip(mNode.supportsUpgrades()?"Configure machine count & upgrades":"Set machine count");
                            nb.editBtn.addAction(() -> openMachineConfigDialog(mNode));
                        }
                    }
                    nb.removeBtn = add(new IconButton("delete", true, true));
                    nb.removeBtn.setTooltip("Remove from graph");
                    nb.removeBtn.addAction(() -> {
                        if(selectedNode==node)selectedNode = null;
                        graph.removeNode(node);
                        Core.saved = false;
                    });
                    nodeButtonsMap.put(node, nb);
                }
                float nx = toScreenX(node.x);
                float ny = toScreenY(node.y);
                float nw = node.width*zoom;
                float headerH = HEADER_H*zoom;
                float hBtnY = ny+(headerH-hBtnSize)/2f;
                float removeBtnX = nx+nw-hBtnSize-6*zoom;
                float editBtnX = removeBtnX-hBtnSize-4*zoom;
                if(nb.editBtn!=null){
                    nb.editBtn.x = editBtnX;
                    nb.editBtn.y = hBtnY;
                    nb.editBtn.width = hBtnSize;
                    nb.editBtn.height = hBtnSize;
                }
                if(nb.removeBtn!=null){
                    nb.removeBtn.x = removeBtnX;
                    nb.removeBtn.y = hBtnY;
                    nb.removeBtn.width = hBtnSize;
                    nb.removeBtn.height = hBtnSize;
                }
            }
        }
        private void bringNodeButtonsToFront(GraphNode node){
            NodeButtons nb = nodeButtonsMap.get(node);
            if(nb==null)return;
            if(nb.editBtn!=null){
                components.remove(nb.editBtn);
                components.add(nb.editBtn);
            }
            if(nb.removeBtn!=null){
                components.remove(nb.removeBtn);
                components.add(nb.removeBtn);
            }
        }
        @Override
        public void drawBackground(double deltaTime){
            super.drawBackground(deltaTime);
            syncNodeButtons();
        }
        private static final float GRID = GraphNode.GRID_SIZE;
        private static final float HEADER_H = GraphNode.HEADER_HEIGHT;
        private static final float SECTION_H = GraphNode.SECTION_HEADER_HEIGHT;
        private static final float PORT_ROW_H = GraphNode.PORT_ROW_HEIGHT;
        private static final float PORT_HALF = 6;
        void clampPan(){
            if(width<=0||height<=0)return;
            if(graph.nodes.isEmpty()){
                panX = Math.max(-width*0.5f, Math.min(width*0.5f, panX));
                panY = Math.max(-height*0.5f, Math.min(height*0.5f, panY));
                return;
            }
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            for(GraphNode n : graph.nodes){
                minX = Math.min(minX, n.x);
                minY = Math.min(minY, n.y);
                maxX = Math.max(maxX, n.x+n.width);
                maxY = Math.max(maxY, n.y+n.height);
            }
            float margin = Math.min(80, Math.min(width, height)*0.15f);
            float minPanX = margin-maxX*zoom;
            float maxPanX = width-margin-minX*zoom;
            if(minPanX<=maxPanX)panX = Math.max(minPanX, Math.min(maxPanX, panX));
            float minPanY = margin-maxY*zoom;
            float maxPanY = height-margin-minY*zoom;
            if(minPanY<=maxPanY)panY = Math.max(minPanY, Math.min(maxPanY, panY));
        }
        private void clampNodePosition(GraphNode node, float targetX, float targetY){
            float maxSpanW = Math.max(node.width+GRID*8, width/MIN_ZOOM);
            float maxSpanH = Math.max(node.height+GRID*8, height/MIN_ZOOM);
            if(graph.nodes.size()>1){
                float otherMinX = Float.MAX_VALUE, otherMinY = Float.MAX_VALUE;
                float otherMaxX = -Float.MAX_VALUE, otherMaxY = -Float.MAX_VALUE;
                for(GraphNode other : graph.nodes){
                    if(other==node)continue;
                    otherMinX = Math.min(otherMinX, other.x);
                    otherMinY = Math.min(otherMinY, other.y);
                    otherMaxX = Math.max(otherMaxX, other.x+other.width);
                    otherMaxY = Math.max(otherMaxY, other.y+other.height);
                }
                float minAllowedX = otherMaxX-maxSpanW;
                float maxAllowedX = otherMinX+maxSpanW-node.width;
                float minAllowedY = otherMaxY-maxSpanH;
                float maxAllowedY = otherMinY+maxSpanH-node.height;
                if(minAllowedX<=maxAllowedX)targetX = Math.max(minAllowedX, Math.min(maxAllowedX, targetX));
                if(minAllowedY<=maxAllowedY)targetY = Math.max(minAllowedY, Math.min(maxAllowedY, targetY));
            }
            node.x = GraphNode.snapToGrid(targetX);
            node.y = GraphNode.snapToGrid(targetY);
        }
        private float toScreenX(float wx){return wx*zoom+panX;}
        private float toScreenY(float wy){return wy*zoom+panY;}
        private float toWorldX(double sx){return (float)((sx-panX)/zoom);}
        private float toWorldY(double sy){return (float)((sy-panY)/zoom);}
        private float getPortWorldX(GraphNode node, NodePort port){
            return port.direction==NodePort.Direction.INPUT?node.x:(node.x+node.width);
        }
        private float getPortWorldY(GraphNode node, NodePort port){
            if(port.direction==NodePort.Direction.INPUT){
                int idx = Math.max(0, node.inputPorts.indexOf(port));
                return node.y+HEADER_H+SECTION_H+idx*PORT_ROW_H+PORT_ROW_H/2f;
            }else{
                float inputsBlock = node.inputPorts.isEmpty()?0:(SECTION_H+node.inputPorts.size()*PORT_ROW_H);
                int idx = Math.max(0, node.outputPorts.indexOf(port));
                return node.y+HEADER_H+inputsBlock+SECTION_H+idx*PORT_ROW_H+PORT_ROW_H/2f;
            }
        }
        @Override
        public void draw(double deltaTime){
            PlanneratorRenderer renderer = new PlanneratorRenderer();
            // Canvas background
            renderer.setColor(Core.theme.getEditorBackgroundColor());
            renderer.fillRect(x, y, x+width, y+height);
            // Draw pan/zoom grid
            drawGrid(renderer);
            // Draw links behind nodes
            for(GraphLink link : graph.links){
                drawLink(renderer, link);
            }
            // Draw active drag wire (squared orthogonal, snapping to hovered node's first compatible port)
            if(draggingFromNode!=null&&draggingFromPort!=null){
                float swx = getPortWorldX(draggingFromNode, draggingFromPort);
                float swy = getPortWorldY(draggingFromNode, draggingFromPort);
                PortHit snapTarget = resolveDragTarget(mouseX, mouseY);
                float ewx = snapTarget!=null?getPortWorldX(snapTarget.node, snapTarget.port):GraphNode.snapToGrid(toWorldX(mouseX));
                float ewy = snapTarget!=null?getPortWorldY(snapTarget.node, snapTarget.port):(GraphNode.snapToGrid(toWorldY(mouseY))+GRID/2f);
                boolean fromOutput = draggingFromPort.direction==NodePort.Direction.OUTPUT;
                Color wireCol = draggingFromPort.color!=null?draggingFromPort.color:Core.theme.getSelectionColor();
                float[] pts = fromOutput?computeOrthogonalPath(swx, swy, ewx, ewy):computeOrthogonalPath(ewx, ewy, swx, swy);
                drawOrthogonalPath(renderer, pts, 4f*zoom, wireCol);
            }
            // Draw nodes
            for(GraphNode node : graph.nodes){
                drawNode(renderer, node);
            }
            // Empty state hint
            if(graph.nodes.isEmpty()){
                renderer.setColor(Core.theme.getComponentTextColor(0), 0.7f);
                renderer.drawCenteredText(x, y+height/2-20, x+width, y+height/2+20, "Drag multiblocks onto the grid");
            }
            // Update hovered port & hover tooltip
            hoveredPort = (isMouseFocused&&draggingNode==null&&!panning&&mouseFocusedComponent==null)?hitTestPort(mouseX, mouseY):null;
            hoverTooltip = computeHoverTooltip();
        }
        private void drawGrid(PlanneratorRenderer renderer){
            float step = GRID*zoom;
            if(step<6)return;
            int minCol = (int)Math.floor(-panX/step)-1;
            int maxCol = (int)Math.ceil((width-panX)/step)+1;
            int minRow = (int)Math.floor(-panY/step)-1;
            int maxRow = (int)Math.ceil((height-panY)/step)+1;
            for(int col = minCol; col<=maxCol; col++){
                float gx = panX+col*step;
                if(gx<0||gx>width)continue;
                boolean major = Math.floorMod(col, 4)==0;
                renderer.setColor(Core.theme.getEditorGridColor(), major?0.42f:0.2f);
                renderer.fillRect(x+gx, y, x+gx+(major?1.5f:1f), y+height);
            }
            for(int row = minRow; row<=maxRow; row++){
                float gy = panY+row*step;
                if(gy<0||gy>height)continue;
                boolean major = Math.floorMod(row, 4)==0;
                renderer.setColor(Core.theme.getEditorGridColor(), major?0.42f:0.2f);
                renderer.fillRect(x, y+gy, x+width, y+gy+(major?1.5f:1f));
            }
        }
        private void drawNode(PlanneratorRenderer renderer, GraphNode node){
            float nx = x+toScreenX(node.x);
            float ny = y+toScreenY(node.y);
            float nw = node.width*zoom;
            float nh = node.height*zoom;
            float headerH = HEADER_H*zoom;
            boolean isSel = node==selectedNode;
            // Outer border
            float border = (isSel?3f:1.5f)*zoom;
            renderer.setColor(isSel?Core.theme.getSelectionColor():Core.theme.getMultiblockDisplayBorderColor());
            renderer.fillRect(nx-border, ny-border, nx+nw+border, ny+nh+border);
            // Body
            renderer.setColor(Core.theme.getComponentColor(0));
            renderer.fillRect(nx, ny, nx+nw, ny+nh);
            // Header
            renderer.setColor(Core.theme.getMetadataPanelHeaderColor());
            renderer.fillRect(nx, ny, nx+nw, ny+headerH);
            // Status square in header (Minecraft blocky style)
            float sq = 10f*zoom;
            float sqX = nx+8*zoom;
            float sqY = ny+(headerH-sq)/2f;
            renderer.setColor(Core.theme.getMultiblockDisplayBorderColor());
            renderer.fillRect(sqX-1.5f*zoom, sqY-1.5f*zoom, sqX+sq+1.5f*zoom, sqY+sq+1.5f*zoom);
            renderer.setColor(getStatusColor(node.overallStatus));
            renderer.fillRect(sqX, sqY, sqX+sq, sqY+sq);
            // Header buttons are real embedded IconButton components positioned in syncNodeButtons()
            float hBtnSize = 22*zoom;
            float removeBtnX = nx+nw-hBtnSize-6*zoom;
            float editBtnX = removeBtnX-hBtnSize-4*zoom;
            NodeButtons nb = nodeButtonsMap.get(node);
            boolean hasEdit = nb!=null&&nb.editBtn!=null;
            // Optional node icon (e.g. machine front / crafting table top texture)
            float textLeft = nx+26*zoom;
            Image nodeIcon = node.getIcon();
            if(nodeIcon!=null){
                float iconSize = (HEADER_H-12)*zoom;
                float iconX = nx+24*zoom;
                float iconY = ny+(headerH-iconSize)/2f;
                renderer.setWhite();
                renderer.drawImage(nodeIcon, iconX, iconY, iconX+iconSize, iconY+iconSize);
                textLeft = iconX+iconSize+6*zoom;
            }
            // Title & subtitle
            float titleRight = (hasEdit?editBtnX:removeBtnX)-4*zoom;
            renderer.setColor(Core.theme.getMetadataPanelTextColor());
            renderer.drawText(textLeft, ny+4*zoom, titleRight, ny+24*zoom, node.getTitle());
            renderer.setColor(Core.theme.getMetadataPanelTextColor(), 0.78f);
            renderer.drawText(textLeft, ny+26*zoom, titleRight, ny+42*zoom, node.getSubtitle());
            // Inputs & Outputs sections with clear labels, fluid textures, and saturation/usage bars
            float r = PORT_HALF*zoom;
            float sectionCursorY = ny+headerH;
            if(!node.inputPorts.isEmpty()){
                renderer.setColor(Core.theme.getComponentTextColor(0), 0.72f);
                renderer.drawText(nx+r+6*zoom, sectionCursorY+2*zoom, nx+nw-r-6*zoom, sectionCursorY+SECTION_H*zoom-1*zoom, "Inputs");
                sectionCursorY += SECTION_H*zoom;
                for(int i = 0; i<node.inputPorts.size(); i++){
                    drawPortRow(renderer, node, node.inputPorts.get(i), nx, nw, r);
                }
                sectionCursorY += node.inputPorts.size()*PORT_ROW_H*zoom;
            }
            if(!node.outputPorts.isEmpty()){
                if(!node.inputPorts.isEmpty()){
                    renderer.setColor(Core.theme.getEditorGridColor(), 0.5f);
                    renderer.fillRect(nx+6*zoom, sectionCursorY, nx+nw-6*zoom, sectionCursorY+1);
                }
                String outHeader = "Outputs";
                float outH = SECTION_H*zoom-3*zoom;
                float outW = renderer.getStringWidth(outHeader, outH);
                float outRight = nx+nw-r-6*zoom;
                renderer.setColor(Core.theme.getComponentTextColor(0), 0.72f);
                renderer.drawText(outRight-outW, sectionCursorY+2*zoom, outRight+4*zoom, sectionCursorY+2*zoom+outH, outHeader);
                sectionCursorY += SECTION_H*zoom;
                for(int i = 0; i<node.outputPorts.size(); i++){
                    drawPortRow(renderer, node, node.outputPorts.get(i), nx, nw, r);
                }
                sectionCursorY += node.outputPorts.size()*PORT_ROW_H*zoom;
            }
            // Optional NuclearCraft Speed / Energy Upgrades strip
            if(node instanceof MachineGraphNode&&((MachineGraphNode)node).hasVisibleUpgrades()){
                MachineGraphNode mNode = (MachineGraphNode)node;
                float uY = sectionCursorY+3*zoom;
                float uIcon = 16*zoom;
                float uX = nx+10*zoom;
                renderer.setColor(Core.theme.getEditorGridColor(), 0.45f);
                renderer.fillRect(nx+6*zoom, sectionCursorY, nx+nw-6*zoom, sectionCursorY+1);
                if(mNode.speedUpgrades>0){
                    Image sIcon = MachineGraphNode.getSpeedUpgradeIcon();
                    if(sIcon!=null){
                        renderer.setWhite();
                        renderer.drawImage(sIcon, uX, uY, uX+uIcon, uY+uIcon);
                        uX += uIcon+4*zoom;
                    }
                    String sTxt = "x"+mNode.speedUpgrades+" Speed";
                    renderer.setColor(Core.theme.getComponentTextColor(0), 0.9f);
                    float tw = renderer.getStringWidth(sTxt, 12.5f*zoom);
                    renderer.drawText(uX, uY+1.5f*zoom, uX+tw+4*zoom, uY+14*zoom, sTxt);
                    uX += tw+14*zoom;
                }
                if(mNode.energyUpgrades>0){
                    Image eIcon = MachineGraphNode.getEnergyUpgradeIcon();
                    if(eIcon!=null){
                        renderer.setWhite();
                        renderer.drawImage(eIcon, uX, uY, uX+uIcon, uY+uIcon);
                        uX += uIcon+4*zoom;
                    }
                    String eTxt = "x"+mNode.energyUpgrades+" Energy";
                    renderer.setColor(Core.theme.getComponentTextColor(0), 0.9f);
                    float tw = renderer.getStringWidth(eTxt, 12.5f*zoom);
                    renderer.drawText(uX, uY+1.5f*zoom, uX+tw+4*zoom, uY+14*zoom, eTxt);
                }
                sectionCursorY += 22*zoom;
            }
            // Local diagnostics (e.g. RED over-utilization warning)
            if(!node.diagnostics.isEmpty()){
                float cursorY = sectionCursorY+4*zoom;
                float maxDiagW = nw-20*zoom;
                int shown = Math.min(node.diagnostics.size(), 2);
                for(int i = 0; i<shown; i++){
                    NodeDiagnostic d = node.diagnostics.get(i);
                    Color c = d.severity==NodeDiagnostic.Severity.ERROR
                            ?Core.theme.getTooltipInvalidTextColor()
                            :(d.severity==NodeDiagnostic.Severity.WARNING?Core.theme.getValidatorWarningTextColor():Core.theme.getComponentTextColor(0));
                    String msg = "! "+d.message;
                    float th = fitTextHeight(renderer, msg, 12.5f*zoom, maxDiagW);
                    renderer.setColor(c);
                    renderer.drawText(nx+10*zoom, cursorY, nx+nw-10*zoom, cursorY+th, msg);
                    cursorY += 18*zoom;
                }
            }
        }
        private void drawPortRow(PlanneratorRenderer renderer, GraphNode node, NodePort port, float nx, float nw, float r){
            float px = x+toScreenX(getPortWorldX(node, port));
            float py = y+toScreenY(getPortWorldY(node, port));
            if(port.connectable){
                drawPortSocket(renderer, node, port, px, py, r);
            }
            boolean isInput = port.direction==NodePort.Direction.INPUT;
            float barH = (PORT_ROW_H-6)*zoom;
            float barTop = py-barH/2f;
            float barBottom = py+barH/2f;
            float iconSize = barH;
            float innerLeft = nx+r+6*zoom;
            float innerRight = nx+nw-r-6*zoom;
            float maxBarSpan = (innerRight-innerLeft)*0.75f;
            float barLeft, barRight;
            if(port.texture!=null){
                float iconX = isInput?innerLeft:(innerRight-iconSize);
                renderer.setWhite();
                renderer.drawImage(port.texture, iconX, barTop, iconX+iconSize, barBottom);
                if(isInput){
                    barLeft = iconX+iconSize+4*zoom;
                    barRight = Math.min(innerRight, innerLeft+maxBarSpan);
                }else{
                    barRight = iconX-4*zoom;
                    barLeft = Math.max(innerLeft, innerRight-maxBarSpan);
                }
            }else{
                if(isInput){
                    barLeft = innerLeft;
                    barRight = innerLeft+maxBarSpan;
                }else{
                    barRight = innerRight;
                    barLeft = innerRight-maxBarSpan;
                }
            }
            // Crisp border brighter than the dark trough for clear contrast
            float barBorder = Math.max(2f, 2.2f*zoom);
            Color borderCol = new Color(96, 96, 96, 255);
            Color troughCol = new Color(36, 36, 36, 255);
            renderer.setColor(borderCol);
            renderer.fillRect(barLeft-barBorder, barTop-barBorder, barRight+barBorder, barBottom+barBorder);
            // Very dark bar trough background
            renderer.setColor(troughCol);
            renderer.fillRect(barLeft, barTop, barRight, barBottom);
            // Bar fill (fluid texture color / red for RF; red on over-utilization/bottleneck)
            double ratio = Math.max(0.0, Math.min(1.0, port.getBarRatio()));
            boolean isDanger = port.status==NodePort.Status.OVERLOADED||port.status==NodePort.Status.BOTTLENECKED;
            Color fillCol = isDanger
                    ?Core.theme.getTooltipInvalidTextColor()
                    :(port.color!=null?port.color:Core.theme.getProgressBarColor());
            float fillW = (float)((barRight-barLeft)*ratio);
            if(fillW>0.5f){
                renderer.setColor(fillCol);
                if(isInput)renderer.fillRect(barLeft, barTop, barLeft+fillW, barBottom);
                else renderer.fillRect(barRight-fillW, barTop, barRight, barBottom);
            }
            // High-contrast label inside bar (auto dark/light text depending on bar fill brightness)
            float labelMaxW = Math.max(10, (barRight-barLeft)-8*zoom);
            float th = fitTextHeight(renderer, port.displayName, 12.5f*zoom, labelMaxW);
            float fillLum = (0.299f*fillCol.getRed()+0.587f*fillCol.getGreen()+0.114f*fillCol.getBlue())/255f;
            boolean textOverBrightFill = ratio>=0.35&&fillLum>0.55f;
            renderer.setColor(textOverBrightFill?new Color(20, 20, 20, 255):new Color(240, 240, 240, 255));
            if(isInput){
                renderer.drawText(barLeft+4*zoom, py-th/2f, barRight+4*zoom, py+th/2f, port.displayName);
            }else{
                float tw = renderer.getStringWidth(port.displayName, th);
                float rightEdge = barRight-4*zoom;
                renderer.drawText(rightEdge-tw, py-th/2f, barRight+4*zoom, py+th/2f, port.displayName);
            }
        }
        private void drawPortSocket(PlanneratorRenderer renderer, GraphNode node, NodePort port, float px, float py, float r){
            PortHit snapTarget = draggingFromPort!=null?resolveDragTarget(mouseX, mouseY):null;
            boolean isSnapped = snapTarget!=null&&snapTarget.node==node&&snapTarget.port==port;
            boolean isHovered = hoveredPort!=null&&hoveredPort.node==node&&hoveredPort.port==port;
            boolean highlightCompatible = draggingFromPort!=null&&draggingFromNode!=node&&draggingFromPort.canConnectTo(port);
            boolean dimIncompatible = draggingFromPort!=null&&draggingFromPort!=port&&!highlightCompatible;
            if(isSnapped||highlightCompatible){
                float hr = r*(isSnapped?2.1f:1.65f);
                renderer.setColor(Core.theme.getMultiblockSelectedInputColor(), isSnapped?0.75f:0.35f);
                renderer.fillRect(px-hr, py-hr, px+hr, py+hr);
            }else if(isHovered){
                float hr = r*1.75f;
                renderer.setColor(Core.theme.getSelectionColor(), 0.55f);
                renderer.fillRect(px-hr, py-hr, px+hr, py+hr);
            }
            float drawR = isHovered?r*1.2f:r;
            float br = drawR+1.5f*zoom;
            renderer.setColor(isHovered?Core.theme.getSelectionColor():Core.theme.getMultiblockDisplayBorderColor());
            renderer.fillRect(px-br, py-br, px+br, py+br);
            Color fill;
            if(port.status==NodePort.Status.OVERLOADED||port.status==NodePort.Status.BOTTLENECKED){
                fill = Core.theme.getTooltipInvalidTextColor();
            }else if(isSnapped||highlightCompatible){
                fill = Core.theme.getMultiblockSelectedInputColor();
            }else if(dimIncompatible){
                fill = Core.theme.getMultiblockInvalidInputColor();
            }else if(port.color!=null){
                fill = port.color;
            }else{
                fill = getStatusColor(port.status);
            }
            if(isHovered)fill = net.ncplanner.plannerator.planner.theme.Theme.brighter(fill);
            renderer.setColor(fill);
            renderer.fillRect(px-drawR, py-drawR, px+drawR, py+drawR);
        }
        /**
         * Computes a squared/orthogonal (Manhattan) polyline in world coordinates between
         * an output port (sx, sy) and an input port (ex, ey), with all bend columns/rows
         * snapped to {@link GraphNode#GRID_SIZE}.
         */
        private float[] computeOrthogonalPath(float sx, float sy, float ex, float ey){
            if(ex>=sx+GRID*2){
                float midX = GraphNode.snapToGrid((sx+ex)/2f);
                if(midX<=sx)midX = GraphNode.snapToGrid(sx+GRID);
                if(midX>=ex)midX = GraphNode.snapToGrid(ex-GRID);
                if(Math.abs(sy-ey)<0.5f){
                    return new float[]{sx, sy, ex, ey};
                }
                return new float[]{sx, sy, midX, sy, midX, ey, ex, ey};
            }else{
                float outX = GraphNode.snapToGrid(sx+GRID);
                float inX = GraphNode.snapToGrid(ex-GRID);
                float midY = GraphNode.snapToGrid((sy+ey)/2f);
                if(Math.abs(midY-sy)<GRID&&Math.abs(midY-ey)<GRID){
                    midY = GraphNode.snapToGrid(Math.min(sy, ey)-GRID*3);
                }
                return new float[]{sx, sy, outX, sy, outX, midY, inX, midY, inX, ey, ex, ey};
            }
        }
        private void drawOrthogonalPath(PlanneratorRenderer renderer, float[] worldPts, float thickness, Color color){
            float halfT = Math.max(1.5f, thickness/2f);
            renderer.setColor(color);
            for(int i = 0; i<worldPts.length-2; i += 2){
                float x1 = x+toScreenX(worldPts[i]);
                float y1 = y+toScreenY(worldPts[i+1]);
                float x2 = x+toScreenX(worldPts[i+2]);
                float y2 = y+toScreenY(worldPts[i+3]);
                float left = Math.min(x1, x2)-halfT;
                float top = Math.min(y1, y2)-halfT;
                float right = Math.max(x1, x2)+halfT;
                float bottom = Math.max(y1, y2)+halfT;
                renderer.fillRect(left, top, right, bottom);
            }
        }
        private Color resolveLinkColor(GraphLink link, NodePort src){
            if(link.status==GraphLink.Status.OVERLOADED||link.status==GraphLink.Status.BOTTLENECKED||link.status==GraphLink.Status.INCOMPATIBLE){
                return Core.theme.getTooltipInvalidTextColor();
            }
            if(src!=null&&src.color!=null)return src.color;
            return getLinkColor(link.status);
        }
        private void drawLink(PlanneratorRenderer renderer, GraphLink link){
            NodePort src = link.getSourcePort();
            NodePort dst = link.getTargetPort();
            if(src==null||dst==null)return;
            float swx = getPortWorldX(link.sourceNode, src);
            float swy = getPortWorldY(link.sourceNode, src);
            float ewx = getPortWorldX(link.targetNode, dst);
            float ewy = getPortWorldY(link.targetNode, dst);
            float[] pts = computeOrthogonalPath(swx, swy, ewx, ewy);
            boolean isSel = link==selectedLink;
            Color col = resolveLinkColor(link, src);
            // Crisp dark outline around colored pipe for readability on any theme
            drawOrthogonalPath(renderer, pts, (isSel?9f:6f)*zoom, isSel?Core.theme.getSelectionColor():Core.theme.getMultiblockDisplayBorderColor());
            drawOrthogonalPath(renderer, pts, (isSel?4.5f:3.5f)*zoom, col);
            // Draw directional arrow on the final horizontal segment entering the target port
            int lastIdx = pts.length-4;
            float segX1 = x+toScreenX(pts[lastIdx]);
            float segX2 = x+toScreenX(pts[lastIdx+2]);
            float segY2 = y+toScreenY(pts[lastIdx+3]);
            float arrowX = (segX1+segX2)/2f;
            float arrowY = segY2;
            float arrowLen = 10*zoom;
            float arrowW = 6*zoom;
            renderer.unbindTexture();
            renderer.setColor(col);
            renderer.fillTri(arrowX+arrowLen*0.5f, arrowY, arrowX-arrowLen*0.5f, arrowY-arrowW, arrowX-arrowLen*0.5f, arrowY+arrowW);
        }
        private String computeHoverTooltip(){
            if(!isMouseFocused||draggingNode!=null||draggingFromPort!=null||panning||mouseFocusedComponent!=null)return null;
            float wx = toWorldX(mouseX);
            float wy = toWorldY(mouseY);
            // 1. Check port rows on nodes
            for(int i = graph.nodes.size()-1; i>=0; i--){
                GraphNode node = graph.nodes.get(i);
                if(wx>=node.x&&wx<=node.x+node.width&&wy>=node.y+HEADER_H&&wy<=node.y+node.height){
                    for(NodePort port : node.inputPorts){
                        float py = getPortWorldY(node, port);
                        if(Math.abs(wy-py)<=PORT_ROW_H/2f){
                            String pct = port.rate>0?String.format(" (%.1f%%)", port.getSaturation()*100.0):"";
                            String tip = port.displayName+" (Input)\n"+port.formatRatePairWithUnit(port.actualRate, port.rate)+pct;
                            if(port.tooltipExtra!=null&&!port.tooltipExtra.isEmpty())tip += "\n"+port.tooltipExtra;
                            return tip;
                        }
                    }
                    for(NodePort port : node.outputPorts){
                        float py = getPortWorldY(node, port);
                        if(Math.abs(wy-py)<=PORT_ROW_H/2f){
                            String pct = port.actualRate>0?String.format(" (%.1f%%)", port.getBarRatio()*100.0):" (0.0%)";
                            String tip = port.displayName+" (Output)\nRate: "+port.formatRateWithUnit(port.actualRate)+"\nUsed: "+port.formatRatePairWithUnit(port.usedRate, port.actualRate)+pct;
                            if(port.tooltipExtra!=null&&!port.tooltipExtra.isEmpty())tip += "\n"+port.tooltipExtra;
                            return tip;
                        }
                    }
                    return null;
                }
            }
            // 2. Check links
            GraphLink hitLink = hitTestLink(mouseX, mouseY);
            if(hitLink!=null){
                NodePort src = hitLink.getSourcePort();
                if(src!=null){
                    String tip = src.displayName+"\nFlow: "+src.formatRateWithUnit(hitLink.flowRate);
                    if(hitLink.excessRate>1e-9)tip += "\nExcess: +"+src.formatRateWithUnit(hitLink.excessRate);
                    tip += "\n(Right-click to unlink)";
                    return tip;
                }
            }
            return null;
        }
        private PortHit resolveDragTarget(double sx, double sy){
            if(draggingFromPort==null)return null;
            PortHit exact = hitTestPort(sx, sy);
            if(exact!=null&&exact.node!=draggingFromNode&&draggingFromPort.canConnectTo(exact.port)){
                return exact;
            }
            GraphNode overNode = hitTestNode(sx, sy);
            if(overNode!=null&&overNode!=draggingFromNode){
                List<NodePort> candidates = draggingFromPort.direction==NodePort.Direction.OUTPUT
                        ?overNode.inputPorts:overNode.outputPorts;
                for(NodePort candidate : candidates){
                    if(draggingFromPort.canConnectTo(candidate)){
                        return new PortHit(overNode, candidate);
                    }
                }
            }
            return null;
        }
        private float fitTextHeight(PlanneratorRenderer renderer, String text, float desiredHeight, float maxWidth){
            if(maxWidth<=10)return desiredHeight;
            float w = renderer.getStringWidth(text, desiredHeight);
            if(w<=maxWidth||w<=0)return desiredHeight;
            return Math.max(8f, desiredHeight*(maxWidth/w));
        }
        private float distanceToSegment(float px, float py, float x1, float y1, float x2, float y2){
            float dx = x2-x1, dy = y2-y1;
            float lenSq = dx*dx+dy*dy;
            if(lenSq<0.0001f)return (float)Math.hypot(px-x1, py-y1);
            float t = Math.max(0, Math.min(1, ((px-x1)*dx+(py-y1)*dy)/lenSq));
            return (float)Math.hypot(px-(x1+t*dx), py-(y1+t*dy));
        }
        private float distanceToLink(GraphLink link, double sx, double sy){
            NodePort src = link.getSourcePort();
            NodePort dst = link.getTargetPort();
            if(src==null||dst==null)return Float.MAX_VALUE;
            float[] pts = computeOrthogonalPath(
                    getPortWorldX(link.sourceNode, src), getPortWorldY(link.sourceNode, src),
                    getPortWorldX(link.targetNode, dst), getPortWorldY(link.targetNode, dst));
            float minDist = Float.MAX_VALUE;
            for(int i = 0; i<pts.length-2; i += 2){
                float x1 = toScreenX(pts[i]);
                float y1 = toScreenY(pts[i+1]);
                float x2 = toScreenX(pts[i+2]);
                float y2 = toScreenY(pts[i+3]);
                minDist = Math.min(minDist, distanceToSegment((float)sx, (float)sy, x1, y1, x2, y2));
            }
            return minDist;
        }
        private PortHit hitTestPort(double sx, double sy){
            float hitR = Math.max(12, (PORT_HALF+6)*zoom);
            for(int i = graph.nodes.size()-1; i>=0; i--){
                GraphNode node = graph.nodes.get(i);
                for(NodePort p : node.outputPorts){
                    if(!p.connectable)continue;
                    float px = toScreenX(getPortWorldX(node, p));
                    float py = toScreenY(getPortWorldY(node, p));
                    if(Math.hypot(sx-px, sy-py)<=hitR)return new PortHit(node, p);
                }
                for(NodePort p : node.inputPorts){
                    if(!p.connectable)continue;
                    float px = toScreenX(getPortWorldX(node, p));
                    float py = toScreenY(getPortWorldY(node, p));
                    if(Math.hypot(sx-px, sy-py)<=hitR)return new PortHit(node, p);
                }
            }
            return null;
        }
        private GraphNode hitTestNode(double sx, double sy){
            float wx = toWorldX(sx);
            float wy = toWorldY(sy);
            for(int i = graph.nodes.size()-1; i>=0; i--){
                GraphNode n = graph.nodes.get(i);
                if(wx>=n.x&&wx<=n.x+n.width&&wy>=n.y&&wy<=n.y+n.height){
                    return n;
                }
            }
            return null;
        }
        private GraphLink hitTestLink(double sx, double sy){
            GraphLink best = null;
            float bestDist = 12f;
            for(GraphLink link : graph.links){
                float d = distanceToLink(link, sx, sy);
                if(d<bestDist){
                    bestDist = d;
                    best = link;
                }
            }
            return best;
        }
        @Override
        public void onCursorMoved(double xpos, double ypos){
            super.onCursorMoved(xpos, ypos);
            mouseX = xpos;
            mouseY = ypos;
            if(panning){
                panX = panStartX+(float)(xpos-panStartMouseX);
                panY = panStartY+(float)(ypos-panStartMouseY);
                clampPan();
            }else if(draggingNode!=null){
                clampNodePosition(draggingNode, toWorldX(xpos)-dragOffsetWorldX, toWorldY(ypos)-dragOffsetWorldY);
                Core.saved = false;
            }
        }
        @Override
        public void onMouseButton(double mx, double my, int button, int action, int mods){
            super.onMouseButton(mx, my, button, action, mods);
            mouseX = mx;
            mouseY = my;
            if(action==GLFW_PRESS){
                if(button==GLFW_MOUSE_BUTTON_MIDDLE){
                    panning = true;
                    panStartMouseX = mx;
                    panStartMouseY = my;
                    panStartX = panX;
                    panStartY = panY;
                    return;
                }
                if(button==GLFW_MOUSE_BUTTON_RIGHT){
                    GraphLink hitLink = hitTestLink(mx, my);
                    if(hitLink!=null){
                        if(selectedLink==hitLink)selectedLink = null;
                        graph.removeLink(hitLink);
                        Core.saved = false;
                        return;
                    }
                    panning = true;
                    panStartMouseX = mx;
                    panStartMouseY = my;
                    panStartX = panX;
                    panStartY = panY;
                    return;
                }
                if(button==GLFW_MOUSE_BUTTON_LEFT){
                    // Embedded node buttons handle their own clicks via super.onMouseButton
                    if(mouseFocusedComponent!=null)return;
                    // 1. Check port socket click first
                    PortHit hitPort = hitTestPort(mx, my);
                    if(hitPort!=null){
                        draggingFromNode = hitPort.node;
                        draggingFromPort = hitPort.port;
                        selectedNode = hitPort.node;
                        selectedLink = null;
                        return;
                    }
                    // 2. Check node hit
                    GraphNode hitNode = hitTestNode(mx, my);
                    if(hitNode!=null){
                        float wx = toWorldX(mx);
                        float wy = toWorldY(my);
                        // Bring to front & start drag
                        graph.nodes.remove(hitNode);
                        graph.nodes.add(hitNode);
                        bringNodeButtonsToFront(hitNode);
                        selectedNode = hitNode;
                        selectedLink = null;
                        draggingNode = hitNode;
                        dragOffsetWorldX = wx-hitNode.x;
                        dragOffsetWorldY = wy-hitNode.y;
                        return;
                    }
                    // 3. Check link hit
                    GraphLink hitLink = hitTestLink(mx, my);
                    if(hitLink!=null){
                        selectedLink = hitLink;
                        selectedNode = null;
                        return;
                    }
                    // 4. Empty space: clear selection & pan
                    selectedNode = null;
                    selectedLink = null;
                    panning = true;
                    panStartMouseX = mx;
                    panStartMouseY = my;
                    panStartX = panX;
                    panStartY = panY;
                }
            }else if(action==GLFW_RELEASE){
                if(button==GLFW_MOUSE_BUTTON_LEFT&&draggingFromPort!=null){
                    PortHit target = resolveDragTarget(mx, my);
                    if(target!=null&&target.node!=draggingFromNode&&draggingFromPort.canConnectTo(target.port)){
                        GraphLink created;
                        if(draggingFromPort.direction==NodePort.Direction.OUTPUT){
                            created = graph.addLink(draggingFromNode, draggingFromPort.id, target.node, target.port.id);
                        }else{
                            created = graph.addLink(target.node, target.port.id, draggingFromNode, draggingFromPort.id);
                        }
                        if(created!=null){
                            selectedLink = created;
                            selectedNode = null;
                            Core.saved = false;
                        }
                    }
                    draggingFromNode = null;
                    draggingFromPort = null;
                }
                if(button==GLFW_MOUSE_BUTTON_LEFT){
                    draggingNode = null;
                }
                panning = false;
            }
        }
        @Override
        public boolean onScroll(double dx, double dy){
            float oldZoom = zoom;
            float factor = (float)Math.pow(1.12, dy);
            zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom*factor));
            // Zoom centered on cursor
            float wx = (float)((mouseX-panX)/oldZoom);
            float wy = (float)((mouseY-panY)/oldZoom);
            panX = (float)(mouseX-wx*zoom);
            panY = (float)(mouseY-wy*zoom);
            clampPan();
            return true;
        }
    }
    private static class PortHit{
        final GraphNode node;
        final NodePort port;
        PortHit(GraphNode node, NodePort port){
            this.node = node;
            this.port = port;
        }
    }
}
