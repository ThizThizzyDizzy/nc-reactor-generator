package net.ncplanner.plannerator.ncpf.module;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.plannerator.ncpf.DefinedNCPFObject;
import net.ncplanner.plannerator.ncpf.io.NCPFList;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = CoreModule.class)
public class NCPFMultipartModule extends NCPFModule{
    public List<Property> properties = new ArrayList<>();
    public NCPFMultipartModule(){
        super("ncpf:multipart");
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        properties = new ArrayList<>();
        NCPFList list = ncpf.getNCPFList("properties");
        if(list!=null){
            for(int i = 0; i<list.size(); i++){
                NCPFObject obj = list.getNCPFObject(i);
                if(obj==null)continue;
                Property prop = new Property();
                prop.convertFromObject(obj);
                properties.add(prop);
            }
        }
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        NCPFList<NCPFObject> list = new NCPFList<>();
        for(Property prop : properties){
            NCPFObject obj = new NCPFObject();
            prop.convertToObject(obj);
            list.add(obj);
        }
        ncpf.setNCPFList("properties", list);
    }
    @Override
    public void conglomerate(NCPFModule addon){
        NCPFMultipartModule other = (NCPFMultipartModule)addon;
        if(other.properties!=null&&!other.properties.isEmpty()){
            properties = new ArrayList<>(other.properties);
        }
    }
    public static NCPFMultipartModule createTubeMultipart(){
        NCPFMultipartModule module = new NCPFMultipartModule();
        String[] dirs = {"down", "up", "north", "south", "west", "east"};
        for(int i = 0; i<dirs.length; i++){
            Property prop = new Property();
            prop.name = dirs[i];
            prop.values.add(new PropertyValue("closed", 0));
            prop.values.add(new PropertyValue("open", 1));
            prop.values.add(new PropertyValue("closed_baffle", 2));
            prop.values.add(new PropertyValue("open_baffle", 3));
            prop.defaultValue = 0;
            prop.mapping = new Mapping("nbt_byte_array", "settings", i);
            module.properties.add(prop);
        }
        return module;
    }
    public static class Property extends DefinedNCPFObject{
        public String name;
        public List<PropertyValue> values = new ArrayList<>();
        public int defaultValue;
        public Mapping mapping;
        @Override
        public void convertFromObject(NCPFObject ncpf){
            name = ncpf.getString("name");
            values = new ArrayList<>();
            NCPFList list = ncpf.getNCPFList("values");
            if(list!=null){
                for(int i = 0; i<list.size(); i++){
                    NCPFObject obj = list.getNCPFObject(i);
                    if(obj==null)continue;
                    PropertyValue val = new PropertyValue();
                    val.convertFromObject(obj);
                    values.add(val);
                }
            }
            Integer def = ncpf.getInteger("default");
            defaultValue = def==null?0:def;
            NCPFObject mapObj = ncpf.getNCPFObject("mapping");
            if(mapObj!=null){
                mapping = new Mapping();
                mapping.convertFromObject(mapObj);
            }else mapping = null;
        }
        @Override
        public void convertToObject(NCPFObject ncpf){
            ncpf.setString("name", name);
            NCPFList<NCPFObject> list = new NCPFList<>();
            for(PropertyValue val : values){
                NCPFObject obj = new NCPFObject();
                val.convertToObject(obj);
                list.add(obj);
            }
            ncpf.setNCPFList("values", list);
            ncpf.setInteger("default", defaultValue);
            if(mapping!=null){
                NCPFObject mapObj = new NCPFObject();
                mapping.convertToObject(mapObj);
                ncpf.setNCPFObject("mapping", mapObj);
            }
        }
    }
    public static class PropertyValue extends DefinedNCPFObject{
        public String name;
        public int value;
        public PropertyValue(){}
        public PropertyValue(String name, int value){
            this.name = name;
            this.value = value;
        }
        @Override
        public void convertFromObject(NCPFObject ncpf){
            name = ncpf.getString("name");
            Integer v = ncpf.getInteger("value");
            value = v==null?0:v;
        }
        @Override
        public void convertToObject(NCPFObject ncpf){
            ncpf.setString("name", name);
            ncpf.setInteger("value", value);
        }
    }
    public static class Mapping extends DefinedNCPFObject{
        public String type;
        public String key;
        public Integer index;
        public Mapping(){}
        public Mapping(String type, String key, Integer index){
            this.type = type;
            this.key = key;
            this.index = index;
        }
        @Override
        public void convertFromObject(NCPFObject ncpf){
            type = ncpf.getString("type");
            key = ncpf.getString("key");
            index = ncpf.getInteger("index");
        }
        @Override
        public void convertToObject(NCPFObject ncpf){
            if(type!=null)ncpf.setString("type", type);
            if(key!=null)ncpf.setString("key", key);
            if(index!=null)ncpf.setInteger("index", index);
        }
    }
}
