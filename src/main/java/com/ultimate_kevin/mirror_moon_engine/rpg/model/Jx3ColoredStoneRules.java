package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.util.*;

/** Original source attributes/quality/conditions with a server-owned Minecraft activation adapter. */
public final class Jx3ColoredStoneRules {
    private Jx3ColoredStoneRules() {}
    public record Activation(int plan,int enchant,List<Boolean> active,List<Jx3EquipmentAttributes.Attribute> attributes,Set<Integer> pendingDiamondTypes) {
        public Activation { active=List.copyOf(active);attributes=List.copyOf(attributes);pendingDiamondTypes=Set.copyOf(pendingDiamondTypes); }
        public Map<String,Object> snapshot(){return Map.of("plan",plan,"enchant",enchant,"active",active,"pendingDiamondTypes",pendingDiamondTypes);}
    }
    public static Jx3SocketState.Progress prepare(int material) throws IOException {
        var item=Jx3ColoredStoneCatalog.bundled().find(material);
        if(item==null)throw new IllegalArgumentException("Original colored material required");
        return new Jx3SocketState.Progress(Integer.parseInt(item.effective().get("EnchantID")),Jx3RefiningRules.bundled().integerConstant("ColorDiamondLevel"));
    }
    public static boolean compare(int actual,int comparison,int required) {
        return switch(comparison){case 1->actual<=required;case 2->actual==required;case 3->actual>=required;case 4->actual!=required;default->false;};
    }
    public static Activation activation(Jx3ColoredStoneState state,Jx3EquipmentCatalog.Entry weapon,Jx3SocketSummary.Total total) throws IOException {
        int plan=state.activePlan(weapon);var value=state.progress(plan);var flags=new ArrayList<Boolean>();
        var applied=new ArrayList<Jx3EquipmentAttributes.Attribute>();var pending=new LinkedHashSet<Integer>();
        if(plan==0)return new Activation(0,0,List.of(),List.of(),Set.of());
        boolean eligible=weapon.table()==6&&weapon.integer("SubType")==0&&value.quality()>=weapon.integer("Level");
        for(var effect:Jx3ColoredStoneAttributes.resolve(value.enchant())){
            // Current stones use ALL=5. Preserve the old colored requirements rather than silently treating them as ALL.
            boolean known=effect.diamondType()==5;
            if(!known)pending.add(effect.diamondType());
            boolean active=eligible&&known&&compare(total.count(),effect.comparison(),effect.count())&&total.intensity()>=effect.intensity();
            flags.add(active);if(active)applied.add(Jx3ColoredStoneAttributes.forSkillBackend(effect.attribute()));
        }
        return new Activation(plan,value.enchant(),flags,applied,pending);
    }
}
