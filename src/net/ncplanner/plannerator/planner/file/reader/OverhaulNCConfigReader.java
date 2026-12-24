package net.ncplanner.plannerator.planner.file.reader;
import java.io.File;
import java.io.InputStream;
import java.util.Locale;
import java.util.function.Supplier;
import net.ncplanner.plannerator.config2.Config;
import net.ncplanner.plannerator.config2.ConfigList;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyItemElement;
import net.ncplanner.plannerator.ncpf.element.NCPFListElement;
import net.ncplanner.plannerator.ncpf.element.NCPFOredictElement;
import net.ncplanner.plannerator.planner.StringUtil;
import net.ncplanner.plannerator.planner.file.ForgeConfig;
import net.ncplanner.plannerator.planner.file.FormatReader;
import net.ncplanner.plannerator.planner.file.recovery.RecoveryHandler;
import net.ncplanner.plannerator.planner.ncpf.Project;
import net.ncplanner.plannerator.planner.ncpf.configuration.builder.OverhaulCondenserConfigurationBuilder;
import net.ncplanner.plannerator.planner.ncpf.configuration.builder.OverhaulDistillerConfigurationBuilder;
import net.ncplanner.plannerator.planner.ncpf.configuration.builder.OverhaulElectrolyzerConfigurationBuilder;
import net.ncplanner.plannerator.planner.ncpf.configuration.builder.OverhaulMSRConfigurationBuilder;
import net.ncplanner.plannerator.planner.ncpf.configuration.builder.OverhaulSFRConfigurationBuilder;
import net.ncplanner.plannerator.planner.ncpf.configuration.builder.OverhaulTurbineConfigurationBuilder;
import net.ncplanner.plannerator.planner.ncpf.module.LegacyNamesModule;
public class OverhaulNCConfigReader implements FormatReader{
    @Override
    public boolean formatMatches(Supplier<InputStream> in){
        return ForgeConfig.parse(in.get()).getConfig("fission").hasProperty("fission_sink_cooling_rate");
    }
    @Override
    public synchronized Project read(Supplier<InputStream> in, RecoveryHandler recovery, File fileContext){
        Config config = ForgeConfig.parse(in.get());
        Project ncpf = new Project();

        // Fission
        {
            Config fission = config.get("fission");

            double fuelTimeMult = fission.getDouble("fission_fuel_time_multiplier");
            double fuelHeatMult = fission.getDouble("fission_fuel_heat_multiplier");
            double fuelEfficiencyMult = fission.getDouble("fission_fuel_efficiency_multiplier");

            ConfigList sparsity = fission.getConfigList("fission_sparsity_penalty_params");

            ConfigList sourceEfficiency = fission.getConfigList("fission_source_efficiency");

            ConfigList modEff = fission.getConfigList("fission_moderator_efficiency");
            ConfigList fluxFac = fission.getConfigList("fission_moderator_flux_factor");

            ConfigList refEff = fission.getConfigList("fission_reflector_efficiency");
            ConfigList refRef = fission.getConfigList("fission_reflector_reflectivity");

            ConfigList shieldHeat = fission.getConfigList("fission_shield_heat_per_flux");
            ConfigList shieldEff = fission.getConfigList("fission_shield_efficiency");

            ConfigList irrHeat = fission.getConfigList("fission_irradiator_heat_per_flux");
            ConfigList irrEff = fission.getConfigList("fission_irradiator_efficiency");

            // SFR
            {
                OverhaulSFRConfigurationBuilder builder = new OverhaulSFRConfigurationBuilder("NuclearCraft", "Unknown");
                builder.block("nuclearcraft:solid_fission_controller", "Solid Fission Controller", "overhaul/controller").controller();
                builder.block("nuclearcraft:fission_monitor", "Fission Monitor", "overhaul/monitor").casing(false);
                builder.block("nuclearcraft:fission_source_manager", "Fission Source Manager", "overhaul/source_manager").casing(false);
                builder.block("nuclearcraft:fission_shield_manager", "Fission Shield Manager", "overhaul/shield_manager").casing(false);
                builder.coolantVent("nuclearcraft:fission_vent", "Vent (Input)", "overhaul/vent", "Vent (Output)", "overhaul/vent_output");
                builder.block("nuclearcraft:fission_computer_port", "Fission Computer Port", "overhaul/computer_port").casing(false);
                builder.block("nuclearcraft:fission_casing", "Reactor Casing", "overhaul/casing").casing(true);
                builder.block("nuclearcraft:fission_glass", "Reactor Glass", "overhaul/glass").casing(false);
                builder.settings.coolingEfficiencyLeniency = fission.getInt("fission_cooling_efficiency_leniency");
                builder.settings.minSize = fission.getInt("fission_min_size");
                builder.settings.maxSize = fission.getInt("fission_max_size");
                builder.settings.neutronReach = fission.getInt("fission_neutron_reach");
                builder.settings.sparsityPenaltyMultiplier = (float)sparsity.getDouble(0);
                builder.settings.sparsityPenaltyThreshold = (float)sparsity.getDouble(1);
                builder.block("nuclearcraft:fission_source:0", "Ra-Be Neutron Source", "overhaul/ra-be").blockstate("type", "radium_beryllium").source((float)sourceEfficiency.getDouble(0));
                builder.block("nuclearcraft:fission_source:1", "Po-Be Neutron Source", "overhaul/po-be").blockstate("type", "polonium_beryllium").source((float)sourceEfficiency.getDouble(1));
                builder.block("nuclearcraft:fission_source:2", "Cf-252 Neutron Source", "overhaul/cf-252").blockstate("type", "californium").source((float)sourceEfficiency.getDouble(2));
                ConfigList coolingRates = fission.getConfigList("fission_sink_cooling_rate");
                ConfigList rules = fission.getConfigList("fission_sink_rule");
                builder.block("nuclearcraft:solid_fission_sink:0", "Water Heat Sink", "overhaul/water").blockstate("type", "water").heatsink(coolingRates.getInt(0), rules.getString(0));
                builder.block("nuclearcraft:solid_fission_sink:1", "Iron Heat Sink", "overhaul/iron").blockstate("type", "iron").heatsink(coolingRates.getInt(1), rules.getString(1));
                builder.block("nuclearcraft:solid_fission_sink:2", "Redstone Heat Sink", "overhaul/redstone").blockstate("type", "redstone").heatsink(coolingRates.getInt(2), rules.getString(2));
                builder.block("nuclearcraft:solid_fission_sink:3", "Quartz Heat Sink", "overhaul/quartz").blockstate("type", "quartz").heatsink(coolingRates.getInt(3), rules.getString(3));
                builder.block("nuclearcraft:solid_fission_sink:4", "Obsidian Heat Sink", "overhaul/obsidian").blockstate("type", "obsidian").heatsink(coolingRates.getInt(4), rules.getString(4));
                builder.block("nuclearcraft:solid_fission_sink:5", "Nether Brick Heat Sink", "overhaul/nether brick").blockstate("type", "nether_brick").heatsink(coolingRates.getInt(5), rules.getString(5));
                builder.block("nuclearcraft:solid_fission_sink:6", "Glowstone Heat Sink", "overhaul/glowstone").blockstate("type", "glowstone").heatsink(coolingRates.getInt(6), rules.getString(6));
                builder.block("nuclearcraft:solid_fission_sink:7", "Lapis Heat Sink", "overhaul/lapis").blockstate("type", "lapis").heatsink(coolingRates.getInt(7), rules.getString(7));
                builder.block("nuclearcraft:solid_fission_sink:8", "Gold Heat Sink", "overhaul/gold").blockstate("type", "gold").heatsink(coolingRates.getInt(8), rules.getString(8));
                builder.block("nuclearcraft:solid_fission_sink:9", "Prismarine Heat Sink", "overhaul/prismarine").blockstate("type", "prismarine").heatsink(coolingRates.getInt(9), rules.getString(9));
                builder.block("nuclearcraft:solid_fission_sink:10", "Slime Heat Sink", "overhaul/slime").blockstate("type", "slime").heatsink(coolingRates.getInt(10), rules.getString(10));
                builder.block("nuclearcraft:solid_fission_sink:11", "End Stone Heat Sink", "overhaul/end stone").blockstate("type", "end_stone").heatsink(coolingRates.getInt(11), rules.getString(11));
                builder.block("nuclearcraft:solid_fission_sink:12", "Purpur Heat Sink", "overhaul/purpur").blockstate("type", "purpur").heatsink(coolingRates.getInt(12), rules.getString(12));
                builder.block("nuclearcraft:solid_fission_sink:13", "Diamond Heat Sink", "overhaul/diamond").blockstate("type", "diamond").heatsink(coolingRates.getInt(13), rules.getString(13));
                builder.block("nuclearcraft:solid_fission_sink:14", "Emerald Heat Sink", "overhaul/emerald").blockstate("type", "emerald").heatsink(coolingRates.getInt(14), rules.getString(14));
                builder.block("nuclearcraft:solid_fission_sink:15", "Copper Heat Sink", "overhaul/copper").blockstate("type", "copper").heatsink(coolingRates.getInt(15), rules.getString(15));
                builder.block("nuclearcraft:solid_fission_sink2:0", "Tin Heat Sink", "overhaul/tin").blockstate("type", "tin").heatsink(coolingRates.getInt(16), rules.getString(16));
                builder.block("nuclearcraft:solid_fission_sink2:1", "Lead Heat Sink", "overhaul/lead").blockstate("type", "lead").heatsink(coolingRates.getInt(17), rules.getString(17));
                builder.block("nuclearcraft:solid_fission_sink2:2", "Boron Heat Sink", "overhaul/boron").blockstate("type", "boron").heatsink(coolingRates.getInt(18), rules.getString(18));
                builder.block("nuclearcraft:solid_fission_sink2:3", "Lithium Heat Sink", "overhaul/lithium").blockstate("type", "lithium").heatsink(coolingRates.getInt(19), rules.getString(19));
                builder.block("nuclearcraft:solid_fission_sink2:4", "Magnesium Heat Sink", "overhaul/magnesium").blockstate("type", "magnesium").heatsink(coolingRates.getInt(20), rules.getString(20));
                builder.block("nuclearcraft:solid_fission_sink2:5", "Manganese Heat Sink", "overhaul/manganese").blockstate("type", "manganese").heatsink(coolingRates.getInt(21), rules.getString(21));
                builder.block("nuclearcraft:solid_fission_sink2:6", "Aluminum Heat Sink", "overhaul/aluminum").blockstate("type", "aluminum").heatsink(coolingRates.getInt(22), rules.getString(22));
                builder.block("nuclearcraft:solid_fission_sink2:7", "Silver Heat Sink", "overhaul/silver").blockstate("type", "silver").heatsink(coolingRates.getInt(23), rules.getString(23));
                builder.block("nuclearcraft:solid_fission_sink2:8", "Fluorite Heat Sink", "overhaul/fluorite").blockstate("type", "fluorite").heatsink(coolingRates.getInt(24), rules.getString(24));
                builder.block("nuclearcraft:solid_fission_sink2:9", "Villiaumite Heat Sink", "overhaul/villiaumite").blockstate("type", "villiaumite").heatsink(coolingRates.getInt(25), rules.getString(25));
                builder.block("nuclearcraft:solid_fission_sink2:10", "Carobbiite Heat Sink", "overhaul/carobbiite").blockstate("type", "carobbiite").heatsink(coolingRates.getInt(26), rules.getString(26));
                builder.block("nuclearcraft:solid_fission_sink2:11", "Arsenic Heat Sink", "overhaul/arsenic").blockstate("type", "arsenic").heatsink(coolingRates.getInt(27), rules.getString(27));
                builder.block("nuclearcraft:solid_fission_sink2:12", "Liquid Nitrogen Heat Sink", "overhaul/nitrogen").blockstate("type", "liquid_nitrogen").heatsink(coolingRates.getInt(28), rules.getString(28));
                builder.block("nuclearcraft:solid_fission_sink2:13", "Liquid Helium Heat Sink", "overhaul/helium").blockstate("type", "liquid_helium").heatsink(coolingRates.getInt(29), rules.getString(29));
                builder.block("nuclearcraft:solid_fission_sink2:14", "Enderium Heat Sink", "overhaul/enderium").blockstate("type", "enderium").heatsink(coolingRates.getInt(30), rules.getString(30));
                builder.block("nuclearcraft:solid_fission_sink2:15", "Cryotheum Heat Sink", "overhaul/cryotheum").blockstate("type", "cryotheum").heatsink(coolingRates.getInt(31), rules.getString(31));
                net.ncplanner.plannerator.planner.ncpf.configuration.overhaulSFR.BlockElement cell = builder.block("nuclearcraft:solid_fission_cell", "Fuel Cell", "overhaul/cell").cell().block;
                builder.port(cell, "nuclearcraft:fission_cell_port", "Fuel Cell Port (Input)", "overhaul/cell_port_input", "Fuel Cell Port (Output)", "overhaul/cell_port_output");
                net.ncplanner.plannerator.planner.ncpf.configuration.overhaulSFR.BlockElement irradiator = builder.block("nuclearcraft:fission_irradiator", "Neutron Irradiator", "overhaul/irradiator").irradiator().block;
                builder.port(irradiator, "nuclearcraft:fission_irradiator_port", "Neutron Irradiator Port (Input)", "overhaul/irradiator_port_input", "Neutron Irradiator Port (Output)", "overhaul/irradiator_port_output");
                builder.block("nuclearcraft:fission_conductor", "Conductor", "overhaul/conductor").conductor();
                builder.block(new NCPFOredictElement("blockGraphite"), "Graphite Moderator", "overhaul/graphite").moderator(fluxFac.getInt(0), (float)modEff.getDouble(0))
                    .legacy("nuclearcraft:ingot_block:8");
                builder.block(new NCPFOredictElement("blockBeryllium"), "Beryllium Moderator", "overhaul/beryllium").moderator(fluxFac.getInt(1), (float)modEff.getDouble(1))
                    .legacy("nuclearcraft:ingot_block:9");
                builder.block("nuclearcraft:heavy_water_moderator", "Heavy Water Moderator", "overhaul/heavy water").moderator(fluxFac.getInt(2), (float)modEff.getDouble(2));
                builder.block("nuclearcraft:fission_reflector:0", "Beryllium-Carbon Reflector", "overhaul/beryllium-carbon").blockstate("type", "beryllium_carbon").reflector((float)refEff.getDouble(0), (float)refRef.getDouble(0));
                builder.block("nuclearcraft:fission_reflector:1", "Lead-Steel Reflector", "overhaul/lead-steel").blockstate("type", "lead_steel").reflector((float)refEff.getDouble(1), (float)refRef.getDouble(1));
                builder.shield("nuclearcraft:fission_shield:0", "boron_silver", "Boron-Silver Neutron Shield", "overhaul/boron-silver", "overhaul/boron-silver_closed", (int)shieldHeat.getDouble(0), (float)shieldEff.getDouble(0));
                NCPFElementDefinition dustTBP = builder.globalElement(new NCPFOredictElement("dustTBP"), "Protactinium-Enriched Thorium Dust", "overhaul/item/protactinium_enriched_thorium_dust").build().definition;
                builder.globalElement(new NCPFLegacyItemElement("nuclearcraft:fission_dust:3"), "Protactinium-Enriched Thorium Dust", "overhaul/item/protactinium_enriched_thorium_dust").oredict("dustTBP");
                NCPFElementDefinition dustProtactinium233 = builder.globalElement(new NCPFOredictElement("dustProtactinium233"), "Protactinium-233 Dust", "overhaul/item/protactinium_dust").build().definition;
                builder.globalElement(new NCPFLegacyItemElement("nuclearcraft:fission_dust:4"), "Protactinium-233 Dust", "overhaul/item/protactinium_dust").oredict("dustProtactinium233");
                NCPFElementDefinition dustPolonium = builder.globalElement(new NCPFOredictElement("dustPolonium"), "Polonium Dust", "overhaul/item/polonium_dust").build().definition;
                builder.globalElement(new NCPFLegacyItemElement("nuclearcraft:fission_dust:2"), "Polonium Dust", "overhaul/item/polonium_dust").oredict("dustPolonium");
                builder.irradiatorRecipe(new NCPFListElement(new NCPFOredictElement("ingotThorium"), new NCPFOredictElement("dustThorium")), "Thorium", "overhaul/item/thorium_ingust", dustTBP, (float)irrEff.getDouble(0), (float)irrHeat.getDouble(0)).legacy("nuclearcraft:dust:3").legacy("Thorium Dust");
                builder.irradiatorRecipe(new NCPFListElement(new NCPFOredictElement("ingotTBP"), new NCPFOredictElement("dustTBP")), "Protactinium-Enriched Thorium", "overhaul/item/protactinium_enriched_thorium_dust", dustProtactinium233, (float)irrEff.getDouble(1), (float)irrHeat.getDouble(1)).legacy("nuclearcraft:fission_dust:3").legacy("Protactinium-Enriched Thorium Dust");
                builder.irradiatorRecipe(new NCPFListElement(new NCPFOredictElement("ingotBismuth"), new NCPFOredictElement("dustBismuth")), "Bismuth", "overhaul/item/bismuth_dust", dustPolonium, (float)irrEff.getDouble(2), (float)irrHeat.getDouble(2)).legacy("nuclearcraft:fission_dust:0").legacy("Bismuth Dust");
                NCPFElementDefinition hps = builder.globalElement(builder.legacyFluid("high_pressure_steam").build(), "High Pressure Steam", "fluids/hps").build().definition;
                builder.coolantRecipe(new NCPFListElement(new NCPFLegacyFluidElement("water"), new NCPFLegacyFluidElement("condensate_water")), "Water", "fluids/water", hps, 64, 1, 4).getOrCreateModule(LegacyNamesModule::new).legacyNames.add("water");;
                builder.coolantRecipe("preheated_water", "Preheated Water", "fluids/preheated_water", hps, 32, 1, 4);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "thorium", null, "TBU Oxide", "TBU Nitride", "TBU-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "uranium", null, "LEU-233 Oxide", "LEU-233 Nitride", "LEU-233-Zirconium Alloy", null, null, "HEU-233 Oxide", "HEU-233 Nitride", "HEU-233-Zirconium Alloy", null, null, "LEU-235 Oxide", "LEU-235 Nitride", "LEU-235-Zirconium Alloy", null, null, "HEU-235 Oxide", "HEU-235 Nitride", "HEU-235-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "neptunium", null, "LEN-236 Oxide", "LEN-236 Nitride", "LEN-236-Zirconium Alloy", null, null, "HEN-236 Oxide", "HEN-236 Nitride", "HEN-236-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "plutonium", null, "LEP-239 Oxide", "LEP-239 Nitride", "LEP-239-Zirconium Alloy", null, null, "HEP-239 Oxide", "HEP-239 Nitride", "HEP-239-Zirconium Alloy", null, null, "LEP-241 Oxide", "LEP-241 Nitride", "LEP-241-Zirconium Alloy", null, null, "HEP-241 Oxide", "HEP-241 Nitride", "HEP-241-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "mixed", null, "MOX-239", "MNI-239", "MZA-239", null, null, "MOX-241", "MNI-241", "MZA-241", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "americium", null, "LEA-242 Oxide", "LEA-242 Nitride", "LEA-242-Zirconium Alloy", null, null, "HEA-242 Oxide", "HEA-242 Nitride", "HEA-242-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "curium", null, "LECm-243 Oxide", "LECm-243 Nitride", "LECm-243-Zirconium Alloy", null, null, "HECm-243 Oxide", "HECm-243 Nitride", "HECm-243-Zirconium Alloy", null, null, "LECm-245 Oxide", "LECm-245 Nitride", "LECm-245-Zirconium Alloy", null, null, "HECm-245 Oxide", "HECm-245 Nitride", "HECm-245-Zirconium Alloy", null, null, "LECm-247 Oxide", "LECm-247 Nitride", "LECm-247-Zirconium Alloy", null, null, "HECm-247 Oxide", "HECm-247 Nitride", "HECm-247-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "berkelium", null, "LEB-248 Oxide", "LEB-248 Nitride", "LEB-248-Zirconium Alloy", null, null, "HEB-248 Oxide", "HEB-248 Nitride", "HEB-248-Zirconium Alloy", null);
                addSFRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "californium", null, "LECf-249 Oxide", "LECf-249 Nitride", "LECf-249-Zirconium Alloy", null, null, "HECf-249 Oxide", "HECf-249 Nitride", "HECf-249-Zirconium Alloy", null, null, "LECf-251 Oxide", "LECf-251 Nitride", "LECf-251-Zirconium Alloy", null, null, "HECf-251 Oxide", "HECf-251 Nitride", "HECf-251-Zirconium Alloy", null);
                builder.globalElement(builder.legacyBlock("nuclearcraft:ingot_block:8").blockstate("type", "graphite").build(), "Graphite Block", "overhaul/graphite").tag("blockGraphite");
                builder.globalElement(builder.legacyBlock("nuclearcraft:ingot_block:9").blockstate("type", "beryllium").build(), "Beryllium Block", "overhaul/beryllium").tag("blockBeryllium");
                builder.globalElement(builder.legacyItem("nuclearcraft:ingot:3").build(), "Thorium Ingot", "overhaul/item/thorium_ingot").tag("ingotThorium");
                builder.globalElement(builder.legacyItem("nuclearcraft:dust:3").build(), "Thorium Dust", "overhaul/item/thorium_dust").tag("dustThorium");
                builder.globalElement(builder.legacyItem("nuclearcraft:fission_dust:0").build(), "Bismuth Dust", "overhaul/item/bismuth_dust").tag("dustBismuth");
                ncpf.setConfiguration(builder.build());
            }

