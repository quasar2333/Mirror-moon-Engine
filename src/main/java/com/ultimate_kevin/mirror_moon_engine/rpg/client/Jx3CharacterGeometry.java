package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.Map;

/** Native main-panel edge and the two fixed PosType7 score-value flows. */
public record Jx3CharacterGeometry(int informationX, int detailsX, int width, int height,
                                   Jx3Layout information, Jx3Layout details) {
    public static Jx3CharacterGeometry of(Jx3Layout character, Jx3Layout information, Jx3Layout details, boolean more) {
        // CharacterPanel.GetStartPos follows the active role's relative X + width.
        // The role is at -20 and is 396 wide: this is the original 376 edge.
        var role = character.rectangle("Wnd_Role", 0, 0);
        int edge = role.x() + role.width();
        if (edge <= 0 || edge > 8192 || information.width() <= 0 || details.width() <= 0)
            throw new IllegalArgumentException("原角色窗口尺寸无效");
        var positioned = information.withNumbers(Map.of(
                "Text_AttackValue", after(information, "Text_AttackValue", "Text_T1"),
                "Text_ToughValue", after(information, "Text_ToughValue", "Text_T2")));
        var detailPositioned = details.withNumbers(Map.of("Text_ClassInfoValue", after(details,"Text_ClassInfoValue","Text_ClassInfoLabel")));
        int detailsX = edge + information.width();
        return new Jx3CharacterGeometry(edge, detailsX, more ? detailsX + details.width() : detailsX,
                Math.max(character.height(), Math.max(information.height(), more ? details.height() : 0)), positioned, detailPositioned);
    }
    private static Map<String, Integer> after(Jx3Layout layout, String value, String label) {
        int type=layout.number(value,"PosType",0);
        if ((type != 7 && type != 8) || !layout.value(value, "._Parent", "").equals(layout.value(label, "._Parent", "")))
            throw new IllegalArgumentException("原属性数值不再使用同行相对布局");
        String parent=layout.value(label,"._Parent","");var previous = layout.within(label,parent,0,0);
        int left=previous.x()+previous.width()+layout.number(value,"Left",0),top=previous.y()+layout.number(value,"Top",0);
        if(type==8&&left+layout.number(value,"Width",0)>layout.number(parent,"Width",0)){
            left=layout.number(value,"Left",0);top=previous.y()+previous.height()+layout.number(value,"Top",0);
        }
        return Map.of("Left",left,"Top",top);
    }
}
