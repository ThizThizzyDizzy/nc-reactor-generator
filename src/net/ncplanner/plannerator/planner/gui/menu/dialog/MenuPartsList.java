package net.ncplanner.plannerator.planner.gui.menu.dialog;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import net.ncplanner.plannerator.multiblock.PartCount;
import net.ncplanner.plannerator.planner.gui.Menu;
import net.ncplanner.plannerator.planner.gui.menu.component.Label;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.legacy.LegacyGridLayout;
public class MenuPartsList extends MenuDialog{
    private static final int ITEMS_PER_STACK = 64;
    private static final int ITEMS_PER_CHEST = 27*ITEMS_PER_STACK;
    private boolean rawQuantities;

    public MenuPartsList(Menu parent, List<PartCount> parts){
        super(parent);
        setTitle("Parts List");
        LegacyGridLayout grid = new LegacyGridLayout(48, 1);
        grid.width = 512;
        List<Label> rows = new ArrayList<>();
        for(PartCount part : parts){
            rows.add(grid.add(new Label(part.getImage(), formatQuantity(part.count)+"  "+part.name).alignLeft()));
        }
        setContent(grid);
        addButton("Show Raw Counts", () -> {
            rawQuantities = !rawQuantities;
            buttons.get(0).text = rawQuantities ? "Show Chests & Stacks" : "Show Raw Counts";
            for(int i = 0; i<parts.size(); i++){
                PartCount part = parts.get(i);
                rows.get(i).text = formatQuantity(part.count)+"  "+part.name;
            }
        });
        addButton("Close");
    }

    private String formatQuantity(int count){
        if(rawQuantities)return count+"x";
        int chests = count/ITEMS_PER_CHEST;
        int stacks = count%ITEMS_PER_CHEST/ITEMS_PER_STACK;
        int items = count%ITEMS_PER_STACK;
        StringJoiner quantity = new StringJoiner(" ");
        if(chests>0)quantity.add(chests+"c");
        if(stacks>0)quantity.add(stacks+"s");
        if(items>0||count==0)quantity.add(Integer.toString(items));
        return quantity.toString();
    }
}
