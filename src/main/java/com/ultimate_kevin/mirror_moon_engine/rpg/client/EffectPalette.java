package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Search-free, one-click effect palette: all supported mechanics stay visible together. */
public final class EffectPalette<E extends Enum<E>> extends Screen {
    private final Screen parent;private final E[] values;private final Consumer<E> select;private final Runnable pathEditor;
    private float scale,ox,oy;
    public EffectPalette(Screen parent,E[] values,Consumer<E> select){this(parent,values,select,null);}
    public EffectPalette(Screen parent,E[] values,Consumer<E> select,Runnable pathEditor){super(Component.literal("选择效果"));this.parent=parent;this.values=values;this.select=select;this.pathEditor=pathEditor;}
    @Override protected void init() {
        scale=Math.min(width/740f,height/520f);ox=(width-740*scale)/2;oy=(height-520*scale)/2;
        addRenderableWidget(button(26,20,72,24,"‹ 返回",false,this::onClose));
        if(pathEditor!=null)addRenderableWidget(button(548,20,163,24,"编辑路径",true,pathEditor));
        for(int i=0;i<values.length;i++){E value=values[i];int x=26+(i%4)*174,y=91+(i/4)*44;
            addRenderableWidget(button(x,y,163,34,SkillEditorScreen.label(value),false,()->{select.accept(value);minecraft.setScreen(parent);}));}
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        g.fill(0,0,width,height,BG);g.pose().pushPose();g.pose().translate(ox,oy,0);g.pose().scale(scale,scale,1);
        int x=(int)((mx-ox)/scale),y=(int)((my-oy)/scale);
        text(g,"效果模块",119,28,TEXT);text(g,"一个效果做一件事，将它们组合成完整招式。",26,64,MUTED);
        super.render(g,x,y,dt);
        int col=(x-26)/174,row=(y-91)/44,index=row*4+col;
        String help="选择一个模块后，在属性面板设置数值、持续时间和触发时机。";
        if(x>=26&&col>=0&&col<4&&y>=91&&index>=0&&index<values.length)help=description(values[index].name());
        panel(g,26,423,685,70);int ty=439;
        for(var line:font.split(Component.literal(help),654)){g.drawString(font,line,40,ty,JADE,false);ty+=18;}
        g.pose().popPose();
    }
    public static String description(String type){return switch(type) {
        case "PROJECTILE"->"沿所选轨迹飞行，服务器逐帧检测碰撞。碰到实体或墙体后命中 / 结束，可设置穿透与散射。只有真实命中才触发后续事件。";
        case "ANIMATION"->"在这个事件触发时播放绑定的人物动作，可绑定施法者或受影响对象。独立设置动画、速度、裁剪、淡入和淡出。";
        case "COMMAND"->"由服务器执行管理员发布的指令，权限等级 2；支持 {caster}、{target} 的 UUID 和 {x} {y} {z} 命中位置。每次招式最多 32 次。";
        case "DAMAGE"->"直接伤害 = 基础数值 + 攻击或法强 × 系数。固定伤害系数单独计算；可选择是否会心。";
        case "HEAL"->"立即恢复目标生命。数值与法强系数相加，可会心，并受到减疗状态影响。";
        case "DOT","HOT"->"在状态持续时间内按间隔跳动。状态标识相同可叠层，层数上限与刷新时长可调整；最后一跳包含到期时刻。";
        case "SLOW"->"数值是减速比例，例如 0.3 表示减速 30%。韧性缩短持续时间，免控状态阻止施加。";
        case "SPEED"->"数值是移动速度增加比例。可与减速叠加结算。";
        case "STUN","KNOCKDOWN"->"阻止移动、施法与普通攻击。眩晕受韧性影响，击倒不受韧性影响；都可被免控阻挡。";
        case "KNOCKBACK"->"将目标沿施法者到目标的方向击退；数值控制力度，最大实际力度 3。";
        case "SILENCE","DISARM"->"状态持续期间不能释放招式；缴械还会阻止原版攻击。";
        case "SHIELD"->"护盾吸收原版和技能伤害，容量 = 基础数值 + 法强 × 系数。持续时间到期后消失。";
        case "INVULNERABLE"->"数值为 0 时按持续时间免疫伤害；正整数表示可抵挡的次数，次数耗尽或到期后结束。";
        case "CONTROL_IMMUNITY"->"阻止新的控制效果。与移除状态组合，可制作解除控制再免控的招式。";
        case "DASH"->"数值是位移距离。锁定目标时向其靠近，否则按角色面向移动；实体或方块碰撞会截停。";
        case "INTERRUPT"->"立即打断目标可中断的运功，并结束原版物品使用。不可中断的招式不受影响。";
        case "HEALING_REDUCTION"->"数值是减少治疗的比例，例如 0.5 表示少受到 50% 治疗。";
        case "RESISTANCE","VULNERABILITY"->"减伤按比例减少承受伤害；易伤按比例增加承受伤害，之后再由护盾吸收。";
        case "RESOURCE"->"关联标识填写资源 ID，如 mana 或 energy。正数恢复、负数消耗，始终限制在资源上限内。";
        case "RESET_COOLDOWN"->"关联标识填写完整技能 ID，例如 mirror_moon_engine:charge。恢复该技能充能，不改变其他公共调息。";
        case "BUFF"->"创建有名称的自定义状态，可用作另一招的前置条件。技能可要求并消耗这个状态，实现连招。";
        case "REMOVE_BUFF"->"移除关联标识对应的状态。与免控、位移或治疗组合，制作解控与驱散。";
        case "PARTICLE"->"在此时间点播放所选视觉形态。颜色、模型、动画与缩放使用招式的表现设置。";
        case "SOUND"->"在此时间点播放表现设置中的音效，可用于命中、蓄力和结束提示。";
        default->"在属性面板设置此效果的参数。";
    };}
    @Override public boolean mouseClicked(double x,double y,int b){return super.mouseClicked((x-ox)/scale,(y-oy)/scale,b);}
    @Override public boolean mouseReleased(double x,double y,int b){return super.mouseReleased((x-ox)/scale,(y-oy)/scale,b);}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
