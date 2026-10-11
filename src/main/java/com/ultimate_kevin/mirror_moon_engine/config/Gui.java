package com.ultimate_kevin.mirror_moon_engine.config;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;

public final class Gui extends Screen {
    private final Screen parent;
    private Config draft = Config.GSON.copy();
    private String error = "";
    public Gui(Screen parent) { super(Component.translatable("mirror_moon_engine.config.title")); this.parent=parent; }
    @Override protected void init() {
        int x=width/2-150, y=Math.max(32,height/2-112);
        toggle(x,y,"onStartup",draft.onStartup,v->draft.onStartup=v);
        toggle(x+154,y,"force",draft.force,v->draft.force=v);
        toggle(x,y+27,"scrollWheelZoom",draft.scrollWheelZoom,v->draft.scrollWheelZoom=v);
        toggle(x+154,y+27,"dynamic_camera",draft.dynamicCamera,v->draft.dynamicCamera=v);
        addRenderableWidget(CycleButton.<ControlMode>builder(v->Component.translatable(v.translationKey()))
                .withValues(ControlMode.values()).withInitialValue(draft.controls())
                .create(x,y+54,300,22,name("controlMode"),(b,v)->draft.controlMode=v))
                .setTooltip(Tooltip.create(description("controlMode")));
        slider(x,y+81,"turnSpeed",draft.characterTurnSpeed(),0.15F,0.8F,0.05F,v->draft.turnSpeed=v);
        slider(x,y+108,"movefactor",draft.cameraFollowSpeed(),0.1F,2,0.1F,v->draft.moveFactor_v3=v);
        slider(x,y+135,"zoomFactor",draft.cameraDistanceScale(),1,1.5F,0.1F,v->draft.zoomFactor=v);
        toggle(x,y+162,"ortho",draft.ortho,v->draft.ortho=v);
        addRenderableWidget(Button.builder(Component.translatable("controls.reset"),b->{draft=new Config();rebuildWidgets();})
                .bounds(x+154,y+162,146,22).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->{
            try { Config.GSON.save(draft); onClose(); } catch(IllegalStateException ex) { error=ex.getMessage(); }
        }).bounds(x,y+194,146,22).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"),b->onClose()).bounds(x+154,y+194,146,22).build());
    }
    private void toggle(int x,int y,String key,boolean value,Consumer<Boolean> changed) {
        addRenderableWidget(CycleButton.onOffBuilder(value).create(x,y,146,22,name(key),(b,v)->changed.accept(v)))
                .setTooltip(Tooltip.create(description(key)));
    }
    private void slider(int x,int y,String key,float value,float min,float max,float step,Consumer<Float> changed) {
        addRenderableWidget(new AbstractSliderButton(x,y,300,22,Component.empty(),(value-min)/(max-min)) {
            { updateMessage(); setTooltip(Tooltip.create(description(key))); }
            private float actual() { return min+Math.round(this.value*(max-min)/step)*step; }
            @Override protected void updateMessage() { setMessage(name(key).copy().append(": "+String.format(java.util.Locale.ROOT,"%.2f",actual()))); }
            @Override protected void applyValue() { changed.accept(actual()); }
        });
    }
    private static Component name(String key) { return Component.translatable("mirror_moon_engine.config."+key+".name"); }
    private static Component description(String key) { return Component.translatable("mirror_moon_engine.config."+key+".description"); }
    @Override public void render(GuiGraphics g,int x,int y,float dt) {
        renderBackground(g);
        g.drawCenteredString(font,title,width/2,Math.max(12,height/2-138),0xB4DDD6);
        super.render(g,x,y,dt);
        if(!error.isEmpty()) g.drawCenteredString(font,error,width/2,height-12,0xF28B82);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
