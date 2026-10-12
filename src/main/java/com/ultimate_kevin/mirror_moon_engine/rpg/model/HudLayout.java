package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Positions use the available screen area, so a saved layout survives a resolution change. */
public final class HudLayout {
    public enum Part {PLAYER,TARGET,FOCUS,PRIMARY,SECONDARY,CAST,BUFFS,ENEMIES,FEED,PARTY,CHAT,GCD,RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE}
    public static final class Placement {
        public double x,y,scale=1;public boolean visible=true,dragOutsideEdit=false,originalAnchor=false;
        public Placement(){}public Placement(double x,double y){this.x=x;this.y=y;}
    }
    public record Rect(int x,int y,int width,int height,float scale){public boolean contains(double mx,double my){return mx>=x&&mx<x+width&&my>=y&&my<y+height;}}
    public Map<Part,Placement> parts=new EnumMap<>(Part.class);
    public boolean hideVanillaVitals=true,numberKeys=true,nameplates=true,showSecondBar=true,targetLine=true;
    public boolean quickGroundCast=false;
    public double backpackX=.75,backpackY=.30;
    public double characterX=.1,characterY=.3;
    public int jx3LayoutVersion=0;
    public String theme="JADE";
    public String chatChannel="全部";
    public HudLayout(){reset();}
    public void reset(){chatChannel="全部";characterX=.1;characterY=.3;jx3LayoutVersion=0;backpackX=.75;backpackY=.30;parts.clear();parts.put(Part.PLAYER,new Placement(.025,.04));parts.put(Part.TARGET,new Placement(.62,.04));parts.put(Part.FOCUS,new Placement(.025,.46));parts.put(Part.PRIMARY,new Placement(.5,.88));parts.put(Part.SECONDARY,new Placement(.5,.78));parts.put(Part.CAST,new Placement(.5,.69));parts.put(Part.BUFFS,new Placement(.025,.23));parts.put(Part.ENEMIES,new Placement(.985,.55));parts.put(Part.FEED,new Placement(.025,.88));parts.put(Part.PARTY,new Placement(.025,.38));parts.put(Part.CHAT,new Placement(.025,.99));parts.put(Part.GCD,new Placement(.5,.60));parts.put(Part.RESOURCES,new Placement(.985,.82));parts.put(Part.RESOURCE2,new Placement(.985,.875));parts.put(Part.RESOURCE3,new Placement(.985,.93));parts.put(Part.RESOURCE4,new Placement(.985,.985));parts.put(Part.MOUNT_RESOURCE,new Placement(.985,.74));parts.get(Part.FEED).visible=false;}
    public void validate(){validateCharacterPosition();if(chatChannel==null||!Set.of("全部","世界","队伍","战斗","系统").contains(chatChannel))throw new IllegalArgumentException("聊天频道无效");if(!Double.isFinite(backpackX)||!Double.isFinite(backpackY)||backpackX<0||backpackX>1||backpackY<0||backpackY>1)throw new IllegalArgumentException("背包位置无效");if(parts==null)throw new IllegalArgumentException("缺少界面布局");for(var part:Part.values()){var p=parts.computeIfAbsent(part,k->new HudLayout().parts.get(k));if(!Double.isFinite(p.x)||!Double.isFinite(p.y)||!Double.isFinite(p.scale)||p.x<0||p.x>1||p.y<0||p.y>1||p.scale<.5||p.scale>1.75)throw new IllegalArgumentException("布局位置或缩放无效");}if(!Set.of("JADE","GOLD","INK").contains(theme))throw new IllegalArgumentException("主题无效");}
    private void validateCharacterPosition(){if(!Double.isFinite(characterX)||!Double.isFinite(characterY)||characterX<0||characterX>1||characterY<0||characterY>1)throw new IllegalArgumentException("角色窗口位置无效");}
    public Rect rect(Part part,int screenW,int screenH){var p=parts.get(part);int w,h;switch(part){case PLAYER->{w=176;h=60;}case TARGET,FOCUS->{w=176;h=160;}case PRIMARY,SECONDARY->{w=262;h=37;}case CAST->{w=212;h=29;}case GCD->{w=212;h=34;}case RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE->{w=176;h=27;}case BUFFS->{w=160;h=48;}case ENEMIES->{w=117;h=112;}case PARTY->{w=320;h=190;}case CHAT->{w=250;h=98;}default->{w=174;h=74;}}
        float size=(float)Math.min(p.scale*Math.min(1,screenW/720.0),Math.min(screenW/(double)w,screenH/(double)h));int rw=(int)Math.ceil(w*size),rh=(int)Math.ceil(h*size);return new Rect((int)Math.round(Math.max(0,screenW-rw)*p.x),(int)Math.round(Math.max(0,screenH-rh)*p.y),rw,rh,size);}
    public void move(Part part,double px,double py,int screenW,int screenH){var r=rect(part,screenW,screenH);var p=parts.get(part);p.x=Math.max(0,Math.min(1,px/Math.max(1,screenW-r.width)));p.y=Math.max(0,Math.min(1,py/Math.max(1,screenH-r.height)));}
}
