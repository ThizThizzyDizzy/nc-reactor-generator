package net.ncplanner.plannerator.planner.file.writer;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPOutputStream;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.BoundingBox;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.OverhaulMSR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.OverhaulSFR;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.ncpf.element.NCPFBlockElement;
import net.ncplanner.plannerator.ncpf.element.NCPFBlockTagElement;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyBlockElement;
import net.ncplanner.plannerator.ncpf.element.NCPFOredictElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.file.FileFormat;
import net.ncplanner.plannerator.planner.file.FormatWriter;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuMessageDialog;
import net.ncplanner.plannerator.planner.ncpf.Design;
import net.ncplanner.plannerator.planner.ncpf.Project;
import net.ncplanner.plannerator.planner.ncpf.design.MultiblockDesign;
import net.ncplanner.plannerator.planner.ncpf.module.GlobalElementsModule;
import net.ncplanner.plannerator.planner.ncpf.module.TagsModule;
public class SchematicWriter extends FormatWriter{
    private static final byte TAG_END = 0;
    private static final byte TAG_SHORT = 2;
    private static final byte TAG_BYTE_ARRAY = 7;
    private static final byte TAG_STRING = 8;
    private static final byte TAG_LIST = 9;
    private static final byte TAG_COMPOUND = 10;
    private static final int MAX_BLOCK_ID = 4095;
    private final HashMap<NCPFElementDefinition, NCPFElement> tagMap = new HashMap<>();
    @Override
    public FileFormat getFileFormat(){
        return FileFormat.SCHEMATIC;
    }
    @Override
    public boolean isMultiblockSupported(Multiblock multi){
        return true;
    }
    @Override
    public void openExportSettings(Project ncpf, Runnable onExport){
        tagMap.clear();
        ArrayList<Runnable> exportPrompts = new ArrayList<>();

        for(Design design : ncpf.designs){
            if(design instanceof MultiblockDesign){
                NCPFConfiguration config = ((MultiblockDesign)design).toMultiblock().getSpecificConfiguration();
                GlobalElementsModule gem = config.getModule(GlobalElementsModule::new);
                for(NCPFElementDefinition element : (Set<NCPFElementDefinition>)design.getElements()){
                    String tag = getTagOrOredict(element);
                    if(tag!=null){
                        ArrayList<NCPFElement> elements = findTaggedElements(gem, tag);
                        if(elements.isEmpty()){
                            throw new IllegalArgumentException("Could not find any matches for oredict or tag: "+tag);
                        }
                        if(elements.size()==1){
                            tagMap.put(element, elements.get(0));
                            continue;
                        }
                        String theTag = tag;
                        exportPrompts.add(() -> {
                            MenuMessageDialog dialog = new MenuMessageDialog(Core.gui, Core.gui.menu, "Choose element for tag or oredict:\n"+theTag);
                            for(NCPFElement elem : elements){
                                dialog.addButton(elem.getDisplayName(), () -> {
                                    tagMap.put(element, elem);
                                    exportPrompts.remove(0).run();
                                }, true);
                            }
                            dialog.addButton("Cancel", true);
                            dialog.open();
                        });
                    }
                }
            }
        }

        exportPrompts.add(() -> super.openExportSettings(ncpf, onExport));
        exportPrompts.remove(0).run();
    }
    @Override
    public void write(Project ncpf, OutputStream stream){
        if(ncpf.designs.isEmpty()){
            throw new UnsupportedOperationException("Cannot export NCPF configuration to Schematic!");
        }
        if(ncpf.designs.size()>1){
            throw new IllegalArgumentException("Multiple designs are not supported by Schematic!");
        }
        Design design = ncpf.designs.get(0);
        if(!(design instanceof MultiblockDesign)){
            throw new IllegalArgumentException("Cannot export non-multiblock design as a Schematic!");
        }
        Multiblock multi = ((MultiblockDesign)design).toMultiblock();
        NCPFConfiguration config = multi.getSpecificConfiguration();
        GlobalElementsModule gem = config!=null?config.getModule(GlobalElementsModule::new):null;
        BoundingBox bbox = multi.getBoundingBox();
        int width = bbox.getWidth();
        int height = bbox.getHeight();
        int length = bbox.getDepth();
        if(width<=0||height<=0||length<=0){
            throw new IllegalArgumentException("Schematic dimensions must be positive: "+width+"x"+height+"x"+length);
        }
        if(width>Short.MAX_VALUE||height>Short.MAX_VALUE||length>Short.MAX_VALUE){
            throw new IllegalArgumentException("Schematic dimensions exceed 1.12.2 limit ("+Short.MAX_VALUE+"): "+width+"x"+height+"x"+length);
        }
        long totalLong = (long)width*height*length;
        if(totalLong>Integer.MAX_VALUE){
            throw new IllegalArgumentException("Schematic volume exceeds maximum array size: "+totalLong);
        }
        int total = (int)totalLong;
        byte[] blocks = new byte[total];
        byte[] data = new byte[total];
        byte[] addBlocks = null;
        LinkedHashMap<String, Short> blockIds = new LinkedHashMap<>();
        blockIds.put("minecraft:air", (short)0);
        boolean hasRecipeWarned = false;

        for(int y = bbox.y1; y<=bbox.y2; y++){
            for(int z = bbox.z1; z<=bbox.z2; z++){
                for(int x = bbox.x1; x<=bbox.x2; x++){
                    BlockPos pos = new BlockPos(x, y, z);
                    if(!multi.contains(pos))continue;
                    AbstractBlock block = multi.getBlock(pos);
                    if(block==null)continue;
                    if(multi instanceof OverhaulSFR){
                        net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block)block;
                        if(b.getRecipe()!=null&&!hasRecipeWarned){
                            if(Core.gui!=null&&Core.gui.menu!=null){
                                Core.warning("Warning: Exported schematic will not filter recipes! Make sure to filter cells and irradiators if you have multiple recipes.", null);
                            }
                            hasRecipeWarned = true;
                        }
                    }
                    if(multi instanceof OverhaulMSR){
                        net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b = (net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block)block;
                        if(b.getRecipe()!=null&&!hasRecipeWarned){
                            if(Core.gui!=null&&Core.gui.menu!=null){
                                Core.warning("Warning: Exported schematic will not filter recipes! Make sure to filter vessels and irradiators if you have multiple recipes.", null);
                            }
                            hasRecipeWarned = true;
                        }
                    }

                    NCPFElementDefinition definition = resolveDefinition(block.getTemplate().definition, gem);
                    String name;
                    int metadata = 0;
                    if(definition instanceof NCPFLegacyBlockElement){
                        NCPFLegacyBlockElement elem = (NCPFLegacyBlockElement)definition;
                        name = elem.name;
                        if(elem.metadata!=null)metadata = elem.metadata;
                    }else if(definition instanceof NCPFBlockElement){
                        NCPFBlockElement elem = (NCPFBlockElement)definition;
                        name = elem.name;
                    }else{
                        throw new IllegalArgumentException("Cannot export element definition in Schematic: "+definition.type+" ("+definition.toString()+")");
                    }
                    if(name==null||name.isEmpty()){
                        throw new IllegalArgumentException("Cannot export block with empty name in Schematic: "+definition.toString());
                    }

                    Short idObj = blockIds.get(name);
                    short id;
                    if(idObj==null){
                        int nextId = blockIds.size();
                        if(nextId>MAX_BLOCK_ID){
                            throw new IllegalArgumentException("Too many unique block types for 1.12.2 Schematic format (max "+(MAX_BLOCK_ID+1)+")");
                        }
                        id = (short)nextId;
                        blockIds.put(name, id);
                    }else{
                        id = idObj;
                    }

                    int localX = x-bbox.x1;
                    int localY = y-bbox.y1;
                    int localZ = z-bbox.z1;
                    int index = (localY*length+localZ)*width+localX;
                    blocks[index] = (byte)(id&0xFF);
                    data[index] = (byte)(metadata&0x0F);
                    if(id>255){
                        if(addBlocks==null)addBlocks = new byte[(total+1)/2];
                        int highNibble = (id>>8)&0x0F;
                        if((index&1)==0){
                            addBlocks[index>>1] |= (byte)(highNibble<<4);
                        }else{
                            addBlocks[index>>1] |= (byte)highNibble;
                        }
                    }
                }
            }
        }

