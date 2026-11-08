package net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer;
import net.ncplanner.plannerator.planner.ncpf.configuration.NamedTexturedNCPFElement;
import net.ncplanner.plannerator.planner.ncpf.module.overhaulElectrolyzer.*;
public class BlockElement extends NamedTexturedNCPFElement{
    public CasingModule casing;
    public ControllerModule controller;
    public PortModule port;
    public PowerPortModule powerPort;
    public ProcessPortModule processPort;
    public ReservoirPortModule reservoirPort;
    public CathodeTerminalModule cathodeTerminal;
    public AnodeTerminalModule anodeTerminal;
    public CathodeModule cathode;
    public AnodeModule anode;
    public DiaphragmModule diaphragm;
    public BlockElement toggled, unToggled;
    public BlockElement(){
        definePlanneratorModule(() -> casing, (m) -> casing = m, CasingModule::new);
        definePlanneratorModule(() -> controller, (m) -> controller = m, ControllerModule::new);
        definePlanneratorModule(() -> port, (m) -> port = m, PortModule::new);
        definePlanneratorModule(() -> powerPort, (m) -> powerPort = m, PowerPortModule::new);
        definePlanneratorModule(() -> processPort, (m) -> processPort = m, ProcessPortModule::new);
        definePlanneratorModule(() -> reservoirPort, (m) -> reservoirPort = m, ReservoirPortModule::new);
        definePlanneratorModule(() -> cathodeTerminal, (m) -> cathodeTerminal = m, CathodeTerminalModule::new);
        definePlanneratorModule(() -> anodeTerminal, (m) -> anodeTerminal = m, AnodeTerminalModule::new);
        definePlanneratorModule(() -> cathode, (m) -> cathode = m, CathodeModule::new);
        definePlanneratorModule(() -> anode, (m) -> anode = m, AnodeModule::new);
        definePlanneratorModule(() -> diaphragm, (m) -> diaphragm = m, DiaphragmModule::new);
    }
    @Override
    public String getTitle(){return "Block";}
}
