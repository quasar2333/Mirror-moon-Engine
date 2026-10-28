package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Keeps native item text, attributes, NBT and image components over the original tooltip artwork. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID, value=Dist.CLIENT)
public final class Jx3TooltipRenderer {
    @SubscribeEvent public static void nativeEquipmentName(net.minecraftforge.event.entity.player.ItemTooltipEvent event){
        var definition=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipment.definition(event.getItemStack());
        var stone=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStone.materialDefinition(event.getItemStack());
        if(definition==null&&stone==null||event.getToolTip().isEmpty())return;
        // Minecraft's UNCOMMON name color is yellow; native quality2 is green.
        // Apply the original palette after ItemStack's rarity formatting.
        int color=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentQuality.color(definition!=null?definition.integer("Quality"):stone.quality());
        event.getToolTip().set(0,event.getToolTip().get(0).copy().withStyle(style->style.withColor(net.minecraft.network.chat.TextColor.fromRgb(color))));
        if(definition!=null){refiningAttributes(event,definition);socketAttributes(event,definition);}
        if(stone!=null&&stone.genre()==11)coloredStoneAttributes(event,stone);
    }
    private static void coloredStoneAttributes(net.minecraftforge.event.entity.player.ItemTooltipEvent event,
            com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StoneCatalog.Entry stone){
        try{
            var attributes=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets.installed().attributes();
            int enchant=Integer.parseInt(stone.effective().get("EnchantID"));
            for(var effect:com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ColoredStoneAttributes.resolve(enchant)){
                String prefix=Jx3UiSkin.originalText("tActivation_COLOR_ATTRIBUTE","").replace("<D0>",Integer.toString(effect.index()));
                String text=attributes.describe(effect.attribute()).stream().map(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment::text).collect(java.util.stream.Collectors.joining());
                if(!text.isBlank())event.getToolTip().add(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem.attributeLine(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment(prefix+text,100)));
                String label=Jx3UiSkin.originalText("tActivation_COLOR_CONDITION","").replace("<D0>",Integer.toString(effect.index()));
                String count=Jx3UiSkin.originalText("tActivation_COLOR_CONDITION1","")
                        .replace("<D0>",Jx3UiSkin.originalText("STR_DIAMOND",""))
                        .replace("<D1>",Jx3UiSkin.originalText("tActivation_COLOR_COMPARE."+effect.comparison(),""))
                        .replace("<D2>",Integer.toString(effect.count()));
                String intensity=Jx3UiSkin.originalText("tActivation_COLOR_CONDITION2","")
                        .replace("<D0>",Jx3UiSkin.originalText("STR_DIAMOND",""))
                        .replace("<D1>",Integer.toString(effect.intensity()));
                for(String line:java.util.List.of(label+count,intensity))event.getToolTip().add(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem.attributeLine(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment(line,177)));
            }
        }catch(java.io.IOException|IllegalArgumentException unavailable){/* Preserve source identity; do not invent unavailable modifier text. */}
    }
    private static void socketAttributes(net.minecraftforge.event.entity.player.ItemTooltipEvent event,
            com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentCatalog.Entry definition){
        var mc=Minecraft.getInstance();if(event.getEntity()!=mc.player||!RpgClient.ready||!RpgClient.state.has("sockets"))return;
        try{
            var positions=definition.positions();com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position=positions.size()==1?positions.get(0):null;
            if(Jx3DesktopScreen.current() instanceof Jx3RefiningScreen screen){var context=screen.refiningTooltipPosition(event.getItemStack());if(context!=null)position=context;}
            if(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen
                    &&screen.getMenu() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu){
                var hovered=screen.getSlotUnderMouse();int index=hovered==null?-1:screen.getMenu().slots.indexOf(hovered)-com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu.EQUIPMENT;
                if(index>=0&&index<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.values().length
                        &&net.minecraft.world.item.ItemStack.matches(event.getItemStack(),hovered.getItem()))position=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.values()[index];
            }
            if(position==null||position==com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.ARROW)return;
            var state=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(RpgClient.state.get("sockets"),com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SocketState.class);state.sanitize();
            var rules=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningRules.bundled();var socketRules=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SocketRules.bundled();var attributes=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets.installed().attributes();
            for(var hole:rules.box(position).gems()){
                int level=socketRules.effectiveLevel(definition,hole.position(),state.progress(position,hole.position()));
                if(level>0){var base=attributes.socketBase(definition,hole.position());if(base!=null)for(var text:attributes.describe(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SocketAttributes.apply(rules,base,level)))event.getToolTip().add(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem.attributeLine(text));}
            }
        }catch(java.io.IOException|IllegalArgumentException invalid){/* Keep the actual item and base tooltip when a source is unavailable. */}
    }
    private static void refiningAttributes(net.minecraftforge.event.entity.player.ItemTooltipEvent event,
            com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentCatalog.Entry definition){
        var mc=Minecraft.getInstance();
        if(event.getEntity()!=mc.player||!RpgClient.ready||!RpgClient.state.has("refining"))return;
        try{
            var positions=definition.positions();com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position=positions.size()==1?positions.get(0):null;
            if(Jx3DesktopScreen.current() instanceof Jx3RefiningScreen refining){var context=refining.refiningTooltipPosition(event.getItemStack());if(context!=null)position=context;}
            if(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen
                    &&screen.getMenu() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu){
                var hovered=screen.getSlotUnderMouse();int index=hovered==null?-1:screen.getMenu().slots.indexOf(hovered)-com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu.EQUIPMENT;
                if(index>=0&&index<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.values().length
                        &&net.minecraft.world.item.ItemStack.matches(event.getItemStack(),hovered.getItem()))position=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.values()[index];
            }
            if(position==null||position==com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.ARROW)return;
            var saved=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(RpgClient.state.get("refining"),com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningState.class);
            if(saved==null)return;saved.sanitize();
            int level=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningAttributes.effectiveLevel(definition,saved.progress(position),0);
            String suffix=Jx3UiSkin.originalText("STR_ADD_VALUE2","");if(level==0||suffix.isBlank())return;
            var assets=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets.installed();if(assets.attributeStyle(192)==null)return;
            var attributes=assets.attributes();var rules=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningRules.bundled();
            var old=new java.util.ArrayList<net.minecraft.network.chat.Component>();var replacement=new java.util.ArrayList<net.minecraft.network.chat.Component>();
            for(var value:attributes.resolve(definition).attributes()){
                var refined=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningAttributes.apply(rules,value,level);
                var lines=attributes.describe(value);String delta=attributes.strengthDifference(value,refined);
                for(int i=0;i<lines.size();i++){
                    var line=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem.attributeLine(lines.get(i));old.add(line.copy());
                    if(i==lines.size()-1&&!delta.isBlank())line.append(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem.attributeLine(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment(suffix.replace("<D0>",delta),192)));
                    replacement.add(line);
                }
            }
            var tooltip=event.getToolTip();if(tooltip.size()<old.size()+1)return;
            for(int i=0;i<old.size();i++)if(!tooltip.get(i+1).getString().equals(old.get(i).getString()))return;
            for(int i=0;i<replacement.size();i++)tooltip.set(i+1,replacement.get(i));
        }catch(java.io.IOException|IllegalArgumentException invalid){
            // Keep the original item tooltip if its synchronized slot or source template is unavailable.
        }
    }
    private static boolean enabled() {
        var screen=Minecraft.getInstance().screen;
        return (screen instanceof Jx3BackpackScreen || screen instanceof Jx3CharacterScreen || screen instanceof Jx3SkillScreen
                ||screen==null&&RpgClient.ready&&RpgClient.connected()&&Jx3UiSkin.hudReady()) && Jx3UiSkin.has("tooltip/image_bg");
    }

    @SubscribeEvent public static void background(RenderTooltipEvent.Pre event) {
        if(Jx3UiSkin.has("tip/image_bg"))return;
        if (!enabled() || event.getComponents().isEmpty() || event.isCanceled()) return;
        event.setFont(Jx3UiSkin.backpackFont(Minecraft.getInstance().font));
        int width=0, height=event.getComponents().size()==1 ? -2 : 0;
        for (var component:event.getComponents()) {
            width=Math.max(width, component.getWidth(event.getFont()));
            height+=component.getHeight();
        }
        var position=event.getTooltipPositioner().positionTooltip(event.getScreenWidth(),event.getScreenHeight(),
                event.getX(),event.getY(),width,height);
        var graphics=event.getGraphics();
        graphics.pose().pushPose();
        graphics.pose().translate(0,0,400);
        Jx3UiSkin.draw(graphics,"tooltip/image_bg",position.x()-5,position.y()-5,width+10,height+10);
        graphics.pose().popPose();
    }

    @SubscribeEvent public static void colors(RenderTooltipEvent.Color event) {
        if (!enabled()) return;
        event.setBackground(0);
        event.setBorderStart(0);
        event.setBorderEnd(0);
    }
}
