package net.ncplanner.plannerator.ncpf.module;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.ncpf.io.NCPFList;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
/** Ordered, non-spatial multipart property declarations and game mappings ("ncpf:multipart"). */
@RegisterWith(module = CoreModule.class)
public class NCPFMultipartModule extends NCPFModule{
    public List<Property> properties = new ArrayList<>();
    public NCPFMultipartModule(){
        super("ncpf:multipart");
    }
    public static class Property{
        public String name;
        public List<Choice> values = new ArrayList<>();
        public int defaultValue;
        public Mapping mapping;
        public Property(){}
        public Property(String name, int defaultValue, Mapping mapping, Choice... choices){
            this.name = name;
            this.defaultValue = defaultValue;
            this.mapping = mapping;
            if(choices!=null){
                for(Choice c : choices)this.values.add(c);
            }
        }
        public int getChoiceIndex(String choiceName){
            for(int i = 0; i<values.size(); i++){
                if(choiceName.equals(values.get(i).name))return i;
            }
            return -1;
        }
    }
    public static class Choice{
        public String name;
        public Object value;
        public Choice(){}
        public Choice(String name, Object value){
            this.name = name;
            this.value = value;
        }
    }
    public static class Mapping{
        public String type;
        public String key;
        public Integer index;
        public Mapping(){}
        public Mapping(String type, String key, Integer index){
            this.type = type;
            this.key = key;
            this.index = index;
        }
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        properties.clear();
        NCPFList props = ncpf.getNCPFList("properties");
        if(props==null)return;
        for(int i = 0; i<props.size(); i++){
            NCPFObject pObj = props.getNCPFObject(i);
            if(pObj==null)continue;
            Property p = new Property();
            p.name = pObj.getString("name");
            Integer def = pObj.getInteger("default");
            p.defaultValue = def==null?0:def;
            NCPFList vals = pObj.getNCPFList("values");
            if(vals!=null){
                for(int j = 0; j<vals.size(); j++){
                    NCPFObject cObj = vals.getNCPFObject(j);
                    if(cObj==null)continue;
                    p.values.add(new Choice(cObj.getString("name"), cObj.get("value")));
                }
            }
            NCPFObject mObj = pObj.getNCPFObject("mapping");
            if(mObj!=null){
                p.mapping = new Mapping(mObj.getString("type"), mObj.getString("key"), mObj.getInteger("index"));
            }
            properties.add(p);
        }
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        NCPFList<NCPFObject> props = new NCPFList<>();
        for(Property p : properties){
            NCPFObject pObj = new NCPFObject();
            pObj.setString("name", p.name);
            NCPFList<NCPFObject> vals = new NCPFList<>();
            for(Choice c : p.values){
                NCPFObject cObj = new NCPFObject();
                cObj.setString("name", c.name);
                cObj.set("value", c.value);
                vals.add(cObj);
            }
            pObj.setNCPFList("values", vals);
            pObj.setInteger("default", p.defaultValue);
            if(p.mapping!=null){
                NCPFObject mObj = new NCPFObject();
                mObj.setString("type", p.mapping.type);
                mObj.setString("key", p.mapping.key);
                if(p.mapping.index!=null)mObj.setInteger("index", p.mapping.index);
                pObj.setNCPFObject("mapping", mObj);
            }
            props.add(pObj);
        }
        ncpf.setNCPFList("properties", props);
    }
    public void validate(){
        if(properties==null||properties.isEmpty())throw new IllegalArgumentException("Multipart properties must not be empty");
        HashSet<String> names = new HashSet<>();
        HashSet<String> destinations = new HashSet<>();
        Map<String, HashSet<Integer>> arrays = new LinkedHashMap<>();
        for(Property p : properties){
            if(p==null||p.name==null||p.name.trim().isEmpty()||!names.add(p.name))throw new IllegalArgumentException("Missing or duplicate multipart property name");
            if(p.values==null||p.values.isEmpty()||p.defaultValue<0||p.defaultValue>=p.values.size())throw new IllegalArgumentException("Invalid multipart choices/default: "+p.name);
            Mapping m = p.mapping;
            if(m==null||m.type==null||m.key==null||m.key.trim().isEmpty())throw new IllegalArgumentException("Missing multipart mapping: "+p.name);
            if("blockstate".equals(m.type)){
                if(m.index!=null)throw new IllegalArgumentException("Blockstate mapping cannot have an index");
            }else if("nbt_byte_array".equals(m.type)){
                if(m.index==null||m.index<0)throw new IllegalArgumentException("Invalid byte-array index");
                arrays.computeIfAbsent(m.key, k -> new HashSet<>()).add(m.index);
            }else{
                throw new IllegalArgumentException("Unsupported multipart mapping: "+m.type);
            }
            if(!destinations.add(m.type+":"+m.key+":"+m.index))throw new IllegalArgumentException("Conflicting multipart mapping: "+p.name);
            HashSet<String> choices = new HashSet<>();
            for(Choice c : p.values){
                if(c==null||c.name==null||c.name.trim().isEmpty()||!choices.add(c.name))throw new IllegalArgumentException("Missing or duplicate choice name: "+p.name);
            }
        }
        for(HashSet<Integer> indices : arrays.values()){
            for(int i = 0; i<indices.size(); i++){
                if(!indices.contains(i))throw new IllegalArgumentException("Byte-array mappings must cover every index starting at zero");
            }
        }
    }
    public int[] defaultSelections(){
        int[] result = new int[properties.size()];
        for(int i = 0; i<properties.size(); i++){
            result[i] = properties.get(i).defaultValue;
        }
        return result;
    }
    public int[] selections(int[] selected){
        validate();
        if(selected!=null&&selected.length!=properties.size())throw new IllegalArgumentException("Incorrect multipart property count");
        int[] result = new int[properties.size()];
        for(int i = 0; i<result.length; i++){
            result[i] = selected==null?properties.get(i).defaultValue:selected[i];
            if(result[i]<0||result[i]>=properties.get(i).values.size())throw new IllegalArgumentException("Invalid choice index for "+properties.get(i).name);
        }
        return result;
    }
    public int getPropertyIndex(String propName){
        for(int i = 0; i<properties.size(); i++){
            if(propName.equals(properties.get(i).name))return i;
        }
        return -1;
    }
    public int[] remap(int[] selected, NCPFMultipartModule target){
        int[] source = selections(selected);
        int[] result = target.selections(null);
        for(int i = 0; i<properties.size(); i++){
            String choice = properties.get(i).values.get(source[i]).name;
            int targetProp = target.getPropertyIndex(properties.get(i).name);
            if(targetProp<0)throw new IllegalArgumentException("Missing target property: "+properties.get(i).name);
            int targetChoice = target.properties.get(targetProp).getChoiceIndex(choice);
            if(targetChoice<0)throw new IllegalArgumentException("Missing target choice: "+choice);
            result[targetProp] = targetChoice;
        }
        return result;
    }
    @Override
    public boolean exists(){
        return properties!=null&&!properties.isEmpty();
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
            module.properties.add(new Property(dirs[i], 0, new Mapping("nbt_byte_array", "settings", i),
                    new Choice("closed", 0),
                    new Choice("open", 1),
                    new Choice("closed_baffle", 2),
                    new Choice("open_baffle", 3)));
        }
        return module;
    }
}
