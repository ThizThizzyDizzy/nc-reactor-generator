package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;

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
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.HeatExchangerRecipe;
import net.ncplanner.plannerator.planner.ncpf.module.TextureModule;
import org.joml.Vector3d;

/** Independent controls for fluid identity, flow, and tube usefulness. */
public class HeatExchangerOverlay extends EditorOverlay<Block>{
    public enum Kind{PORT_FLUIDS, TUBE_FLOW, SHELL_FLOW, ACTIVITY}
    public final Kind kind;
    private final Map<String, Image> fluidTextures = new HashMap<>();
    public HeatExchangerOverlay(Kind kind){
        super(switch(kind){
            case PORT_FLUIDS -> "Port Fluids";
            case TUBE_FLOW -> "Tube Flow";
            case SHELL_FLOW -> "Shell Flow";
            case ACTIVITY -> "Useful Tubes";
        }, switch(kind){
            case PORT_FLUIDS -> "Input fluid on inlets; linked output fluid on outlets";
            case TUBE_FLOW -> "Center arrows: tube flow. Orange = hot fluid cooling; blue = cold fluid heating. Up/down chevrons mark vertical flow.";
            case SHELL_FLOW -> "Paired edge arrows: shell flow around tubes. Orange = hot fluid cooling; blue = cold fluid heating. Up/down chevrons mark vertical flow.";
            case ACTIVITY -> "Tints useful tubes green";
        },kind==Kind.PORT_FLUIDS||kind==Kind.TUBE_FLOW||kind==Kind.SHELL_FLOW);
        this.kind = kind;
    }
    @Override
    public void refresh(Multiblock<Block> multiblock){
        fluidTextures.clear();
    }
    public static HeatExchangerRecipe portRecipe(OverhaulHeatExchanger hx, Block block){
        if(block.isInlet())return block.recipe;
        if(!block.isOutlet())return null;
        for(TubeNetwork net:hx.networks){
            if(net.outletPositions.contains(block.pos))return net.inletPositions.isEmpty()?null:net.recipe;
        }
        return block.shellInletOrOutlet&&hx.masterShellInlet!=null&&shellPortDirection(hx,block)!=null?hx.shellRecipe:null;
    }
    private static Direction shellPortDirection(OverhaulHeatExchanger hx,Block block){
        for(Direction d:Direction.values()){
            BlockPos p=block.pos.offset(d);
            if(!hx.isInInterior(p)||!hx.shellFlowMap.containsKey(p))continue;
            Block neighbor=hx.getBlock(p);
            if(neighbor==null||(!neighbor.isBaffle()&&(!neighbor.isTube()||!neighbor.isBaffle(d.getOpposite()))))return d;
        }
        return null;
    }
    private static TubeNetwork portNetwork(OverhaulHeatExchanger hx, Block block){
        for(TubeNetwork net:hx.networks){
            if(net.inletPositions.contains(block.pos)||net.outletPositions.contains(block.pos))return net;
        }
        return null;
    }
    @Override
    public void render(PlanneratorRenderer r,float x,float y,float w,float h,Block block,Multiblock<Block> multiblock){
        OverhaulHeatExchanger hx=(OverhaulHeatExchanger)multiblock;
        if(kind==Kind.PORT_FLUIDS){
            HeatExchangerRecipe recipe=portRecipe(hx,block);
            if(recipe==null)return;
            var fluids=block.isInlet()?recipe.getRecipeDefinition().inputs:recipe.getRecipeDefinition().outputs;
            if(fluids.isEmpty())return;
            NCPFElementStack fluid=fluids.iterator().next();
            Image texture=fluidTexture(hx,fluid);
            if(texture==null&&block.isInlet())texture=recipe.getDisplayTexture();
            if(texture!=null){
                r.setWhite();
                r.drawImage(texture,x+w*.2f,y+h*.2f,x+w*.8f,y+h*.8f);
            }else{
                // Custom fluids without artwork remain identifiable, without fabricated textures.
                r.setColor(new Color(20,22,26),.8f);
                r.fillRect(x+w*.08f,y+h*.3f,x+w*.92f,y+h*.7f);
                r.setWhite();
                r.drawCenteredText(x+w*.09f,y+h*.32f,x+w*.91f,y+h*.68f,fluid.definition.getName().replace('_',' '));
            }
            r.setWhite();
            return;
        }
        if(kind==Kind.ACTIVITY){
            if(!block.isTube()||!block.useful)return;
            r.setColor(new Color(70,235,130),.25f);
            r.fillRect(x,y,x+w,y+h);
            r.setWhite();
            return;
        }
        boolean shell=kind==Kind.SHELL_FLOW;
        Vector3d flow=null;
        HeatExchangerRecipe recipe=shell?hx.shellRecipe:(block.network==null?null:block.network.recipe);
        if(block.isTube())flow=shell?hx.shellFlowMap.get(block.pos):block.tubeFlow;
        else if(block.isInlet()||block.isOutlet()){
            TubeNetwork net=portNetwork(hx,block);
            if(shell==(net==null)){
                recipe=shell?hx.shellRecipe:net.recipe;
                for(Direction d:Direction.values()){
                    BlockPos p=block.pos.offset(d);
                    if(!hx.isInInterior(p))continue;
                    Block neighbor=hx.getBlock(p);
                    if(shell){
                        if(!hx.shellFlowMap.containsKey(p))continue;
                        if(neighbor!=null&&(neighbor.isBaffle()||(neighbor.isTube()&&neighbor.isBaffle(d.getOpposite()))))continue;
                    }else if(neighbor==null||!neighbor.isTube()||!neighbor.isOpen(d.getOpposite()))continue;
                    int sign=block.isInlet()?1:-1;
                    flow=new Vector3d(sign*d.x,sign*d.y,sign*d.z);
                    break;
                }
            }
        }
        if(flow!=null){
            boolean atTop=verticalAtTop(hx,block,block.pos,flow,shell);
            Direction[] shellTurn=block.isTube()?detectShellCorner(hx,block,block.pos):null;
            Direction[] tubeTurn=(!shell&&block.isTube())?detectTubeCorner(block):null;
            boolean atRight=verticalAtRight(hx,block,shell,atTop,shellTurn);
            drawFlow(r,x,y,w,h,flow,recipe,shell,block.isTube(),atTop,atRight,shell?shellTurn:tubeTurn);
        }
    }
    public void renderEmpty(PlanneratorRenderer r,float x,float y,float w,float h,BlockPos pos,OverhaulHeatExchanger hx){
        if(kind!=Kind.SHELL_FLOW)return;
        Vector3d flow=hx.shellFlowMap.get(pos);
        if(flow!=null){
            boolean atTop=verticalAtTop(hx,null,pos,flow,true);
            drawFlow(r,x,y,w,h,flow,hx.shellRecipe,true,false,atTop,true,null);
        }
    }
    private static Direction[] detectTubeCorner(Block block){
        Vector3d tv=block.tubeFlow;
        if(tv==null||Math.abs(tv.x)<=.05||Math.abs(tv.z)<=.05)return null;
        int sx=tv.x>0?1:-1,sz=tv.z>0?1:-1;
        Direction dirInX=sx>0?Direction.NX:Direction.PX;
        Direction dirOutX=sx>0?Direction.PX:Direction.NX;
        Direction dirInZ=sz>0?Direction.NZ:Direction.PZ;
        Direction dirOutZ=sz>0?Direction.PZ:Direction.NZ;
        boolean openA=block.isOpen(dirInX)&&block.isOpen(dirOutZ);
        boolean openB=block.isOpen(dirInZ)&&block.isOpen(dirOutX);
        if(openA&&!openB)return new Direction[]{dirInX,dirOutZ};
        if(openB&&!openA)return new Direction[]{dirInZ,dirOutX};
        return null;
    }
    private static Direction[] detectShellCorner(OverhaulHeatExchanger hx,Block block,BlockPos pos){
        Vector3d sv=hx.shellFlowMap.get(pos);
        if(sv==null||Math.abs(sv.x)<=.05||Math.abs(sv.z)<=.05)return null;
        int sx=sv.x>0?1:-1,sz=sv.z>0?1:-1;
        Direction dirInX=sx>0?Direction.NX:Direction.PX;
        Direction dirOutX=sx>0?Direction.PX:Direction.NX;
        Direction dirInZ=sz>0?Direction.NZ:Direction.PZ;
        Direction dirOutZ=sz>0?Direction.PZ:Direction.NZ;
        boolean openA=canShellConnectOrPort(hx,block,pos,dirInX,true)&&canShellConnectOrPort(hx,block,pos,dirOutZ,false);
        boolean openB=canShellConnectOrPort(hx,block,pos,dirInZ,true)&&canShellConnectOrPort(hx,block,pos,dirOutX,false);
        if(openA&&!openB)return new Direction[]{dirInX,dirOutZ};
        if(openB&&!openA)return new Direction[]{dirInZ,dirOutX};
        return null;
    }
    private static boolean canShellConnectOrPort(OverhaulHeatExchanger hx,Block block,BlockPos pos,Direction dir,boolean incoming){
        if(block!=null&&block.isTube()&&block.isBaffle(dir))return false;
        BlockPos neighborPos=pos.offset(dir);
        if(hx.shellFlowMap.containsKey(neighborPos)){
            Block neighbor=hx.getBlock(neighborPos);
            return neighbor==null||(!neighbor.isBaffle()&&(!neighbor.isTube()||!neighbor.isBaffle(dir.getOpposite())));
        }
        if(!hx.contains(neighborPos))return false;
        Block neighbor=hx.getBlock(neighborPos);
        return neighbor!=null&&neighbor.shellInletOrOutlet&&(incoming?neighbor.isInlet():neighbor.isOutlet());
    }
    private static boolean verticalAtRight(OverhaulHeatExchanger hx,Block block,boolean shell,boolean atTop,Direction[] shellTurn){
        if(shell)return true;
        if(block!=null&&block.isTube()){
            if(shellTurn!=null){
                int outerX=-(shellTurn[0].x+shellTurn[1].x);
                return outerX<0;
            }
            Vector3d sv=hx.shellFlowMap.get(block.pos);
            if(sv!=null&&Math.abs(sv.x)>.05&&Math.abs(sv.z)>.05){
                // Avoid the diagonal corner occupied by the paired shell flow arrow.
                return atTop?(sv.x*sv.z<0):(sv.x*sv.z>0);
            }
        }
        return false;
    }
    private static boolean verticalAtTop(OverhaulHeatExchanger hx,Block block,BlockPos pos,Vector3d v,boolean shell){
        if(!shell){
            if(block!=null&&block.isTube()){
                boolean openUp=block.isOpen(Direction.PY);
                boolean openDown=block.isOpen(Direction.NY);
                if(openDown&&!openUp)return false;
                if(openUp&&!openDown)return true;
            }
            return v.y>0;
        }
        boolean canUp=canShellConnect(hx,block,pos,Direction.PY);
        boolean canDown=canShellConnect(hx,block,pos,Direction.NY);
        if(canDown&&!canUp)return false;
        if(canUp&&!canDown)return true;
        return v.y>0;
    }
    private static boolean canShellConnect(OverhaulHeatExchanger hx,Block block,BlockPos pos,Direction dir){
        if(block!=null&&block.isTube()&&block.isBaffle(dir))return false;
        BlockPos neighborPos=pos.offset(dir);
        if(!hx.shellFlowMap.containsKey(neighborPos))return false;
        Block neighbor=hx.getBlock(neighborPos);
        return neighbor==null||(!neighbor.isBaffle()&&(!neighbor.isTube()||!neighbor.isBaffle(dir.getOpposite())));
    }
    private static void drawFlow(PlanneratorRenderer r,float x,float y,float w,float h,Vector3d v,HeatExchangerRecipe recipe,boolean shell,boolean onTube,boolean atTop,boolean atRight,Direction[] turn){
        r.unbindTexture();
        Color c=recipe==null?new Color(210,215,225):recipe.stats.isHeating()?new Color(85,190,255):new Color(255,150,75);
        float cx=x+w*.5f,cy=y+h*.5f;
        float minDim=Math.min(w,h);
        double len=Math.hypot(v.x,v.z);
        if(len>.05){
            float ux=(float)(v.x/len),uy=(float)(v.z/len);
            if(shell&&onTube&&turn!=null){
                drawCurvedShellArrow(r,cx,cy,minDim,turn[0],turn[1],c);
            }else if(!shell&&onTube&&turn!=null){
                drawCurvedTubeArrow(r,cx,cy,minDim,turn[0],turn[1],c);
            }else if(shell&&onTube){
                float px=-uy,py=ux;
                float off=.35f;
                float arrowSize=minDim*.24f;
                drawArrow(r,cx+px*w*off,cy+py*h*off,ux,uy,arrowSize,c);
                drawArrow(r,cx-px*w*off,cy-py*h*off,ux,uy,arrowSize,c);
            }else{
                float arrowSize=minDim*(shell?.32f:.38f);
                drawArrow(r,cx,cy,ux,uy,arrowSize,c);
            }
        }
        if(Math.abs(v.y)>.05){
            boolean up=v.y>0;
            if(len<=.05){
                if(shell&&onTube){
                    float chevSize=minDim*.22f;
                    drawDoubleChevron(r,x+w*.17f,cy,chevSize,up,c);
                    drawDoubleChevron(r,x+w*.83f,cy,chevSize,up,c);
                }else{
                    drawDoubleChevron(r,cx,cy,minDim*(shell?.32f:.36f),up,c);
                }
            }else{
                float vx=atRight?x+w*.80f:x+w*.20f;
                float vy=atTop?y+h*.20f:y+h*.80f;
                float chevSize=minDim*(shell?.20f:.24f);
                drawDoubleChevron(r,vx,vy,chevSize,up,c);
            }
        }
        r.setWhite();
    }
    private static void drawCurvedShellArrow(PlanneratorRenderer r,float cx,float cy,float minDim,Direction inFace,Direction outFace,Color color){
        // Compact 90-degree outer bend hugging the outer corner: enters parallel to -inFace, exits parallel to outFace.
        float outerX=-(inFace.x+outFace.x);
        float outerZ=-(inFace.z+outFace.z);
        double midAngle=Math.atan2(outerZ,outerX);
        int cross=inFace.x*outFace.z-inFace.z*outFace.x;
        double dirSign=cross>0?-1.0:1.0;
        double halfSweep=Math.PI/4.0;
        double startAngle=midAngle-dirSign*halfSweep;
        double endAngle=midAngle+dirSign*halfSweep;

        float shift=minDim*.15f;
        float arcCx=cx+outerX*shift;
        float arcCy=cy+outerZ*shift;
        float radius=minDim*.23f;
        float halfT=minDim*.028f;
        float headHalfW=minDim*.076f,headLen=minDim*.100f;

        r.setColor(color);
        // Smooth 90-degree arc
        drawArcStrip(r,arcCx,arcCy,radius,halfT,startAngle,endAngle,10);

        // Arrowhead aligned strictly with outgoing cardinal direction (outFace)
        float bx=arcCx+(float)Math.cos(endAngle)*radius;
        float by=arcCy+(float)Math.sin(endAngle)*radius;
        float ox=outFace.x,oy=outFace.z;
        float px=-oy,py=ox;
        r.fillTri(bx-px*headHalfW,by-py*headHalfW,
                bx+px*headHalfW,by+py*headHalfW,
                bx+ox*headLen,by+oy*headLen);
    }
    private static void drawCurvedTubeArrow(PlanneratorRenderer r,float cx,float cy,float minDim,Direction inFace,Direction outFace,Color color){
        // Centered 90-degree bend: bounding box of (stub + arc + arrowhead) is centered on (cx, cy).
        float radius=minDim*.14f;
        float halfT=minDim*.042f;
        float stub=minDim*.04f;
        float headHalfW=minDim*.115f,headLen=minDim*.135f;

        float u0=(radius+headHalfW-stub)*.5f;
        float v0=(radius+halfT-headLen)*.5f;
        float pivX=cx+inFace.x*u0+outFace.x*v0;
        float pivY=cy+inFace.z*u0+outFace.z*v0;
        double startAngle=Math.atan2(-outFace.z,-outFace.x);
        int cross=outFace.x*inFace.z-outFace.z*inFace.x;
        double dirSign=cross>0?1.0:-1.0;
        double endAngle=startAngle+dirSign*(Math.PI/2.0);

        r.setColor(color);
        // Short straight lead-in stub along incoming direction (-inFace)
        float sx=pivX-outFace.x*radius;
        float sy=pivY-outFace.z*radius;
        float inDx=-inFace.x,inDy=-inFace.z;
        drawSegmentQuad(r,sx-inDx*stub,sy-inDy*stub,sx,sy,inDx,inDy,halfT);

        // Smooth 90-degree arc
        drawArcStrip(r,pivX,pivY,radius,halfT,startAngle,endAngle,8);

        // Arrowhead aligned strictly with outgoing direction (outFace)
        float bx=pivX-inFace.x*radius;
        float by=pivY-inFace.z*radius;
        float ox=outFace.x,oy=outFace.z;
        float px=-oy,py=ox;
        r.fillTri(bx-px*headHalfW,by-py*headHalfW,
                bx+px*headHalfW,by+py*headHalfW,
                bx+ox*headLen,by+oy*headLen);
    }
    private static void drawSegmentQuad(PlanneratorRenderer r,float x0,float y0,float x1,float y1,float dx,float dy,float halfT){
        float px=-dy*halfT,py=dx*halfT;
        // Z-order (p1, p2, p3, p4) with shared diagonal p2-p3.
        r.fillQuad(x0+px,y0+py,x1+px,y1+py,x0-px,y0-py,x1-px,y1-py);
    }
    private static void drawArcStrip(PlanneratorRenderer r,float cx,float cy,float radius,float halfT,double startAngle,double endAngle,int segments){
        float rIn=radius-halfT,rOut=radius+halfT;
        for(int i=0;i<segments;i++){
            double a0=startAngle+(endAngle-startAngle)*(i/(double)segments);
            double a1=startAngle+(endAngle-startAngle)*((i+1)/(double)segments);
            float c0=(float)Math.cos(a0),s0=(float)Math.sin(a0);
            float c1=(float)Math.cos(a1),s1=(float)Math.sin(a1);
            r.fillQuad(cx+c0*rOut,cy+s0*rOut,
                    cx+c1*rOut,cy+s1*rOut,
                    cx+c0*rIn,cy+s0*rIn,
                    cx+c1*rIn,cy+s1*rIn);
        }
    }
    private static void drawDoubleChevron(PlanneratorRenderer r,float cx,float cy,float size,boolean up,Color color){
        float sign=up?-1f:1f;
        r.setColor(color);
        for(int i=-1;i<=1;i+=2){
            float yy=cy+i*size*.22f;
            r.fillTri(cx-size*.36f,yy-sign*size*.14f,cx+size*.36f,yy-sign*size*.14f,cx,yy+sign*size*.18f);
        }
    }
    private static void drawArrow(PlanneratorRenderer r,float cx,float cy,float dx,float dy,float size,Color color){
        float t=size*.12f,head=size*.34f;
        float tail=-size*.48f,neck=size*.05f,tip=size*.50f;
        r.setColor(color);
        // DizzyEngine Renderer.drawQuad expects Z-order (p1=TL, p2=BL, p3=TR, p4=BR) with shared diagonal p2-p3.
        r.fillQuad(cx+dx*tail-dy*t,cy+dy*tail+dx*t,
                cx+dx*neck-dy*t,cy+dy*neck+dx*t,
                cx+dx*tail+dy*t,cy+dy*tail-dx*t,
                cx+dx*neck+dy*t,cy+dy*neck-dx*t);
        r.fillTri(cx+dx*neck-dy*head,cy+dy*neck+dx*head,cx+dx*neck+dy*head,cy+dy*neck-dx*head,cx+dx*tip,cy+dy*tip);
    }
    private Image fluidTexture(OverhaulHeatExchanger hx,NCPFElementStack stack){
        TextureModule module=stack.getModule(TextureModule::new);
        if(module!=null&&module.texture!=null)return module.texture;
        String name=stack.definition.getName();
        if(fluidTextures.containsKey(name))return fluidTextures.get(name);
        Image texture=null;
        for(var config:hx.getConfiguration().configurations.values()){
            for(var elements:config.getAllElements())for(var e:elements){
                if(e.definition.matches(stack.definition)&&e.getDisplayTexture()!=null)texture=e.getDisplayTexture();
            }
        }
        if(texture==null){
            String path=switch(name){
                case "water","preheated_water","exhaust_steam","steam" -> name;
                case "high_pressure_steam" -> "hps";
                case "low_pressure_steam" -> "lps";
                case "low_quality_steam" -> "lqs";
                default -> null;
            };
            if(path!=null)texture=TextureManager.getImage("fluids/"+path);
            else{
                String base=name.replaceFirst("_(hot|exhaust)$","");
                // Same NC gas template and NCFluids colors used by the electrolyzer recipe icons.
                Integer color=GAS_COLORS.get(base);
                if(color!=null)texture=TextureManager.generateTexture(TextureManager.GAS,new Color(color));
            }
        }
        fluidTextures.put(name,texture);
        return texture;
    }
    private static final Map<String,Integer> GAS_COLORS=Map.ofEntries(
        Map.entry("oxygen",0x7E8CC8),Map.entry("hydrogen",0xB37AC4),Map.entry("helium",0xC57B81),
        Map.entry("nitrogen",0x7CC37B),Map.entry("fluorine",0xD3C75D),
        Map.entry("carbon_dioxide",0x5C635A),Map.entry("carbon_monoxide",0x4C5649),Map.entry("ethene",0xFFE4A3),
        Map.entry("ethyne",0xFFE442),Map.entry("fluoromethane",0x424C05),Map.entry("ammonia",0x7AC3A0),
        Map.entry("diborane",0xCC6E8C),Map.entry("sulfur_dioxide",0xC3BC7A),Map.entry("sulfur_trioxide",0xD3AE5D));
}
