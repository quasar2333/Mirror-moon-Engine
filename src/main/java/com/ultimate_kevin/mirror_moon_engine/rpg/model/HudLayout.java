package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Positions use the available screen area, so a saved layout survives a resolution change. */
public final class HudLayout {
    public enum Part {PLAYER,TARGET,FOCUS,PRIMARY,SECONDARY,CAST,BUFFS,ENEMIES,FEED,PARTY,CHAT,GCD,RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE,CUSTOM1,CUSTOM2,MINIMAP,DEBUFFS,TARGET_BUFFS,TARGET_DEBUFFS}
    public static final class Placement {
        public double x,y,scale=1;public boolean visible=true,dragOutsideEdit=false,originalAnchor=false;
        public Placement(){}public Placement(double x,double y){this.x=x;this.y=y;}
    }
    public record Rect(int x,int y,int width,int height,float scale){public boolean contains(double mx,double my){return mx>=x&&mx<x+width&&my>=y&&my<y+height;}}
    public Map<Part,Placement> parts=new EnumMap<>(Part.class);
    public boolean hideVanillaVitals=true,numberKeys=true,nameplates=true,showSecondBar=true,targetLine=true;
    public boolean quickGroundCast=false;
    public boolean actionBarLocked=false;
    public Set<Part> actionBarBackground=EnumSet.noneOf(Part.class);
    public Jx3CustomBarSettings customBar1=new Jx3CustomBarSettings(),customBar2=new Jx3CustomBarSettings();
    public boolean partyCompact=false,partyKungfuIcon=true;
    public boolean targetDistance=true,nameplatePercent=true;
    public Jx3HeadTopSettings headTop=new Jx3HeadTopSettings();
    public Jx3BuffSettings buffs=new Jx3BuffSettings();
    public boolean targetMarkerNpc=true,targetMarkerPlayer=true,targetFacingEnemy=true,targetFacingOther=true;
    public int targetFacingAngle=60,targetFacingAlpha=255;
    public double targetFacingScale=1;
    public boolean targetFacingHollow=false;
    public int actionBarPage=1;
    public int minimapZoom=1;
    public int mapOpacity=255;
    public boolean minimapCollapsed=false;
    public double uiScale=Jx3Viewport.DEFAULT_UI_SCALE;
    public int uiScaleVersion=Jx3Viewport.SCALE_VERSION;
    public double backpackX=.75,backpackY=.30;
    public int backpackWidth=594,backpackHeight=624;
    public boolean backpackCompact=false;
    public List<Boolean> backpackOpen=new ArrayList<>(Collections.nCopies(6,true));
    public double storageX=0,storageY=.3;
    public boolean storagePositioned=false;
    public double shopX=0,shopY=.5;
    public boolean shopPositioned=false;
    public double refiningX=0,refiningY=.5;
    public boolean refiningPositioned=false;
    public double bankX=.1,bankY=.3;
    public int bankWidth=Jx3BankLayout.NORMAL_MIN_WIDTH,bankHeight=Jx3BankLayout.MIN_HEIGHT;
    public boolean bankCompact=false,bankPositioned=false;
    public List<Boolean> bankOpen=new ArrayList<>(Collections.nCopies(6,true));
    public double characterX=.1,characterY=.3;
    public Set<String> characterAttributes=new LinkedHashSet<>(Jx3CharacterAttributes.DEFAULT_SELECTION);
    public int jx3LayoutVersion=0;
    public String theme="JADE";
    public String chatChannel="全部";
    public Set<String> chatCommonChannels=new LinkedHashSet<>(Jx3ChatPages.DEFAULT_COMMON);
    public int chatFontScheme=0,chatBackgroundAlpha=140;
    public boolean chatBackgroundShown=true,chatSettingsOverride=false;
    public HudLayout(){reset();}
    public void reset(){customBar1=new Jx3CustomBarSettings();customBar2=new Jx3CustomBarSettings();actionBarBackground=EnumSet.noneOf(Part.class);storageX=0;storageY=.3;storagePositioned=false;refiningX=0;refiningY=.5;refiningPositioned=false;shopX=0;shopY=.5;shopPositioned=false;buffs=new Jx3BuffSettings();partyCompact=false;partyKungfuIcon=true;headTop=new Jx3HeadTopSettings();bankX=.1;bankY=.3;bankWidth=Jx3BankLayout.NORMAL_MIN_WIDTH;bankHeight=Jx3BankLayout.MIN_HEIGHT;bankCompact=false;bankPositioned=false;bankOpen=new ArrayList<>(Collections.nCopies(6,true));targetFacingAngle=60;targetFacingAlpha=255;targetFacingScale=1;targetFacingHollow=false;targetMarkerNpc=true;targetMarkerPlayer=true;targetFacingEnemy=true;targetFacingOther=true;minimapZoom=1;mapOpacity=255;minimapCollapsed=false;targetDistance=true;nameplatePercent=true;chatFontScheme=0;chatBackgroundAlpha=140;chatBackgroundShown=true;chatSettingsOverride=false;actionBarLocked=false;actionBarPage=1;uiScale=Jx3Viewport.DEFAULT_UI_SCALE;uiScaleVersion=Jx3Viewport.SCALE_VERSION;chatChannel="全部";chatCommonChannels=new LinkedHashSet<>(Jx3ChatPages.DEFAULT_COMMON);characterX=.1;characterY=.3;characterAttributes=new LinkedHashSet<>(Jx3CharacterAttributes.DEFAULT_SELECTION);jx3LayoutVersion=0;backpackX=.75;backpackY=.30;backpackWidth=594;backpackHeight=624;backpackCompact=false;backpackOpen=new ArrayList<>(Collections.nCopies(6,true));parts.clear();parts.put(Part.PLAYER,new Placement(.025,.04));parts.put(Part.TARGET,new Placement(.62,.04));parts.put(Part.FOCUS,new Placement(.025,.46));parts.put(Part.PRIMARY,new Placement(.5,.88));parts.put(Part.SECONDARY,new Placement(.5,.78));parts.put(Part.CAST,new Placement(.5,.69));parts.put(Part.BUFFS,new Placement(.025,.23));parts.put(Part.ENEMIES,new Placement(.985,.55));parts.put(Part.FEED,new Placement(.025,.88));parts.put(Part.PARTY,new Placement(.025,.38));parts.put(Part.CHAT,new Placement(.025,.99));parts.put(Part.GCD,new Placement(.5,.60));parts.put(Part.RESOURCES,new Placement(.985,.82));parts.put(Part.RESOURCE2,new Placement(.985,.875));parts.put(Part.RESOURCE3,new Placement(.985,.93));parts.put(Part.RESOURCE4,new Placement(.985,.985));parts.put(Part.MOUNT_RESOURCE,new Placement(.985,.74));parts.put(Part.CUSTOM1,new Placement(.5,.70));parts.put(Part.CUSTOM2,new Placement(.5,.64));parts.get(Part.CUSTOM1).visible=false;parts.get(Part.CUSTOM2).visible=false;parts.get(Part.FEED).visible=false;parts.put(Part.MINIMAP,new Placement(1,0));parts.put(Part.DEBUFFS,new Placement(.025,.3));parts.put(Part.TARGET_BUFFS,new Placement(.62,.2));parts.put(Part.TARGET_DEBUFFS,new Placement(.62,.3));for(var part:List.of(Part.PRIMARY,Part.SECONDARY,Part.CUSTOM1,Part.CUSTOM2))parts.get(part).originalAnchor=true;}
    public void validate(){if(customBar1==null)customBar1=new Jx3CustomBarSettings();if(customBar2==null)customBar2=new Jx3CustomBarSettings();customBar1.grid();customBar2.grid();if(actionBarBackground==null)actionBarBackground=EnumSet.noneOf(Part.class);if(!Set.of(Part.PRIMARY,Part.SECONDARY,Part.CUSTOM1,Part.CUSTOM2).containsAll(actionBarBackground))throw new IllegalArgumentException("快捷栏背景设置无效");if(buffs==null)buffs=new Jx3BuffSettings();buffs.validate();if(headTop==null)headTop=new Jx3HeadTopSettings();headTop.validate();validateBank();validateShopPosition();if(!Double.isFinite(storageX)||!Double.isFinite(storageY)||storageX<0||storageX>1||storageY<0||storageY>1)throw new IllegalArgumentException("储物窗口位置无效");if(!Double.isFinite(refiningX)||!Double.isFinite(refiningY)||refiningX<0||refiningX>1||refiningY<0||refiningY>1)throw new IllegalArgumentException("强化位置无效");if(mapOpacity<0||mapOpacity>255)throw new IllegalArgumentException("地图透明度无效");if(!Set.of(30,60,90,135,180).contains(targetFacingAngle)||targetFacingAlpha<0||targetFacingAlpha>255||!Double.isFinite(targetFacingScale)||targetFacingScale<.5||targetFacingScale>2)throw new IllegalArgumentException("面向设置无效");if(minimapZoom<0||minimapZoom>3)throw new IllegalArgumentException("小地图倍率无效");if(backpackWidth<410||backpackWidth>1124||backpackHeight<280||backpackHeight>8192)throw new IllegalArgumentException("背包尺寸无效");if(backpackOpen==null)backpackOpen=new ArrayList<>(Collections.nCopies(6,true));if(backpackOpen.size()!=6||backpackOpen.contains(null))throw new IllegalArgumentException("背包展开设置无效");if(chatFontScheme<0||chatFontScheme>1023||chatBackgroundAlpha<0||chatBackgroundAlpha>255)throw new IllegalArgumentException("聊天字体或背景设置无效");if(actionBarPage<1||actionBarPage>Jx3ActionBarSlots.MAIN_PAGES)throw new IllegalArgumentException("主快捷栏页码无效");Jx3Viewport.of(640,480,uiScale,1);if(uiScaleVersion!=Jx3Viewport.SCALE_VERSION)throw new IllegalArgumentException("Unsupported UI scale version");validateCharacterPosition();validateChat();if(!Double.isFinite(backpackX)||!Double.isFinite(backpackY)||backpackX<0||backpackX>1||backpackY<0||backpackY>1)throw new IllegalArgumentException("背包位置无效");if(parts==null)throw new IllegalArgumentException("缺少界面布局");for(var part:Part.values()){var p=parts.computeIfAbsent(part,k->new HudLayout().parts.get(k));if(!Double.isFinite(p.x)||!Double.isFinite(p.y)||!Double.isFinite(p.scale)||p.x<0||p.x>1||p.y<0||p.y>1||p.scale<.5||p.scale>1.75)throw new IllegalArgumentException("布局位置或缩放无效");}if(!Set.of("JADE","GOLD","INK").contains(theme))throw new IllegalArgumentException("主题无效");}
    private void validateChat() {
        if (chatChannel != null && Set.of("队伍", "系统").contains(chatChannel)) {
            chatCommonChannels = new LinkedHashSet<>(Set.of(chatChannel));
            chatChannel = "常用";
        }
        if (chatChannel == null || !Jx3ChatPages.PAGES.contains(chatChannel)
                || chatCommonChannels == null || chatCommonChannels.stream().anyMatch(Objects::isNull)
                || !Jx3ChatPages.CHANNELS.containsAll(chatCommonChannels))
            throw new IllegalArgumentException("聊天页或频道筛选无效");
    }
    private void validateCharacterPosition(){Jx3CharacterAttributes.validate(characterAttributes);if(!Double.isFinite(characterX)||!Double.isFinite(characterY)||characterX<0||characterX>1||characterY<0||characterY>1)throw new IllegalArgumentException("角色窗口位置无效");}
    public Rect rect(Part part,int screenW,int screenH){var p=parts.get(part);int w,h;switch(part){case PLAYER->{w=176;h=60;}case TARGET,FOCUS->{w=176;h=160;}case PRIMARY,SECONDARY,CUSTOM1,CUSTOM2->{w=262;h=37;}case CAST->{w=212;h=29;}case GCD->{w=212;h=34;}case RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE->{w=176;h=27;}case BUFFS->{w=160;h=48;}case ENEMIES->{w=117;h=112;}case PARTY->{w=320;h=190;}case CHAT->{w=250;h=98;}default->{w=174;h=74;}}
        float size=(float)Math.min(p.scale*Math.min(1,screenW/720.0),Math.min(screenW/(double)w,screenH/(double)h));int rw=(int)Math.ceil(w*size),rh=(int)Math.ceil(h*size);return new Rect((int)Math.round(Math.max(0,screenW-rw)*p.x),(int)Math.round(Math.max(0,screenH-rh)*p.y),rw,rh,size);}
    public void move(Part part,double px,double py,int screenW,int screenH){var r=rect(part,screenW,screenH);var p=parts.get(part);p.x=Math.max(0,Math.min(1,px/Math.max(1,screenW-r.width)));p.y=Math.max(0,Math.min(1,py/Math.max(1,screenH-r.height)));}
    private void validateShopPosition(){if(!Double.isFinite(shopX)||!Double.isFinite(shopY)||shopX<0||shopX>1||shopY<0||shopY>1)throw new IllegalArgumentException("商店位置无效");}
    private void validateBank() {
        if(!Double.isFinite(bankX)||!Double.isFinite(bankY)||bankX<0||bankX>1||bankY<0||bankY>1)
            throw new IllegalArgumentException("银行位置无效");
        if(bankWidth<Jx3BankLayout.COMPACT_MIN_WIDTH||bankWidth>Jx3BankLayout.MAX_WIDTH||bankHeight<Jx3BankLayout.MIN_HEIGHT||bankHeight>8192)
            throw new IllegalArgumentException("银行尺寸无效");
        if(bankOpen==null)bankOpen=new ArrayList<>(Collections.nCopies(6,true));
        if(bankOpen.size()!=6||bankOpen.contains(null))throw new IllegalArgumentException("银行包裹开关无效");
    }
}
