package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Pick a published instant skill by name instead of typing resource identifiers. */
public final class SkillChoiceScreen extends WorkshopScreen {
    private final Screen parent;private final Consumer<String> choose;private final String current;
    private final List<SkillDefinition> all=new ArrayList<>();private String filter="";private int page;
    public SkillChoiceScreen(Screen parent,String current,Consumer<String> choose){super("选择轻功招式");this.parent=parent;this.current=current;this.choose=choose;all.addAll(RpgClient.LIBRARY.values());if(all.isEmpty())all.addAll(WorkshopFiles.examples());all.removeIf(s->s.castMode!=SkillDefinition.CastMode.INSTANT||s.targetMode!=SkillDefinition.TargetMode.SELF&&s.targetMode!=SkillDefinition.TargetMode.DIRECTION);}
    private List<SkillDefinition> filtered(){return all.stream().filter(s->s.name.contains(filter)||s.category.contains(filter)||s.id.contains(filter)).toList();}
    @Override protected void init(){super.init();addRenderableWidget(button(888,25,80,26,"返回",false,this::onClose));var search=edit(font,42,88,630,30,"搜索已发布的招式");search.setValue(filter);search.setResponder(s->{filter=s;page=0;});addRenderableWidget(search);
        for(int i=0;i<12;i++){int row=i;addRenderableWidget(button(42+i%2*470,145+i/2*56,444,44,"",false,()->{var list=filtered();int n=page*12+row;if(n<list.size()){choose.accept(list.get(n).id);onClose();}}));}
        addRenderableWidget(button(42,505,170,28,"不绑定此动作",false,()->{choose.accept("");onClose();}));addRenderableWidget(button(722,505,80,28,"上一页",false,()->page=Math.max(0,page-1)));addRenderableWidget(button(816,505,140,28,"下一页",false,()->page=Math.min(Math.max(0,(filtered().size()-1)/12),page+1)));
    }
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"选择轻功招式",30,28);text(g,"先在工坊发布，再将招式绑定到轻功动作",290,34,MUTED);divider(g,24,64,952);panel(g,26,76,948,473);var list=filtered();
        // Widget captions are refreshed without rebuilding the focused search box.
        int i=0;for(var child:children())if(child instanceof net.minecraft.client.gui.components.Button b&&b.getY()>=145&&b.getY()<482){int n=page*12+i++;b.active=n<list.size();if(b.active){var s=list.get(n);b.setMessage(net.minecraft.network.chat.Component.literal((s.id.equals(current)?"✓ ":"")+s.name+" · "+s.category));}else b.setMessage(net.minecraft.network.chat.Component.empty());}
        text(g,"只列出面向或自身的瞬发招式，效果和消耗由招式自身决定",42,568,MUTED);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
