package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Discoverable authored targeting, riding and resource settings, with a readable area diagram. */
public final class CastSettingsScreen extends WorkshopScreen {
    private final Screen parent;private final SkillDefinition copy;private final Consumer<SkillDefinition> apply;
    private final List<Caption> captions=new ArrayList<>();private final Map<String,String> errors=new LinkedHashMap<>();
    private record Caption(String text,int x,int y){}
    public CastSettingsScreen(Screen parent,SkillDefinition skill,Consumer<SkillDefinition> apply){super("施法与资源");this.parent=parent;this.copy=SkillCodec.GSON.fromJson(SkillCodec.encode(skill),SkillDefinition.class);this.apply=apply;}
    @Override protected void init(){super.init();captions.clear();errors.clear();
        addRenderableWidget(button(794,25,80,26,"返回",false,this::onClose));addRenderableWidget(button(888,25,82,26,"应用",true,()->{var e=SkillCodec.validate(copy);if(!errors.isEmpty()||!e.isEmpty()){RpgClient.notify(errors.isEmpty()?e.get(0):errors.values().iterator().next(),false);return;}apply.accept(copy);onClose();}));
        choose(48,165,400,"坐骑限制",copy.mountPolicy,MountPolicy.values(),v->copy.mountPolicy=v);
        number(48,221,188,"扇形开口 / 度",copy.angle,v->copy.angle=v);number(260,221,188,"范围旋转 / 度",copy.angleOffset,v->copy.angleOffset=v);
        number(48,280,188,"站立读条起手宽限 / 秒",copy.stationaryGraceTicks/20.0,v->copy.stationaryGraceTicks=(int)Math.round(v*20));
        int y=128;var keys=new LinkedHashSet<>(RpgClient.rules.resources.keySet());keys.addAll(copy.costs.keySet());
        for(String key:keys){var resource=RpgClient.rules.resources.get(key);number(520,y,422,(resource==null?key:resource.name())+" · 每次消耗",copy.costs.getOrDefault(key,0d),v->{if(v==0)copy.costs.remove(key);else copy.costs.put(key,v);});y+=69;}
        addRenderableWidget(button(520,451,422,30,"定义能量条 · 名称 / 上限 / 恢复",true,()->minecraft.setScreen(new RulesScreen(this,1))));
    }
    private <E extends Enum<E>>void choose(int x,int y,int w,String label,E value,E[] values,Consumer<E> setter){addRenderableWidget(button(x,y,w,30,label+" · "+SkillEditorScreen.label(value),false,()->minecraft.setScreen(new EffectPalette<>(this,values,setter))));}
    private void number(int x,int y,int w,String label,double value,DoubleConsumer setter){captions.add(new Caption(label,x,y));var f=edit(font,x,y+19,w,28,label);f.setMaxLength(12);f.setValue(String.format(Locale.ROOT,"%.2f",value));f.setResponder(s->{try{double v=Double.parseDouble(s);if(!Double.isFinite(v))throw new NumberFormatException();setter.accept(v);errors.remove(label);}catch(Exception e){errors.put(label,label+"：请输入有效数字");}});addRenderableWidget(f);}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"施法与资源",30,28);text(g,copy.name,270,34,MUTED);divider(g,24,64,952);panel(g,30,85,436,446);panel(g,492,85,478,446);
        text(g,"目标与范围",48,101,JADE);text(g,"P → 武学 · 每个地面招式独立设置快捷施法",48,132,TEXT);text(g,"技能消耗 · 0 为不消耗",520,101,JADE);for(var c:captions)text(g,c.text,c.x,c.y,MUTED);
        int cx=158,cy=402,r=64;ring(g,cx,cy,r,r,0,LINE);line(g,cx,cy,cx,cy-r,0xFF62BED8);
        double start=Math.toRadians(copy.angleOffset-copy.angle/2-90),end=start+Math.toRadians(copy.angle);
        for(int i=0;i<=32;i++){double a=start+(end-start)*i/32;int px=cx+(int)(Math.cos(a)*r),py=cy+(int)(Math.sin(a)*r);if(i==0||i==32)line(g,cx,cy,px,py,JADE);if(i>0){double before=start+(end-start)*(i-1)/32;line(g,cx+(int)(Math.cos(before)*r),cy+(int)(Math.sin(before)*r),px,py,JADE);}}diamond(g,cx,cy,4,GOLD);
        text(g,"蓝线 · 角色面向",264,347,0xFF62BED8);text(g,"绿线 · 实际技能范围",264,373,JADE);text(g,"正数向右旋转",264,399,TEXT);text(g,"180° 可攻击背后",264,425,MUTED);
        text(g,"快捷施法在武学页按招式设置，仅影响自己",48,483,TEXT);text(g,"宽限仅吸收起手惯性，之后移动仍会打断",48,509,MUTED);
        text(g,"资源的名称、上限和恢复由服务器规则定义",520,500,MUTED);text(g,errors.isEmpty()?"范围旋转改变实际命中；特效旋转仍可单独调整":errors.values().iterator().next(),30,568,errors.isEmpty()?MUTED:RED);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