        try(GZIPOutputStream gzip = new GZIPOutputStream(stream);
            DataOutputStream out = new DataOutputStream(gzip)){
            writeTagHeader(out, TAG_COMPOUND, "Schematic");
            writeShortTag(out, "Width", (short)width);
            writeShortTag(out, "Height", (short)height);
            writeShortTag(out, "Length", (short)length);
            writeStringTag(out, "Materials", "Alpha");
            writeByteArrayTag(out, "Blocks", blocks);
            writeByteArrayTag(out, "Data", data);
            if(addBlocks!=null){
                writeByteArrayTag(out, "AddBlocks", addBlocks);
            }
            writeEmptyListTag(out, "Entities", TAG_COMPOUND);
            writeEmptyListTag(out, "TileEntities", TAG_COMPOUND);

            writeTagHeader(out, TAG_COMPOUND, "SchematicaMapping");
            for(Map.Entry<String, Short> entry : blockIds.entrySet()){
                writeShortTag(out, entry.getKey(), entry.getValue());
            }
            out.writeByte(TAG_END);

            writeTagHeader(out, TAG_COMPOUND, "BlockIDs");
            for(Map.Entry<String, Short> entry : blockIds.entrySet()){
                writeStringTag(out, String.valueOf(entry.getValue()), entry.getKey());
            }
            out.writeByte(TAG_END);

            out.writeByte(TAG_END);
        }catch(IOException ex){
            throw new RuntimeException(ex);
        }
    }
    private NCPFElementDefinition resolveDefinition(NCPFElementDefinition definition, GlobalElementsModule gem){
        if(tagMap.containsKey(definition))return tagMap.get(definition).definition;
        String tag = getTagOrOredict(definition);
        if(tag!=null){
            ArrayList<NCPFElement> elements = findTaggedElements(gem, tag);
            if(elements.isEmpty()){
                throw new IllegalArgumentException("Could not find any matches for oredict or tag: "+tag);
            }
            return elements.get(0).definition;
        }
        return definition;
    }
    private static String getTagOrOredict(NCPFElementDefinition element){
        if(element instanceof NCPFBlockTagElement){
            return ((NCPFBlockTagElement)element).name;
        }
        if(element instanceof NCPFOredictElement){
            return ((NCPFOredictElement)element).oredict;
        }
        return null;
    }
    private static ArrayList<NCPFElement> findTaggedElements(GlobalElementsModule gem, String tag){
        ArrayList<NCPFElement> elements = new ArrayList<>();
        if(gem!=null){
            for(NCPFElement elem : gem.elements){
                TagsModule tags = elem.getModule(TagsModule::new);
                if(tags!=null&&tags.tags.contains(tag))elements.add(elem);
            }
        }
        return elements;
    }
    private static void writeTagHeader(DataOutputStream out, byte tagType, String name) throws IOException{
        out.writeByte(tagType);
        writeUtf8String(out, name);
    }
    private static void writeShortTag(DataOutputStream out, String name, short value) throws IOException{
        writeTagHeader(out, TAG_SHORT, name);
        out.writeShort(value);
    }
    private static void writeStringTag(DataOutputStream out, String name, String value) throws IOException{
        writeTagHeader(out, TAG_STRING, name);
        writeUtf8String(out, value);
    }
    private static void writeByteArrayTag(DataOutputStream out, String name, byte[] bytes) throws IOException{
        writeTagHeader(out, TAG_BYTE_ARRAY, name);
        out.writeInt(bytes.length);
        out.write(bytes);
    }
    private static void writeEmptyListTag(DataOutputStream out, String name, byte elementType) throws IOException{
        writeTagHeader(out, TAG_LIST, name);
        out.writeByte(elementType);
        out.writeInt(0);
    }
    private static void writeUtf8String(DataOutputStream out, String s) throws IOException{
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65535){
            throw new IOException("NBT string exceeds maximum length (65535 bytes): "+bytes.length);
        }
        out.writeShort(bytes.length);
        out.write(bytes);
    }
}
