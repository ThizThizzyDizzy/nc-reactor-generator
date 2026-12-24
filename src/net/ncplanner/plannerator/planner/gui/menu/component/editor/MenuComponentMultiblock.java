package net.ncplanner.plannerator.planner.gui.menu.component.editor;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.graph.GraphLink;
import net.ncplanner.plannerator.planner.graph.MultiblockGraphNode;
import net.ncplanner.plannerator.planner.gui.Component;
import net.ncplanner.plannerator.planner.gui.menu.MenuMain;
import net.ncplanner.plannerator.planner.gui.menu.component.Button;
public class MenuComponentMultiblock extends Component{
    private final MenuMain main;
    public final Multiblock multiblock;
    public final Button edit = add(new Button("", true, true){
        @Override
        public void drawForeground(double deltaTime){
            super.drawForeground(deltaTime);
            PlanneratorRenderer renderer = new PlanneratorRenderer();
            renderer.setColor(Core.theme.getComponentTextColor(Core.getThemeIndex(this)));
            renderer.drawElement("pencil", x, y, width, height);
        }
    }.setTooltip("Modify multiblock"));
    public MenuComponentMultiblock(MenuMain main, Multiblock multiblock){
        super(0, 0, 0, 100);
        this.main = main;
        this.multiblock = multiblock;
    }
    @Override
    public void drawBackground(double deltaTime){
        super.drawBackground(deltaTime);
        edit.x = width-height/2-height/4;
        edit.y = height/4;
        edit.width = edit.height = height/2;
    }
    @Override
    public void draw(double deltaTime){
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        //TODO global recipe stuff
        if(isFocused){
            if(isMouseFocused)renderer.setColor(Core.theme.getMouseoverSelectedComponentColor(Core.getThemeIndex(this)));
            else renderer.setColor(Core.theme.getSelectedComponentColor(Core.getThemeIndex(this)));
        }else{
            if(isMouseFocused)renderer.setColor(Core.theme.getMouseoverComponentColor(Core.getThemeIndex(this)));
            else renderer.setColor(Core.theme.getComponentColor(Core.getThemeIndex(this)));
        }
        renderer.fillRect(x, y, x+width, y+height);
        boolean isLinkedInput = false;
        Multiblock selected = main.getSelectedMultiblock();
        if(selected!=null){
            if(selected instanceof OverhaulTurbine&&((OverhaulTurbine)selected).inputs.contains(multiblock)){
                isLinkedInput = true;
            }else{
                for(GraphLink link : Core.graph.links){
                    if(link.sourceNode instanceof MultiblockGraphNode&&link.targetNode instanceof MultiblockGraphNode
                            &&((MultiblockGraphNode)link.sourceNode).multiblock==multiblock
                            &&((MultiblockGraphNode)link.targetNode).multiblock==selected){
                        isLinkedInput = true;
                        break;
                    }
                }
            }
        }
        if(isLinkedInput){
            renderer.setColor(Core.theme.getMultiblockSelectedInputColor(), .25f);
            renderer.fillRect(x, y, x+width, y+height);
        }
    }
    @Override
    public void drawForeground(double deltaTime){
        PlanneratorRenderer renderer = new PlanneratorRenderer();
        renderer.setColor(Core.theme.getComponentTextColor(Core.getThemeIndex(this)));
        renderer.drawText(x, y, x+width, y+height/4, multiblock.getName());
        renderer.drawText(x, y+height/4, x+width, y+height/2, multiblock.getDefinitionName());
    }
}
