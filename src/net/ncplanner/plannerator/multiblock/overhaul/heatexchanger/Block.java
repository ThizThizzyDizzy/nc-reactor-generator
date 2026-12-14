package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.configuration.IBlockRecipe;
import net.ncplanner.plannerator.multiblock.configuration.TextureManager;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.editor.overlay.EditorOverlay;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.HeatExchangerRecipe;
import org.joml.Vector3d;
public class Block extends AbstractBlock{
    public BlockElement template;
    public HeatExchangerRecipe recipe;
    public boolean valid;
    public boolean active;
    public boolean useful;
    public boolean shellInletOrOutlet;
    public EnumSet<Direction> danglingFaces = EnumSet.noneOf(Direction.class);
    public TubeNetwork network;
    public Vector3d tubeFlow;
    public Vector3d shellFlow;
    public String diagnostic;
    public Block(NCPFConfigurationContainer configuration, BlockPos pos, BlockElement template){
        super(configuration, pos);
        if(template==null)throw new IllegalArgumentException("Cannot create null block!");
        this.template = template;
    }
    @Override
    public AbstractBlock newInstance(BlockPos pos){
        return new Block(getConfiguration(), pos, template);
    }
    @Override
    public void copyProperties(AbstractBlock other){
        Block b = (Block)other;
        b.recipe = recipe;
        b.valid = valid;
        b.active = active;
        b.useful = useful;
        b.shellInletOrOutlet = shellInletOrOutlet;
        b.danglingFaces = danglingFaces.clone();
        b.network = network;
        b.tubeFlow = tubeFlow==null?null:new Vector3d(tubeFlow);
        b.shellFlow = shellFlow==null?null:new Vector3d(shellFlow);
        b.diagnostic = diagnostic;
        copyMultipartTo(b);
    }
    @Override
    public NCPFElement getTemplate(){
        return template;
    }
    @Override
    public void clearData(){
        valid = false;
        active = false;
        useful = false;
        shellInletOrOutlet = false;
        danglingFaces.clear();
        network = null;
        tubeFlow = null;
        shellFlow = null;
        diagnostic = null;
    }
    public boolean isController(){
        return template.controller!=null;
    }
    public boolean isCasing(){
        return template.casing!=null||isController()||isInlet()||isOutlet()||isPort();
    }
    public boolean isInlet(){
        return template.inlet!=null;
    }
    public boolean isOutlet(){
        return template.outlet!=null;
    }
    public boolean isTube(){
        return template.tube!=null;
    }
    public boolean isBaffle(){
        return template.baffle!=null;
    }
    public boolean isPort(){
        return template.port!=null;
    }
    @Override
    public boolean isNativeMultipart(){
        return isTube();
    }
    @Override
    public boolean isFullBlock(){
        return !isTube();
    }
    public TubeSetting getTubeSetting(Direction dir){
        if(!isTube()||dir==null)return TubeSetting.CLOSED;
        if(!hasMultipart())return TubeSetting.CLOSED;
        return TubeSetting.fromName(getMultipartChoiceName(TubeSetting.propertyName(dir)));
    }
    public void setTubeSetting(Direction dir, TubeSetting setting){
        if(!isTube()||dir==null||!hasMultipart())return;
        setMultipartChoice(TubeSetting.propertyName(dir), setting.name);
    }
    public boolean isOpen(Direction dir){
        return getTubeSetting(dir).isOpen();
    }
    public boolean isBaffle(Direction dir){
        return getTubeSetting(dir).isBaffle();
    }
    public void setOpen(Direction dir, boolean open){
        setTubeSetting(dir, getTubeSetting(dir).withOpen(open));
    }
    public void setBaffle(Direction dir, boolean baffle){
        setTubeSetting(dir, getTubeSetting(dir).withBaffle(baffle));
    }
    public boolean hasAnyBaffle(){
        if(!isTube())return false;
        for(Direction d : Direction.values()){
            if(isBaffle(d))return true;
        }
        return false;
    }
    public void transformDirections(UnaryOperator<Direction> transform){
        if(!isTube()||!hasMultipart()||transform==null)return;
        TubeSetting[] old = new TubeSetting[Direction.values().length];
        for(Direction d : Direction.values())old[d.ordinal()] = getTubeSetting(d);
        for(Direction d : Direction.values()){
            Direction mapped = transform.apply(d);
            if(mapped!=null)setTubeSetting(mapped, old[d.ordinal()]);
        }
    }
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, ArrayList<EditorOverlay> overlays, float alpha, Multiblock multiblock){
        render(renderer, x, y, width, height, overlays, alpha, multiblock, Axis.Y);
    }
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float width, float height, ArrayList<EditorOverlay> overlays, float alpha, Multiblock multiblock, Axis axis){
        if(isTube()){
            renderTube2D(renderer, x, y, width, height, alpha, axis);
            if(overlays!=null){
                for(EditorOverlay overlay : overlays){
                    if(overlay.isActive())overlay.render(renderer, x, y, width, height, this, multiblock);
                }
            }
            return;
        }
        super.render(renderer, x, y, width, height, overlays, alpha, multiblock);
        if(isInlet()&&recipe!=null&&recipe.stats!=null){
            boolean heating = recipe.stats.isHeating();
            Color badge = heating?new Color(70, 175, 255):new Color(255, 115, 55);
            float b = Math.max(3, width*0.24f);
            renderer.setColor(new Color(20, 22, 26), alpha*0.85f);
            renderer.fillRect(x+width-b-2, y+2, x+width-2, y+b+2);
            renderer.setColor(badge, alpha);
            renderer.fillRect(x+width-b-1, y+3, x+width-3, y+b+1);
            renderer.setWhite();
        }
    }
    private void renderTube2D(PlanneratorRenderer renderer, float x, float y, float width, float height, float alpha, Axis axis){
        Axis xAxis = axis.get2DXAxis();
        Axis yAxis = axis.get2DYAxis();
        Direction dirRight = Direction.get(xAxis.x, xAxis.y, xAxis.z);
        Direction dirLeft = dirRight.getOpposite();
        Direction dirDown = Direction.get(yAxis.x, yAxis.y, yAxis.z);
        Direction dirUp = dirDown.getOpposite();
        Direction dirOut = Direction.get(axis.x, axis.y, axis.z);
        Direction dirIn = dirOut.getOpposite();

        Image tex = getTexture();
        // Exact NuclearCraft model proportions: center & open arms are 2/16..14/16 (0.125..0.875)
        float c0 = 2f/16f, c1 = 14f/16f;

        // 1. Draw side baffle plates first (1:1 UV-cropped 2/16 steel strips so textures are never squished and adjacent/corner baffles merge seamlessly)
        Image baffleTex = TextureManager.getImage("overhaul/heat_exchanger/baffle");
        if(baffleTex==null)baffleTex = TextureManager.getImage("overhaul/heat_exchanger/tube/baffle");
        float bFrac = 2f/16f;
        float bt = width*bFrac;
        Color baffleCol = new Color(150, 156, 164);
        if(isBaffle(dirLeft)){
            drawBaffleBar(renderer, baffleTex, x, y, x+bt, y+height, 0f, 0f, bFrac, 1f, baffleCol, alpha);
        }
        if(isBaffle(dirRight)){
            drawBaffleBar(renderer, baffleTex, x+width-bt, y, x+width, y+height, 1f-bFrac, 0f, 1f, 1f, baffleCol, alpha);
        }
        if(isBaffle(dirUp)){
            drawBaffleBar(renderer, baffleTex, x, y, x+width, y+height*bFrac, 0f, 0f, 1f, bFrac, baffleCol, alpha);
        }
        if(isBaffle(dirDown)){
            drawBaffleBar(renderer, baffleTex, x, y+height*(1f-bFrac), x+width, y+height, 0f, 1f-bFrac, 1f, 1f, baffleCol, alpha);
        }

        // 2. Draw open arms (2/16..14/16) on non-baffled faces at 1:1 UV scale
        renderer.setWhite(alpha);
        if(isOpen(dirLeft)&&!isBaffle(dirLeft)){
            drawRectOrTex(renderer, tex, x, y+height*c0, x+width*c0, y+height*c1, 0f, c0, c0, c1);
        }
        if(isOpen(dirRight)&&!isBaffle(dirRight)){
            drawRectOrTex(renderer, tex, x+width*c1, y+height*c0, x+width, y+height*c1, c1, c0, 1f, c1);
        }
        if(isOpen(dirUp)&&!isBaffle(dirUp)){
            drawRectOrTex(renderer, tex, x+width*c0, y, x+width*c1, y+height*c0, c0, 0f, c1, c0);
        }
        if(isOpen(dirDown)&&!isBaffle(dirDown)){
            drawRectOrTex(renderer, tex, x+width*c0, y+height*c1, x+width*c1, y+height, c0, c1, c1, 1f);
        }

        // 3. Draw tube center hub (2/16..14/16 at 1:1 UV scale so texels align seamlessly with open arms)
        drawRectOrTex(renderer, tex, x+width*c0, y+height*c0, x+width*c1, y+height*c1, c0, c0, c1, c1);

        // 3b. Draw 2px-wide (7/16..9/16) connection bridge from the inner lattice (4/16 or 12/16) to the edge using 1:1 center texels so connected tubes are unmistakably visible even across baffles
        float br0 = 7f/16f, br1 = 9f/16f;
        float lat0 = 4f/16f, lat1 = 12f/16f;
        float uMid0 = 6f/16f, uMid1 = 10f/16f;
        renderer.setWhite(alpha);
        if(isOpen(dirLeft)){
            drawRectOrTex(renderer, tex, x, y+height*br0, x+width*lat0, y+height*br1, uMid0, br0, uMid1, br1);
        }
        if(isOpen(dirRight)){
            drawRectOrTex(renderer, tex, x+width*lat1, y+height*br0, x+width, y+height*br1, uMid0, br0, uMid1, br1);
        }
        if(isOpen(dirUp)){
            drawRectOrTex(renderer, tex, x+width*br0, y, x+width*br1, y+height*lat0, br0, uMid0, br1, uMid1);
        }
        if(isOpen(dirDown)){
            drawRectOrTex(renderer, tex, x+width*br0, y+height*lat1, x+width*br1, y+height, br0, uMid0, br1, uMid1);
        }

        // 4. Out-of-plane open indicators (+axis = open pipe rim facing viewer, -axis = recessed pipe bore going down)
        if(isOpen(dirOut)){
            renderer.setColor(new Color(32, 36, 42), alpha*0.95f);
            renderer.fillRect(x+width*0.28f, y+height*0.28f, x+width*0.72f, y+height*0.72f);
            renderer.setColor(new Color(210, 216, 224), alpha*0.95f);
            renderer.fillRect(x+width*0.34f, y+height*0.34f, x+width*0.66f, y+height*0.66f);
            renderer.setColor(new Color(52, 58, 66), alpha*0.95f);
            renderer.fillRect(x+width*0.40f, y+height*0.40f, x+width*0.60f, y+height*0.60f);
        }
        if(isOpen(dirIn)){
            renderer.setColor(new Color(95, 102, 112), alpha*0.95f);
            renderer.fillRect(x+width*0.34f, y+height*0.34f, x+width*0.66f, y+height*0.66f);
            renderer.setColor(new Color(28, 32, 38), alpha*0.95f);
            renderer.fillRect(x+width*0.40f, y+height*0.40f, x+width*0.60f, y+height*0.60f);
        }

        // 5. Out-of-plane between-layer baffles: inset strictly inside edge baffle bars (bt) and outside center bore
        float in = bt+Math.max(1f, width*0.02f);
        float arm = Math.max(4f, width*0.18f);
        float cThick = Math.max(2.5f, width*0.07f);
        if(isBaffle(dirOut)){
            renderer.setColor(new Color(210, 216, 224), alpha);
            renderer.fillRect(x+in, y+in, x+in+arm, y+in+cThick);
            renderer.fillRect(x+in, y+in, x+in+cThick, y+in+arm);
            renderer.fillRect(x+width-in-arm, y+height-in-cThick, x+width-in, y+height-in);
            renderer.fillRect(x+width-in-cThick, y+height-in-arm, x+width-in, y+height-in);
        }
        if(isBaffle(dirIn)){
            renderer.setColor(new Color(95, 102, 112), alpha);
            renderer.fillRect(x+width-in-arm, y+in, x+width-in, y+in+cThick);
            renderer.fillRect(x+width-in-cThick, y+in, x+width-in, y+in+arm);
            renderer.fillRect(x+in, y+height-in-cThick, x+in+arm, y+height-in);
            renderer.fillRect(x+in, y+height-in-arm, x+in+cThick, y+height-in);
        }

        // Dangling face red warning markers
        if(!danglingFaces.isEmpty()){
            renderer.setColor(Core.theme.getBlockColorOutlineInvalid(), alpha);
            float dt = Math.max(2f, width*0.09f);
            if(danglingFaces.contains(dirLeft))renderer.fillRect(x, y+height*0.25f, x+dt, y+height*0.75f);
            if(danglingFaces.contains(dirRight))renderer.fillRect(x+width-dt, y+height*0.25f, x+width, y+height*0.75f);
            if(danglingFaces.contains(dirUp))renderer.fillRect(x+width*0.25f, y, x+width*0.75f, y+dt);
            if(danglingFaces.contains(dirDown))renderer.fillRect(x+width*0.25f, y+height-dt, x+width*0.75f, y+height);
            if(danglingFaces.contains(dirOut)||danglingFaces.contains(dirIn)){
                renderer.fillRect(x+width*0.42f, y+height*0.42f, x+width*0.58f, y+height*0.58f);
            }
        }
        renderer.setWhite();
    }
    private static void drawRectOrTex(PlanneratorRenderer renderer, Image tex, float x1, float y1, float x2, float y2, float u1, float v1, float u2, float v2){
        if(tex==null){
            renderer.setColor(new Color(190, 130, 85));
            renderer.fillRect(x1, y1, x2, y2);
        }else{
            renderer.drawImage(tex, x1, y1, x2, y2, u1, v1, u2, v2);
        }
    }
    private static void drawBaffleBar(PlanneratorRenderer renderer, Image baffleTex, float x1, float y1, float x2, float y2, float u1, float v1, float u2, float v2, Color fill, float alpha){
        if(baffleTex!=null){
            renderer.setWhite(alpha);
            renderer.drawImage(baffleTex, x1, y1, x2, y2, u1, v1, u2, v2);
        }else{
            renderer.setColor(fill, alpha);
            renderer.fillRect(x1, y1, x2, y2);
        }
    }
    @Override
    public void render(PlanneratorRenderer renderer, float x, float y, float z, float width, float height, float depth, ArrayList<EditorOverlay> overlays, float alpha, Multiblock multiblock, Function<Direction, Boolean> faceRenderFunc){
        if(!isTube()){
            super.render(renderer, x, y, z, width, height, depth, overlays, alpha, multiblock, faceRenderFunc);
            return;
        }
        Image tex = getTexture();
        renderer.setWhite(alpha);
        Function<Direction, Boolean> allFaces = (d) -> true;
        // Exact NuclearCraft model dimensions: 2/16..14/16 center & open arms, 1/16 full-face baffle plates
        float c0 = 2f/16f, c1 = 14f/16f;
        // Center hub (2..14)
        renderer.drawCube(x+width*c0, y+height*c0, z+depth*c0, x+width*c1, y+height*c1, z+depth*c1, tex, allFaces);
        // Open arms (2..14 cross-section extending 0..2 or 14..16)
        if(isOpen(Direction.NX))renderer.drawCube(x, y+height*c0, z+depth*c0, x+width*c0, y+height*c1, z+depth*c1, tex, allFaces);
        if(isOpen(Direction.PX))renderer.drawCube(x+width*c1, y+height*c0, z+depth*c0, x+width, y+height*c1, z+depth*c1, tex, allFaces);
        if(isOpen(Direction.NY))renderer.drawCube(x+width*c0, y, z+depth*c0, x+width*c1, y+height*c0, z+depth*c1, tex, allFaces);
        if(isOpen(Direction.PY))renderer.drawCube(x+width*c0, y+height*c1, z+depth*c0, x+width*c1, y+height, z+depth*c1, tex, allFaces);
        if(isOpen(Direction.NZ))renderer.drawCube(x+width*c0, y+height*c0, z, x+width*c1, y+height*c1, z+depth*c0, tex, allFaces);
        if(isOpen(Direction.PZ))renderer.drawCube(x+width*c0, y+height*c0, z+depth*c1, x+width*c1, y+height*c1, z+depth, tex, allFaces);

        // Baffle plates (0..16 full face, 1/16 thick)
        Image baffleTex = TextureManager.getImage("overhaul/heat_exchanger/tube/baffle");
        if(baffleTex==null)baffleTex = TextureManager.getImage("overhaul/heat_exchanger/baffle");
        float bt = 1f/16f;
        if(baffleTex==null)renderer.setColor(new Color(200, 210, 220), alpha);
        if(isBaffle(Direction.NX))renderer.drawCube(x, y, z, x+width*bt, y+height, z+depth, baffleTex, allFaces);
        if(isBaffle(Direction.PX))renderer.drawCube(x+width*(1-bt), y, z, x+width, y+height, z+depth, baffleTex, allFaces);
        if(isBaffle(Direction.NY))renderer.drawCube(x, y, z, x+width, y+height*bt, z+depth, baffleTex, allFaces);
        if(isBaffle(Direction.PY))renderer.drawCube(x, y+height*(1-bt), z, x+width, y+height, z+depth, baffleTex, allFaces);
        if(isBaffle(Direction.NZ))renderer.drawCube(x, y, z, x+width, y+height, z+depth*bt, baffleTex, allFaces);
        if(isBaffle(Direction.PZ))renderer.drawCube(x, y, z+depth*(1-bt), x+width, y+height, z+depth, baffleTex, allFaces);

        if(overlays!=null)renderOverlay(renderer, x+width*c0, y+height*c0, z+depth*c0, width*(c1-c0), height*(c1-c0), depth*(c1-c0), multiblock, allFaces);
        renderer.setWhite();
    }
    @Override
    public void renderOverlay(PlanneratorRenderer renderer, float x, float y, float z, float width, float height, float depth, Multiblock multiblock, Function<Direction, Boolean> faceRenderFunc){
        if(!isValid()){
            drawOutline(renderer, x, y, z, width, height, depth, Core.theme.getBlockColorOutlineInvalid(), faceRenderFunc);
        }
    }
    @Override
    public String getTooltip(Multiblock multiblock){
        StringBuilder tip = new StringBuilder(getName());
        if(isController())tip.append("\nController ").append(valid?"Valid":"Invalid");
        else if(isInlet()){
            tip.append("\n").append(shellInletOrOutlet?"Shell Inlet":"Tube Inlet").append(valid?" (Valid)":" (Invalid)");
            if(recipe!=null){
                tip.append("\nRecipe: ").append(recipe.getDisplayName());
                if(recipe.stats!=null){
                    tip.append("\n").append(recipe.stats.isHeating()?"Heating":"Cooling")
                            .append(" (").append(recipe.stats.inputTemperature).append("K -> ").append(recipe.stats.outputTemperature).append("K)");
                }
            }else{
                tip.append("\nNo Recipe Selected");
            }
        }else if(isOutlet()){
            tip.append("\n").append(shellInletOrOutlet?"Shell Outlet":"Tube Outlet").append(valid?" (Valid)":" (Invalid)");
        }else if(isTube()){
            tip.append("\nHTC: ").append(template.tube.heatTransferCoefficient)
                    .append(" | Retention: ").append(Math.round(template.tube.heatRetentionMultiplier*100)).append("%");
            StringBuilder openStr = new StringBuilder();
            StringBuilder baffleStr = new StringBuilder();
            for(Direction d : Direction.values()){
                if(isOpen(d)){
                    if(openStr.length()>0)openStr.append(", ");
                    openStr.append(TubeSetting.propertyName(d));
                }
                if(isBaffle(d)){
                    if(baffleStr.length()>0)baffleStr.append(", ");
                    baffleStr.append(TubeSetting.propertyName(d));
                }
            }
            tip.append("\nOpen: ").append(openStr.length()==0?"none":openStr);
            if(baffleStr.length()>0)tip.append("\nBaffles: ").append(baffleStr);
            if(network!=null){
                int total = network.tubePositions.size();
                int pct = total>0?(int)Math.round(100.0*network.usefulTubeCount/total):0;
                tip.append("\nNetwork #").append(network.id)
                        .append(" (").append(network.usefulTubeCount).append("/").append(total).append(" useful, ").append(pct).append("%)");
                if(network.usefulTubeCount>0){
                    tip.append("\nFlow Type: ").append(network.contraflow?"Countercurrent":"Cocurrent");
                }
                if(network.active){
                    tip.append("\nHeat Transfer: ").append(TubeNetwork.fmt(network.heatTransferRate)).append(" H/t (").append(TubeNetwork.fmt(network.baseCoolingMultiplier)).append(" H/K/t)");
                }
            }
            if(tubeFlow!=null)tip.append("\nTube Flow: ").append(formatVec(tubeFlow));
            if(shellFlow!=null)tip.append("\nShell Flow: ").append(formatVec(shellFlow));
            if(useful)tip.append("\nStatus: Useful");
            else tip.append("\nStatus: Inactive");
        }else if(isBaffle()){
            tip.append("\nShell Baffle ").append(valid?"(Valid)":"(Invalid)");
        }else if(isCasing()){
            tip.append("\nCasing ").append(valid?"Valid":"Invalid");
        }
        if(diagnostic!=null&&!diagnostic.isEmpty()){
            tip.append("\n").append(diagnostic);
        }
        return tip.toString();
    }
    private static String formatVec(Vector3d v){
        return String.format("(%.2f, %.2f, %.2f)", v.x, v.y, v.z);
    }
    @Override
    public boolean isValid(){
        return valid;
    }
    @Override
    public boolean isActive(){
        return active;
    }
    @Override
    public boolean isCore(){
        return isTube();
    }
    @Override
    public boolean canRequire(AbstractBlock other){
        return false;
    }
    @Override
    public boolean canGroup(){
        return false;
    }
    @Override
    public boolean canBeQuickReplaced(){
        return isTube();
    }
    @Override
    public AbstractBlock copy(){
        Block copy = new Block(getConfiguration(), pos, template);
        copyProperties(copy);
        return copy;
    }
    @Override
    public List<? extends IBlockRecipe> getRecipes(){
        if(template.inlet!=null)return template.recipes;
        return new ArrayList<>();
    }
    @Override
    public NCPFElement getRecipe(){
        return recipe;
    }
    @Override
    public void setRecipe(NCPFElement recipe){
        if(template.inlet!=null){
            this.recipe = recipe instanceof HeatExchangerRecipe?(HeatExchangerRecipe)recipe:null;
        }
    }
    @Override
    public boolean isEqual(AbstractBlock other){
        if(!super.isEqual(other))return false;
        if(other instanceof Block){
            Block b = (Block)other;
            if(recipe==null?b.recipe!=null:!recipe.equals(b.recipe))return false;
        }
        return true;
    }
}
