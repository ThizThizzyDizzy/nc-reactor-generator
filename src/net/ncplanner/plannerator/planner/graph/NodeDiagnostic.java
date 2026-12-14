package net.ncplanner.plannerator.planner.graph;
public class NodeDiagnostic{
    public enum Severity{
        INFO,
        WARNING,
        ERROR
    }
    public final Severity severity;
    public final String message;
    public final String portId;
    public NodeDiagnostic(Severity severity, String message){
        this(severity, message, null);
    }
    public NodeDiagnostic(Severity severity, String message, String portId){
        this.severity = severity;
        this.message = message;
        this.portId = portId;
    }
}
