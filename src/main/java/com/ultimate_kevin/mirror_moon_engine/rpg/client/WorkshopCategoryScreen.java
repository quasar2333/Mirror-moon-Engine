package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Categories remain directly selectable as the local recipe catalog grows. */
public final class WorkshopCategoryScreen extends WorkshopScreen {
    private final Screen parent;private final List<String> choices;private final Consumer<String> choose;private final String current;
    public WorkshopCategoryScreen(Screen parent,List<String> choices,String current,Consumer<String> choose){super("招式分类");this.parent=parent;this.choices=List.copyOf(choices);this.current=current;this.choose=choose;}
    @Override protected void init(){super.init();addRenderableWidget(button(888,25,80,26,"返回",false,this::onClose));
        for(int i=0;i<choices.size();i++){String choice=choices.get(i);int x=42+i%4*231,y=114+i/4*57;
            addRenderableWidget(button(x,y,214,40,choice,current.equals(choice),()->{choose.accept(choice);minecraft.setScreen(parent);}));}
    }
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"选择招式分类",30,28);text(g,"形态和配方都可搜索、复制、修改。",244,34,MUTED);divider(g,24,63,952);panel(g,26,91,948,454);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