            // MSR
            {
                OverhaulMSRConfigurationBuilder builder = new OverhaulMSRConfigurationBuilder("NuclearCraft", "Unknown");
                builder.block("nuclearcraft:salt_fission_controller", "Molten Salt Fission Controller", "overhaul/msr/controller").controller();
                builder.block("nuclearcraft:fission_monitor", "Fission Monitor", "overhaul/monitor").casing(false);
                builder.block("nuclearcraft:fission_source_manager", "Fission Source Manager", "overhaul/source_manager").casing(false);
                builder.block("nuclearcraft:fission_shield_manager", "Fission Shield Manager", "overhaul/shield_manager").casing(false);
                builder.block("nuclearcraft:fission_computer_port", "Fission Computer Port", "overhaul/computer_port").casing(false);
                builder.block("nuclearcraft:fission_casing", "Reactor Casing", "overhaul/casing").casing(true);
                builder.block("nuclearcraft:fission_glass", "Reactor Glass", "overhaul/glass").casing(false);
                builder.settings.coolingEfficiencyLeniency = fission.getInt("fission_cooling_efficiency_leniency");
                builder.settings.minSize = fission.getInt("fission_min_size");
                builder.settings.maxSize = fission.getInt("fission_max_size");
                builder.settings.neutronReach = fission.getInt("fission_neutron_reach");
                builder.settings.sparsityPenaltyMultiplier = (float)sparsity.getDouble(0);
                builder.settings.sparsityPenaltyThreshold = (float)sparsity.getDouble(1);
                builder.block("nuclearcraft:fission_source:0", "Ra-Be Neutron Source", "overhaul/ra-be").blockstate("type", "radium_beryllium").source((float)sourceEfficiency.getDouble(0));
                builder.block("nuclearcraft:fission_source:1", "Po-Be Neutron Source", "overhaul/po-be").blockstate("type", "polonium_beryllium").source((float)sourceEfficiency.getDouble(1));
                builder.block("nuclearcraft:fission_source:2", "Cf-252 Neutron Source", "overhaul/cf-252").blockstate("type", "californium").source((float)sourceEfficiency.getDouble(2));
                ConfigList coolingRates = fission.getConfigList("fission_heater_cooling_rate");
                ConfigList rules = fission.getConfigList("fission_heater_rule");
                OverhaulMSRConfigurationBuilder.BlockBuilder mstandard = builder.block("nuclearcraft:salt_fission_heater:0", "Standard Coolant Heater", "overhaul/msr/standard").blockstate("type", "standard").heater(rules.getString(0));
                builder.port(mstandard.block, "nuclearcraft:fission_heater_port:0", "Standard Coolant Heater Port (Input)", "overhaul/msr/port/standard", "Standard Coolant Heater Port (Output)", "overhaul/msr/port/output/standard", "standard");
                builder.heaterRecipe(mstandard.block, "nak", "Eutectic NAK Alloy", "overhaul/msr/coolant/nak", "nak_hot", "Hot Eutectic NaK Alloy", "overhaul/msr/coolant/hot/nak", 1, 1, coolingRates.getInt(0));
                OverhaulMSRConfigurationBuilder.BlockBuilder miron = builder.block("nuclearcraft:salt_fission_heater:1", "Iron Coolant Heater", "overhaul/msr/iron").blockstate("type", "iron").heater(rules.getString(1));
                builder.port(miron.block, "nuclearcraft:fission_heater_port:1", "Iron Coolant Heater Port (Input)", "overhaul/msr/port/iron", "Iron Coolant Heater Port (Output)", "overhaul/msr/port/output/iron", "iron");
                builder.heaterRecipe(miron.block, "iron_nak", "Eutectic NaK-Iron Mixture", "overhaul/msr/coolant/iron", "iron_nak_hot", "Hot Eutectic NaK-Iron Mixture", "overhaul/msr/coolant/hot/iron", 1, 1, coolingRates.getInt(1));
                OverhaulMSRConfigurationBuilder.BlockBuilder mredstone = builder.block("nuclearcraft:salt_fission_heater:2", "Redstone Coolant Heater", "overhaul/msr/redstone").blockstate("type", "redstone").heater(rules.getString(2));
                builder.port(mredstone.block, "nuclearcraft:fission_heater_port:2", "Redstone Coolant Heater Port (Input)", "overhaul/msr/port/redstone", "Redstone Coolant Heater Port (Output)", "overhaul/msr/port/output/redstone", "redstone");
                builder.heaterRecipe(mredstone.block, "redstone_nak", "Eutectic NaK-Redstone Mixture", "overhaul/msr/coolant/redstone", "redstone_nak_hot", "Hot Eutectic NaK-Redstone Mixture", "overhaul/msr/coolant/hot/redstone", 1, 1, coolingRates.getInt(2));
                OverhaulMSRConfigurationBuilder.BlockBuilder mquartz = builder.block("nuclearcraft:salt_fission_heater:3", "Quartz Coolant Heater", "overhaul/msr/quartz").blockstate("type", "quartz").heater(rules.getString(3));
                builder.port(mquartz.block, "nuclearcraft:fission_heater_port:3", "Quartz Coolant Heater Port (Input)", "overhaul/msr/port/quartz", "Quartz Coolant Heater Port (Output)", "overhaul/msr/port/output/quartz", "quartz");
                builder.heaterRecipe(mquartz.block, "quartz_nak", "Eutectic NaK-Quartz Mixture", "overhaul/msr/coolant/quartz", "quartz_nak_hot", "Hot Eutectic NaK-Quartz Mixture", "overhaul/msr/coolant/hot/quartz", 1, 1, coolingRates.getInt(3));
                OverhaulMSRConfigurationBuilder.BlockBuilder mobsidian = builder.block("nuclearcraft:salt_fission_heater:4", "Obsidian Coolant Heater", "overhaul/msr/obsidian").blockstate("type", "obsidian").heater(rules.getString(4));
                builder.port(mobsidian.block, "nuclearcraft:fission_heater_port:4", "Obsidian Coolant Heater Port (Input)", "overhaul/msr/port/obsidian", "Obsidian Coolant Heater Port (Output)", "overhaul/msr/port/output/obsidian", "obsidian");
                builder.heaterRecipe(mobsidian.block, "obsidian_nak", "Eutectic NaK-Obsidian Mixture", "overhaul/msr/coolant/obsidian", "obsidian_nak_hot", "Hot Eutectic NaK-Obsidian Mixture", "overhaul/msr/coolant/hot/obsidian", 1, 1, coolingRates.getInt(4));
                OverhaulMSRConfigurationBuilder.BlockBuilder mnetherBrick = builder.block("nuclearcraft:salt_fission_heater:5", "Nether Brick Coolant Heater", "overhaul/msr/nether brick").blockstate("type", "nether_brick").heater(rules.getString(5));
                builder.port(mnetherBrick.block, "nuclearcraft:fission_heater_port:5", "Nether Brick Coolant Heater Port (Input)", "overhaul/msr/port/nether_brick", "Nether Brick Coolant Heater Port (Output)", "overhaul/msr/port/output/nether_brick", "nether_brick");
                builder.heaterRecipe(mnetherBrick.block, "nether_brick_nak", "Eutectic NaK-Nether Brick Mixture", "overhaul/msr/coolant/nether_brick", "nether_brick_nak_hot", "Hot Eutectic NaK-Nether Brick Mixture", "overhaul/msr/coolant/hot/nether_brick", 1, 1, coolingRates.getInt(5));
                OverhaulMSRConfigurationBuilder.BlockBuilder mglowstone = builder.block("nuclearcraft:salt_fission_heater:6", "Glowstone Coolant Heater", "overhaul/msr/glowstone").blockstate("type", "glowstone").heater(rules.getString(6));
                builder.port(mglowstone.block, "nuclearcraft:fission_heater_port:6", "Glowstone Coolant Heater Port (Input)", "overhaul/msr/port/glowstone", "Glowstone Coolant Heater Port (Output)", "overhaul/msr/port/output/glowstone", "glowstone");
                builder.heaterRecipe(mglowstone.block, "glowstone_nak", "Eutectic NaK-Glowstone Mixture", "overhaul/msr/coolant/glowstone", "glowstone_nak_hot", "Hot Eutectic NaK-Glowstone Mixture", "overhaul/msr/coolant/hot/glowstone", 1, 1, coolingRates.getInt(6));
                OverhaulMSRConfigurationBuilder.BlockBuilder mlapis = builder.block("nuclearcraft:salt_fission_heater:7", "Lapis Coolant Heater", "overhaul/msr/lapis").blockstate("type", "lapis").heater(rules.getString(7));
                builder.port(mlapis.block, "nuclearcraft:fission_heater_port:7", "Lapis Coolant Heater Port (Input)", "overhaul/msr/port/lapis", "Lapis Coolant Heater Port (Output)", "overhaul/msr/port/output/lapis", "lapis");
                builder.heaterRecipe(mlapis.block, "lapis_nak", "Eutectic NaK-Lapis Mixture", "overhaul/msr/coolant/lapis", "lapis_nak_hot", "Hot Eutectic NaK-Lapis Mixture", "overhaul/msr/coolant/hot/lapis", 1, 1, coolingRates.getInt(7));
                OverhaulMSRConfigurationBuilder.BlockBuilder mgold = builder.block("nuclearcraft:salt_fission_heater:8", "Gold Coolant Heater", "overhaul/msr/gold").blockstate("type", "gold").heater(rules.getString(8));
                builder.port(mgold.block, "nuclearcraft:fission_heater_port:8", "Gold Coolant Heater Port (Input)", "overhaul/msr/port/gold", "Gold Coolant Heater Port (Output)", "overhaul/msr/port/output/gold", "gold");
                builder.heaterRecipe(mgold.block, "gold_nak", "Eutectic NaK-Gold Mixture", "overhaul/msr/coolant/gold", "gold_nak_hot", "Hot Eutectic NaK-Gold Mixture", "overhaul/msr/coolant/hot/gold", 1, 1, coolingRates.getInt(8));
                OverhaulMSRConfigurationBuilder.BlockBuilder mprismarine = builder.block("nuclearcraft:salt_fission_heater:9", "Prismarine Coolant Heater", "overhaul/msr/prismarine").blockstate("type", "prismarine").heater(rules.getString(9));
                builder.port(mprismarine.block, "nuclearcraft:fission_heater_port:9", "Prismarine Coolant Heater Port (Input)", "overhaul/msr/port/prismarine", "Prismarine Coolant Heater Port (Output)", "overhaul/msr/port/output/prismarine", "prismarine");
                builder.heaterRecipe(mprismarine.block, "prismarine_nak", "Eutectic NaK-Prismarine Mixture", "overhaul/msr/coolant/prismarine", "prismarine_nak_hot", "Hot Eutectic NaK-Prismarine Mixture", "overhaul/msr/coolant/hot/prismarine", 1, 1, coolingRates.getInt(9));
                OverhaulMSRConfigurationBuilder.BlockBuilder mslime = builder.block("nuclearcraft:salt_fission_heater:10", "Slime Coolant Heater", "overhaul/msr/slime").blockstate("type", "slime").heater(rules.getString(10));
                builder.port(mslime.block, "nuclearcraft:fission_heater_port:10", "Slime Coolant Heater Port (Input)", "overhaul/msr/port/slime", "Slime Coolant Heater Port (Output)", "overhaul/msr/port/output/slime", "slime");
                builder.heaterRecipe(mslime.block, "slime_nak", "Eutectic NaK-Slime Mixture", "overhaul/msr/coolant/slime", "slime_nak_hot", "Hot Eutectic NaK-Slime Mixture", "overhaul/msr/coolant/hot/slime", 1, 1, coolingRates.getInt(10));
                OverhaulMSRConfigurationBuilder.BlockBuilder mendStone = builder.block("nuclearcraft:salt_fission_heater:11", "End Stone Coolant Heater", "overhaul/msr/end stone").blockstate("type", "end_stone").heater(rules.getString(11));
                builder.port(mendStone.block, "nuclearcraft:fission_heater_port:11", "End Stone Coolant Heater Port (Input)", "overhaul/msr/port/end_stone", "End Stone Coolant Heater Port (Output)", "overhaul/msr/port/output/end_stone", "end_stone");
                builder.heaterRecipe(mendStone.block, "end_stone_nak", "Eutectic NaK-End Stone Mixture", "overhaul/msr/coolant/end_stone", "end_stone_nak_hot", "Hot Eutectic NaK-End Stone Mixture", "overhaul/msr/coolant/hot/end_stone", 1, 1, coolingRates.getInt(11));
                OverhaulMSRConfigurationBuilder.BlockBuilder mpurpur = builder.block("nuclearcraft:salt_fission_heater:12", "Purpur Coolant Heater", "overhaul/msr/purpur").blockstate("type", "purpur").heater(rules.getString(12));
                builder.port(mpurpur.block, "nuclearcraft:fission_heater_port:12", "Purpur Coolant Heater Port (Input)", "overhaul/msr/port/purpur", "Purpur Coolant Heater Port (Output)", "overhaul/msr/port/output/purpur", "purpur");
                builder.heaterRecipe(mpurpur.block, "purpur_nak", "Eutectic NaK-Purpur Mixture", "overhaul/msr/coolant/purpur", "purpur_nak_hot", "Hot Eutectic NaK-Purpur Mixture", "overhaul/msr/coolant/hot/purpur", 1, 1, coolingRates.getInt(12));
                OverhaulMSRConfigurationBuilder.BlockBuilder mdiamond = builder.block("nuclearcraft:salt_fission_heater:13", "Diamond Coolant Heater", "overhaul/msr/diamond").blockstate("type", "diamond").heater(rules.getString(13));
                builder.port(mdiamond.block, "nuclearcraft:fission_heater_port:13", "Diamond Coolant Heater Port (Input)", "overhaul/msr/port/diamond", "Diamond Coolant Heater Port (Output)", "overhaul/msr/port/output/diamond", "diamond");
                builder.heaterRecipe(mdiamond.block, "diamond_nak", "Eutectic NaK-Diamond Mixture", "overhaul/msr/coolant/diamond", "diamond_nak_hot", "Hot Eutectic NaK-Diamond Mixture", "overhaul/msr/coolant/hot/diamond", 1, 1, coolingRates.getInt(13));
                OverhaulMSRConfigurationBuilder.BlockBuilder memerald = builder.block("nuclearcraft:salt_fission_heater:14", "Emerald Coolant Heater", "overhaul/msr/emerald").blockstate("type", "emerald").heater(rules.getString(14));
                builder.port(memerald.block, "nuclearcraft:fission_heater_port:14", "Emerald Coolant Heater Port (Input)", "overhaul/msr/port/emerald", "Emerald Coolant Heater Port (Output)", "overhaul/msr/port/output/emerald", "emerald");
                builder.heaterRecipe(memerald.block, "emerald_nak", "Eutectic NaK-Emerald Mixture", "overhaul/msr/coolant/emerald", "emerald_nak_hot", "Hot Eutectic NaK-Emerald Mixture", "overhaul/msr/coolant/hot/emerald", 1, 1, coolingRates.getInt(14));
                OverhaulMSRConfigurationBuilder.BlockBuilder mcopper = builder.block("nuclearcraft:salt_fission_heater:15", "Copper Coolant Heater", "overhaul/msr/copper").blockstate("type", "copper").heater(rules.getString(15));
                builder.port(mcopper.block, "nuclearcraft:fission_heater_port:15", "Copper Coolant Heater Port (Input)", "overhaul/msr/port/copper", "Copper Coolant Heater Port (Output)", "overhaul/msr/port/output/copper", "copper");
                builder.heaterRecipe(mcopper.block, "copper_nak", "Eutectic NaK-Copper Mixture", "overhaul/msr/coolant/copper", "copper_nak_hot", "Hot Eutectic NaK-Copper Mixture", "overhaul/msr/coolant/hot/copper", 1, 1, coolingRates.getInt(15));
                OverhaulMSRConfigurationBuilder.BlockBuilder mtin = builder.block("nuclearcraft:salt_fission_heater2:0", "Tin Coolant Heater", "overhaul/msr/tin").blockstate("type", "tin").heater(rules.getString(16));
                builder.port(mtin.block, "nuclearcraft:fission_heater_port2:0", "Tin Coolant Heater Port (Input)", "overhaul/msr/port/tin", "Tin Coolant Heater Port (Output)", "overhaul/msr/port/output/tin", "tin");
                builder.heaterRecipe(mtin.block, "tin_nak", "Eutectic NaK-Tin Mixture", "overhaul/msr/coolant/tin", "tin_nak_hot", "Hot Eutectic NaK-Tin Mixture", "overhaul/msr/coolant/hot/tin", 1, 1, coolingRates.getInt(16));
                OverhaulMSRConfigurationBuilder.BlockBuilder mlead = builder.block("nuclearcraft:salt_fission_heater2:1", "Lead Coolant Heater", "overhaul/msr/lead").blockstate("type", "lead").heater(rules.getString(17));
                builder.port(mlead.block, "nuclearcraft:fission_heater_port2:1", "Lead Coolant Heater Port (Input)", "overhaul/msr/port/lead", "Lead Coolant Heater Port (Output)", "overhaul/msr/port/output/lead", "lead");
                builder.heaterRecipe(mlead.block, "lead_nak", "Eutectic NaK-Lead Mixture", "overhaul/msr/coolant/lead", "lead_nak_hot", "Hot Eutectic NaK-Lead Mixture", "overhaul/msr/coolant/hot/lead", 1, 1, coolingRates.getInt(17));
                OverhaulMSRConfigurationBuilder.BlockBuilder mboron = builder.block("nuclearcraft:salt_fission_heater2:2", "Boron Coolant Heater", "overhaul/msr/boron").blockstate("type", "boron").heater(rules.getString(18));
                builder.port(mboron.block, "nuclearcraft:fission_heater_port2:2", "Boron Coolant Heater Port (Input)", "overhaul/msr/port/boron", "Boron Coolant Heater Port (Output)", "overhaul/msr/port/output/boron", "boron");
                builder.heaterRecipe(mboron.block, "boron_nak", "Eutectic NaK-Boron Mixture", "overhaul/msr/coolant/boron", "boron_nak_hot", "Hot Eutectic NaK-Boron Mixture", "overhaul/msr/coolant/hot/boron", 1, 1, coolingRates.getInt(18));
                OverhaulMSRConfigurationBuilder.BlockBuilder mlithium = builder.block("nuclearcraft:salt_fission_heater2:3", "Lithium Coolant Heater", "overhaul/msr/lithium").blockstate("type", "lithium").heater(rules.getString(19));
                builder.port(mlithium.block, "nuclearcraft:fission_heater_port2:3", "Lithium Coolant Heater Port (Input)", "overhaul/msr/port/lithium", "Lithium Coolant Heater Port (Output)", "overhaul/msr/port/output/lithium", "lithium");
                builder.heaterRecipe(mlithium.block, "lithium_nak", "Eutectic NaK-Lithium Mixture", "overhaul/msr/coolant/lithium", "lithium_nak_hot", "Hot Eutectic NaK-Lithium Mixture", "overhaul/msr/coolant/hot/lithium", 1, 1, coolingRates.getInt(19));
                OverhaulMSRConfigurationBuilder.BlockBuilder mmagnesium = builder.block("nuclearcraft:salt_fission_heater2:4", "Magnesium Coolant Heater", "overhaul/msr/magnesium").blockstate("type", "magnesium").heater(rules.getString(20));
                builder.port(mmagnesium.block, "nuclearcraft:fission_heater_port2:4", "Magnesium Coolant Heater Port (Input)", "overhaul/msr/port/magnesium", "Magnesium Coolant Heater Port (Output)", "overhaul/msr/port/output/magnesium", "magnesium");
                builder.heaterRecipe(mmagnesium.block, "magnesium_nak", "Eutectic NaK-Magnesium Mixture", "overhaul/msr/coolant/magnesium", "magnesium_nak_hot", "Hot Eutectic NaK-Magnesium Mixture", "overhaul/msr/coolant/hot/magnesium", 1, 1, coolingRates.getInt(20));
                OverhaulMSRConfigurationBuilder.BlockBuilder mmanganese = builder.block("nuclearcraft:salt_fission_heater2:5", "Manganese Coolant Heater", "overhaul/msr/manganese").blockstate("type", "manganese").heater(rules.getString(21));
                builder.port(mmanganese.block, "nuclearcraft:fission_heater_port2:5", "Manganese Coolant Heater Port (Input)", "overhaul/msr/port/manganese", "Manganese Coolant Heater Port (Output)", "overhaul/msr/port/output/manganese", "manganese");
                builder.heaterRecipe(mmanganese.block, "manganese_nak", "Eutectic NaK-Manganese Mixture", "overhaul/msr/coolant/manganese", "manganese_nak_hot", "Hot Eutectic NaK-Manganese Mixture", "overhaul/msr/coolant/hot/manganese", 1, 1, coolingRates.getInt(21));
                OverhaulMSRConfigurationBuilder.BlockBuilder maluminum = builder.block("nuclearcraft:salt_fission_heater2:6", "Aluminum Coolant Heater", "overhaul/msr/aluminum").blockstate("type", "aluminum").heater(rules.getString(22));
                builder.port(maluminum.block, "nuclearcraft:fission_heater_port2:6", "Aluminum Coolant Heater Port (Input)", "overhaul/msr/port/aluminum", "Aluminum Coolant Heater Port (Output)", "overhaul/msr/port/output/aluminum", "aluminum");
                builder.heaterRecipe(maluminum.block, "aluminum_nak", "Eutectic NaK-Aluminum Mixture", "overhaul/msr/coolant/aluminum", "aluminum_nak_hot", "Hot Eutectic NaK-Aluminum Mixture", "overhaul/msr/coolant/hot/aluminum", 1, 1, coolingRates.getInt(22));
                OverhaulMSRConfigurationBuilder.BlockBuilder msilver = builder.block("nuclearcraft:salt_fission_heater2:7", "Silver Coolant Heater", "overhaul/msr/silver").blockstate("type", "silver").heater(rules.getString(23));
                builder.port(msilver.block, "nuclearcraft:fission_heater_port2:7", "Silver Coolant Heater Port (Input)", "overhaul/msr/port/silver", "Silver Coolant Heater Port (Output)", "overhaul/msr/port/output/silver", "silver");
                builder.heaterRecipe(msilver.block, "silver_nak", "Eutectic NaK-Silver Mixture", "overhaul/msr/coolant/silver", "silver_nak_hot", "Hot Eutectic NaK-Silver Mixture", "overhaul/msr/coolant/hot/silver", 1, 1, coolingRates.getInt(23));
                OverhaulMSRConfigurationBuilder.BlockBuilder mfluorite = builder.block("nuclearcraft:salt_fission_heater2:8", "Fluorite Coolant Heater", "overhaul/msr/fluorite").blockstate("type", "fluorite").heater(rules.getString(24));
                builder.port(mfluorite.block, "nuclearcraft:fission_heater_port2:8", "Fluorite Coolant Heater Port (Input)", "overhaul/msr/port/fluorite", "Fluorite Coolant Heater Port (Output)", "overhaul/msr/port/output/fluorite", "fluorite");
                builder.heaterRecipe(mfluorite.block, "fluorite_nak", "Eutectic NaK-Fluorite Mixture", "overhaul/msr/coolant/fluorite", "fluorite_nak_hot", "Hot Eutectic NaK-Fluorite Mixture", "overhaul/msr/coolant/hot/fluorite", 1, 1, coolingRates.getInt(24));
                OverhaulMSRConfigurationBuilder.BlockBuilder mvilliaumite = builder.block("nuclearcraft:salt_fission_heater2:9", "Villiaumite Coolant Heater", "overhaul/msr/villiaumite").blockstate("type", "villiaumite").heater(rules.getString(25));
                builder.port(mvilliaumite.block, "nuclearcraft:fission_heater_port2:9", "Villiaumite Coolant Heater Port (Input)", "overhaul/msr/port/villiaumite", "Villiaumite Coolant Heater Port (Output)", "overhaul/msr/port/output/villiaumite", "villiaumite");
                builder.heaterRecipe(mvilliaumite.block, "villiaumite_nak", "Eutectic NaK-Villiaumite Mixture", "overhaul/msr/coolant/villiaumite", "villiaumite_nak_hot", "Hot Eutectic NaK-Villiaumite Mixture", "overhaul/msr/coolant/hot/villiaumite", 1, 1, coolingRates.getInt(25));
                OverhaulMSRConfigurationBuilder.BlockBuilder mcarobbiite = builder.block("nuclearcraft:salt_fission_heater2:10", "Carobbiite Coolant Heater", "overhaul/msr/carobbiite").blockstate("type", "carobbiite").heater(rules.getString(26));
                builder.port(mcarobbiite.block, "nuclearcraft:fission_heater_port2:10", "Carobbiite Coolant Heater Port (Input)", "overhaul/msr/port/carobbiite", "Carobbiite Coolant Heater Port (Output)", "overhaul/msr/port/output/carobbiite", "carobbiite");
                builder.heaterRecipe(mcarobbiite.block, "carobbiite_nak", "Eutectic NaK-Carobbiite Mixture", "overhaul/msr/coolant/carobbiite", "carobbiite_nak_hot", "Hot Eutectic NaK-Carobbiite Mixture", "overhaul/msr/coolant/hot/carobbiite", 1, 1, coolingRates.getInt(26));
                OverhaulMSRConfigurationBuilder.BlockBuilder marsenic = builder.block("nuclearcraft:salt_fission_heater2:11", "Arsenic Coolant Heater", "overhaul/msr/arsenic").blockstate("type", "arsenic").heater(rules.getString(27));
                builder.port(marsenic.block, "nuclearcraft:fission_heater_port2:11", "Arsenic Coolant Heater Port (Input)", "overhaul/msr/port/arsenic", "Arsenic Coolant Heater Port (Output)", "overhaul/msr/port/output/arsenic", "arsenic");
                builder.heaterRecipe(marsenic.block, "arsenic_nak", "Eutectic NaK-Arsenic Mixture", "overhaul/msr/coolant/arsenic", "arsenic_nak_hot", "Hot Eutectic NaK-Arsenic Mixture", "overhaul/msr/coolant/hot/arsenic", 1, 1, coolingRates.getInt(27));
                OverhaulMSRConfigurationBuilder.BlockBuilder mnitrogen = builder.block("nuclearcraft:salt_fission_heater2:12", "Liquid Nitrogen Coolant Heater", "overhaul/msr/nitrogen").blockstate("type", "liquid_nitrogen").heater(rules.getString(28));
                builder.port(mnitrogen.block, "nuclearcraft:fission_heater_port2:12", "Liquid Nitrogen Coolant Heater Port (Input)", "overhaul/msr/port/nitrogen", "Liquid Nitrogen Coolant Heater Port (Output)", "overhaul/msr/port/output/nitrogen", "liquid_nitrogen");
                builder.heaterRecipe(mnitrogen.block, "liquid_nitrogen_nak", "Eutectic NaK-Nitrogen Mixture", "overhaul/msr/coolant/nitrogen", "liquid_nitrogen_nak_hot", "Hot Eutectic NaK-Nitrogen Mixture", "overhaul/msr/coolant/hot/nitrogen", 1, 1, coolingRates.getInt(28));
                OverhaulMSRConfigurationBuilder.BlockBuilder mhelium = builder.block("nuclearcraft:salt_fission_heater2:13", "Liquid Helium Coolant Heater", "overhaul/msr/helium").blockstate("type", "liquid_helium").heater(rules.getString(29));
                builder.port(mhelium.block, "nuclearcraft:fission_heater_port2:13", "Liquid Helium Coolant Heater Port (Input)", "overhaul/msr/port/helium", "Liquid Helium Coolant Heater Port (Output)", "overhaul/msr/port/output/helium", "liquid_helium");
                builder.heaterRecipe(mhelium.block, "liquid_helium_nak", "Eutectic NaK-Helium Mixture", "overhaul/msr/coolant/helium", "liquid_helium_nak_hot", "Hot Eutectic NaK-Helium Mixture", "overhaul/msr/coolant/hot/helium", 1, 1, coolingRates.getInt(29));
                OverhaulMSRConfigurationBuilder.BlockBuilder menderium = builder.block("nuclearcraft:salt_fission_heater2:14", "Enderium Coolant Heater", "overhaul/msr/enderium").blockstate("type", "enderium").heater(rules.getString(30));
                builder.port(menderium.block, "nuclearcraft:fission_heater_port2:14", "Enderium Coolant Heater Port (Input)", "overhaul/msr/port/enderium", "Enderium Coolant Heater Port (Output)", "overhaul/msr/port/output/enderium", "enderium");
                builder.heaterRecipe(menderium.block, "enderium_nak", "Eutectic NaK-Enderium Mixture", "overhaul/msr/coolant/enderium", "enderium_nak_hot", "Hot Eutectic NaK-Enderium Mixture", "overhaul/msr/coolant/hot/enderium", 1, 1, coolingRates.getInt(30));
                OverhaulMSRConfigurationBuilder.BlockBuilder mcryotheum = builder.block("nuclearcraft:salt_fission_heater2:15", "Cryotheum Coolant Heater", "overhaul/msr/cryotheum").blockstate("type", "cryotheum").heater(rules.getString(31));
                builder.port(mcryotheum.block, "nuclearcraft:fission_heater_port2:15", "Cryotheum Coolant Heater Port (Input)", "overhaul/msr/port/cryotheum", "Cryotheum Coolant Heater Port (Output)", "overhaul/msr/port/output/cryotheum", "cryotheum");
                builder.heaterRecipe(mcryotheum.block, "cryotheum_nak", "Eutectic NaK-Cryotheum Mixture", "overhaul/msr/coolant/cryotheum", "cryotheum_nak_hot", "Hot Eutectic NaK-Cryotheum Mixture", "overhaul/msr/coolant/hot/cryotheum", 1, 1, coolingRates.getInt(31));
                OverhaulMSRConfigurationBuilder.BlockBuilder vessel = builder.block("nuclearcraft:salt_fission_vessel", "Fuel Vessel", "overhaul/msr/vessel").vessel();
                builder.port(vessel.block, "nuclearcraft:fission_vessel_port", "Fuel Vessel Port (Input)", "overhaul/msr/vessel_port_input", "Fuel Vessel Port (Output)", "overhaul/msr/vessel_port_output", null);
                net.ncplanner.plannerator.planner.ncpf.configuration.overhaulMSR.BlockElement mirradiator = builder.block("nuclearcraft:fission_irradiator", "Neutron Irradiator", "overhaul/irradiator").irradiator().block;
                builder.port(mirradiator, "nuclearcraft:fission_irradiator_port", "Neutron Irradiator Port (Input)", "overhaul/irradiator_port_input", "Neutron Irradiator Port (Output)", "overhaul/irradiator_port_output", null);
                builder.block("nuclearcraft:fission_conductor", "Conductor", "overhaul/conductor").conductor();
                builder.block(new NCPFOredictElement("blockGraphite"), "Graphite Moderator", "overhaul/graphite").moderator(fluxFac.getInt(0), (float)modEff.getDouble(0))
                    .legacy("nuclearcraft:ingot_block:8");
                builder.block(new NCPFOredictElement("blockBeryllium"), "Beryllium Moderator", "overhaul/beryllium").moderator(fluxFac.getInt(1), (float)modEff.getDouble(1))
                    .legacy("nuclearcraft:ingot_block:9");
                builder.block("nuclearcraft:heavy_water_moderator", "Heavy Water Moderator", "overhaul/heavy water").moderator(fluxFac.getInt(2), (float)modEff.getDouble(2));
                builder.block("nuclearcraft:fission_reflector:0", "Beryllium-Carbon Reflector", "overhaul/beryllium-carbon").blockstate("type", "beryllium_carbon").reflector((float)refEff.getDouble(0), (float)refRef.getDouble(0));
                builder.block("nuclearcraft:fission_reflector:1", "Lead-Steel Reflector", "overhaul/lead-steel").blockstate("type", "lead_steel").reflector((float)refEff.getDouble(1), (float)refRef.getDouble(1));
                builder.shield("nuclearcraft:fission_shield:0", "boron_silver", "Boron-Silver Neutron Shield", "overhaul/boron-silver", "overhaul/boron-silver_closed", (int)shieldHeat.getDouble(0), (float)shieldEff.getDouble(0));
                NCPFElementDefinition mdustTBP = builder.globalElement(new NCPFOredictElement("dustTBP"), "Protactinium-Enriched Thorium Dust", "overhaul/item/protactinium_enriched_thorium_dust").build().definition;
                builder.globalElement(new NCPFLegacyItemElement("nuclearcraft:fission_dust:3"), "Protactinium-Enriched Thorium Dust", "overhaul/item/protactinium_enriched_thorium_dust").oredict("dustTBP");
                NCPFElementDefinition mdustProtactinium233 = builder.globalElement(new NCPFOredictElement("dustProtactinium233"), "Protactinium-233 Dust", "overhaul/item/protactinium_dust").build().definition;
                builder.globalElement(new NCPFLegacyItemElement("nuclearcraft:fission_dust:4"), "Protactinium-233 Dust", "overhaul/item/protactinium_dust").oredict("dustProtactinium233");
                NCPFElementDefinition mdustPolonium = builder.globalElement(new NCPFOredictElement("dustPolonium"), "Polonium Dust", "overhaul/item/polonium_dust").build().definition;
                builder.globalElement(new NCPFLegacyItemElement("nuclearcraft:fission_dust:2"), "Polonium Dust", "overhaul/item/polonium_dust").oredict("dustPolonium");
                builder.irradiatorRecipe(new NCPFListElement(new NCPFOredictElement("ingotThorium"), new NCPFOredictElement("dustThorium")), "Thorium", "overhaul/item/thorium_ingust", mdustTBP, (float)irrEff.getDouble(0), (float)irrHeat.getDouble(0)).legacy("nuclearcraft:dust:3").legacy("Thorium Dust");
                builder.irradiatorRecipe(new NCPFListElement(new NCPFOredictElement("ingotTBP"), new NCPFOredictElement("dustTBP")), "Protactinium-Enriched Thorium", "overhaul/item/protactinium_enriched_thorium_dust", mdustProtactinium233, (float)irrEff.getDouble(1), (float)irrHeat.getDouble(1)).legacy("nuclearcraft:fission_dust:3").legacy("Protactinium-Enriched Thorium Dust");
                builder.irradiatorRecipe(new NCPFListElement(new NCPFOredictElement("ingotBismuth"), new NCPFOredictElement("dustBismuth")), "Bismuth", "overhaul/item/bismuth_dust", mdustPolonium, (float)irrEff.getDouble(2), (float)irrHeat.getDouble(2)).legacy("nuclearcraft:fission_dust:0").legacy("Bismuth Dust");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "thorium", null, null, null, null, "TBU Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "uranium", null, null, null, null, "LEU-233 Fluoride", null, null, null, null, "HEU-233 Fluoride", null, null, null, null, "LEU-235 Fluoride", null, null, null, null, "HEU-235 Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "neptunium", null, null, null, null, "LEN-236 Fluoride", null, null, null, null, "HEN-236 Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "plutonium", null, null, null, null, "LEP-239 Fluoride", null, null, null, null, "HEP-239 Fluoride", null, null, null, null, "LEP-241 Fluoride", null, null, null, null, "HEP-241 Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "mixed", null, null, null, null, "MF4-239", null, null, null, null, "MF4-241");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "americium", null, null, null, null, "LEA-242 Fluoride", null, null, null, null, "HEA-242 Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "curium", null, null, null, null, "LECm-243 Fluoride", null, null, null, null, "HECm-243 Fluoride", null, null, null, null, "LECm-245 Fluoride", null, null, null, null, "HECm-245 Fluoride", null, null, null, null, "LECm-247 Fluoride", null, null, null, null, "HECm-247 Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "berkelium", null, null, null, null, "LEB-248 Fluoride", null, null, null, null, "HEB-248 Fluoride");
                addMSRFuels(builder, fission, fuelTimeMult, fuelHeatMult, fuelEfficiencyMult, "californium", null, null, null, null, "LECf-249 Fluoride", null, null, null, null, "HECf-249 Fluoride", null, null, null, null, "LECf-251 Fluoride", null, null, null, null, "HECf-251 Fluoride");
                builder.globalElement(builder.legacyBlock("nuclearcraft:ingot_block:8").blockstate("type", "graphite").build(), "Graphite Block", "overhaul/graphite").tag("blockGraphite");
                builder.globalElement(builder.legacyBlock("nuclearcraft:ingot_block:9").blockstate("type", "beryllium").build(), "Beryllium Block", "overhaul/beryllium").tag("blockBeryllium");
                builder.globalElement(builder.legacyItem("nuclearcraft:ingot:3").build(), "Thorium Ingot", "overhaul/item/thorium_ingot").tag("ingotThorium");
                builder.globalElement(builder.legacyItem("nuclearcraft:dust:3").build(), "Thorium Dust", "overhaul/item/thorium_dust").tag("dustThorium");
                builder.globalElement(builder.legacyItem("nuclearcraft:fission_dust:0").build(), "Bismuth Dust", "overhaul/item/bismuth_dust").tag("dustBismuth");
                ncpf.setConfiguration(builder.build());
            }
        }

        // Turbine
        {
            Config turbine = config.get("turbine");

            OverhaulTurbineConfigurationBuilder builder = new OverhaulTurbineConfigurationBuilder("NuclearCraft", "Unknown");
            builder.block("nuclearcraft:turbine_controller", "Turbine Controller", "overhaul/turbine/controller").controller();
            builder.block("nuclearcraft:turbine_computer_port", "Turbine Computer Port", "overhaul/turbine/computer_port").casing(false);
            builder.block("nuclearcraft:turbine_redstone_port", "Turbine Redstone Port", "overhaul/turbine/redstone_port").casing(false);
            builder.block("nuclearcraft:turbine_casing", "Turbine Casing", "overhaul/turbine/casing").casing(true);
            builder.block("nuclearcraft:turbine_glass", "Turbine Glass", "overhaul/turbine/glass").casing(false);
            builder.block("nuclearcraft:turbine_inlet", "Fluid Inlet", "overhaul/turbine/inlet").inlet();
            builder.block("nuclearcraft:turbine_outlet", "Fluid Outlet", "overhaul/turbine/outlet").outlet();
            builder.settings.fluidPerBlade = turbine.getInt("turbine_mb_per_blade");
            builder.settings.minLength = turbine.getInt("turbine_min_size");
            builder.settings.minWidth = Math.max(3, turbine.getInt("turbine_min_size"));
            builder.settings.maxSize = turbine.getInt("turbine_max_size");
            ConfigList effLenParams = turbine.getConfigList("turbine_throughput_leniency_params");
            builder.settings.throughputEfficiencyLeniencyMultiplier = (float)effLenParams.getDouble(0);
            builder.settings.throughputEfficiencyLeniencyThreshold = (float)effLenParams.getDouble(1);
            builder.settings.throughputFactor = (float)turbine.getDouble("turbine_tension_throughput_factor");
            builder.settings.powerBonus = (float)turbine.getDouble("turbine_power_bonus_multiplier");
            ConfigList bladeEffs = turbine.getConfigList("turbine_blade_efficiency");
            ConfigList bladeExps = turbine.getConfigList("turbine_blade_expansion");
            builder.block("nuclearcraft:turbine_rotor_blade_steel", "Steel Rotor Blade", "overhaul/turbine/steel").blade((float)bladeEffs.getDouble(0), (float)bladeExps.getDouble(0));
            builder.block("nuclearcraft:turbine_rotor_blade_extreme", "Extreme Alloy Rotor Blade", "overhaul/turbine/extreme").blade((float)bladeEffs.getDouble(1), (float)bladeExps.getDouble(1));
            builder.block("nuclearcraft:turbine_rotor_blade_sic_sic_cmc", "SiC-SiC CMC Rotor Blade", "overhaul/turbine/sic").blade((float)bladeEffs.getDouble(2), (float)bladeExps.getDouble(2));
            builder.block("nuclearcraft:turbine_rotor_stator", "Rotor Stator", "overhaul/turbine/stator").stator((float)turbine.getDouble("turbine_stator_expansion"));
            ConfigList coilEffs = turbine.getConfigList("turbine_coil_conductivity");
            ConfigList coilRules = turbine.getConfigList("turbine_coil_rule");
            builder.block("nuclearcraft:turbine_dynamo_coil:0", "Magnesium Dynamo Coil", "overhaul/turbine/magnesium").blockstate("type", "magnesium").coil((float)coilEffs.getDouble(0), coilRules.getString(0));
            builder.block("nuclearcraft:turbine_dynamo_coil:1", "Beryllium Dynamo Coil", "overhaul/turbine/beryllium").blockstate("type", "beryllium").coil((float)coilEffs.getDouble(1), coilRules.getString(1));
            builder.block("nuclearcraft:turbine_dynamo_coil:2", "Aluminum Dynamo Coil", "overhaul/turbine/aluminum").blockstate("type", "aluminum").coil((float)coilEffs.getDouble(2), coilRules.getString(2));
            builder.block("nuclearcraft:turbine_dynamo_coil:3", "Gold Dynamo Coil", "overhaul/turbine/gold").blockstate("type", "gold").coil((float)coilEffs.getDouble(3), coilRules.getString(3));
            builder.block("nuclearcraft:turbine_dynamo_coil:4", "Copper Dynamo Coil", "overhaul/turbine/copper").blockstate("type", "copper").coil((float)coilEffs.getDouble(4), coilRules.getString(4));
            builder.block("nuclearcraft:turbine_dynamo_coil:5", "Silver Dynamo Coil", "overhaul/turbine/silver").blockstate("type", "silver").coil((float)coilEffs.getDouble(5), coilRules.getString(5));
            builder.block("nuclearcraft:turbine_coil_connector", "Dynamo Coil Connector", "overhaul/turbine/connector").connector(turbine.getConfigList("turbine_connector_rule").getString(0));
            builder.block("nuclearcraft:turbine_rotor_bearing", "Rotor Bearing", "overhaul/turbine/bearing").bearing();
            builder.block("nuclearcraft:turbine_rotor_shaft", "Rotor Shaft", "overhaul/turbine/shaft").shaft();
            ConfigList rPows = turbine.getConfigList("turbine_power_per_mb");
            ConfigList rCoeffs = turbine.getConfigList("turbine_expansion_level");
            NCPFElementDefinition exhaust = builder.globalElement(builder.legacyFluid("exhaust_steam").build(), "Exhaust Steam", "fluids/exhaust_steam").build().definition;
            NCPFElementDefinition lqs = builder.globalElement(builder.legacyFluid("low_quality_steam").build(), "Low Quality Steam", "fluids/lqs").build().definition;
            builder.recipe("high_pressure_steam", "High Pressure Steam", "fluids/hps", exhaust, rPows.getDouble(0), rCoeffs.getDouble(0), 1, 4);
            builder.recipe("low_pressure_steam", "Low Pressure Steam", "fluids/lps", lqs, rPows.getDouble(1), rCoeffs.getDouble(1), 1, 2);
            builder.recipe("steam", "Steam", "fluids/steam", lqs, rPows.getDouble(2), rCoeffs.getDouble(2), 1, 2);
            ncpf.setConfiguration(builder.build());
        }

        // Condenser (uses heat_exchanger config section)
        {
            Config hx = config.get("heat_exchanger");
            if(hx!=null){
                OverhaulCondenserConfigurationBuilder condenser = new OverhaulCondenserConfigurationBuilder("NuclearCraft", "Unknown");
                condenser.settings.minSize = hx.getInt("heat_exchanger_min_size", 1);
                condenser.settings.maxSize = hx.getInt("heat_exchanger_max_size", 24);
                condenser.settings.lmtd = hx.getBoolean("heat_exchanger_lmtd", false);
                ConfigList coeffs = hx.getConfigList("heat_exchanger_heat_transfer_coefficient");
                double cCopper = coeffs!=null&&coeffs.size()>0?coeffs.getDouble(0):16;
                double cHardCarbon = coeffs!=null&&coeffs.size()>1?coeffs.getDouble(1):24;
                double cThermo = coeffs!=null&&coeffs.size()>2?coeffs.getDouble(2):32;

                condenser.block("nuclearcraft:heat_exchanger_casing", "Heat Exchanger Casing", "overhaul/condenser/casing").casing(true);
                condenser.block("nuclearcraft:heat_exchanger_glass", "Heat Exchanger Glass", "overhaul/condenser/glass").casing(false);
                condenser.block("nuclearcraft:condenser_controller", "Condenser Controller", "overhaul/condenser/controller").controller();
                OverhaulCondenserConfigurationBuilder.BlockBuilder inlet = condenser.block("nuclearcraft:heat_exchanger_inlet", "Heat Exchanger Fluid Inlet", "overhaul/condenser/inlet").inlet();
                condenser.block("nuclearcraft:heat_exchanger_outlet", "Heat Exchanger Fluid Outlet", "overhaul/condenser/outlet").outlet();
                condenser.block("nuclearcraft:heat_exchanger_redstone_port", "Heat Exchanger Redstone Port", "overhaul/condenser/redstone_port").port();
                condenser.block("nuclearcraft:heat_exchanger_computer_port", "Heat Exchanger Computer Port", "overhaul/condenser/computer_port").port();
                condenser.block("nuclearcraft:heat_exchanger_tube_copper", "Copper Heat Exchanger Tube", "overhaul/condenser/tube_copper").tube(cCopper);
                condenser.block("nuclearcraft:heat_exchanger_tube_hard_carbon", "Hard Carbon Heat Exchanger Tube", "overhaul/condenser/tube_hard_carbon").tube(cHardCarbon);
                condenser.block("nuclearcraft:heat_exchanger_tube_thermoconducting", "Thermoconducting Alloy Heat Exchanger Tube", "overhaul/condenser/tube_thermoconducting").tube(cThermo);

                condenser.recipe(inlet.block, "exhaust_steam", 16, "Exhaust Steam", "fluids/exhaust_steam", "condensate_water", 1, "Condensate Water", "fluids/water", 32, 550, 350, 0, 0);
                condenser.recipe(inlet.block, "low_quality_steam", 32, "Low Quality Steam", "fluids/lqs", "condensate_water", 1, "Condensate Water", "fluids/water", 2, 350, 350, 0, 0);

                condenser.dissipationFluid("water", "Water", "fluids/water", 300);
                condenser.dissipationFluid("liquid_nitrogen", "Liquid Nitrogen", "overhaul/nitrogen", 70);
                condenser.dissipationFluid("liquid_helium", "Liquid Helium", "fluids/liquidhelium", 4);

                ncpf.setConfiguration(condenser.build());
            }
        }

        // Large Machines
        {
            Config machine = config.get("machine");

            int minSize = machine.getInt("machine_min_size");
            int maxSize = machine.getInt("machine_max_size");

            // Electrolyzer
            {
                OverhaulElectrolyzerConfigurationBuilder e = new OverhaulElectrolyzerConfigurationBuilder("NuclearCraft", "Unknown");
                e.settings.minSize = minSize;e.settings.maxSize = maxSize;
                e.settings.baseTime = machine.getInt("machine_electrolyzer_time");
                e.settings.basePower = machine.getInt("machine_electrolyzer_power");
                e.block("nuclearcraft:electrolyzer_controller", "Electrolyzer Controller", "overhaul/machine/electrolyzer/controller").controller();
                e.block("nuclearcraft:machine_frame", "Machine Casing", "overhaul/machine/casing").casing(true);
                e.block("nuclearcraft:machine_glass", "Machine Glass", "overhaul/machine/glass").casing(false);
                e.block("nuclearcraft:machine_redstone_port", "Machine Redstone Port", "overhaul/machine/redstone_port").port();
                e.block("nuclearcraft:machine_computer_port", "Machine Computer Port", "overhaul/machine/computer_port").port();
                e.block("nuclearcraft:machine_power_port", "Machine Power Port", "overhaul/machine/power_port").powerPort();
                e.block("nuclearcraft:machine_process_port", "Machine Process Port (Item Input)", "overhaul/machine/process_port_item_in").blockstate("machine_port_sorption", "item_in").processPort(false, false);
                e.block("nuclearcraft:machine_process_port", "Machine Process Port (Item Output)", "overhaul/machine/process_port_item_out").blockstate("machine_port_sorption", "item_out").processPort(true, false);
                e.block("nuclearcraft:machine_process_port", "Machine Process Port (Input)", "overhaul/machine/process_port_fluid_in").blockstate("machine_port_sorption", "fluid_in").processPort(false);
                e.block("nuclearcraft:machine_process_port", "Machine Process Port (Output)", "overhaul/machine/process_port_fluid_out").blockstate("machine_port_sorption", "fluid_out").processPort(true);
                e.block("nuclearcraft:machine_reservoir_port", "Machine Reservoir Port (Input)", "overhaul/machine/reservoir_port_out_input").blockstate("active", false).reservoirPort(false);
                e.block("nuclearcraft:machine_reservoir_port", "Machine Reservoir Port (Output)", "overhaul/machine/reservoir_port_out_output").blockstate("active", true).reservoirPort(true);
                e.block("nuclearcraft:electrolyzer_cathode_terminal", "Cathode Terminal", "overhaul/machine/electrolyzer/cathode_terminal").cathodeTerminal();
                e.block("nuclearcraft:electrolyzer_anode_terminal", "Anode Terminal", "overhaul/machine/electrolyzer/anode_terminal").anodeTerminal();
                for(boolean cathode : new boolean[]{true,false}){
                    ConfigList materials = machine.getConfigList(cathode?"machine_cathode_efficiency":"machine_anode_efficiency");
                    for(int i = 0; i<materials.size(); i++){
                        String entry = materials.getString(i);
                        int separator = entry.lastIndexOf('@');
                        String material = entry.substring(0, separator);
                        double efficiency = Double.parseDouble(entry.substring(separator+1));
                        String texture = material.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
                        OverhaulElectrolyzerConfigurationBuilder.BlockBuilder b = e.block(new NCPFOredictElement("block"+material), material.replaceAll("([a-z])([A-Z])", "$1 $2")+" Block", "overhaul/machine/electrolyzer/electrodes/"+texture);
                        if(cathode)b.cathode(efficiency);else b.anode(efficiency);
                    }
                }
                Config diaphragmConfig = config.getConfig("fission").hasProperty("machine_diaphragm_efficiency")?config.get("fission"):machine;
                ConfigList efficiencies = diaphragmConfig.getConfigList("machine_diaphragm_efficiency");
                ConfigList contacts = diaphragmConfig.getConfigList("machine_diaphragm_contact_factor");
                String[] diaphragms = {"sintered_steel", "polyethersulfone", "zirfon"};
                String[] diaphragmNames = {"Sintered Steel", "Polyethersulfone", "Zirfon"};
                for(int i = 0; i<diaphragms.length; i++)e.block("nuclearcraft:machine_diaphragm:"+i, diaphragmNames[i]+" Diaphragm", "overhaul/machine/electrolyzer/diaphragms/"+diaphragms[i]).blockstate("type", diaphragms[i]).diaphragm(efficiencies.getDouble(i), contacts.getDouble(i));
                e.defaultRecipes();
                ncpf.setConfiguration(e.build());
            }

            // Distiller
            {
                OverhaulDistillerConfigurationBuilder distiller = new OverhaulDistillerConfigurationBuilder("NuclearCraft", "Unknown");
                distiller.settings.minSize = minSize;
                distiller.settings.maxSize = maxSize;
                distiller.settings.baseTime = machine.getInt("machine_distiller_time");
                distiller.settings.basePower = machine.getInt("machine_distiller_power");

                distiller.block("nuclearcraft:distiller_controller", "Distiller Controller", "overhaul/machine/distiller/controller").controller();
                distiller.block("nuclearcraft:machine_redstone_port", "Machine Redstone Port", "overhaul/machine/redstone_port").port();
                distiller.block("nuclearcraft:machine_computer_port", "Machine Computer Port", "overhaul/machine/computer_port").port();
                distiller.block("nuclearcraft:machine_frame", "Machine Casing", "overhaul/machine/casing").casing(true);
                distiller.block("nuclearcraft:machine_glass", "Machine Glass", "overhaul/machine/glass").casing(false);
                distiller.block("nuclearcraft:machine_power_port", "Machine Power Port", "overhaul/machine/power_port").blockstate("active", "false").powerPort();
                distiller.block("nuclearcraft:machine_process_port", "Machine Process Port (Input)", "overhaul/machine/process_port_fluid_in").blockstate("machine_port_sorption", "fluid_in").processPort(false);
                distiller.block("nuclearcraft:machine_process_port", "Machine Process Port (Output)", "overhaul/machine/process_port_fluid_out").blockstate("machine_port_sorption", "fluid_out").processPort(true);
                distiller.block("nuclearcraft:distiller_sieve_tray", "Distiller Sieve Tray", "overhaul/machine/distiller/sieve_tray").sieveTray();
                distiller.block("nuclearcraft:distiller_reflux_unit", "Distiller Reflux Unit", "overhaul/machine/distiller/reflux_unit").refluxUnit();
                distiller.block("nuclearcraft:distiller_reboiling_unit", "Distiller Reboiling Unit", "overhaul/machine/distiller/reboiling_unit").reboilingUnit();
                distiller.block("nuclearcraft:distiller_liquid_distributor", "Distiller Liquid Distributor", "overhaul/machine/distiller/liquid_distributor").liquidDistributor();
                distiller.block("nuclearcraft:machine_sieve_assembly:0", "Steel Sieve Assembly", "overhaul/machine/distiller/sieve/steel").blockstate("type", "steel").sieve(.8f);
                distiller.block("nuclearcraft:machine_sieve_assembly:1", "Polytetrafluoroethene Sieve Assembly", "overhaul/machine/distiller/sieve/polytetrafluoroethene").blockstate("type", "polytetrafluoroethene").sieve(.9f);
                distiller.block("nuclearcraft:machine_sieve_assembly:2", "Hastelloy Sieve Assembly", "overhaul/machine/distiller/sieve/hastelloy").blockstate("type", "hastelloy").sieve(1f);

                ncpf.setConfiguration(distiller.build());
            }
        }

        return ncpf;
    }
    private void addSFRFuels(OverhaulSFRConfigurationBuilder overhaulSFR, Config config, double timeMult, double heatMult, double efficiencyMult, String baseName, String... fuelNames){
        ConfigList time = config.getConfigList("fission_"+baseName+"_fuel_time");
        ConfigList heat = config.getConfigList("fission_"+baseName+"_heat_generation");
        ConfigList efficiency = config.getConfigList("fission_"+baseName+"_efficiency");
        ConfigList criticality = config.getConfigList("fission_"+baseName+"_criticality");
        ConfigList selfPriming = config.getConfigList("fission_"+baseName+"_self_priming");
        for(int i = 0; i<fuelNames.length; i++){
            if(fuelNames[i]==null)continue;
            int fuelIndex = i-i/5;
            String tex = StringUtil.superReplace(StringUtil.toLowerCase(fuelNames[i]), " oxide", "_ox", "-", "_", " nitride", "_ni", "_zirconium alloy", "_za");
            String oredictBase = fuelNames[i].replace("-", "").replace(" ", "").replace("ZirconiumAlloy", "ZA");
            if(oredictBase.contains("MOX"))oredictBase = oredictBase.replace("MOX", "MIX")+"Oxide";
            if(oredictBase.contains("MZA"))oredictBase = oredictBase.replace("MZA", "MIX")+"ZA";
            if(oredictBase.contains("MNI"))oredictBase = oredictBase.replace("MNI", "MIX")+"Nitride";
            overhaulSFR.fuel("ingot"+oredictBase, "nuclearcraft:fuel_"+baseName+":"+fuelIndex, fuelNames[i], "overhaul/fuel/"+tex, "ingotDepleted"+oredictBase, "nuclearcraft:depleted_fuel_"+baseName+":"+fuelIndex, "Depleted "+fuelNames[i], "overhaul/fuel/depleted/"+tex, (float)(efficiency.getAsFloat(i)*efficiencyMult), (int)(heat.getAsInt(i)*heatMult), (int)(time.getAsInt(i)*timeMult), criticality.getAsInt(i), selfPriming.getBoolean(i));
        }
    }
    private void addMSRFuels(OverhaulMSRConfigurationBuilder overhaulMSR, Config config, double timeMult, double heatMult, double fficiencyMult, String baseName, String... fuelNames){
        ConfigList time = config.getConfigList("fission_"+baseName+"_fuel_time");
        ConfigList heat = config.getConfigList("fission_"+baseName+"_heat_generation");
        ConfigList efficiency = config.getConfigList("fission_"+baseName+"_efficiency");
        ConfigList criticality = config.getConfigList("fission_"+baseName+"_criticality");
        ConfigList selfPriming = config.getConfigList("fission_"+baseName+"_self_priming");
        for(int i = 0; i<fuelNames.length; i++){
            if(fuelNames[i]==null)continue;
            String baseNam = StringUtil.superReplace(StringUtil.toLowerCase(fuelNames[i]), "-", "_", " ", "_", "mf4", "mix")+"_flibe";
            if(baseName.equals("mixed"))baseNam = StringUtil.superReplace(StringUtil.toLowerCase(fuelNames[i]), "-", "_", " ", "_", "mf4", "mix")+"_fluoride_flibe";
            String tex = StringUtil.superReplace(StringUtil.toLowerCase(fuelNames[i]), "-", "_", " fluoride", "", "mf4", "mix");
            overhaulMSR.fuel(baseNam, fuelNames[i], "overhaul/fuel/msr/"+tex, "depleted_"+baseNam, "Depleted "+fuelNames[i], "overhaul/fuel/depleted/msr/"+tex, efficiency.getAsFloat(i), heat.getAsInt(i), (int)(time.getAsInt(i)*timeMult), criticality.getAsInt(i), selfPriming.getBoolean(i));
        }
    }
}
