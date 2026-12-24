package net.ncplanner.plannerator.planner.ui;
import static com.thizthizzydizzy.dizzyengine.platform.GL.*;
import com.thizthizzydizzy.dizzyengine.DizzyEngine;
import com.thizthizzydizzy.dizzyengine.graphics.Renderer;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.ui.Menu;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.gui.menu.MenuCalibrateCursor;
import org.joml.Matrix4f;
import org.joml.Vector2d;
import org.joml.Vector2f;
import org.lwjgl.glfw.GLFWDropCallback;
/** Adapts Plannerator's existing layouts and actions to a DizzyUI menu. */
public class PlanneratorMenu extends Menu{
    public final net.ncplanner.plannerator.planner.gui.Menu content;
    public PlanneratorMenu(net.ncplanner.plannerator.planner.gui.Menu content){this.content=content;}
    @Override
    public void render(double deltaTime){
        Renderer.setDefaultFont(net.ncplanner.plannerator.planner.Core.theme.getDefaultFont());
        Renderer.resetFont();
        float width=content.gui.getWidth(),height=content.gui.getHeight();
        Renderer.projection(new Matrix4f().setOrtho(0,width,height,0,0.1f,10));
        PlanneratorRenderer.resetClipping(
            DizzyEngine.screenSize.x/Math.max(1,width),DizzyEngine.screenSize.y/Math.max(1,height));
        Renderer.setColor(Core.theme.getMenuBackgroundColor());
        Renderer.fillRect(0,0,width,height);
        Renderer.setColor(Color.WHITE);
        content.width=width;
        content.height=height;
        Renderer.setTemporaryView(new Matrix4f().setTranslation(0,0,-5));
        Renderer.setTemporaryProjection(new Matrix4f().setPerspective(45,width/Math.max(1,height),0.1f,100));
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_CULL_FACE);
        try{content.render3d(deltaTime);}finally{
            Renderer.restoreView();Renderer.restoreProjection();
            glDisable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);
        }
        Core.render2d(new PlanneratorRenderer(), deltaTime);
        try{
            content.render2d(deltaTime);
        }catch(Exception ex){
            String sig = ex.getClass().getName()+":"+ex.getMessage();
            if(!sig.equals(lastRenderError)){
                lastRenderError = sig;
                handleUiException("Render error", ex);
            }
        }
    }
    private String lastRenderError = null;
    private static void handleUiException(String context, Exception ex){
        Core.warning(context+": "+(ex.getMessage()!=null?ex.getMessage():ex.getClass().getSimpleName()), ex);
    }
    @Override
    public void onResize(Vector2f size){content.width=content.gui.getWidth();content.height=content.gui.getHeight();}
    @Override
    public void onChar(int id,int codepoint){
        try{content.onCharTyped((char)codepoint);}catch(Exception ex){handleUiException("Input error", ex);}
    }
    @Override
    public void onCharMods(int id,int codepoint,int mods){
        try{content.onCharTypedWithModifiers((char)codepoint,mods);}catch(Exception ex){handleUiException("Input error", ex);}
    }
    @Override
    public void onCursorPos(int id,double x,double y){
        double scale=Core.getEffectiveGuiScale();
        x=(x*MenuCalibrateCursor.xMult/MenuCalibrateCursor.xGUIScale+MenuCalibrateCursor.xOff)/scale;
        y=(y*MenuCalibrateCursor.yMult/MenuCalibrateCursor.yGUIScale+MenuCalibrateCursor.yOff)/scale;
        content.gui.mouseX=x;content.gui.mouseY=y;
        try{content.onCursorMoved(x,y);}catch(Exception ex){handleUiException("Cursor error", ex);}
    }
    @Override
    public void onKey(int id,int key,int scancode,int action,int mods){
        try{content.onKeyEvent(key,scancode,action,mods);}catch(Exception ex){handleUiException("Key input error", ex);}
    }
    @Override
    public void onMouseButton(int id,Vector2d pos,int button,int action,int mods){
        if(pos==null)return;
        onCursorPos(id,pos.x,pos.y);
        try{content.onMouseButton(content.gui.mouseX,content.gui.mouseY,button,action,mods);}catch(Exception ex){handleUiException("Click error", ex);}
    }
    @Override
    public boolean onScroll(int id,Vector2d pos,double x,double y){
        try{return content.onScroll(x,y);}catch(Exception ex){handleUiException("Scroll error", ex);return false;}
    }
    @Override
    public void onDrop(int id,Vector2d pos,int count,long names){
        String[] files=new String[count];
        for(int i=0;i<count;i++)files[i]=GLFWDropCallback.getName(names,i);
        try{content.onFilesDropped(files);}catch(Exception ex){handleUiException("File drop error", ex);}
    }
    @Override
    protected void onCursorFound(int id){content.onCursorEnteredWindow();}
    @Override
    protected void onCursorLost(int id){content.onCursorExitedWindow();}
}
