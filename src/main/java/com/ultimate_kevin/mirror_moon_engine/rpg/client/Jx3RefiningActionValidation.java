package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Consumer;

/** Actual character entry, original refine controls, packet32/33, cancellation and a real material transaction. */
public final class Jx3RefiningActionValidation {
    private static int delay,oldGui;
    private static HudLayout oldHud;
    private static Jx3RefiningMath.Quote first;
    private static RpgNetwork.RefineAttempt stale;
    private static double walkX,walkZ;
    private static long worldTime;
    private static float cameraYaw,cameraPitch;
    private static Jx3Layout.Rect beforeDrag;
    private static List<String> lastTooltip=List.of();
    private static final List<java.util.Map<String,Object>> modalTipMetrics=new java.util.ArrayList<>();
    private static void modalTipMetric(String stage)throws Exception {
        var mc=Minecraft.getInstance();var frame=Jx3Tooltip.lastFrame();
        modalTipMetrics.add(java.util.Map.of("stage",stage,"guiScale",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,
                "hasTip",frame!=null,"itemTip",frame!=null&&frame.item(),"staying",Jx3Tooltip.staying(),"source",frame==null?"":frame.source(),
                "confirmationOptions",ui().confirmationOptions(),"pickerQuantity",ui().pickerQuantityOpen()));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/modal-tooltip-native-metrics.json"),SkillCodec.GSON.toJson(modalTipMetrics));
    }
    private static java.util.Map<Jx3EquipmentSlot,CompoundTag> wornBefore;
    private static java.util.Map<Integer,CompoundTag> autoBagBefore;
    private static String autoProgressBefore;
    private static long autoCopperBefore,autoTrainingBefore;
    private static Jx3SocketState socketBefore;
    private static RpgNetwork.SocketAttempt socketStale;
    private static double socketTherapyBefore;
    private static double coloredTherapyBefore;
    private static String coloredExpected;
    private static RpgNetwork.ColoredMount coloredReplay;
    private static RpgNetwork.ColoredBind coloredBindReplay;
    private static String coloredAnimationSample;
    private static int coloredPlanBeforePopup;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static void key(int code,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),code,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static Jx3RefiningScreen ui(){var screen=Minecraft.getInstance().screen;var panel=screen instanceof Jx3DesktopScreen<?> desktop?desktop.window(RpgDesktopMenu.REFINING):screen;check(panel instanceof Jx3RefiningScreen,"Actual original refine screen missing");return (Jx3RefiningScreen)panel;}
    private static Jx3Layout.Rect bagHit(int address){if(Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?> desktop){desktop.show(RpgDesktopMenu.BAG);return desktop.slotHit(RpgDesktopMenu.BAG,address);}var ui=ui();var s=ui.getMenu().slots.get(address);return new Jx3Layout.Rect((int)ui.screenCoordinate(ui.getGuiLeft()+s.x),(int)ui.screenCoordinate(ui.getGuiTop()+s.y),(int)ui.screenCoordinate(16),(int)ui.screenCoordinate(16));}
    private static void strengthen(){var screen=(Jx3CharacterScreen<?>)Minecraft.getInstance().screen;var r=Jx3UiSkin.layout("character").rectangle("CheckBox_StrengthenPage",48,24);Jx3MainbarValidation.click(new Jx3Layout.Rect((int)screen.screenCoordinate(screen.getGuiLeft()+Math.round(r.x()/2f)),(int)screen.screenCoordinate(screen.getGuiTop()+Math.round(r.y()/2f)),(int)screen.screenCoordinate(24),(int)screen.screenCoordinate(12)),0);}
    private static void typeNumber(String value){
        Jx3MainbarValidation.click(ui().materialControlHit("Edit_StoneN",0),0);key(GLFW.GLFW_KEY_END,true);key(GLFW.GLFW_KEY_END,false);
        for(int i=0;i<4;i++){key(GLFW.GLFW_KEY_BACKSPACE,true);key(GLFW.GLFW_KEY_BACKSPACE,false);}
        var mc=Minecraft.getInstance();value.codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));
    }
    private static void wornSnapshot(ServerPlayer p){wornBefore=new java.util.EnumMap<>(Jx3EquipmentSlot.class);for(var slot:Jx3EquipmentSlot.values())wornBefore.put(slot,RpgEquipmentSets.get(p,slot).save(new CompoundTag()));}
    private static void wornOnly(ServerPlayer p){for(var slot:Jx3EquipmentSlot.values())check(wornBefore.get(slot).equals(RpgEquipmentSets.get(p,slot).save(new CompoundTag())),"Read-only selector moved or changed worn equipment: "+slot);}
    private static void wornUnchanged(ServerPlayer p){wornOnly(p);unchanged(p,true);}
    private static void selectEveryPosition(boolean cangjian)throws Exception{
        check(ui().equipmentPositions()==(cangjian?13:12),"Original role-specific selector has the wrong number of positions");
        for(var slot:Jx3StrengthenGeometry.positions(cangjian)){Jx3MainbarValidation.click(ui().positionHit(slot),0);check(ui().selectedPosition()==slot&&ui().getMenu().getCarried().isEmpty(),"Original slot hit selected the wrong position or picked up equipment: "+slot);}
        server(Jx3RefiningActionValidation::wornUnchanged);
    }
    private static void rings(ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);
        try{
            var rules=Jx3RefiningRules.bundled();
            RpgEquipmentSets.set(p,Jx3EquipmentSlot.LEFT_RING,RpgNativeEquipment.create(8,41079));RpgEquipmentSets.set(p,Jx3EquipmentSlot.RIGHT_RING,RpgNativeEquipment.create(8,41079));
            check(c.refining.replace(rules,Jx3EquipmentSlot.LEFT_RING,c.refining.revision,new Jx3RefiningRules.Progress(2,43900)),"Left ring progress seed failed");
            check(c.refining.replace(rules,Jx3EquipmentSlot.RIGHT_RING,c.refining.revision,new Jx3RefiningRules.Progress(6,43900)),"Right ring progress seed failed");
            wornSnapshot(p);p.containerMenu.broadcastChanges();r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static String ringLine(int level)throws Exception{
        var item=ui().getMenu().slots.get(ui().getMenu().equipmentStart()+Jx3EquipmentSlot.LEFT_RING.ordinal()).getItem();var entry=RpgNativeEquipment.definition(item);check(entry!=null,"Actual native rings did not synchronize");
        var attributes=Jx3EquipmentAssets.installed().attributes();var rules=Jx3RefiningRules.bundled();
        for(var base:attributes.resolve(entry).attributes()){
            String delta=attributes.strengthDifference(base,Jx3RefiningAttributes.apply(rules,base,level));if(delta.isBlank())continue;
            var lines=attributes.describe(base);return RpgNativeEquipmentItem.attributeLine(lines.get(lines.size()-1)).getString()+Jx3UiSkin.originalText("STR_ADD_VALUE2","").replace("<D0>",delta);
        }throw new IllegalStateException("Native ring has no refinable tooltip attribute");
    }
    private static void hoverPosition(Jx3EquipmentSlot slot){var r=ui().positionHit(slot);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
    private static void cangjian(ServerPlayer p){
        var r=RpgServer.get(p.server);
        try{
            var light=RpgNativeEquipment.create(6,1);
            // ItemStack.of/setTag canonicalizes damageable saved stacks with Damage:0 on reload.
            // Initialize that normal state before taking the exact, unfiltered conservation snapshot.
            light.setDamageValue(0);light.getOrCreateTag().putString("selector_owner","light");
            var heavy=light.copy();heavy.getOrCreateTag().putString("selector_owner","heavy");
            RpgEquipmentSets.set(p,Jx3EquipmentSlot.MELEE_WEAPON,light);RpgEquipmentSets.set(p,Jx3EquipmentSlot.BIG_SWORD,heavy);
            wornSnapshot(p);p.containerMenu.broadcastChanges();r.setRole(p,"藏剑","");
        }
        catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void autoMaterials(ServerPlayer p,int mode){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        try{
            for(int address:RpgBagStorage.itemAddresses())bag.setItem(address,ItemStack.EMPTY);
            if(mode==0){bag.setItem(0,RpgNativeStone.create(24442,1));bag.setItem(1,RpgNativeStone.create(24423,2));bag.setItem(2,RpgNativeStone.create(24424,3));bag.setItem(3,RpgNativeStone.create(24425,4));bag.setItem(4,RpgNativeStone.create(24430,1));}
            if(mode==1)bag.setItem(0,RpgNativeStone.create(24428,200));
            if(mode==2){bag.setItem(0,RpgNativeStone.create(24442,2));bag.setItem(1,RpgNativeStone.create(8889,3));bag.setItem(2,RpgNativeStone.create(24423,4));}
            if(mode==3)bag.setItem(0,RpgNativeStone.create(24430,1));
            check(c.refining.replace(Jx3RefiningRules.bundled(),Jx3EquipmentSlot.MELEE_WEAPON,c.refining.revision,new Jx3RefiningRules.Progress(mode==0?0:7,43900)),"Cannot seed automatic-fill progress");
            autoBagBefore=new java.util.LinkedHashMap<>();for(int address:RpgBagStorage.itemAddresses())autoBagBefore.put(address,bag.getItem(address).save(new CompoundTag()));
            autoProgressBefore=SkillCodec.GSON.toJson(c.refining);autoCopperBefore=c.copper;autoTrainingBefore=c.cultivation;
            wornSnapshot(p);p.containerMenu.broadcastChanges();r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void autoConserved(ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        for(var entry:autoBagBefore.entrySet())check(entry.getValue().equals(bag.getItem(entry.getKey()).save(new CompoundTag())),"Automatic fill changed a real bag source: "+entry.getKey());
        for(var slot:Jx3EquipmentSlot.values())check(wornBefore.get(slot).equals(RpgEquipmentSets.get(p,slot).save(new CompoundTag())),"Automatic fill changed real equipment: "+slot);
        check(autoProgressBefore.equals(SkillCodec.GSON.toJson(c.refining))&&autoCopperBefore==c.copper&&autoTrainingBefore==c.cultivation,"Automatic fill charged currency, vigor, training or changed saved progress");
    }
    private static void socketSnapshot(ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        autoBagBefore=new java.util.LinkedHashMap<>();for(int address:RpgBagStorage.itemAddresses())autoBagBefore.put(address,bag.getItem(address).save(new CompoundTag()));
        autoProgressBefore=SkillCodec.GSON.toJson(c.refining);autoCopperBefore=c.copper;autoTrainingBefore=c.cultivation;extractSkills=List.copyOf(c.loadout);
        socketBefore=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(c.sockets),Jx3SocketState.class);wornSnapshot(p);
    }
    private static void socketSeed(ServerPlayer p,boolean weapon){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        try{
            for(int address:RpgBagStorage.itemAddresses())bag.setItem(address,ItemStack.EMPTY);
            bag.setItem(0,RpgNativeStone.create(24447,6));
            if(!weapon){c.sockets=new Jx3SocketState();var worn=RpgNativeEquipment.create(7,144);worn.setDamageValue(0);RpgEquipmentSets.set(p,Jx3EquipmentSlot.BANGLE,worn);}
            socketSnapshot(p);int fingerprint=bag.getItem(0).save(new CompoundTag()).hashCode();
            socketStale=new RpgNetwork.SocketAttempt(p.containerMenu.containerId,weapon?Jx3EquipmentSlot.BIG_SWORD:Jx3EquipmentSlot.BANGLE,c.sockets.revision,List.of(new RpgNetwork.SocketMaterial(0,0,fingerprint)));
            p.containerMenu.broadcastChanges();r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void socketConserved(ServerPlayer p){
        autoConserved(p);var c=RpgServer.get(p.server).character(p);
        check(socketBefore.snapshot().equals(c.sockets.snapshot())&&c.loadout.equals(extractSkills),"Socket draft or rejected confirmation changed saved holes or authored skills");
    }
    private static void socketApplied(ServerPlayer p,Jx3EquipmentSlot target,int count){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        for(var entry:autoBagBefore.entrySet()){
            var expected=entry.getValue();if(entry.getKey()==0){var item=ItemStack.of(expected);item.shrink(count);expected=item.save(new CompoundTag());}
            check(expected.equals(bag.getItem(entry.getKey()).save(new CompoundTag())),"Socket transaction consumed a different full-NBT source: "+entry.getKey());
        }
        check(c.sockets.revision==socketBefore.revision+1,"Socket confirmation did not commit exactly one revision");
        for(var position:Jx3EquipmentSlot.values())if(position!=Jx3EquipmentSlot.ARROW)for(int hole=0;hole<3;hole++){
            var expected=Jx3RefiningRules.nativeBox(position)==Jx3RefiningRules.nativeBox(target)&&hole<count?new Jx3SocketState.Progress(6223,43900):socketBefore.progress(position,hole);
            check(expected.equals(c.sockets.progress(position,hole)),"Socket transaction changed an unrelated hole or lost native enchant identity: "+position+"/"+hole);
        }
        check(autoProgressBefore.equals(SkillCodec.GSON.toJson(c.refining))&&autoCopperBefore==c.copper&&autoTrainingBefore==c.cultivation&&c.loadout.equals(extractSkills),"Socket transaction charged unrelated resources or changed authored skills");
        wornOnly(p);socketSnapshot(p);
    }
    private static String socketLine()throws Exception{
        var entry=RpgNativeEquipment.definition(ui().getMenu().slots.get(ui().getMenu().equipmentStart()+Jx3EquipmentSlot.BANGLE.ordinal()).getItem());
        var attributes=Jx3EquipmentAssets.installed().attributes();var base=attributes.socketBase(entry,0);
        return attributes.describe(Jx3SocketAttributes.apply(Jx3RefiningRules.bundled(),base,6)).stream().map(Jx3AttributeText.Fragment::text).reduce("",String::concat);
    }
    private static RpgNetwork.RefineExtract extractStale;
    private static Jx3ExtractionMath.Quote extractQuote;
    private static CompoundTag extractBagExpected;
    private static long extractVigor;
    private static List<String> extractSkills;
    private static void extractionSeed(ServerPlayer p,Jx3EquipmentSlot slot,int level,int quality){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        try{
            for(int address:RpgBagStorage.itemAddresses())bag.setItem(address,ItemStack.EMPTY);
            bag.setItem(0,RpgNativeStone.create(24442,1999));
            check(c.refining.replace(Jx3RefiningRules.bundled(),slot,c.refining.revision,new Jx3RefiningRules.Progress(level,quality)),"Cannot seed extraction progress");
            c.copper=100_000_000;extractQuote=new Jx3ExtractionMath(Jx3RefiningRules.bundled()).quote(slot,c.refining.progress(slot),false);
            var planned=RpgBagStorage.load(bag.save());for(var material:extractQuote.materials()){var item=RpgNativeStone.create(material.id(),material.count());planned.insert(item);check(item.isEmpty(),"Extraction fixture has no return space");}extractBagExpected=planned.save();
            autoBagBefore=new java.util.LinkedHashMap<>();for(int address:RpgBagStorage.itemAddresses())autoBagBefore.put(address,bag.getItem(address).save(new CompoundTag()));
            autoProgressBefore=SkillCodec.GSON.toJson(c.refining);autoCopperBefore=c.copper;autoTrainingBefore=c.cultivation;extractVigor=c.refining.vigor;extractSkills=List.copyOf(c.loadout);
            extractStale=new RpgNetwork.RefineExtract(p.containerMenu.containerId,slot,c.refining.revision);
            wornSnapshot(p);p.containerMenu.broadcastChanges();r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void extractionApplied(ServerPlayer p,Jx3EquipmentSlot slot){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        check(c.refining.progress(slot).equals(new Jx3RefiningRules.Progress(0,0))&&c.copper==autoCopperBefore-extractQuote.copper(),"Original extraction did not clear progress and charge its exact quote");
        check(extractBagExpected.equals(bag.save())&&c.refining.vigor==extractVigor&&c.cultivation==autoTrainingBefore&&c.loadout.equals(extractSkills),"Original extraction changed unrelated resources or returned different material stacks");wornOnly(p);
        autoBagBefore=new java.util.LinkedHashMap<>();for(int address:RpgBagStorage.itemAddresses())autoBagBefore.put(address,bag.getItem(address).save(new CompoundTag()));
        autoProgressBefore=SkillCodec.GSON.toJson(c.refining);autoCopperBefore=c.copper;
    }
    private static void expanded(ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);
        try{
            check(c.refining.replace(Jx3RefiningRules.bundled(),Jx3EquipmentSlot.MELEE_WEAPON,c.refining.revision,new Jx3RefiningRules.Progress(5,43900)),"Cannot seed native expanded slot");
            var bag=r.bags.get(p);bag.setItem(2,RpgNativeStone.create(24423,30));bag.setItem(3,RpgNativeStone.create(24424,30));bag.setItem(4,RpgNativeStone.create(24425,30));r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void seed(ServerPlayer p){
        Jx3NativeEquipmentValidation.prepare(p);var r=RpgServer.get(p.server);var c=r.character(p);for(var slot:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,slot,ItemStack.EMPTY);
        c.role="天策";c.stats.level=130;c.refining=new Jx3RefiningState();c.copper=100_000_000;c.cultivation=1_000_000;
        try{
            RpgEquipmentSets.set(p,Jx3EquipmentSlot.PANTS,RpgNativeEquipment.create(7,111020));var bag=r.bags.get(p);bag.setItem(0,RpgNativeStone.create(24430,20));bag.setItem(1,RpgNativeStone.create(24423,2000));
            first=new Jx3RefiningMath(Jx3RefiningRules.bundled()).quote(Jx3EquipmentSlot.PANTS,c.refining.progress(Jx3EquipmentSlot.PANTS),List.of(new Jx3RefiningMath.Stone(8,1)),false);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
        r.syncProgress(p);p.setHealth(10);
    }
    private static void coloredSeed(ServerPlayer p){
        var r=RpgServer.get(p.server);var bag=r.bags.get(p);
        try{
            for(int address:RpgBagStorage.itemAddresses())bag.setItem(address,ItemStack.EMPTY);
            bag.setItem(0,RpgNativeStone.create(75298,2));bag.setItem(1,RpgNativeStone.create(8853,1));
            bag.setItem(2,RpgNativeStone.create(12001,200));bag.setItem(3,RpgNativeStone.create(24447,1));
            for(int address=0;address<3;address++){
                var stack=bag.getItem(address);var item=RpgNativeStone.materialDefinition(stack);
                check(item!=null&&item.genre()==11&&RpgNativeStone.definition(stack)==null,"Colored material entered ordinary refining or lost its native genre");
                check(stack.getMaxStackSize()==item.maximumStack()&&ItemStack.matches(stack,ItemStack.of(stack.save(new CompoundTag()))),"Colored material lost source stack limits or NBT identity");
            }
            socketSnapshot(p);p.containerMenu.broadcastChanges();r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void coloredPlansSnapshot(ServerPlayer p){socketSnapshot(p);coloredExpected=SkillCodec.GSON.toJson(RpgServer.get(p.server).character(p).coloredStones);}
    private static void coloredPlansConserved(ServerPlayer p){socketConserved(p);check(coloredExpected.equals(SkillCodec.GSON.toJson(RpgServer.get(p.server).character(p).coloredStones)),"Colored preview or stale confirmation changed saved plans/bindings");}
    private static void coloredPlansSeed(ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        try{
            c.role="\u85cf\u5251";c.stats.level=130;c.stats.maxHealthBonus=10000;c.coloredStones=new Jx3ColoredStoneState();c.sockets=new Jx3SocketState();
            for(var entry:java.util.Map.of(Jx3EquipmentSlot.MELEE_WEAPON,new int[]{6,367},Jx3EquipmentSlot.BIG_SWORD,new int[]{6,613},Jx3EquipmentSlot.CHEST,new int[]{7,425},Jx3EquipmentSlot.PANTS,new int[]{7,111020},Jx3EquipmentSlot.BANGLE,new int[]{7,144}).entrySet()){
                var item=RpgNativeEquipment.create(entry.getValue()[0],entry.getValue()[1]);item.setDamageValue(0);RpgEquipmentSets.set(p,entry.getKey(),item);
            }
            for(var position:List.of(Jx3EquipmentSlot.CHEST,Jx3EquipmentSlot.PANTS,Jx3EquipmentSlot.BANGLE))for(var hole:Jx3RefiningRules.bundled().box(position).gems())
                if(RpgNativeEquipment.definition(RpgEquipmentSets.get(p,position)).integer("DiamondAttributeID"+(hole.position()+1))>0)c.sockets.replace(Jx3RefiningRules.bundled(),position,hole.position(),c.sockets.revision,Jx3SocketRules.bundled().prepare(position,hole.position(),Jx3SocketState.EMPTY,24443));
            for(int address:RpgBagStorage.itemAddresses())bag.setItem(address,ItemStack.EMPTY);
            bag.setItem(0,RpgNativeStone.create(15241,3));bag.setItem(1,RpgNativeStone.create(75298,3));bag.setItem(2,RpgNativeStone.create(24447,20));
            for(int i=3;i<=4;i++){var weapon=RpgNativeEquipment.create(6,i==3?613:367);weapon.setDamageValue(0);bag.setItem(i,weapon);}
            coloredReplay=new RpgNetwork.ColoredMount(p.containerMenu.containerId,0,1,0,bag.getItem(0).save(new CompoundTag()).hashCode());
            coloredPlansSnapshot(p);p.containerMenu.broadcastChanges();r.syncProgress(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void coloredPlansMounted(ServerPlayer p,int plan,int address,int item){
        var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        try{
            for(var entry:autoBagBefore.entrySet()){var expected=entry.getValue();if(entry.getKey()==address){var stack=ItemStack.of(expected);stack.shrink(1);expected=stack.save(new CompoundTag());}check(expected.equals(bag.getItem(entry.getKey()).save(new CompoundTag())),"Colored transaction consumed a different full-NBT material");}
            check(c.coloredStones.progress(plan).equals(Jx3ColoredStoneRules.prepare(item)),"Colored transaction stored a different source enchant/quality");
            check(c.sockets.snapshot().equals(socketBefore.snapshot())&&autoProgressBefore.equals(SkillCodec.GSON.toJson(c.refining))&&c.copper==autoCopperBefore&&c.cultivation==autoTrainingBefore&&c.loadout.equals(extractSkills),"Colored transaction changed unrelated slots/resources or old skills");wornOnly(p);coloredPlansSnapshot(p);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void unchanged(ServerPlayer p,boolean refined){
        var r=RpgServer.get(p.server);var c=r.character(p);int count=refined?19:20;
        check(r.bags.get(p).getItem(0).getCount()==count&&r.bags.get(p).getItem(1).getCount()==2000,"Original material conservation failed");
        check(c.copper==100_000_000L-(refined?first.copper():0)&&c.cultivation==1_000_000L-(refined?first.training():0)&&c.refining.vigor==3000-(refined?first.vigor():0),"Refinement cancelled/replayed or charged unexpected resource values");
        check(c.refining.progress(Jx3EquipmentSlot.PANTS).level()==(refined?1:0)&&c.loadout.get(0).equals(Jx3NativeEquipmentValidation.SKILL),"Real slot level or custom skill binding changed");
    }
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();int tick=realTick-delay;
        if(tick==65&&!(mc.screen instanceof Jx3CharacterScreen<?>)){check(++delay<200,"Actual C character entry did not open");return false;}
        if(tick==100&&(!(mc.screen instanceof Jx3RefiningScreen)&&!(mc.screen instanceof Jx3DesktopScreen<?> desktop&&desktop.window(RpgDesktopMenu.REFINING)!=null)||mc.player.containerMenu.slots.get(0).getItem().getCount()!=20)){check(++delay<200,"Actual32 menu/material synchronization missing");return false;}
        if(tick==20){
            modalTipMetrics.clear();
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Refining actions require disposable world");
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"External UI pack selected");
            oldHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);HudSettings.get().numberKeys=true;HudSettings.get().actionBarPage=1;oldGui=mc.options.guiScale().get();mc.options.guiScale().set(2);mc.resizeDisplay();if(mc.screen!=null)mc.screen.onClose();server(Jx3RefiningActionValidation::seed);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,false,net.minecraftforge.event.entity.player.ItemTooltipEvent.class,event->{if(Jx3DesktopScreen.current() instanceof Jx3RefiningScreen)lastTooltip=event.getToolTip().stream().map(net.minecraft.network.chat.Component::getString).toList();});
            Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-refining-actions-client-result.txt"));
        }
        if(tick==40)key(GLFW.GLFW_KEY_C,true);if(tick==41)key(GLFW.GLFW_KEY_C,false);
        if(tick==70)strengthen();
        if(tick==105){check(ui().equipmentPositions()==12,"Normal role should show twelve native strengthening positions");for(var slot:Jx3StrengthenGeometry.positions(false)){Jx3MainbarValidation.click(ui().positionHit(slot),0);check(ui().selectedPosition()==slot&&ui().getMenu().getCarried().isEmpty(),"Original normal-role slot hit failed: "+slot);}}
        if(tick==115)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.PANTS),0);
        if(tick==125)shot.accept("jx3-refining-actions-empty-gui2.png");
        if(tick==130){Jx3MainbarValidation.click(bagHit(0),0);var item=mc.player.containerMenu.slots.get(0).getItem();stale=new RpgNetwork.RefineAttempt(mc.player.containerMenu.containerId,Jx3EquipmentSlot.PANTS,0,List.of(new RpgNetwork.RefineMaterial(0,1,item.save(new CompoundTag()).hashCode())));}
        if(tick==134)Jx3FeedbackValidation.hoverSlot(ui(),0);
        if(tick==138){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Refining fixture has no real bag tooltip");key(GLFW.GLFW_KEY_LEFT_SHIFT,true);}
        if(tick==140){check(ui().selectedCount()==1,"Real original material click did not select one unit");check(!Jx3Tooltip.staying(),"Item tooltip unexpectedly acquired skill-only ShiftStay");modalTipMetric("ordinary-item-before-confirm");server(p->unchanged(p,false));shot.accept("jx3-refining-actions-selected-gui2.png");}
        if(tick==145)Jx3MainbarValidation.click(ui().refineButton(),0);
        if(tick==147){check(!Jx3Tooltip.staying()&&Jx3Tooltip.lastFrame()==null,"New confirmation retained the prior item tooltip");key(GLFW.GLFW_KEY_LEFT_SHIFT,false);}
        if(tick==152)Jx3FeedbackValidation.hoverSlot(ui(),0);
        if(tick==155){check(ui().boxPaints().isEmpty()&&Jx3Tooltip.lastFrame()==null,"Refining confirmation retained underlying bag state/tooltip");modalTipMetric("confirmation-bag-blocked-gui2");shot.accept("jx3-refining-actions-confirm-gui2.png");}
        if(tick==157){var at=ui().materialItemHit(0);pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);}
        if(tick==158){check(Jx3Tooltip.lastFrame()==null,"Material row bypassed confirmation tooltip ownership");modalTipMetric("confirmation-material-blocked-gui2");shot.accept("jx3-refining-modal-material-tooltip-blocked-gui2.png");}
        if(tick==160)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==162)Jx3FeedbackValidation.hoverSlot(ui(),0);
        if(tick==166){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Cancel did not restore ordinary bag tooltips");modalTipMetric("cancel-restores-bag-gui2");shot.accept("jx3-refining-modal-tooltip-restored-gui2.png");}
        if(tick==170){check(ui().selectedCount()==1,"Cancel discarded the player's material draft");server(p->unchanged(p,false));}
        if(tick==180)Jx3MainbarValidation.click(ui().refineButton(),0);
        if(tick==185)Jx3MainbarValidation.click(ui().confirmButton(true),0);
        if(tick==210){check(ui().selectedCount()==0&&mc.player.containerMenu.slots.get(0).getItem().getCount()==19,"Actual33 result did not consume one unit/clear draft");server(p->unchanged(p,true));shot.accept("jx3-refining-actions-success-gui2.png");}
        if(tick==220){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==230)Jx3MainbarValidation.click(bagHit(0),0);
        if(tick==240)shot.accept("jx3-refining-actions-selected-gui4.png");
        if(tick==245)Jx3MainbarValidation.click(ui().refineButton(),0);
        if(tick==250)Jx3FeedbackValidation.hoverSlot(ui(),0);
        if(tick==255){check(Jx3Tooltip.lastFrame()==null&&ui().boxPaints().isEmpty(),"GUI4 confirmation retained a background tooltip");modalTipMetric("confirmation-bag-blocked-gui4");shot.accept("jx3-refining-actions-confirm-gui4.png");}
        if(tick==260)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==270)RpgNetwork.CHANNEL.sendToServer(stale);
        if(tick==290){server(p->unchanged(p,true));check(ui().selectedCount()==1,"Rejected old confirmation changed the current draft");shot.accept("jx3-refining-actions-stale-rejected-gui4.png");}
        if(tick==300){walkX=mc.player.getX();walkZ=mc.player.getZ();worldTime=mc.getSingleplayerServer().overworld().getGameTime();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==315){key(mc.options.keyUp.getKey().getValue(),false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1&&mc.getSingleplayerServer().overworld().getGameTime()>worldTime,"Refining window blocked movement or server ticks");}
        if(tick==320){cameraYaw=Mod.yaw;cameraPitch=Mod.pitch;var r=ui().cameraHit();double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;pointer(x,y);pointer(x,y);mouse(1,true);pointer(x+24,y-12);check(Jx3ScreenCamera.dragging(),"Refining background did not start camera drag");}
        if(tick==330){check(Math.abs(net.minecraft.util.Mth.wrapDegrees(Mod.yaw-cameraYaw))>.1,"Refining window blocked camera yaw");mouse(1,false);check(!Jx3ScreenCamera.dragging()&&GLFW.glfwGetInputMode(mc.getWindow().getWindow(),GLFW.GLFW_CURSOR)==GLFW.GLFW_CURSOR_NORMAL,"Refining camera release did not restore cursor");server(p->unchanged(p,true));check(ui().selectedCount()==1&&ui().getMenu().getCarried().isEmpty(),"Camera drag changed selected materials");}
        if(tick==335){beforeDrag=ui().equipmentHit();var r=ui().headerHit();double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;pointer(x,y);mouse(0,true);pointer(x+30,y+12);}
        if(tick==345){mouse(0,false);var after=ui().equipmentHit();check(after.x()>beforeDrag.x()+10&&after.y()>beforeDrag.y()+3,"Actual header drag did not move the refining window");check(ui().selectedCount()==1,"Window drag discarded material draft");server(p->unchanged(p,true));shot.accept("jx3-refining-actions-dragged-gui4.png");}
        if(tick==360)key(GLFW.GLFW_KEY_ESCAPE,true);if(tick==361)key(GLFW.GLFW_KEY_ESCAPE,false);
        if(tick==370)key(GLFW.GLFW_KEY_1,true);if(tick==371)key(GLFW.GLFW_KEY_1,false);
        if(tick==410){check(mc.player.getHealth()==13,"Existing authored skill failed after real refinement");server(p->unchanged(p,true));}
        if(tick==420)server(Jx3RefiningActionValidation::expanded);
        if(tick==430)key(GLFW.GLFW_KEY_C,true);if(tick==431)key(GLFW.GLFW_KEY_C,false);
        if(tick==450)strengthen();
        if(tick==480)Jx3MainbarValidation.click(bagHit(1),0);
        if(tick==490){check(ui().materialRowCount()==1,"Native expanded material row missing");Jx3MainbarValidation.click(ui().materialControlHit("Btn_Increase",0),0);}
        if(tick==495)check(ui().selectedCount()==2,"Original plus button did not add one unit");
        if(tick==500)Jx3MainbarValidation.click(ui().materialControlHit("Btn_Reduce",0),0);
        if(tick==505)check(ui().selectedCount()==1,"Original minus button did not remove one unit");
        if(tick==510)typeNumber("9999");
        if(tick==515){check(ui().selectedCount()==128&&ui().textInputActive(),"Original numeric input did not clamp at128 or keep focus");walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==535){key(mc.options.keyUp.getKey().getValue(),false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)<.03,"Editing material quantity allowed movement");server(p->unchanged(p,true));shot.accept("jx3-refining-actions-expanded128-gui4.png");}
        if(tick==540){key(GLFW.GLFW_KEY_ENTER,true);key(GLFW.GLFW_KEY_ENTER,false);check(!ui().textInputActive(),"Quantity Enter did not release typing focus");mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==555){check(ui().selectedCount()==128&&ui().materialRowCount()==1,"GUI resize lost original numeric material draft");shot.accept("jx3-refining-actions-expanded128-gui2.png");}
        if(tick==560)Jx3MainbarValidation.click(ui().materialControlHit("Btn_Reduce",0),0);
        if(tick==565)check(ui().selectedCount()==127,"Minus from128 did not retain127 units");
        if(tick==570)typeNumber("0");
        if(tick==575)check(ui().selectedCount()==0&&ui().materialRowCount()==0,"Zero quantity did not remove the original material row");
        if(tick==580)Jx3MainbarValidation.click(bagHit(1),0);if(tick==581)Jx3MainbarValidation.click(bagHit(2),0);
        if(tick==590){check(ui().selectedCount()==2&&ui().materialRowCount()==1,"Same native material from two source stacks did not share one numeric row");Jx3MainbarValidation.click(ui().materialControlHit("Btn_Delete",0),0);}
        if(tick==595){check(ui().selectedCount()==0&&ui().materialRowCount()==0,"Native delete button did not clear all matching source selections");server(p->unchanged(p,true));}
        if(tick==600)Jx3MainbarValidation.click(bagHit(0),0);if(tick==601)Jx3MainbarValidation.click(bagHit(1),0);if(tick==602)Jx3MainbarValidation.click(bagHit(3),0);if(tick==603)Jx3MainbarValidation.click(bagHit(4),0);
        if(tick==610){check(ui().selectedCount()==4&&ui().materialRowCount()==3&&ui().firstMaterialId()==24423&&ui().lastMaterialId()==24425,"Original level-sorted material viewport does not show three of four rows");check(ui().materialRowsFit(),"Expanded material controls overlap the original cost block");shot.accept("jx3-refining-actions-expanded-rows-gui2.png");}
        if(tick==615){var at=ui().materialControlHit("Box_SpecialStone",2);pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==625){check(ui().firstMaterialId()==24424&&ui().lastMaterialId()==24430&&ui().selectedCount()==4,"Material wheel did not reach the fourth original row or changed the draft");server(p->unchanged(p,true));shot.accept("jx3-refining-actions-expanded-scrolled-gui2.png");}
        if(tick==640)server(Jx3RefiningActionValidation::rings);
        if(tick==660)selectEveryPosition(false);
        if(tick==670)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.LEFT_RING),0);
        if(tick==675)hoverPosition(Jx3EquipmentSlot.LEFT_RING);
        if(tick==685){check(!ringLine(2).equals(ringLine(6))&&lastTooltip.contains(ringLine(2)),"Actual left-ring tooltip lost its own slot2 context");shot.accept("jx3-refining-actions-selector-left-ring-gui2.png");}
        if(tick==690)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.RIGHT_RING),0);
        if(tick==695)hoverPosition(Jx3EquipmentSlot.RIGHT_RING);
        if(tick==705){check(lastTooltip.contains(ringLine(6)),"Actual right-ring tooltip lost its own slot6 context");server(Jx3RefiningActionValidation::wornUnchanged);shot.accept("jx3-refining-actions-selector-right-ring-gui2.png");}
        if(tick==710){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==720)selectEveryPosition(false);
        if(tick==725)shot.accept("jx3-refining-actions-selector-normal-gui4.png");
        if(tick==735)server(Jx3RefiningActionValidation::cangjian);
        if(tick==760){selectEveryPosition(true);check(ui().selectedPosition()==Jx3EquipmentSlot.BIG_SWORD,"Original Cangjian selector did not retain the heavy-sword selection");}
        if(tick==765)hoverPosition(Jx3EquipmentSlot.BIG_SWORD);
        if(tick==775)shot.accept("jx3-refining-actions-selector-cangjian-gui4.png");
        if(tick==780){Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);var state=SkillCodec.GSON.fromJson(RpgClient.state.get("refining"),Jx3RefiningState.class);check(state.progress(Jx3EquipmentSlot.MELEE_WEAPON).level()==5&&state.progress(Jx3EquipmentSlot.BIG_SWORD).level()==5,"Cangjian separate selector hits did not share native weapon slot progress");}
        if(tick==790){mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==800){selectEveryPosition(true);shot.accept("jx3-refining-actions-selector-cangjian-gui2.png");}
        if(tick==830)server(Jx3RefiningActionValidation::wornUnchanged);
        if(tick==835)server(p->autoMaterials(p,0));
        if(tick==855)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==865)Jx3MainbarValidation.click(bagHit(4),0);
        if(tick==875){check(ui().selectedSources().equals(java.util.Map.of(4,1)),"Manual high stone draft missing before original replacement plan");Jx3MainbarValidation.click(ui().fillButton(),0);}
        if(tick==890){check(ui().selectedSources().equals(java.util.Map.of(0,1,1,2,2,2,3,4))&&ui().confirmationOptions()==0,"Original mixed-level minimum-cost plan did not replace the100percent manual draft");server(Jx3RefiningActionValidation::autoConserved);shot.accept("jx3-refining-actions-autofill-mixed-gui2.png");}
        if(tick==900)server(p->autoMaterials(p,1));
        if(tick==920)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==930)Jx3MainbarValidation.click(ui().fillButton(),0);
        if(tick==945){check(ui().selectedCount()>16&&ui().selectedCount()<=128&&ui().materialRowCount()==1&&ui().materialRowTitle(0).equals("六级五行石（可交易）")&&ui().confirmationOptions()==0,"Expanded original plan or source material title missing");server(Jx3RefiningActionValidation::autoConserved);shot.accept("jx3-refining-actions-autofill-expanded-gui2.png");}
        if(tick==950)Jx3MainbarValidation.click(ui().refineButton(),0);
        if(tick==955){check(ui().confirmationOptions()==2,"Original rich-text refinement confirmation missing");shot.accept("jx3-refining-actions-autofill-rich-confirm-gui2.png");}
        if(tick==960)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==965)server(Jx3RefiningActionValidation::autoConserved);
        if(tick==970)server(p->autoMaterials(p,2));
        if(tick==990)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==1000)Jx3MainbarValidation.click(ui().fillButton(),0);
        if(tick==1005){check(ui().confirmationOptions()==1&&ui().selectedCount()==9,"Original insufficient-plan notice or fallback missing");Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.PANTS),0);check(ui().selectedPosition()==Jx3EquipmentSlot.MELEE_WEAPON,"Single-option notice allowed a click into the equipment pane");shot.accept("jx3-refining-actions-autofill-insufficient-gui2.png");}
        if(tick==1010){key(GLFW.GLFW_KEY_ENTER,true);key(GLFW.GLFW_KEY_ENTER,false);var r=ui().headerHit();pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==1020){check(ui().confirmationOptions()==0&&ui().materialRowCount()==2&&ui().materialRowTitle(0).equals("一级五行石")&&ui().materialRowTitle(1).equals("一级五行石（可交易）"),"Original bound/level grouping or literal Chinese numerals are incorrect");server(Jx3RefiningActionValidation::autoConserved);shot.accept("jx3-refining-actions-autofill-bound-groups-gui2.png");}
        if(tick==1025)Jx3MainbarValidation.click(ui().materialControlHit("Btn_Delete",0),0);
        if(tick==1035){check(ui().selectedSources().equals(java.util.Map.of(2,4)),"Deleting the original bound group did not clear both native item variants");server(Jx3RefiningActionValidation::autoConserved);}
        if(tick==1040)server(p->autoMaterials(p,3));
        if(tick==1055)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==1060)Jx3MainbarValidation.click(bagHit(0),0);
        if(tick==1065)Jx3MainbarValidation.click(ui().fillButton(),0);
        if(tick==1070){check(ui().confirmationOptions()==1&&ui().selectedSources().equals(java.util.Map.of(0,1)),"Original empty automatic plan did not preserve the manual higher-level draft");shot.accept("jx3-refining-actions-autofill-empty-gui2.png");}
        if(tick==1080){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==1095)server(Jx3RefiningActionValidation::autoConserved);
        if(tick==1105)server(p->extractionSeed(p,Jx3EquipmentSlot.CHEST,3,22000));
        if(tick==1120){Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.CHEST),0);Jx3MainbarValidation.click(ui().tabHit(true),0);}
        if(tick==1130){check(ui().extracting()&&ui().materialRowCount()==0&&ui().selectedCount()==0&&ui().returnPreviewCount()>0,"Extract page retained refine controls or lost old-season returns");shot.accept("jx3-refining-actions-extract-old-season-gui2.png");}
        if(tick==1140)Jx3MainbarValidation.click(ui().extractionButton(),0);
        if(tick==1145){check(ui().confirmationEnabled(),"Purple extraction incorrectly delayed confirmation");shot.accept("jx3-refining-actions-extract-confirm-gui2.png");}
        if(tick==1150)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==1160)server(Jx3RefiningActionValidation::autoConserved);
        if(tick==1170)Jx3MainbarValidation.click(ui().extractionButton(),0);
        if(tick==1175)Jx3MainbarValidation.click(ui().confirmButton(true),0);
        if(tick==1190){server(p->extractionApplied(p,Jx3EquipmentSlot.CHEST));shot.accept("jx3-refining-actions-extract-returned-gui2.png");}
        if(tick==1200)RpgNetwork.CHANNEL.sendToServer(extractStale);
        if(tick==1210)server(Jx3RefiningActionValidation::autoConserved);
        if(tick==1220)server(p->extractionSeed(p,Jx3EquipmentSlot.MELEE_WEAPON,7,43900));
        if(tick==1240)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==1245)Jx3MainbarValidation.click(ui().extractionButton(),0);
        if(tick==1250){check(ui().confirmationOptions()==2&&!ui().confirmationEnabled(),"Orange extraction confirmation lacks the original five-second delay");key(GLFW.GLFW_KEY_ENTER,true);key(GLFW.GLFW_KEY_ENTER,false);server(Jx3RefiningActionValidation::autoConserved);shot.accept("jx3-refining-actions-extract-orange-delay-gui2.png");}
        if(tick==1260)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==1270)server(Jx3RefiningActionValidation::autoConserved);
        if(tick==1280)Jx3MainbarValidation.click(ui().extractionButton(),0);
        if(tick==1400){check(ui().confirmationEnabled(),"Orange extraction confirmation did not enable after its delay");shot.accept("jx3-refining-actions-extract-orange-ready-gui2.png");Jx3MainbarValidation.click(ui().confirmButton(true),0);}
        if(tick==1420){server(p->extractionApplied(p,Jx3EquipmentSlot.MELEE_WEAPON));check(ui().returnPreviewCount()==0,"Extract return preview remained after reset");shot.accept("jx3-refining-actions-extract-orange-cleared-gui2.png");}
        if(tick==1430){mc.options.guiScale().set(4);mc.options.save();mc.resizeDisplay();}
        if(tick==1450){Jx3MainbarValidation.click(ui().tabHit(true),0);shot.accept("jx3-refining-actions-extract-gui4.png");}
        if(tick==1460)Jx3MainbarValidation.click(ui().tabHit(false),0);
        if(tick==1470){check(!ui().extracting()&&ui().returnPreviewCount()==0,"Extract preview remained on the refine page");shot.accept("jx3-refining-actions-extract-back-to-refine-gui4.png");}
        if(tick==1480)server(p->extractionSeed(p,Jx3EquipmentSlot.MELEE_WEAPON,1,43900));
        if(tick==1495){Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);Jx3MainbarValidation.click(ui().tabHit(true),0);}
        if(tick==1505)Jx3MainbarValidation.click(ui().extractionButton(),0);
        if(tick==1515){check(ui().confirmationOptions()==2&&ui().confirmationEnabled(),"GUI4 extraction confirmation missing");Jx3MainbarValidation.click(ui().confirmButton(true),0);}
        if(tick==1540){server(p->{extractionApplied(p,Jx3EquipmentSlot.MELEE_WEAPON);var bag=RpgServer.get(p.server).bags.get(p);check(bag.getItem(0).getCount()==2000&&bag.getItem(1).getCount()==1&&RpgNativeStone.materialDefinition(bag.getItem(1)).id()==24442,"Original material stack limit did not split the extraction overflow");});shot.accept("jx3-refining-actions-extract-stack-overflow-gui4.png");}
        if(tick==3680){server(Jx3RefiningActionValidation::coloredPlansConserved);Mod.yaw=cameraYaw;Mod.pitch=cameraPitch;mc.options.guiScale().set(oldGui);mc.options.save();mc.resizeDisplay();HudSettings.set(oldHud);HudSettings.save();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-refining-actions-client-result.txt"),"PASS\nActual C character Strengthen entry, original window/menu32, equipment selection and real bag material selection, source quote, GUI2/4 original confirmation/cancel, actual33 success20to19 with exact copper/vigor/training and slot1 progress, preserved2000otherstones, rejected old33 replay, movement/server ticks, camera capture/release, header drag and old authored heal10to13. Expanded128 numeric edit/clamp, plus/minus/zero/delete, multi-source grouping, GUI4to2 retention, typing guard and real wheel to the fourth level-sorted row passed. Normal12/Cangjian13 selector remains read-only, shared light/heavy progress5 and independently rendered left2/right6 ring tooltip additions. Original AutoSelectDiamond minimum-cost mixed plan replaces an existing100percent draft; level6 expanded plan, one-option insufficient/empty notices, source Chinese numerals/trade suffix, level/binding grouping across different item IDs and group delete verified. Rich-text confirmation rendered. Exact full bag/worn NBT, progress and resource conservation checked throughout automatic-fill phases. Controlled callbacks. Actual34 extraction, old-season quality preview, original silhouettes/captions, cancellation and orange five-second delay (including blocked early Enter), exact returned bound stack merge/overflow, exact fees, cleared light/heavy progress and rejected replay, GUI2/4 switching passed. Actual35 ordinary socket tab, two-hole therapy preview, confirmation/cancel/right-click removal, shared three-hole material source, GUI4to2 draft retention, exact one/three unit consumption with native enchant6223/quality43900 and single revision, actual synchronized therapy+288/tooltips, Cangjian light/heavy sharing and stale replay rejection passed. Original SmallBag custom owned/example rows, name search/typing guard, actual source selection, drag between holes, drag-out cancellation, bag-to-hole drag with constant cursor extent, resize closure/draft retention, refine material picker and original numeric accept/cancel also passed. Parent bag search focus release, movement with picker open, search typing guard,30 distinct owned stacks, wheel-to-base-cell29/fixed-address1474 and original scrollbar thumb drag also passed. Colored stone original icon/name/three direct attributes and source conditions, real Chinese bag search/strengthening category, source stack bounds, no ordinary-refine reservation and full-NBT conservation in GUI2/4 also passed. Actual36 colored mounting with source confirmation/cancel and single-unit consumption, actual37 worn weapon binding and38 held weapon binding, two saved plans and six-row binding pane, original four-choice miniature picker,118therapy on the existing stats backend, inactive physical-sword gray attributes, held-icon extent/drag-out cancel, miniature-open movement, stale36/37 rejection and GUI2/4 passed. Original weapon right-click menu, Escape/outside cancellation without click-through, popup-open movement, GUI2/4 resize closure, actual menu deletion and stale-menu revision rejection, source selected-plan animation and one-shot mounting burst also passed. Native drag-release and click-pick38 weapon binding return the exact source weapon once, preserve empty-plan selection, work across GUI4to2 while held, and allow normal pickup/return cancellation. Original bag WndEdit parent geometry and vertical centering, ten-character Chinese limit and native horizontal scrolling, source selection painting/native deletion, focused movement guard and source-control focus release, and GUI2/4 Chinese search also passed. Search selection state is injected through the native editor, not hardware Ctrl+A. Original Box in-use loop from jx3_box.xml follows only the current saved mini choice, has no stale marker after disable, switches/restores1and2 with actual118therapy changes, and coexists with movement/GUI2/4. Source hover/pressed/disabled artwork and mouse-up selection/outside-release cancellation also passed. Original actor/auto-size/glass/layout details, full native hand routing, legacy specific-color conditions, colored upgrades/enchant tabs, socket score, fee/vigor lifecycle, physical hardware and external TCP remain pending.\n");return true;}
        if(tick==1570){server(Jx3RefiningActionValidation::autoConserved);server(p->socketSeed(p,false));}
        if(tick==1590){Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.BANGLE),0);Jx3MainbarValidation.click(ui().socketTabHit(),0);}
        if(tick==1600){check(ui().socketing()&&ui().socketDraftCount()==0&&!ui().socketApplyEnabled(),"Original socket page did not open with an empty draft");socketTherapyBefore=SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class).healingPower;shot.accept("jx3-refining-actions-socket-empty-gui4.png");}
        if(tick==1605)Jx3MainbarValidation.click(bagHit(0),0);
        if(tick==1615){check(ui().socketDraftCount()==1&&ui().socketApplyEnabled()&&ui().getMenu().getCarried().isEmpty(),"Socket material selection moved the real source stack or failed to reserve one unit");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-socket-draft-gui4.png");}
        if(tick==1620)Jx3MainbarValidation.click(ui().socketApplyHit(),0);
        if(tick==1625){check(ui().confirmationOptions()==2&&ui().confirmationEnabled(),"Original socket confirmation missing");Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.PANTS),0);check(ui().selectedPosition()==Jx3EquipmentSlot.BANGLE,"Socket confirmation leaked a click to the equipment selector");shot.accept("jx3-refining-actions-socket-confirm-gui4.png");}
        if(tick==1630)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==1640){server(Jx3RefiningActionValidation::socketConserved);check(ui().socketDraftCount()==1,"Socket cancellation discarded the prepared stone");}
        if(tick==1650){Jx3MainbarValidation.click(ui().socketHoleHit(0),1);check(ui().socketDraftCount()==0&&!Jx3ScreenCamera.dragging(),"Right-clicking a socket did not remove its draft or captured the camera");}
        if(tick==1660)Jx3MainbarValidation.click(bagHit(0),0);
        if(tick==1670){mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==1680){check(ui().socketDraftCount()==1&&ui().socketApplyEnabled(),"GUI4to2 lost the socket draft");shot.accept("jx3-refining-actions-socket-draft-gui2.png");}
        if(tick==1690)Jx3MainbarValidation.click(ui().socketApplyHit(),0);
        if(tick==1695)Jx3MainbarValidation.click(ui().confirmButton(true),0);
        if(tick==1710){server(p->socketApplied(p,Jx3EquipmentSlot.BANGLE,1));check(ui().socketDraftCount()==0&&SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class).healingPower-socketTherapyBefore==288,"Socket result did not clear the draft or synchronize the native288 therapy bonus");shot.accept("jx3-refining-actions-socket-applied-gui2.png");}
        if(tick==1720)hoverPosition(Jx3EquipmentSlot.BANGLE);
        if(tick==1730){check(lastTooltip.contains(socketLine()),"Actual worn tooltip does not show the mounted source attribute");shot.accept("jx3-refining-actions-socket-tooltip-gui2.png");}
        if(tick==1740)RpgNetwork.CHANNEL.sendToServer(socketStale);
        if(tick==1750)server(Jx3RefiningActionValidation::socketConserved);
        if(tick==1755)Jx3MainbarValidation.click(ui().socketHoleHit(0),0);
        if(tick==1760){check(ui().pickerOpen(),"Original slot click did not open its SmallBag");Jx3MainbarValidation.click(ui().pickerEntryHit(0),0);}
        if(tick==1765){check(ui().confirmationOptions()==1&&ui().socketDraftCount()==0,"Current-season socket accepted an equal-level replacement");shot.accept("jx3-refining-actions-socket-downgrade-rejected-gui2.png");}
        if(tick==1770){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==1780)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.LEFT_RING),0);
        if(tick==1785){check(ui().socketDraftCount()==0&&!ui().socketApplyEnabled(),"Native ring without ordinary sockets enabled mounting");shot.accept("jx3-refining-actions-socket-no-holes-gui2.png");}
        if(tick==1790)server(p->socketSeed(p,true));
        if(tick==1805)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.BIG_SWORD),0);
        if(tick==1810||tick==1815||tick==1820)Jx3MainbarValidation.click(bagHit(0),0);
        if(tick==1830){check(ui().socketDraftCount()==3&&ui().socketApplyEnabled(),"Three native sword holes did not reserve three units of one stack");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-socket-three-draft-gui2.png");}
        if(tick==1840){Jx3MainbarValidation.click(ui().socketHoleHit(1),1);check(ui().socketDraftCount()==2&&!Jx3ScreenCamera.dragging(),"Right-click changed more than one socket draft");}
        if(tick==1850)Jx3MainbarValidation.click(bagHit(0),0);
        if(tick==1860){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==1870){check(ui().socketDraftCount()==3&&ui().socketApplyEnabled(),"GUI2to4 lost a multi-hole socket reservation");shot.accept("jx3-refining-actions-socket-three-draft-gui4.png");}
        if(tick==1880)Jx3MainbarValidation.click(ui().socketApplyHit(),0);
        if(tick==1885)Jx3MainbarValidation.click(ui().confirmButton(true),0);
        if(tick==1900){server(p->socketApplied(p,Jx3EquipmentSlot.BIG_SWORD,3));check(ui().socketDraftCount()==0,"Shared sword socket result retained material reservations");shot.accept("jx3-refining-actions-socket-three-applied-gui4.png");}
        if(tick==1910)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==1920){var saved=SkillCodec.GSON.fromJson(RpgClient.state.get("sockets"),Jx3SocketState.class);for(int i=0;i<3;i++)check(saved.progress(Jx3EquipmentSlot.MELEE_WEAPON,i).equals(saved.progress(Jx3EquipmentSlot.BIG_SWORD,i)),"Native light/heavy sword sockets did not share synchronized progress");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-socket-shared-sword-gui4.png");}
        if(tick==1925)server(p->socketSeed(p,false));
        if(tick==1940)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.BANGLE),0);
        if(tick==1942){Jx3MainbarValidation.click(ui().searchHit(),0);check(ui().textInputActive(),"Parent bag search fixture did not acquire focus");}
        if(tick==1945)Jx3MainbarValidation.click(ui().socketHoleHit(0),0);
        if(tick==1947){check(!ui().textInputActive(),"SmallBag retained the parent search focus");walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==1952){Jx3Tooltip.dismiss();var at=ui().pickerEntryHit(0);pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);}
        if(tick==1955){check(ui().pickerOpen()&&ui().pickerSize()==9&&ui().pickerEnabled()==1,"SmallBag omitted actual source or its eight disabled native examples");check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Original SmallBag lost its own foreground tooltip");modalTipMetric("small-bag-owned-tip-gui4");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-owned-and-examples-gui4.png");}
        if(tick==1958){key(mc.options.keyUp.getKey().getValue(),false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Open SmallBag blocked movement while no edit field was focused");}
        if(tick==1960){Jx3MainbarValidation.click(ui().pickerSearchHit(),0);for(char ch:new char[]{'\u516d','\u7ea7'})((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),ch,0);}
        if(tick==1970){check(ui().pickerSize()==2&&ui().pickerEnabled()==1&&ui().textInputActive(),"Original SmallBag search: count="+ui().pickerSize()+", enabled="+ui().pickerEnabled()+", query="+ui().pickerQuery()+", input="+ui().textInputActive());walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==1980){key(mc.options.keyUp.getKey().getValue(),false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)<.03,"SmallBag search allowed movement while typing");shot.accept("jx3-refining-actions-smallbag-search-gui4.png");}
        if(tick==1985){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==1990)Jx3MainbarValidation.click(ui().socketHoleHit(0),0);
        if(tick==1995)Jx3MainbarValidation.click(ui().pickerEntryHit(0),0);
        if(tick==2005){check(!ui().pickerOpen()&&ui().socketDraftCount()==1&&ui().getMenu().getCarried().isEmpty(),"SmallBag selection did not reserve exactly one real source unit");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-selected-gui4.png");}
        if(tick==2010)Jx3MainbarValidation.click(ui().socketHoleHit(1),0);
        if(tick==2020)check(ui().pickerOpen()&&ui().pickerEnabled()==1,"Partially reserved stack was disabled even though five units remain");
        if(tick==2030){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==2040){var r=ui().socketHoleHit(0);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);pointer(r.x()+r.width()/2d+32,r.y()+r.height()/2d);}
        if(tick==2045){check(ui().stoneDragging()&&ui().stoneDragSize()==22,"Prepared socket drag changed its original22-unit cursor extent");var r=ui().socketHoleHit(1);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==2050)shot.accept("jx3-refining-actions-smallbag-drag-held-over-hole-gui4.png");
        if(tick==2055){check(ui().stoneDragSize()==22,"Socket cursor resized as it crossed another hole");mouse(0,false);}
        if(tick==2065){check(ui().socketDraftCount()==1&&!ui().stoneDragging(),"Moving a prepared stone duplicated or discarded its reservation");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-drag-between-holes-gui4.png");}
        if(tick==2070){var r=ui().socketHoleHit(1);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);pointer(mc.getWindow().getGuiScaledWidth()-5,5);}
        if(tick==2080){check(ui().stoneDragging()&&ui().stoneDragSize()==22,"Drag-out changed the prepared source preview size");mouse(0,false);}
        if(tick==2085){check(ui().socketDraftCount()==0&&ui().getMenu().getCarried().isEmpty(),"Dropping a preview outside the panel moved real inventory or retained a draft");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-drag-out-cancel-gui4.png");}
        if(tick==2090){var r=bagHit(0);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);pointer(r.x()-32,r.y());}
        if(tick==2095)shot.accept("jx3-refining-actions-smallbag-bag-drag-held-gui4.png");
        if(tick==2100){check(ui().stoneDragging()&&ui().stoneDragSize()==20,"Real bag drag did not retain its bag icon extent");var r=ui().socketHoleHit(0);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==2105)shot.accept("jx3-refining-actions-smallbag-bag-drag-held-over-hole-gui4.png");
        if(tick==2110){check(ui().stoneDragSize()==20,"Bag cursor resized over the socket target");mouse(0,false);check(ui().socketDraftCount()==1,"Dropping actual bag material did not reserve the chosen hole");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-bag-drag-gui4.png");}
        if(tick==2135)Jx3MainbarValidation.click(ui().socketHoleHit(1),0);
        if(tick==2140){check(ui().pickerOpen(),"Resize fixture did not open its SmallBag");mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==2150){check(!ui().pickerOpen()&&ui().socketDraftCount()==1&&!ui().stoneDragging(),"GUI resize retained a stale popup or lost its material draft");shot.accept("jx3-refining-actions-smallbag-resize-retains-draft-gui2.png");}
        if(tick==2160)Jx3MainbarValidation.click(ui().socketHoleHit(0),1);
        if(tick==2170){Jx3MainbarValidation.click(ui().tabHit(false),0);Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);}
        if(tick==2180)Jx3MainbarValidation.click(ui().refiningEmptyMaterialHit(),0);
        if(tick==2190){check(ui().pickerOpen()&&ui().pickerEnabled()==1,"Original refinement empty material cell did not open its filtered SmallBag");shot.accept("jx3-refining-actions-smallbag-refine-gui2.png");}
        if(tick==2200)Jx3MainbarValidation.click(ui().pickerEntryHit(0),0);
        if(tick==2205)Jx3FeedbackValidation.hoverSlot(ui(),0);
        if(tick==2210){check(ui().pickerQuantityOpen()&&ui().selectedCount()==0,"Stack selection skipped the original numeric confirmation");check(Jx3Tooltip.lastFrame()==null,"Picker number dialog retained a background tooltip");modalTipMetric("picker-number-blocks-bag-gui2");shot.accept("jx3-refining-actions-smallbag-number-gui2.png");}
        if(tick==2215){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==2225){check(ui().pickerOpen()&&!ui().pickerQuantityOpen()&&ui().selectedCount()==0,"Number cancellation did not return to the material picker");server(Jx3RefiningActionValidation::socketConserved);}
        if(tick==2230)Jx3MainbarValidation.click(ui().pickerEntryHit(0),0);
        if(tick==2240){key(GLFW.GLFW_KEY_ENTER,true);key(GLFW.GLFW_KEY_ENTER,false);}
        if(tick==2250){check(!ui().pickerOpen()&&!ui().pickerQuantityOpen()&&ui().selectedCount()==1,"Original numeric default-one acceptance did not prepare one refinement unit");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-number-selected-gui2.png");}
        if(tick==2260)Jx3MainbarValidation.click(ui().socketTabHit(),0);
        if(tick==2270)server(Jx3RefiningActionValidation::socketConserved);
        if(tick==2300)server(p->{var r=RpgServer.get(p.server);var bag=r.bags.get(p);try{for(int address:RpgBagStorage.itemAddresses())bag.setItem(address,ItemStack.EMPTY);for(int i=0;i<30;i++)bag.setItem(RpgBagStorage.address(0,i),RpgNativeStone.create(24447,1));socketSnapshot(p);p.containerMenu.broadcastChanges();r.syncProgress(p);}catch(Exception invalid){throw new IllegalStateException(invalid);}});
        if(tick==2315)Jx3MainbarValidation.click(ui().socketHoleHit(0),0);
        if(tick==2325){check(ui().pickerOpen()&&ui().pickerSize()==38&&ui().pickerEnabled()==30,"SmallBag lost distinct real stacks or its native examples");shot.accept("jx3-refining-actions-smallbag-scrollbar-gui2.png");}
        if(tick==2330){var r=ui().pickerSearchHit();pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-3);}
        if(tick==2340)Jx3MainbarValidation.click(ui().pickerEntryHit(RpgBagStorage.address(0,29)),0);
        if(tick==2350){check(!ui().pickerOpen()&&ui().socketDraftCount()==1,"SmallBag wheel did not reveal and select the actual30th source");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-scroll-selected-gui2.png");}
        if(tick==2360)Jx3MainbarValidation.click(ui().socketHoleHit(0),1);
        if(tick==2370)Jx3MainbarValidation.click(ui().socketHoleHit(0),0);
        if(tick==2375){var r=ui().pickerThumbHit();beforeDrag=r;pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d+100);}
        if(tick==2380)mouse(0,false);
        if(tick==2385){check(ui().pickerOpen()&&ui().socketDraftCount()==0&&!Jx3ScreenCamera.dragging()&&ui().pickerThumbHit().y()>beforeDrag.y()+10,"SmallBag thumb drag did not scroll, selected material or captured the camera");server(Jx3RefiningActionValidation::socketConserved);shot.accept("jx3-refining-actions-smallbag-thumb-drag-gui2.png");}
        if(tick==2392){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==2400)server(Jx3RefiningActionValidation::coloredSeed);
        if(tick==2415){var at=bagHit(0);lastTooltip=List.of();pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);}
        if(tick==2425){
            check(lastTooltip.stream().anyMatch(line->line.contains("彩·锐刃·急速·无双(陆)")),"Original colored stone name missing from actual tooltip");
            check(lastTooltip.stream().anyMatch(line->line.contains("大于等于14颗"))&&lastTooltip.stream().anyMatch(line->line.contains("等级和大于等于108级")),"Original colored stone conditions did not expand");
            check(lastTooltip.stream().anyMatch(line->line.contains("397"))&&lastTooltip.stream().noneMatch(line->line.contains("SpiStone")),"Colored attribute values were scaled or a native markup token leaked");
            check(lastTooltip.stream().noneMatch(line->line.contains("\\")),"An escaped original line break leaked into the actual tooltip");
            check(ui().matchesFilter(ui().getMenu().slots.get(0).getItem(),"锐刃",6,2,0),"Colored material is absent from original strengthening category/search");
            shot.accept("jx3-refining-actions-colored-tooltip-gui2.png");
        }
        if(tick==2430){var at=bagHit(1);lastTooltip=List.of();pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);}
        if(tick==2440){check(lastTooltip.stream().anyMatch(line->line.contains("五彩石·冥天")),"Legacy colored source material missing");shot.accept("jx3-refining-actions-colored-legacy-gui2.png");server(Jx3RefiningActionValidation::socketConserved);}
        if(tick==2450){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==2460){var at=bagHit(2);lastTooltip=List.of();pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);}
        if(tick==2470){check(lastTooltip.stream().anyMatch(line->line.contains("彩·霸体·锐刃·狂攻(壹)")),"Colored source name did not survive GUI2to4");shot.accept("jx3-refining-actions-colored-stack200-gui4.png");}
        if(tick==2480){Jx3MainbarValidation.click(ui().searchHit(),0);"锐刃".codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
        if(tick==2490){check(ui().searchText().equals("锐刃"),"Actual colored bag search did not accept Chinese input callbacks");shot.accept("jx3-refining-actions-colored-search-gui4.png");server(Jx3RefiningActionValidation::socketConserved);}
        if(tick==2590){Jx3MainbarValidation.click(ui().searchHit(),0);for(int i=0;i<8;i++){key(GLFW.GLFW_KEY_BACKSPACE,true);key(GLFW.GLFW_KEY_BACKSPACE,false);}}
        if(tick==2600)server(Jx3RefiningActionValidation::coloredPlansSeed);
        if(tick==2610){mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==2620)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);
        if(tick==2625)coloredTherapyBefore=SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class).healingPower;
        if(tick==2630)Jx3MainbarValidation.click(ui().coloredMaterialHit(),0);
        if(tick==2635){check(ui().confirmationOptions()==1,"Empty colored selection did not show the original no-slot notice");shot.accept("jx3-refining-actions-colored-no-plan-gui2.png");}
        if(tick==2640){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==2645)Jx3MainbarValidation.click(ui().coloredPlanHit(1),0);
        if(tick==2650)Jx3MainbarValidation.click(ui().coloredMaterialHit(),0);
        if(tick==2655){check(ui().pickerOpen()&&ui().pickerSize()==2&&ui().pickerEnabled()==2,"Colored material picker included ordinary stones or omitted its owned sources");shot.accept("jx3-refining-actions-colored-material-picker-gui2.png");}
        if(tick==2660)Jx3MainbarValidation.click(ui().pickerEntryHit(0),0);
        if(tick==2665){check(ui().coloredDraft()&&ui().coloredApplyEnabled()&&ui().getMenu().getCarried().isEmpty(),"Colored draft moved the real item or did not enable the source mount control");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-colored-plan-draft-gui2.png");}
        if(tick==2670)Jx3MainbarValidation.click(ui().coloredApplyHit(),0);
        if(tick==2675){check(ui().confirmationOptions()==2,"Original colored replace confirmation is missing");shot.accept("jx3-refining-actions-colored-plan-confirm-gui2.png");}
        if(tick==2680)Jx3MainbarValidation.click(ui().confirmButton(false),0);
        if(tick==2685){check(ui().coloredDraft(),"Colored confirmation cancel discarded the draft");server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==2690)Jx3MainbarValidation.click(ui().coloredApplyHit(),0);
        if(tick==2695)Jx3MainbarValidation.click(ui().confirmButton(true),0);
        if(tick==2698){check(ui().coloredBurstFrame()!=null,"Mount confirmation did not replay the original one-shot burst");shot.accept("jx3-refining-actions-colored-mount-burst-gui2.png");}
        if(tick==2710){server(p->coloredPlansMounted(p,1,0,15241));check(!ui().coloredDraft(),"Colored mount result did not clear its reserved draft");}
        if(tick==2718){check(ui().coloredBurstFrame()==null,"Original one-shot burst continued past its timeline");shot.accept("jx3-refining-actions-colored-mount-burst-finished-gui2.png");}
        if(tick==2715)shot.accept("jx3-refining-actions-colored-plan-mounted-gui2.png");
        if(tick==2720)Jx3MainbarValidation.click(ui().coloredPlanHit(1),0);
        if(tick==2740){server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(new Jx3ColoredStoneState.Binding(6,367,1).equals(c.coloredStones.binding(1)),"Actual37 did not bind the worn light sword to plan1");socketConserved(p);coloredBindReplay=new RpgNetwork.ColoredBind(p.containerMenu.containerId,1,1,6,367,1,-1,RpgEquipmentSets.get(p,Jx3EquipmentSlot.MELEE_WEAPON).save(new CompoundTag()).hashCode(),Jx3EquipmentSlot.MELEE_WEAPON);coloredPlansSnapshot(p);});check(SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class).healingPower-coloredTherapyBefore==118,"Actual colored binding did not synchronize118therapy to the existing skill backend");}
        if(tick==2745)shot.accept("jx3-refining-actions-colored-plan-active-gui2.png");
        if(tick==2750)Jx3MainbarValidation.click(ui().weaponBindingToggleHit(),0);
        if(tick==2755)shot.accept("jx3-refining-actions-colored-weapon-bindings-gui2.png");
        if(tick==2760){Jx3MainbarValidation.click(ui().weaponBindingHit(2),0);check(!ui().pickerOpen(),"Empty native weapon binding opened an invented selector");}
        if(tick==2765){var r=bagHit(3);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);}
        if(tick==2767){var r=ui().weaponBindingHit(2);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==2768){check(!ui().getMenu().getCarried().isEmpty()&&ui().getMenu().slots.get(3).getItem().isEmpty(),"Actual bag weapon did not enter the native held cursor");shot.accept("jx3-refining-actions-binding-native-drag-held-gui2.png");}
        if(tick==2770)mouse(0,false);
        if(tick==2785)server(p->{var c=RpgServer.get(p.server).character(p);check(new Jx3ColoredStoneState.Binding(6,613,0).equals(c.coloredStones.binding(2)),"Owned weapon binding used the wrong identity or enabled an empty plan");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==2790)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(2),0);
        if(tick==2795){check(ui().pickerOpen()&&ui().pickerSize()==4&&ui().pickerEnabled()==1,"Original miniature did not show four plan slots with only mounted plans enabled");shot.accept("jx3-refining-actions-colored-miniature-plans-gui2.png");}
        if(tick==2800)Jx3MainbarValidation.click(ui().pickerEntryHit(1),0);
        if(tick==2815)server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(2).plan()==1,"Miniature plan selection did not update actual37 binding");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==2820)Jx3MainbarValidation.click(ui().coloredPlanHit(2),0);
        if(tick==2825)Jx3MainbarValidation.click(ui().coloredMaterialHit(),0);
        if(tick==2830)Jx3MainbarValidation.click(ui().pickerEntryHit(1),0);
        if(tick==2835)Jx3MainbarValidation.click(ui().coloredApplyHit(),0);
        if(tick==2840)Jx3MainbarValidation.click(ui().confirmButton(true),0);
        if(tick==2855)server(p->coloredPlansMounted(p,2,1,75298));
        if(tick==2860)shot.accept("jx3-refining-actions-colored-second-plan-gui2.png");
        if(tick==2865)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(2),0);
        if(tick==2870)Jx3MainbarValidation.click(ui().pickerEntryHit(2),0);
        if(tick==2885)server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(2).plan()==2,"Second weapon did not retain its independent colored plan");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==2890)shot.accept("jx3-refining-actions-colored-two-bound-weapons-gui2.png");
        if(tick==2891)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(2),0);
        if(tick==2892){var at=ui().cameraHit();pointer(at.x(),at.y());}
        if(tick==2893){check(ui().pickerInUseAddresses().equals(java.util.Set.of(2)),"Original mini picker did not mark exactly the weapon's saved plan");coloredAnimationSample=ui().pickerInUseFrame(2);check(coloredAnimationSample!=null,"Original Box in-use animation is absent");shot.accept("jx3-refining-actions-box-in-use-animation-a-gui2.png");}
        if(tick==2897){check(!coloredAnimationSample.equals(ui().pickerInUseFrame(2)),"Original Box in-use marker remained a static frame");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-box-in-use-animation-b-gui2.png");}
        if(tick==2898){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==2900)Jx3MainbarValidation.click(ui().positionHit(Jx3EquipmentSlot.BIG_SWORD),0);
        if(tick==2910)shot.accept("jx3-refining-actions-colored-inactive-heavy-preview-gui2.png");
        if(tick==2920)Jx3MainbarValidation.click(ui().coloredPlanHit(3),0);
        if(tick==2925){var at=bagHit(1);pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);mouse(0,true);}
        if(tick==2930)pointer(1,1);
        if(tick==2935){check(ui().stoneDragging()&&ui().stoneDragSize()==20,"Colored held icon changed size or did not enter drag mode");shot.accept("jx3-refining-actions-colored-drag-constant-gui2.png");}
        if(tick==2940){mouse(0,false);check(!ui().coloredDraft(),"Dragging a colored material outside its target did not cancel the draft");server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==2950)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(2),0);
        if(tick==2955){walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==2970){key(mc.options.keyUp.getKey().getValue(),false);check(ui().pickerOpen()&&Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.04,"Non-search miniature blocked character movement");server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==2975)shot.accept("jx3-refining-actions-colored-miniature-movement-gui2.png");
        if(tick==2980){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==2990){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==3000)shot.accept("jx3-refining-actions-colored-bindings-gui4.png");
        if(tick==3005)RpgNetwork.CHANNEL.sendToServer(coloredReplay);
        if(tick==3010)RpgNetwork.CHANNEL.sendToServer(coloredBindReplay);
        if(tick==3025){server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-colored-stale-rejected-gui4.png");}
        if(tick==3030)Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);
        if(tick==3035){check(ui().bindingPopupOpen(),"Right-click must open the original delete menu before changing a binding");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-binding-delete-popup-gui4.png");}
        if(tick==3040){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==3045){check(!ui().bindingPopupOpen(),"Escape did not close only the weapon menu");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-binding-popup-escape-gui4.png");}
        if(tick==3050){coloredPlanBeforePopup=ui().coloredSelectedPlan();Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);}
        if(tick==3055)Jx3MainbarValidation.click(ui().coloredPlanHit(4),0);
        if(tick==3060){check(!ui().bindingPopupOpen()&&ui().coloredSelectedPlan()==coloredPlanBeforePopup,"Outside click leaked through the original weapon menu");server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==3065)Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);
        if(tick==3070){walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==3085){key(mc.options.keyUp.getKey().getValue(),false);check(ui().bindingPopupOpen()&&Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.04,"Weapon popup blocked character movement");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-binding-popup-movement-gui4.png");}
        if(tick==3090){mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==3095){check(!ui().bindingPopupOpen(),"Resize left an old weapon menu at stale coordinates");server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==3100)Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);
        if(tick==3105){check(ui().bindingPopupOpen(),"Weapon menu missing at GUI2");shot.accept("jx3-refining-actions-binding-delete-popup-gui2.png");}
        if(tick==3110)Jx3MainbarValidation.click(ui().bindingDeleteHit(),0);
        if(tick==3125){check(!ui().bindingPopupOpen(),"Delete action left the popup visible");server(p->{var c=RpgServer.get(p.server).character(p);check(c.coloredStones.binding(2)==null&&c.coloredStones.progress(2).enchant()==15777,"Binding deletion removed a mounted plan or retained the weapon row");socketConserved(p);coloredPlansSnapshot(p);});shot.accept("jx3-refining-actions-binding-deleted-gui2.png");}
        if(tick==3130){Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);check(!ui().bindingPopupOpen()&&!ui().pickerOpen(),"Empty weapon row offered deletion");server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==3140)Jx3MainbarValidation.click(bagHit(3),0);
        if(tick==3143){check(!ui().getMenu().getCarried().isEmpty(),"Click-pick did not keep the native item hand");shot.accept("jx3-refining-actions-binding-native-click-held-gui2.png");}
        if(tick==3145)Jx3MainbarValidation.click(ui().weaponBindingHit(2),0);
        if(tick==3155)server(p->{check(new Jx3ColoredStoneState.Binding(6,613,0).equals(RpgServer.get(p.server).character(p).coloredStones.binding(2)),"Deleted binding could not be recreated");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==3160)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(2),0);
        if(tick==3165)Jx3MainbarValidation.click(ui().pickerEntryHit(2),0);
        if(tick==3180)server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(2).plan()==2,"Recreated binding lost its independently selected plan");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==3185)Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);
        if(tick==3190)server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.coloredStones.bind(2,c.coloredStones.revision,new Jx3ColoredStoneState.Binding(6,613,1)),"Could not advance the real binding revision while the popup was open");socketConserved(p);coloredPlansSnapshot(p);r.syncProgress(p);});
        if(tick==3200){check(ui().bindingPopupOpen(),"Binding sync unexpectedly removed the open stale-menu case");Jx3MainbarValidation.click(ui().bindingDeleteHit(),0);}
        if(tick==3215){server(Jx3RefiningActionValidation::coloredPlansConserved);check(!ui().bindingPopupOpen(),"Rejected stale deletion left the popup open");shot.accept("jx3-refining-actions-binding-stale-menu-rejected-gui2.png");}
        if(tick==3230){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==3240){if(ui().coloredSelectedPlan()!=3)Jx3MainbarValidation.click(ui().coloredPlanHit(3),0);var r=ui().cameraHit();pointer(r.x(),r.y());}
        if(tick==3245){coloredAnimationSample=ui().coloredSelectionFrame();check(coloredAnimationSample!=null,"Selected plan lacks its original animation timeline");shot.accept("jx3-refining-actions-colored-selection-animation-a-gui4.png");}
        if(tick==3252){check(ui().coloredSelectionFrame()!=null&&!ui().coloredSelectionFrame().equals(coloredAnimationSample),"Selected plan stayed on a static image");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-colored-selection-animation-b-gui4.png");}
        if(tick==3260)Jx3MainbarValidation.click(ui().weaponBindingHit(2),1);
        if(tick==3265)Jx3MainbarValidation.click(ui().bindingDeleteHit(),0);
        if(tick==3275)server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(2)==null,"Could not prepare the native cross-scale binding drag");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==3280){var r=bagHit(3);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);}
        if(tick==3282){var r=ui().weaponBindingHit(2);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==3285){check(!ui().getMenu().getCarried().isEmpty(),"GUI4 drag failed to pick the real source weapon");shot.accept("jx3-refining-actions-binding-native-drag-held-gui4.png");}
        if(tick==3290){mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==3295){check(!ui().getMenu().getCarried().isEmpty(),"Resize discarded the real held weapon");var r=ui().weaponBindingHit(2);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);shot.accept("jx3-refining-actions-binding-native-drag-resized-gui2.png");}
        if(tick==3300)mouse(0,false);
        if(tick==3315){server(p->{check(new Jx3ColoredStoneState.Binding(6,613,0).equals(RpgServer.get(p.server).character(p).coloredStones.binding(2)),"Cross-scale source metadata did not reach actual38 binding");socketConserved(p);coloredPlansSnapshot(p);});check(ui().getMenu().getCarried().isEmpty(),"Accepted binding retained a second weapon in the hand");shot.accept("jx3-refining-actions-binding-native-restored-gui2.png");}
        if(tick==3320)Jx3MainbarValidation.click(bagHit(3),0);
        if(tick==3325)Jx3MainbarValidation.click(bagHit(3),0);
        if(tick==3340){check(ui().getMenu().getCarried().isEmpty(),"Normal bag pickup/return remained stuck after binding");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-binding-native-return-cancel-gui2.png");}
        if(tick==3350){Jx3MainbarValidation.click(ui().searchHit(),0);"\u5251".repeat(12).codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
        if(tick==3355){check(ui().searchText().equals("\u5251".repeat(10))&&ui().textInputActive()&&ui().searchDisplayPosition()>0,"Original bag search did not enforce its ten-character source limit");shot.accept("jx3-refining-actions-original-search-scroll-limit-gui2.png");}
        if(tick==3360){walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==3375){key(mc.options.keyUp.getKey().getValue(),false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)<.001,"Focused original bag search allowed character movement");}
        if(tick==3380)ui().selectSearchAll();
        if(tick==3385)shot.accept("jx3-refining-actions-original-search-selection-gui2.png");
        if(tick==3390){key(GLFW.GLFW_KEY_BACKSPACE,true);key(GLFW.GLFW_KEY_BACKSPACE,false);}
        if(tick==3400){check(ui().searchText().isEmpty(),"Selected original search text did not delete through the native editor");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-original-search-cleared-gui2.png");}
        if(tick==3405)Jx3MainbarValidation.click(ui().coloredPlanHit(4),0);
        if(tick==3407){check(!ui().textInputActive(),"Clicking a source control did not release the bag search focus");walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==3422){key(mc.options.keyUp.getKey().getValue(),false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.04,"Leaving original search focus did not restore character movement");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-original-search-focus-released-gui2.png");}
        if(tick==3425){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==3430){Jx3MainbarValidation.click(ui().searchHit(),0);"\u957f\u67aa".codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
        if(tick==3435){check(ui().searchText().equals("\u957f\u67aa"),"Original Chinese search changed after GUI4 resize");shot.accept("jx3-refining-actions-original-search-chinese-gui4.png");}
        if(tick==3440){ui().selectSearchAll();key(GLFW.GLFW_KEY_BACKSPACE,true);key(GLFW.GLFW_KEY_BACKSPACE,false);server(Jx3RefiningActionValidation::coloredPlansConserved);}
        if(tick==3450)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(1),0);
        if(tick==3452)check(ui().pickerInUseAddresses().equals(java.util.Set.of(1)),"Native mini picker marked a different weapon's plan");
        if(tick==3455){var at=ui().pickerEntryHit(2);pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);mouse(0,true);check(ui().pickerOpen()&&ui().pickerPressed(),"Mini choice activated on mouse-down instead of retaining the original pressed state");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-box-pressed-before-release-gui4.png");}
        if(tick==3460){var at=ui().cameraHit();pointer(at.x(),at.y());}
        if(tick==3462)mouse(0,false);
        if(tick==3465){check(ui().pickerOpen()&&!ui().pickerPressed()&&ui().pickerInUseAddresses().equals(java.util.Set.of(1)),"Releasing outside selected a different plan or left the Box pressed");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-box-release-outside-cancel-gui4.png");}
        if(tick==3470)Jx3MainbarValidation.click(ui().pickerEntryHit(1),0);
        if(tick==3485){server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(1).plan()==0,"Clicking the in-use native mini choice did not disable its binding");socketConserved(p);coloredPlansSnapshot(p);});check(SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class).healingPower==coloredTherapyBefore,"Disabling the native mini choice retained its old therapy bonus");}
        if(tick==3490)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(1),0);
        if(tick==3495){check(ui().pickerInUseAddresses().isEmpty(),"Unbound weapon retained a stale in-use marker");shot.accept("jx3-refining-actions-box-no-active-plan-gui4.png");}
        if(tick==3500)Jx3MainbarValidation.click(ui().pickerEntryHit(2),0);
        if(tick==3515)server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(1).plan()==2,"Native mini choice did not switch the first weapon to plan2");socketConserved(p);coloredPlansSnapshot(p);});
        if(tick==3520){mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==3525)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(1),0);
        if(tick==3530){check(ui().pickerInUseAddresses().equals(java.util.Set.of(2)),"GUI2 rebuild lost or duplicated the current Box in-use state");shot.accept("jx3-refining-actions-box-active-plan2-gui2.png");}
        if(tick==3540){var at=ui().pickerEntryHit(1);pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);mouse(0,true);}
        if(tick==3542){check(ui().pickerPressed()&&ui().pickerInUseAddresses().equals(java.util.Set.of(2)),"Pressed native mini choice changed its binding before release");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-box-pressed-gui2.png");}
        if(tick==3545)mouse(0,false);
        if(tick==3560){server(p->{check(RpgServer.get(p.server).character(p).coloredStones.binding(1).plan()==1,"Mouse release did not restore the selected native plan");socketConserved(p);coloredPlansSnapshot(p);});check(SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class).healingPower-coloredTherapyBefore==118,"Restored native mini choice did not restore the actual old-skill bonus");}
        if(tick==3565)Jx3MainbarValidation.click(ui().weaponBindingStoneHit(1),0);
        if(tick==3570){check(ui().pickerInUseAddresses().equals(java.util.Set.of(1)),"Restored active choice retained the previous plan's marker");shot.accept("jx3-refining-actions-box-restored-plan1-gui2.png");}
        if(tick==3575){walkX=mc.player.getX();walkZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),true);}
        if(tick==3590){key(mc.options.keyUp.getKey().getValue(),false);check(ui().pickerOpen()&&ui().pickerInUseAddresses().equals(java.util.Set.of(1))&&Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.04,"Box state paint blocked movement or cleared its active choice");server(Jx3RefiningActionValidation::coloredPlansConserved);shot.accept("jx3-refining-actions-box-in-use-movement-gui2.png");}
        if(tick==3600){key(GLFW.GLFW_KEY_ESCAPE,true);key(GLFW.GLFW_KEY_ESCAPE,false);}
        return false;
    }
}
