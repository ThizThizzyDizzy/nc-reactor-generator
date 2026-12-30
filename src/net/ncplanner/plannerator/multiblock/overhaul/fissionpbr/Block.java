package net.ncplanner.plannerator.multiblock.overhaul.fissionpbr;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.configuration.IBlockRecipe;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.MathUtil;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.CoolerRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.Fuel;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.IrradiatorRecipe;
public class Block extends AbstractBlock{
    public BlockElement template;
    public Fuel fuel;
    public IrradiatorRecipe irradiatorRecipe;
    public CoolerRecipe coolerRecipe;
    public boolean hasPropogated = false;
    public int neutronFlux;
    public int heatMult;
    public float lineEfficiencySum;
    public int lineEfficiencyCount;
    public float positionalEfficiency;
    public float sourceEfficiency = 1f;
    public boolean moderatorValid = false;
    public boolean moderatorActive = false;
    public boolean coolerValid = false;
    public boolean reflectorActive;
    public boolean shieldActive;
    public float efficiency;
    public OverhaulPBR.Cluster cluster;
    public OverhaulPBR.ChamberGroup chamberGroup;
    public Block source;
    public boolean casingValid;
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
        ((Block)other).fuel = fuel;
        ((Block)other).irradiatorRecipe = irradiatorRecipe;
        ((Block)other).coolerRecipe = coolerRecipe;
    }
    @Override
    public void clearData(){
        hasPropogated = false;
        efficiency = positionalEfficiency = lineEfficiencySum = 0;
        neutronFlux = heatMult = lineEfficiencyCount = 0;
        sourceEfficiency = 1f;
        moderatorValid = moderatorActive = coolerValid = reflectorActive = shieldActive = casingValid = false;
        cluster = null;
        source = null;
    }
    @Override
    public String getTooltip(Multiblock multiblock){
        String tip = getName();
        if(fuel!=null){
            tip+="\n"+fuel.getDisplayName();
        }
        if(irradiatorRecipe!=null){
            tip+="\n"+irradiatorRecipe.getDisplayName();
        }
        if(coolerRecipe!=null){
            tip+="\n"+coolerRecipe.getDisplayName();
        }
        if(isController())tip+="\nController "+(casingValid?"Valid":"Invalid");
        if(isCasing())tip+="\nCasing "+(casingValid?"Valid":"Invalid");
        if(isFuelChamber()){
            OverhaulPBR.ChamberGroup group = chamberGroup;
            if(fuel==null)tip+="\nNo Fuel";
            if(group==null){
                tip+="\nFuel Chamber "+(isFuelChamberActive()?"Active":"Inactive");
            }else{
                tip+="\nChamber Bunch "+(isFuelChamberActive()?"Active":"Inactive")+" ("+group.size()+" Chamber"+(group.size()==1?"":"s")+")";
                if(isFuelChamberActive()){
                    tip+="\nFlux Lines: "+heatMult+" (Bunch: "+group.getTotalHeatMult()+")\n"
                            + "Open Faces: "+group.getOpenFaces()+"\n"
                            + "Bunching Factor: "+group.getBunchingFactor()+"\n"
                            + "Surface Factor: "+group.getSurfaceFactor()+"\n"
                            + "Heat Multiplier: "+MathUtil.percent(heatMult*group.getBunchingFactor(), 0)+"\n"
                            + "Heat Produced: "+(heatMult*group.getBunchingFactor()*fuel.stats.heat)+" H/t\n"
                            + "Efficiency: "+MathUtil.percent(efficiency, 0)+"\n"
                            + "Moderator Factor: "+MathUtil.percent(positionalEfficiency, 0)+"\n"
                            + "Total Neutron Flux: "+group.neutronFlux+"\n"
                            + "Criticality Factor: "+group.criticality;
                }else{
                    tip+="\nTotal Neutron Flux: "+group.neutronFlux+"\n"
                            + "Criticality Factor: "+group.criticality;
                }
            }
            if(fuel!=null){
                tip+="\nIntrinsic Flux: "+fuel.stats.intrinsicFlux;
            }
            if(isPrimed()){
                tip+="\nPrimed"
                        + "\nNeutron source: "+(source==null?"Self":source.template.getDisplayName());
            }
            if(group!=null){
                if(group.isPrimed()){
                    tip+="\nChamber Bunch Primed";
                }
                tip+="\nNeutron Sources: "+group.getSources()+"/"+group.getRequiredSources();
            }
        }
        if(isModerator()){
            tip+="\nModerator "+(moderatorActive?"Active":(moderatorValid?"Valid":"Invalid"));
            tip+="\nFlux Factor: "+template.moderator.flux
               + "\nEfficiency Factor: "+template.moderator.efficiency;
        }
        if(isReflector()){
            tip+="\nReflector "+(reflectorActive?"Active":"Inactive");
            tip+="\nReflectivity: "+template.reflector.reflectivity
               + "\nEfficiency multiplier: "+template.reflector.efficiency;
        }
        if(isShield()){
            tip+="\nShield "+(shieldActive?"Valid":"Invalid");
            tip+="\nTotal flux: "+neutronFlux
               + "\nHeat per flux: "+template.neutronShield.heatPerFlux
               + "\nTotal heat: "+(int)Math.floor(neutronFlux*template.neutronShield.heatPerFlux)+" H/t"
               + "\nEfficiency factor: "+template.neutronShield.efficiency;
        }
        if(isIrradiator()){
            if(irradiatorRecipe==null)tip+="\nNo Recipe";
            tip+="\nIrradiator flux: "+neutronFlux;
            if(irradiatorRecipe!=null){
                tip+="\nEfficiency bonus: "+MathUtil.percent(irradiatorRecipe.stats.efficiency, 0)
                        + "\nHeat per flux: "+irradiatorRecipe.stats.heat
                        + "\nTotal heat: "+(int)Math.floor(irradiatorRecipe.stats.heat*neutronFlux)+" H/t";
            }
        }
        if(isCooler()){
            if(coolerRecipe==null)tip+="\nNo Recipe";
            else tip+="\nCooler "+(coolerValid?"Valid":"Invalid")+"\nCooling: "+coolerRecipe.stats.cooling+" H/t";
        }
        OverhaulPBR.Cluster cluster = this.cluster;
        if(cluster!=null){
            if(!cluster.isCreated()){
                tip+="\nInvalid cluster!";
            }
            if(!cluster.isConnectedToWall){
                tip+="\nCluster is not connected to the casing!";
            }
            if(cluster.netHeat>0){
                tip+="\nCluster is heat-positive!";
            }
            if(cluster.coolingPenaltyMult<1){
                tip+="\nCluster is penalized for overcooling!";
            }
        }
        return tip;
    }
    public boolean isPrimed(){
        if(!isFuelChamber())return false;
        if(fuel!=null&&fuel.stats.selfPriming)return true;
        return source!=null;
    }
    @Override
    public boolean isCore(){
        return isModerator()||isFuelChamber()||isShield()||isIrradiator()||isReflector();
    }
    @Override
    public boolean isActive(){
        return isConductor()||isModeratorActive()||isFuelChamberActive()||isCoolerActive()||isIrradiatorActive()||reflectorActive||isShieldActive()||casingValid;
    }
    @Override
    public boolean isValid(){
        return isConductor()||isActive()||moderatorValid;
    }
    public boolean isModeratorActive(){
        return isModerator()&&moderatorActive;
    }
    public boolean isFuelChamberActive(){
        if(fuel==null)return false;
        return isFuelChamber()&&(chamberGroup!=null&&chamberGroup.isActive());
    }
    public boolean isFuelChamber(){
        return template.fuelChamber!=null;
    }
    public boolean isModerator(){
        return template.moderator!=null;
    }
    public boolean isReflector(){
        return template.reflector!=null;
    }
    public boolean isIrradiator(){
        return template.irradiator!=null;
    }
    public boolean isIrradiatorActive(){
        if(irradiatorRecipe==null)return false;
        return isIrradiator()&&neutronFlux>0;
    }
    public boolean isShield(){
        return template.neutronShield!=null;
    }
    public boolean isShieldActive(){
        return isShield()&&shieldActive&&moderatorValid;
    }
    public boolean isCooler(){
        return template.cooler!=null;
    }
    public boolean isCoolerActive(){
        if(coolerRecipe==null)return false;
        return isCooler()&&coolerValid;
    }
    public boolean isConductor(){
        return template.conductor!=null;
    }
    public boolean isNeutronSource(){
        return template.neutronSource!=null;
    }
    public boolean isFunctional(){
        if(canCluster()&&(cluster==null||!cluster.isCreated()))return false;
        return (isFuelChamber()||isModerator()||isReflector()||isIrradiator()||isCooler()||isShield())&&(isActive()||moderatorValid);
    }
    public boolean canCluster(){
        return isConductor()||(isActive()&&(isFuelChamber()||isIrradiator()||isCooler()||isShield()));
    }
    @Override
    public void renderOverlay(PlanneratorRenderer renderer, float x, float y, float z, float width, float height, float depth, Multiblock multiblock, Function<Direction, Boolean> faceRenderFunc){
        if(!isValid()){
            drawOutline(renderer, x, y, z, width, height, depth, Core.theme.getBlockColorOutlineInvalid(), faceRenderFunc);
        }
        if(isModeratorActive()){
            drawOutline(renderer, x, y, z, width, height, depth, Core.theme.getBlockColorOutlineActive(), faceRenderFunc);
        }
        if(template.fuelChamber!=null&&fuel!=null){
            boolean self = fuel.stats.selfPriming;
            if(source!=null||self){
                drawCircle(renderer, x, y, z, width, height, depth, Core.theme.getBlockColorSourceCircle(source==null?1:source.template.neutronSource.efficiency, self), faceRenderFunc);
            }
        }
        OverhaulPBR.Cluster cluster = this.cluster;
        if(cluster!=null){
            float border = width/16;
            Color primaryColor = null;
            if(cluster.netHeat>0){
                primaryColor = Core.theme.getClusterOverheatingColor();
            }
            if(cluster.coolingPenaltyMult<1){
                primaryColor = Core.theme.getClusterOvercoolingColor();
            }
            if(primaryColor!=null){
                renderer.setColor(primaryColor);
                renderer.drawPrimaryCubeOutline(x-border, y-border, z-border, x+width+border, y+height+border, z+depth+border, border, border*3, (t) -> {
                    boolean d1 = cluster.contains(new BlockPos(this.pos.x+t[0].x, this.pos.y+t[0].y, this.pos.z+t[0].z));
                    boolean d2 = cluster.contains(new BlockPos(this.pos.x+t[1].x, this.pos.y+t[1].y, this.pos.z+t[1].z));
                    boolean d3 = cluster.contains(new BlockPos(this.pos.x+t[0].x+t[1].x, this.pos.y+t[0].y+t[1].y, this.pos.z+t[0].z+t[1].z));
                    if(d1&&d2&&!d3)return true;//both sides, but not the corner
                    if(!d1&&!d2)return true;//neither side
                    return false;
                });
            }
            Color secondaryColor = null;
            if(!cluster.isConnectedToWall){
                secondaryColor = Core.theme.getClusterDisconnectedColor();
            }
            if(!cluster.isCreated()){
                secondaryColor = Core.theme.getClusterInvalidColor();
            }
            if(secondaryColor!=null){
                renderer.setColor(secondaryColor);
                renderer.drawSecondaryCubeOutline(x-border, y-border, z-border, x+width+border, y+height+border, z+depth+border, border, border*3, (t) -> {
                    boolean d1 = cluster.contains(new BlockPos(this.pos.x+t[0].x, this.pos.y+t[0].y, this.pos.z+t[0].z));
                    boolean d2 = cluster.contains(new BlockPos(this.pos.x+t[1].x, this.pos.y+t[1].y, this.pos.z+t[1].z));
                    boolean d3 = cluster.contains(new BlockPos(this.pos.x+t[0].x+t[1].x, this.pos.y+t[0].y+t[1].y, this.pos.z+t[0].z+t[1].z));
                    if(d1&&d2&&!d3)return true;//both sides, but not the corner
                    if(!d1&&!d2)return true;//neither side
                    return false;
                });
            }
        }
    }
    @Override
    public boolean canRequire(AbstractBlock oth){
        if(template.cooler!=null)return requires(oth, null);
        Block other = (Block)oth;
        if(template.fuelChamber!=null||template.reflector!=null||template.irradiator!=null||template.moderator!=null)return other.template.moderator!=null;
        if(template.conductor!=null)return other.canCluster();
        return false;
    }
    @Override
    public boolean canGroup(){
        if(template.moderator!=null)return false;
        return template.cooler!=null;
    }
    @Override
    public boolean canBeQuickReplaced(){
        return template.cooler!=null;
    }
    @Override
    public Block copy(){
        Block copy = new Block(getConfiguration(), pos, template);
        copy.fuel = fuel;
        copy.irradiatorRecipe = irradiatorRecipe;
        copy.coolerRecipe = coolerRecipe;
        copy.source = source;
        copy.sourceEfficiency = sourceEfficiency;
        copy.hasPropogated = hasPropogated;
        copy.neutronFlux = neutronFlux;
        copy.heatMult = heatMult;
        copy.lineEfficiencySum = lineEfficiencySum;
        copy.lineEfficiencyCount = lineEfficiencyCount;
        copy.positionalEfficiency = positionalEfficiency;
        copy.moderatorValid = moderatorValid;
        copy.moderatorActive = moderatorActive;
        copy.coolerValid = coolerValid;
        copy.reflectorActive = reflectorActive;
        copy.shieldActive = shieldActive;
        copy.efficiency = efficiency;
        copy.cluster = cluster;
        return copy;
    }
    public boolean isCasing(){
        return template.casing!=null||template.port!=null||template.coolantVent!=null;
    }
    public boolean isController(){
        return template.controller!=null;
    }
    /**
     * Adds a neutron source to this block
     * @param pbr the parent PBR
     * @param source the source to add
     * @return If no block was replaced, the new source. Otherwise, the replaced block.
     */
    public Block addNeutronSource(OverhaulPBR pbr, BlockElement source){
        HashMap<BlockPos, Integer> possible = new HashMap<>();
        for(Direction d : Direction.values()){
            int i = 0;
            while(true){
                i++;
                if(!pbr.contains(pos.offset(d, i))){
                    possible.put(pos.offset(d, i-1), i);
                    break;
                }
                Block b = pbr.getBlock(pos.offset(d, i));
                if(b==null)continue;//air
                if(b.isFuelChamber()||b.isIrradiator()||b.isReflector())break;
            }
        }
        ArrayList<BlockPos> keys = new ArrayList<>(possible.keySet());
        Collections.sort(keys, (o1, o2) -> {
            return possible.get(o1)-possible.get(o2);
        });
        for(BlockPos key : keys){
            Block was = pbr.getBlock(key);
            if(tryAddNeutronSource(pbr, source, key))return was==null?pbr.getBlock(key):was;
        }
        return null;
    }
    private boolean tryAddNeutronSource(OverhaulPBR pbr, BlockElement source, BlockPos pos){
        Block b = pbr.getBlock(pos);
        if(b!=null&&(b.isController()||b.template.port!=null||b.template.coolantVent!=null||b.template.neutronSource!=null))return false;
        pbr.setBlock(pos, new Block(pbr.getConfiguration(), pos, source));
        return true;
    }
    @Override
    public NCPFElement getTemplate(){
        return template;
    }
    @Override
    public boolean hasRecipes(){
        if(template.parent!=null)return template.parent.fuelChamber!=null||template.parent.irradiator!=null||template.parent.cooler!=null;
        return template.fuelChamber!=null||template.irradiator!=null||template.cooler!=null;
    }
    @Override
    public boolean hasDirectRecipes(){
        return hasRecipes()&&template.parent==null;
    }
    @Override
    public List<? extends IBlockRecipe> getRecipes(){
        if(template.parent!=null){
            if(template.parent.fuelChamber!=null)return template.parent.fuels;
            if(template.parent.irradiator!=null)return template.parent.irradiatorRecipes;
            if(template.parent.cooler!=null)return template.parent.coolerRecipes;
            return null;
        }
        if(template.fuelChamber!=null)return template.fuels;
        if(template.irradiator!=null)return template.irradiatorRecipes;
        if(template.cooler!=null)return template.coolerRecipes;
        return null;
    }
    @Override
    public NCPFElement getRecipe(){
        if(template.parent!=null){
            if(template.parent.fuelChamber!=null)return fuel;
            if(template.parent.irradiator!=null)return irradiatorRecipe;
            if(template.parent.cooler!=null)return coolerRecipe;
            return null;
        }
        if(template.fuelChamber!=null)return fuel;
        if(template.irradiator!=null)return irradiatorRecipe;
        if(template.cooler!=null)return coolerRecipe;
        return null;
    }
    @Override
    public void setRecipe(NCPFElement recipe){
        if(template.fuelChamber!=null||template.parent!=null&&template.parent.fuelChamber!=null)fuel = (Fuel)recipe;
        else if(template.irradiator!=null||template.parent!=null&&template.parent.irradiator!=null)irradiatorRecipe = (IrradiatorRecipe)recipe;
        else if(template.cooler!=null||template.parent!=null&&template.parent.cooler!=null)coolerRecipe = (CoolerRecipe)recipe;
        else throw new IllegalArgumentException("Tried to set block recipe to "+template.definition.toString()+", but it can't have recipes!");
    }
    @Override
    public boolean isToggled(){
        return template.unToggled!=null;
    }
    @Override
    public void setToggled(boolean toggled){
        if(toggled==isToggled())return;
        BlockElement newTemplate;
        if(toggled)newTemplate = template.toggled;
        else newTemplate = template.unToggled;
        if(newTemplate==null)throw new IllegalArgumentException("Tried to "+(toggled?"":"un")+"toggle non-toggleable block: "+template.definition.toString());
        template = newTemplate;
    }
}
