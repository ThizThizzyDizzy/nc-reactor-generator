package net.ncplanner.plannerator.planner.ncpf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFModuleContainer;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.configuration.ConfigurationManager;
import net.ncplanner.plannerator.planner.file.FileReader;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.ConfigurationMetadataModule;
@Deprecated
public class Configuration{
    public static final ArrayList<Configuration> configurations = new ArrayList<>();
    public static final ArrayList<Configuration> internalConfigurations = new ArrayList<>();
    public static final HashMap<Configuration, String> internalConfigurationLinks = new HashMap<>();
    public static final HashMap<Configuration, String> internalConfigurationAuthors = new HashMap<>();
    public static final ArrayList<Addon> internalAddons = new ArrayList<>();
    public static final HashMap<Addon, String> internalAddonLinks = new HashMap<>();
    public static final HashMap<Addon, String> internalAddonAuthors = new HashMap<>();
    public static Configuration NUCLEARCRAFT;
    public static void addInternalConfiguration(Configuration c, String link, String author){
        configurations.add(c);
        internalConfigurations.add(c);
        internalConfigurationLinks.put(c, link);
        internalConfigurationAuthors.put(c, author);
    }
    public static void addInternalAddon(Addon addon, String link, String author){
        internalAddons.add(addon);
        internalAddonLinks.put(addon, link);
        internalAddonAuthors.put(addon, author);
    }
    public static void initNuclearcraftConfiguration(){
        ConfigurationManager.initNuclearcraftConfiguration();
    }
    public static void clearConfigurations(){
        configurations.clear();
        if(NUCLEARCRAFT!=null)configurations.add(NUCLEARCRAFT);
        internalConfigurations.clear();
        internalAddons.clear();
    }
    public Configuration(Project project, String path){
        project = project.copyTo(Project::new);
        this.configuration = project.configuration;
        this.modules = project.modules;
        this.addons = project.addons;
        this.path = path;
        setReferences();
    }
    public Configuration(Project project){
        this(project, null);
    }
    public NCPFConfigurationContainer configuration;
    public NCPFModuleContainer modules = new NCPFModuleContainer();
    public List<Addon> addons = new ArrayList<>();
    public String path;
    public ArrayList<String> alternatives = new ArrayList<>();
    public Project toProject(){
        Project project = new Project();
        project.configuration = configuration;
        project.modules = modules;
        project.addons = addons;
        project.conglomerate();
        return project;
    }
    public void imposeModules(Project project){
        NCPFModule meta = project.modules.modules.get("plannerator:metadata");
        NCPFModule graphMod = project.modules.modules.get("plannerator:processing_graph");
        project.modules = modules.copyTo(NCPFModuleContainer::new);
        if(meta!=null)project.modules.setModule(meta);
        if(graphMod!=null)project.modules.setModule(graphMod);
    }
    public String getName(){
        for(String key : NCPFConfigurationContainer.configOrder){
            if(configuration.configurations.containsKey(key)){
                NCPFConfiguration cfg = configuration.configurations.get(key);
                ConfigurationMetadataModule module = cfg.getModule(ConfigurationMetadataModule::new);
                if(module!=null&&module.name!=null)return module.name;
            }
        }
        for(NCPFConfiguration cfg : configuration.configurations.values()){
            ConfigurationMetadataModule module = cfg.getModule(ConfigurationMetadataModule::new);
            if(module!=null&&module.name!=null)return module.name;
        }
        return "Unknown Configuration";
    }
    @Override
    public String toString(){
        return getName();
    }
    public Configuration addAlternative(String alt){
        alternatives.add(alt);
        return this;
    }
    public void addAddon(Addon addon){
        addon.setReferences(configuration, true);
        addons.add(addon);
        for(Addon a : addons)addon.setReferences(a.configuration, true);
    }
    public List<NCPFConfiguration> getConfigurations(String name){
        List<NCPFConfiguration> lst = new ArrayList<>();
        if(configuration.configurations.containsKey(name))lst.add(configuration.configurations.get(name));
        for(Addon a : addons){
            if(a.configuration.configurations.containsKey(name))lst.add(a.configuration.configurations.get(name));
        }
        return lst;
    }
    public void setReferences(){
        this.configuration.setReferences(false);
        for(Addon addon : this.addons){
            addon.configuration.setReferences(false);
        }
        for(Addon addon : this.addons){
            addon.setReferences(configuration, true);
            for(Addon other : this.addons){
                addon.setReferences(other.configuration, true);
            }
        }
    }
}
