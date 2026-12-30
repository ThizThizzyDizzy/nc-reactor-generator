package net.ncplanner.plannerator.multiblock.overhaul.condenser;

import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.HashMap;
import java.util.Map;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.configuration.TextureManager;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.planner.editor.overlay.EditorOverlay;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.TextureModule;
import org.joml.Vector3d;

/** Independent controls for fluid identity, tube flow, and tube usefulness — matching HeatExchangerOverlay. */
public class CondenserOverlay extends EditorOverlay<Block>{
    public enum Kind{PORT_FLUIDS, TUBE_FLOW, ACTIVITY}
    public final Kind kind;
    private final Map<String, Image> fluidTextures = new HashMap<>();
    public CondenserOverlay(Kind kind){
        super(switch(kind){
            case PORT_FLUIDS -> "Port Fluids";
            case TUBE_FLOW -> "Tube Flow";
            case ACTIVITY -> "Useful Tubes";
        }, switch(kind){
            case PORT_FLUIDS -> "Input fluid on inlets; linked output fluid on outlets";
            case TUBE_FLOW -> "Center arrows: condensing steam flow. Up/down chevrons mark vertical flow.";
            case ACTIVITY -> "Tints useful tubes green";
        }, kind==Kind.PORT_FLUIDS||kind==Kind.TUBE_FLOW);
        this.kind = kind;
    }
    @Override
    public void refresh(Multiblock<Block> multiblock){
        fluidTextures.clear();
    }
    public static CondenserRecipe portRecipe(OverhaulCondenser condenser, Block block){
        if(block.isInlet())return block.recipe;
        if(!block.isOutlet())return null;
        if(block.network!=null&&!block.network.inlets.isEmpty())return block.network.recipe;
        for(OverhaulCondenser.TubeNetwork net : condenser.networks){
            if(net.outlets.contains(block))return net.inlets.isEmpty()?null:net.recipe;
        }
        return null;
    }
    private static OverhaulCondenser.TubeNetwork portNetwork(OverhaulCondenser condenser, Block block){
        if(block.network!=null)return block.network;
        for(OverhaulCondenser.TubeNetwork net : condenser.networks){
            if(net.inlets.contains(block)||net.outlets.contains(block))return net;
        }
        return null;
    }
    @Override
    public void render(PlanneratorRenderer r, float x, float y, float w, float h, Block block, Multiblock<Block> multiblock){
        OverhaulCondenser condenser = (OverhaulCondenser)multiblock;
        if(kind==Kind.PORT_FLUIDS){
            CondenserRecipe recipe = portRecipe(condenser, block);
            if(recipe==null)return;
            var fluids = block.isInlet()?recipe.getRecipeDefinition().inputs:recipe.getRecipeDefinition().outputs;
            if(fluids.isEmpty())return;
            NCPFElementStack fluid = fluids.iterator().next();
            Image texture = fluidTexture(condenser, fluid);
            if(texture==null&&block.isInlet())texture = recipe.getDisplayTexture();
            if(texture!=null){
                r.setWhite();
                r.drawImage(texture, x+w*.2f, y+h*.2f, x+w*.8f, y+h*.8f);
            }else{
                r.setColor(new Color(20, 22, 26), .8f);
                r.fillRect(x+w*.08f, y+h*.3f, x+w*.92f, y+h*.7f);
                r.setWhite();
                r.drawCenteredText(x+w*.09f, y+h*.32f, x+w*.91f, y+h*.68f, fluid.definition.getName().replace('_', ' '));
            }
            r.setWhite();
            return;
        }
        if(kind==Kind.ACTIVITY){
            if(!block.isTube()||!block.useful)return;
            r.setColor(new Color(70, 235, 130), .25f);
            r.fillRect(x, y, x+w, y+h);
            r.setWhite();
            return;
        }
        // TUBE_FLOW
        Vector3d flow = null;
        if(block.isTube()&&block.hasFlow){
            flow = new Vector3d(block.flowX, block.flowY, block.flowZ);
        }else if(block.isInlet()||block.isOutlet()){
            OverhaulCondenser.TubeNetwork net = portNetwork(condenser, block);
            if(net!=null&&net.valid){
                for(Direction d : Direction.values()){
                    BlockPos p = block.pos.offset(d);
                    if(!condenser.isInInterior(p))continue;
                    Block neighbor = condenser.getBlock(p);
                    if(neighbor==null||!neighbor.isTube()||!neighbor.isOpen(d.getOpposite()))continue;
                    int sign = block.isInlet()?1:-1;
                    flow = new Vector3d(sign*d.x, sign*d.y, sign*d.z);
                    break;
                }
            }
        }
        if(flow!=null){
            boolean atTop = verticalAtTop(block, flow);
            Direction[] tubeTurn = block.isTube()?detectTubeCorner(block, flow):null;
            drawFlow(r, x, y, w, h, flow, block.isTube(), atTop, tubeTurn);
        }
    }
    private static Direction[] detectTubeCorner(Block block, Vector3d tv){
        if(tv==null||Math.abs(tv.x)<=.05||Math.abs(tv.z)<=.05)return null;
        int sx = tv.x>0?1:-1, sz = tv.z>0?1:-1;
        Direction dirInX = sx>0?Direction.NX:Direction.PX;
        Direction dirOutX = sx>0?Direction.PX:Direction.NX;
        Direction dirInZ = sz>0?Direction.NZ:Direction.PZ;
        Direction dirOutZ = sz>0?Direction.PZ:Direction.NZ;
        boolean openA = block.isOpen(dirInX)&&block.isOpen(dirOutZ);
        boolean openB = block.isOpen(dirInZ)&&block.isOpen(dirOutX);
        if(openA&&!openB)return new Direction[]{dirInX, dirOutZ};
        if(openB&&!openA)return new Direction[]{dirInZ, dirOutX};
        return null;
    }
    private static boolean verticalAtTop(Block block, Vector3d v){
        if(block!=null&&block.isTube()){
            boolean openUp = block.isOpen(Direction.PY);
            boolean openDown = block.isOpen(Direction.NY);
            if(openDown&&!openUp)return false;
            if(openUp&&!openDown)return true;
        }
        return v.y>0;
    }
    private static void drawFlow(PlanneratorRenderer r, float x, float y, float w, float h, Vector3d v, boolean onTube, boolean atTop, Direction[] turn){
        r.unbindTexture();
        // Condensing hot steam -> orange cooling color matching HeatExchangerOverlay
        Color c = new Color(255, 150, 75);
        float cx = x+w*.5f, cy = y+h*.5f;
        float minDim = Math.min(w, h);
        double len = Math.hypot(v.x, v.z);
        if(len>.05){
            float ux = (float)(v.x/len), uy = (float)(v.z/len);
            if(onTube&&turn!=null){
                drawCurvedTubeArrow(r, cx, cy, minDim, turn[0], turn[1], c);
            }else{
                drawArrow(r, cx, cy, ux, uy, minDim*.38f, c);
            }
        }
        if(Math.abs(v.y)>.05){
            boolean up = v.y>0;
            if(len<=.05){
                drawDoubleChevron(r, cx, cy, minDim*.36f, up, c);
            }else{
                float vx = x+w*.20f;
                float vy = atTop?y+h*.20f:y+h*.80f;
                drawDoubleChevron(r, vx, vy, minDim*.24f, up, c);
            }
        }
        r.setWhite();
    }
    private static void drawCurvedTubeArrow(PlanneratorRenderer r, float cx, float cy, float minDim, Direction inFace, Direction outFace, Color color){
        float radius = minDim*.14f;
        float halfT = minDim*.042f;
        float stub = minDim*.04f;
        float headHalfW = minDim*.115f, headLen = minDim*.135f;

        float u0 = (radius+headHalfW-stub)*.5f;
        float v0 = (radius+halfT-headLen)*.5f;
        float pivX = cx+inFace.x*u0+outFace.x*v0;
        float pivY = cy+inFace.z*u0+outFace.z*v0;
        double startAngle = Math.atan2(-outFace.z, -outFace.x);
        int cross = outFace.x*inFace.z-outFace.z*inFace.x;
        double dirSign = cross>0?1.0:-1.0;
        double endAngle = startAngle+dirSign*(Math.PI/2.0);

        r.setColor(color);
        float sx = pivX-outFace.x*radius;
        float sy = pivY-outFace.z*radius;
        float inDx = -inFace.x, inDy = -inFace.z;
        drawSegmentQuad(r, sx-inDx*stub, sy-inDy*stub, sx, sy, inDx, inDy, halfT);
        drawArcStrip(r, pivX, pivY, radius, halfT, startAngle, endAngle, 8);

        float bx = pivX-inFace.x*radius;
        float by = pivY-inFace.z*radius;
        float ox = outFace.x, oy = outFace.z;
        float px = -oy, py = ox;
        r.fillTri(bx-px*headHalfW, by-py*headHalfW,
                bx+px*headHalfW, by+py*headHalfW,
                bx+ox*headLen, by+oy*headLen);
    }
    private static void drawSegmentQuad(PlanneratorRenderer r, float x0, float y0, float x1, float y1, float dx, float dy, float halfT){
        float px = -dy*halfT, py = dx*halfT;
        r.fillQuad(x0+px, y0+py, x1+px, y1+py, x0-px, y0-py, x1-px, y1-py);
    }
    private static void drawArcStrip(PlanneratorRenderer r, float cx, float cy, float radius, float halfT, double startAngle, double endAngle, int segments){
        float rIn = radius-halfT, rOut = radius+halfT;
        for(int i = 0; i<segments; i++){
            double a0 = startAngle+(endAngle-startAngle)*(i/(double)segments);
            double a1 = startAngle+(endAngle-startAngle)*((i+1)/(double)segments);
            float c0 = (float)Math.cos(a0), s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1), s1 = (float)Math.sin(a1);
            r.fillQuad(cx+c0*rOut, cy+s0*rOut,
                    cx+c1*rOut, cy+s1*rOut,
                    cx+c0*rIn, cy+s0*rIn,
                    cx+c1*rIn, cy+s1*rIn);
        }
    }
    private static void drawDoubleChevron(PlanneratorRenderer r, float cx, float cy, float size, boolean up, Color color){
        float sign = up?-1f:1f;
        r.setColor(color);
        for(int i = -1; i<=1; i += 2){
            float yy = cy+i*size*.22f;
            r.fillTri(cx-size*.36f, yy-sign*size*.14f, cx+size*.36f, yy-sign*size*.14f, cx, yy+sign*size*.18f);
        }
    }
    private static void drawArrow(PlanneratorRenderer r, float cx, float cy, float dx, float dy, float size, Color color){
        float t = size*.12f, head = size*.34f;
        float tail = -size*.48f, neck = size*.05f, tip = size*.50f;
        r.setColor(color);
        r.fillQuad(cx+dx*tail-dy*t, cy+dy*tail+dx*t,
                cx+dx*neck-dy*t, cy+dy*neck+dx*t,
                cx+dx*tail+dy*t, cy+dy*tail-dx*t,
                cx+dx*neck+dy*t, cy+dy*neck-dx*t);
        r.fillTri(cx+dx*neck-dy*head, cy+dy*neck+dx*head, cx+dx*neck+dy*head, cy+dy*neck-dx*head, cx+dx*tip, cy+dy*tip);
    }
    private Image fluidTexture(OverhaulCondenser condenser, NCPFElementStack stack){
        TextureModule module = stack.getModule(TextureModule::new);
        if(module!=null&&module.texture!=null)return module.texture;
        String name = stack.definition.getName();
        if(fluidTextures.containsKey(name))return fluidTextures.get(name);
        Image texture = null;
        for(var config : condenser.getConfiguration().configurations.values()){
            for(var elements : config.getAllElements()){
                for(var e : elements){
                    if(e.definition.matches(stack.definition)&&e.getDisplayTexture()!=null){
                        texture = e.getDisplayTexture();
                    }
                }
            }
        }
        if(texture==null){
            String path = switch(name){
                case "water", "preheated_water", "exhaust_steam", "steam", "condensate_water" -> name;
                case "high_pressure_steam" -> "hps";
                case "low_pressure_steam" -> "lps";
                case "low_quality_steam" -> "lqs";
                default -> null;
            };
            if(path!=null)texture = TextureManager.getImage("fluids/"+path);
        }
        fluidTextures.put(name, texture);
        return texture;
    }
}
