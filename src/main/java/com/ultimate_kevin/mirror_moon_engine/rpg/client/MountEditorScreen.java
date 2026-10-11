package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

public final class MountEditorScreen extends WorkshopScreen {
    private final Screen parent;private final Mount copy;private final Consumer<Mount> apply;
    private final Map<String,String> errors=new LinkedHashMap<>();private LivingEntity preview;private String previewType="";
    public MountEditorScreen(Screen parent,Mount mount,Consumer<Mount> apply){super("坐骑设置");this.parent=parent;this.copy=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(mount),Mount.class);this.apply=apply;}
    @Override protected void init(){super.init();
        addRenderableWidget(button(794,25,80,26,"返回",false,this::onClose));addRenderableWidget(button(888,25,82,26,"应用坐骑",true,()->{
            var skill=new SkillDefinition();var fx=skill.effects.get(0);fx.type=EffectType.MOUNT;fx.recipient=Recipient.CASTER;fx.mount=copy;
            var validation=SkillCodec.validate(skill);if(!errors.isEmpty()||!validation.isEmpty()){RpgClient.notify(errors.isEmpty()?validation.get(0):errors.values().iterator().next(),false);return;}apply.accept(copy);onClose();
        }));
        addRenderableWidget(button(48,135,368,34,"骑乘操作 · "+action(copy.action),true,()->{copy.action=MountAction.values()[(copy.action.ordinal()+1)%MountAction.values().length];rebuildWidgets();}));
        if(copy.action!=MountAction.DISMOUNT){
            textField(48,192,368,"坐骑实体类型",copy.entity,96,v->copy.entity=v);
            String[] types={"minecraft:horse","minecraft:donkey","minecraft:mule","minecraft:camel","minecraft:pig","minecraft:strider"};String[] names={"马","驴","骡","骆驼","猪","炽足兽"};
            for(int i=0;i<types.length;i++){int n=i;addRenderableWidget(button(48+i%3*125,255+i/3*35,118,28,names[i],types[i].equals(copy.entity),()->{copy.entity=types[n];rebuildWidgets();}));}
            textField(48,335,368,"召唤名称",copy.name,32,v->copy.name=v);
            number(48,405,175,"保留时间 / 秒",copy.lifetimeTicks/20d,v->copy.lifetimeTicks=(int)Math.round(v*20));
            number(241,405,175,"附近坐骑范围 / 格",copy.radius,v->copy.radius=v);
            addRenderableWidget(button(48,478,368,30,"上坐骑需要落地 · "+(copy.requireGround?"是":"否"),false,()->{copy.requireGround=!copy.requireGround;rebuildWidgets();}));
        }
    }
    private void textField(int x,int y,int w,String label,String value,int length,Consumer<String> setter){var field=edit(font,x,y+18,w,29,label);field.setMaxLength(length);field.setValue(value);field.setResponder(setter);addRenderableWidget(field);}
    private void number(int x,int y,int w,String label,double value,DoubleConsumer setter){textField(x,y,w,label,String.format(Locale.ROOT,"%.2f",value),12,v->{try{double n=Double.parseDouble(v);if(!Double.isFinite(n))throw new NumberFormatException();setter.accept(n);errors.remove(label);}catch(Exception e){errors.put(label,label+"：请输入有效数字");}});}
    private static String action(MountAction action){return switch(action){case SUMMON->"召唤并骑上";case NEARBY->"骑上附近坐骑";case DISMOUNT->"下坐骑";};}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"坐骑设置",30,28);text(g,"召唤、骑乘和下马都可以编入技能时间轴",244,34,MUTED);divider(g,24,64,952);panel(g,30,85,404,446);panel(g,456,85,514,446);text(g,"骑乘与保留",48,105,JADE);
        if(copy.action!=MountAction.DISMOUNT){text(g,"坐骑实体类型",48,192,MUTED);text(g,"召唤名称",48,335,MUTED);text(g,"保留时间 / 秒",48,405,MUTED);text(g,"附近坐骑范围 / 格",241,405,MUTED);}
        text(g,copy.name,482,105,GOLD);text(g,action(copy.action),482,135,JADE);
        if(!previewType.equals(copy.entity)){previewType=copy.entity;preview=null;try{var type=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(copy.entity));if(type!=null&&minecraft.level!=null&&type.create(minecraft.level) instanceof LivingEntity e)preview=e;}catch(Exception ignored){}}
        if(preview!=null)InventoryScreen.renderEntityInInventoryFollowsMouse(g,710,396,75,(float)(710-mx),(float)(250-my),preview);
        else text(g,"输入已注册的可骑乘坐骑类型",540,280,MUTED);
        paragraph(g,"上马后自动显示「骑乘状态」，下马、坐骑消失或重伤时移除。这个状态可用来限制技能或编排条件分支。",482,423,455);
        text(g,errors.isEmpty()?"召唤坐骑有主人和保留时间；附近模式不会抢占他人坐骑":errors.values().iterator().next(),30,568,errors.isEmpty()?MUTED:RED);
    }
    private static void paragraph(GuiGraphics g,String value,int x,int y,int w){int row=0;for(var line:UiFonts.get().split(net.minecraft.network.chat.Component.literal(value),w))g.drawString(UiFonts.get(),line,x,y+row++*19,MUTED,false);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
