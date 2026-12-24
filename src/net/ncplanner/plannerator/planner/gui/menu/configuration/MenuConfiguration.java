package net.ncplanner.plannerator.planner.gui.menu.configuration;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Supplier;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFMachineRecipesModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.Task;
import net.ncplanner.plannerator.planner.file.FileFormat;
import net.ncplanner.plannerator.planner.file.FileReader;
import net.ncplanner.plannerator.planner.gui.Menu;
import net.ncplanner.plannerator.planner.gui.menu.FakeMenu;
import net.ncplanner.plannerator.planner.gui.menu.component.Button;
import net.ncplanner.plannerator.planner.gui.menu.component.Label;
import net.ncplanner.plannerator.planner.gui.menu.component.SingleColumnList;
import net.ncplanner.plannerator.planner.gui.menu.component.TextBox;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.BorderLayout;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.GridLayout;
import net.ncplanner.plannerator.planner.gui.menu.component.layout.SplitLayout;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuMessageDialog;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuPickConfiguration;
import net.ncplanner.plannerator.planner.gui.menu.dialog.MenuTask;
import net.ncplanner.plannerator.planner.ncpf.Addon;
import net.ncplanner.plannerator.planner.ncpf.Configuration;
import net.ncplanner.plannerator.planner.ncpf.Project;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.ConfigurationMetadataModule;
import org.lwjgl.glfw.GLFW;
public class MenuConfiguration extends ConfigurationMenu{
    private final SingleColumnList addonsList;
    private final Configuration configuration;
    private final GridLayout addonButtons;
    private final SingleColumnList configList;
    public MenuConfiguration(Menu parent, Configuration configuration){
        super(new FakeMenu(parent, () -> {
            Core.setConfigurationAndConvertMultiblocks(configuration);
        }), null, configuration.getName(), new SplitLayout(SplitLayout.Y_AXIS, 0.5f, 48, 144).fitSize().setBorder(8, Core.theme::getConfigurationDividerColor));
        this.configuration = configuration;
        configList = add(new SingleColumnList(16));
        BorderLayout addonsPanel = add(new BorderLayout());
        addonsPanel.add(new Label("Addons", true), BorderLayout.TOP, 48);
        addonsList = addonsPanel.add(new SingleColumnList(16), BorderLayout.CENTER);
        addonButtons = addonsPanel.add(new GridLayout(0, 1), BorderLayout.BOTTOM, 48);
        Button importAddon = addonButtons.add(new Button("Import Addon", true, true));
        Button createAddon = addonButtons.add(new Button("Create Addon", true, true));
        createAddon.addAction(() -> {
            Addon addon = new Addon();
            configuration.addAddon(addon);
            gui.open(new MenuAddon(this, configuration, addon));
        });
        importAddon.addAction(() -> {
            try{
                Core.createFileChooser((file) -> {
                    Thread t = new Thread(() -> {
                        loadAddon(file);
                        onOpened();
                    }, "Addon Import Thread");
                    t.setDaemon(true);
                    t.start();
                }, FileFormat.ALL_PLANNER_FORMATS, "addon");
            }catch(IOException ex){
                Core.error("Failed to import addon!", ex);
            }
        });
    }
    @Override
    public void onOpened(){
        configList.components.clear();
        for(String key : NCPFConfigurationContainer.configOrder){
            Supplier<NCPFConfiguration> cfg = NCPFConfigurationContainer.recognizedConfigurations.get(key);
            configuration.configuration.withConfiguration(cfg, (config) -> {
                SplitLayout split = configList.add(new SplitLayout(SplitLayout.X_AXIS, 0.7f));
                split.height = 96;
                GridLayout left = split.add(new GridLayout(1, 2));
                left.add(new Label(config.getName(), true));
                GridLayout fields = left.add(new GridLayout(0, 1));
                config.withModule(ConfigurationMetadataModule::new, (meta) -> {
                    fields.add(new TextBox(meta.name==null?"":meta.name, true, "Name").onChange((str) -> meta.name = str));
                    fields.add(new TextBox(meta.version==null?"":meta.version, true, "Version").onChange((str) -> meta.version = str));
                });
                GridLayout buttons = split.add(new GridLayout(1, 2));
                buttons.add(new Button("Edit", true).addAction(() -> {
                    config.convertToObject(new NCPFObject());//set all module references
                    gui.open(new MenuSpecificConfiguration(this, configuration, super.configuration, config));
                }));
                buttons.add(new Button("Delete (Shift)", false){
                    @Override
                    public void render2d(double deltaTime){
                        enabled = Core.isShiftPressed();
                        super.render2d(deltaTime);
                    }
                }.addAction(() -> {
                    configuration.configuration.configurations.remove(key);
                    onOpened();
                }));
            });
            if(!configuration.configuration.hasConfiguration(cfg)){
                SplitLayout split = configList.add(new SplitLayout(SplitLayout.X_AXIS, 0.7f));
                split.height = 48;
                split.add(new Label(cfg.get().getName(), true));
                split.add(new Button("Create (Shift)", false){
                    @Override
                    public void render2d(double deltaTime){
                        enabled = Core.isShiftPressed();
                        super.render2d(deltaTime);
                    }
                }.addAction(() -> {
                    NCPFConfiguration c = cfg.get();
                    c.init(false);
                    configuration.configuration.setConfiguration(c);
                    onOpened();
                }));
            }
        }
        for(String key : configuration.configuration.configurations.keySet()){
            if(!NCPFConfigurationContainer.configOrder.contains(key)){
                configList.add(new Label(0, 0, 0, 48, configuration.configuration.configurations.get(key).getName()+" ("+key+")", true));
            }
        }
        // Global Machine Recipes module (separate from any specific multiblock configuration)
        {
            NCPFMachineRecipesModule mr = configuration.modules.getModule(NCPFMachineRecipesModule::new);
            int machineCount = mr!=null?mr.machines.size():0;
            int recipeCount = 0;
            if(mr!=null){
                for(NCPFMachineRecipesModule.MachineEntry m : mr.machines.values())recipeCount += m.recipes.size();
            }
            SplitLayout split = configList.add(new SplitLayout(SplitLayout.X_AXIS, 0.7f));
            split.height = 48;
            split.add(new Label("Machine Recipes ("+machineCount+" machines, "+recipeCount+" recipes)", true));
            split.add(new Button("Edit", true).addAction(() -> {
                gui.open(new MenuMachineRecipesConfiguration(this, configuration, configuration.modules, "Machine Recipes"));
            }));
        }
        addonsList.components.clear();
        for(Addon addon : configuration.addons){
            addonsList.add(new MenuComponentAddon(addon, () -> {
                gui.open(new MenuAddon(this, configuration, addon));
            }, () -> {
                configuration.addons.remove(addon);
                onOpened();
            }));
        }
        FOR:
        for(Addon addon : Configuration.internalAddons){
            for(Addon a : configuration.addons){
                if(Objects.equals(a.getName(), addon.getName()))continue FOR;
            }
            addonsList.add(new MenuComponentInternalAddon(addon, () -> {
                configuration.addAddon(addon.copyTo(Addon::new));
                onOpened();
            }));
        }
    }
    @Override
    public void onFilesDropped(String[] files){
        Task task = new Task("Importing addons...");
        ArrayList<Task> fileTasks = new ArrayList<>();
        for(String fil : files)fileTasks.add(task.addSubtask(new Task(fil)));
        new MenuTask(gui, this, task).open();
        Thread t = new Thread(() -> {
            for(String fil : files){
                loadAddon(new File(fil));
                fileTasks.remove(0).finish();
            }
            task.finish();
            onOpened();
        }, "Dropped File Loading Thread");
        t.setDaemon(true);
        t.start();
    }
    @Override
    public void onKeyEvent(int key, int scancode, int action, int mods){
        super.onKeyEvent(key, scancode, action, mods);
        if(key==GLFW.GLFW_KEY_KP_SUBTRACT&&action==GLFW.GLFW_PRESS&&mods==GLFW.GLFW_MOD_CONTROL){
            new MenuMessageDialog("Subtract configuration? (Convert to addon)").addButton("Yes", () -> {
                new MenuPickConfiguration(this, (config) -> {
                    configuration.configuration.subtract(config.configuration, config.addons);
                    Addon addon = new Addon();
                    addon.configuration = configuration.configuration;

                    Project p = new Project();
                    p.configuration = config.configuration;
                    p.addons.addAll(config.addons);
                    p.addons.add(addon);
                    Project project = p.copyTo(Project::new);

                    //can't make a new configuration, or it won't save properly
                    configuration.configuration = project.configuration;
                    configuration.addons = project.addons;

                    configuration.setReferences();

                    gui.open(new MenuConfiguration(parent, configuration));
                }).open();
            }, true).addButton("Cancel", true).open();
        }
    }
    private void loadAddon(File file){
        try{
            Project ncpf = FileReader.read(file);
            configuration.addAddon(ncpf.addons.get(0));
        }catch(Exception ex){
            Core.error("Failed to load addon", ex);
        }
    }
}
