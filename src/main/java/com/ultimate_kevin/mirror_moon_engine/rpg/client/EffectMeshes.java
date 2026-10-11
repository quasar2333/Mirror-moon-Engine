package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Continuous, layered geometry shared by the workshop and accepted server combat effects. */
public final class EffectMeshes {
    private EffectMeshes(){}
    public static int color(String hex,int fallback){try{return Integer.parseInt(hex,16)&0xFFFFFF;}catch(Exception ex){return fallback;}}
    public static void render(PoseStack p,VertexConsumer v,VisualShape shape,Visual style,double age,double progress,float alpha){
        double scale=style.scale+(style.endScale-style.scale)*Math.max(0,Math.min(1,progress));
        if(!Double.isFinite(scale)||scale<=0||!Double.isFinite(style.width)||style.width<=0||!Double.isFinite(style.thickness)||!Double.isFinite(style.spin)||!Double.isFinite(style.rotation)||!Double.isFinite(style.opacity)||!Double.isFinite(age))return;
        p.pushPose();p.scale((float)scale,(float)scale,(float)scale);
        p.mulPose(Axis.YP.rotationDegrees((float)(style.rotation+style.spin*age/20)));
        int c=color(style.color,0x72D8CB),a=color(style.accent,0xF4D99A);
        float opacity=alpha*(float)style.opacity;double r=style.width/2,t=style.thickness,phase=age*.07;
        switch(shape){
            case CRESCENT,SWORD -> crescent(p,v,r,t,c,a,opacity,(float)style.glow);
            case CROSS_SLASH -> {p.pushPose();p.mulPose(Axis.ZP.rotationDegrees(45));crescent(p,v,r,t,c,a,opacity,(float)style.glow);p.mulPose(Axis.ZP.rotationDegrees(-90));crescent(p,v,r,t,c,a,opacity,(float)style.glow);p.popPose();}
            case THRUST -> {bar(p,v,0,0,-1,0,0,2,t,c,opacity);bar(p,v,0,0,-1,0,0,2,t*.18,0xFFFFFF,opacity);for(int i=0;i<3;i++)ring(p,v,r*(.5+i*.2),0,.02,phase+i,a,opacity*.4f);}
            case BEAM -> {bar(p,v,0,0,0,0,0,style.length,t,c,opacity*.45f);bar(p,v,0,0,0,0,0,style.length,t*.2,a,opacity);for(int i=0;i<6;i++)bar(p,v,Math.sin(i+phase)*r*.2,Math.cos(i+phase)*r*.2,0,Math.cos(i+phase)*r*.2,Math.sin(i+phase)*r*.2,style.length,.03,c,opacity*.6f);}
            case LIGHTNING,CHAIN -> {int n=shape==VisualShape.LIGHTNING?style.count:Math.max(3,style.count);for(int i=0;i<n;i++){double x=(i-(n-1)/2.0)*r*.55;bolt(p,v,x,style.length,x*.1,0,0,0,t*.6,c,0xFFFFFF,opacity,age+i*3);}ring(p,v,r*.55,.06,.08,phase,a,opacity*.8f);}
            case SWORD_RAIN -> {for(int i=0;i<style.count;i++){double theta=i*2.4,x=Math.cos(theta)*r*Math.sqrt((i+.5)/style.count),z=Math.sin(theta)*r*Math.sqrt((i+.5)/style.count),y=Math.max(0,5-(age-i*1.5)*.45);bar(p,v,x,y+.2,z,x,y+2.2,z,.13,c,opacity);bar(p,v,x,y+.2,z,x,y+2.2,z,.025,0xFFFFFF,opacity);bar(p,v,x-.32,y+1.9,z,x+.32,y+1.9,z,.06,a,opacity);}ring(p,v,r,0,.04,-phase,c,opacity*.5f);}
            case ORBIT -> {for(int i=0;i<style.count;i++){double theta=phase+i*Math.PI*2/style.count;p.pushPose();p.translate(Math.cos(theta)*r,.4+Math.sin(theta*2)*.2,Math.sin(theta)*r);p.mulPose(Axis.YP.rotation((float)-theta));bar(p,v,0,0,-.5,0,.3,.7,.09,c,opacity);bar(p,v,0,0,-.5,0,.3,.7,.02,a,opacity);p.popPose();}arc(p,v,r,.3,.04,phase,Math.PI*1.5,c,opacity*.5f);}
            case RING,RUNE -> {for(int i=0;i<3;i++)ring(p,v,r*(1-i*.13),i*.02,.035*(i+1),phase*(i%2==0?1:-1),i==1?a:c,opacity);for(int i=0;i<12;i++){double theta=i*Math.PI/6+phase*.2;bar(p,v,Math.cos(theta)*r*.68,.03,Math.sin(theta)*r*.68,Math.cos(theta)*r*.88,.03,Math.sin(theta)*r*.88,.045,a,opacity);}if(shape==VisualShape.RUNE)for(int i=0;i<3;i++){double theta=phase*.2+i*Math.PI*2/3,next=theta+Math.PI*2/3;bar(p,v,Math.cos(theta)*r*.65,.08,Math.sin(theta)*r*.65,Math.cos(next)*r*.65,.08,Math.sin(next)*r*.65,.025,c,opacity);}}
            case LOTUS -> {for(int j=0;j<8;j++){double theta=j*Math.PI/4;for(int k=0;k<24;k++){double u=k/24.0*Math.PI,b=(k+1)/24.0*Math.PI;double rr=Math.sin(u)*r,rb=Math.sin(b)*r;quad(p,v,Math.cos(theta-.2*Math.sin(u))*rr,Math.sin(u)*.8,Math.sin(theta-.2*Math.sin(u))*rr,Math.cos(theta+.2*Math.sin(u))*rr,Math.sin(u)*.8,Math.sin(theta+.2*Math.sin(u))*rr,Math.cos(theta+.2*Math.sin(b))*rb,Math.sin(b)*.8,Math.sin(theta+.2*Math.sin(b))*rb,Math.cos(theta-.2*Math.sin(b))*rb,Math.sin(b)*.8,Math.sin(theta-.2*Math.sin(b))*rb,c,opacity*.5f);}}ring(p,v,r*.4,.08,.05,phase,a,opacity);}
            case VORTEX,TORNADO -> {int n=shape==VisualShape.TORNADO?8:3;for(int i=0;i<n;i++){double y=i*(shape==VisualShape.TORNADO?.45:.4),rr=r*(.35+.65*i/Math.max(1,n-1));arc(p,v,rr,y,.1,phase*3+i,Math.PI*1.65,c,opacity);arc(p,v,rr+.04,y+.03,.018,phase*3+i,Math.PI*1.65,a,opacity);}ring(p,v,r,0,.06,-phase,c,opacity*.5f);}
            case SHIELD,DOME -> {dome(p,v,r,c,opacity*.19f);for(int y=0;y<10;y++){double h=y*.24,rr=r*Math.sqrt(Math.max(.01,1-Math.pow((h-1.1)/1.4,2)));ring(p,v,rr,h,.045,phase,c,opacity*.55f);}for(int i=0;i<8;i++){double theta=i*Math.PI/4;for(int j=0;j<20;j++){double aa=j*Math.PI/20,bb=(j+1)*Math.PI/20;bar(p,v,Math.cos(theta)*Math.sin(aa)*r,Math.cos(aa)*1.2+1.2,Math.sin(theta)*Math.sin(aa)*r,Math.cos(theta)*Math.sin(bb)*r,Math.cos(bb)*1.2+1.2,Math.sin(theta)*Math.sin(bb)*r,.018,a,opacity*.6f);}}}
            case FIREBALL -> {sphere(p,v,r,phase,c,opacity);for(int i=0;i<5;i++)arc(p,v,r*(.4+i*.12),0,.1,phase*2+i,Math.PI*1.4,a,opacity*.5f);bar(p,v,0,0,-3*r,0,0,0,r*.25,c,opacity*.4f);}
            case FLAME_WAVE -> {crescent(p,v,r,t*2,c,a,opacity,(float)style.glow);for(int i=0;i<9;i++){double x=(i-4)*r/4;bar(p,v,x,0,0,x+.1,Math.max(.4,1.2+Math.sin(phase*3+i)*.7),0,.12,c,opacity*.7f);}}
            case METEOR -> {for(int i=0;i<style.count;i++){double theta=i*2.4,x=style.count==1?0:Math.cos(theta)*r*.6,z=style.count==1?0:Math.sin(theta)*r*.6,y=Math.max(0,style.arcHeight-age*.35+i*.2);p.pushPose();p.translate(x,y,z);double size=Math.max(.35,r*.2);sphere(p,v,size,phase,c,opacity);sphere(p,v,size*.55,phase,a,opacity);bar(p,v,0,0,0,-.5,2.6,.5,size*.45,a,opacity*.6f);p.popPose();}ring(p,v,r,0,.045,phase,a,opacity*.6f);}
            case ICE_SPIKE,ROCK_SPIRE -> {for(int i=0;i<style.count;i++){double theta=i*Math.PI*2/style.count,x=Math.cos(theta)*r*.6,z=Math.sin(theta)*r*.6;p.pushPose();p.translate(x,0,z);spire(p,v,Math.max(.2,r*.2),1.4+(i%3)*.5,c,a,opacity);p.popPose();}}
            case FROST_NOVA,SHOCKWAVE -> {double rr=r*(.15+.85*Math.min(1,age/16));for(int i=0;i<3;i++)ring(p,v,rr-i*.15,.03+i*.02,.12-i*.03,phase,c,opacity*(1-i*.22f));if(shape==VisualShape.FROST_NOVA)for(int i=0;i<16;i++){double theta=i*Math.PI/8;bar(p,v,Math.cos(theta)*rr*.6,.1,Math.sin(theta)*rr*.6,Math.cos(theta)*rr,.1,Math.sin(theta)*rr,.04,a,opacity);}}
            case HEAL_WISP -> {for(int i=0;i<style.count;i++){double theta=phase+i*Math.PI*2/style.count,y=(age*.04+i*.18)%2.2;p.pushPose();p.translate(Math.cos(theta)*r*.7,y,Math.sin(theta)*r*.7);sphere(p,v,.09,phase,a,opacity);bar(p,v,0,0,0,-Math.sin(theta)*.4,-.4,Math.cos(theta)*.4,.035,c,opacity*.6f);p.popPose();}ring(p,v,r,.02,.05,phase,c,opacity*.5f);}
            case TETHER -> {for(int j=0;j<style.count;j++)for(int i=0;i<24;i++){double theta=i*Math.PI/6+phase+j,theta2=(i+1)*Math.PI/6+phase+j;bar(p,v,Math.cos(theta)*r*.5,i*.07,Math.sin(theta)*r*.5,Math.cos(theta2)*r*.5,(i+1)*.07,Math.sin(theta2)*r*.5,.035,c,opacity);}}
            case PORTAL -> {p.pushPose();p.translate(0,r,0);p.mulPose(Axis.XP.rotationDegrees(90));for(int i=0;i<3;i++)ring(p,v,r-i*.14,0,.07,phase,c,opacity*(1-i*.25f));for(int i=0;i<8;i++){double theta=phase+i*Math.PI/4;bar(p,v,Math.cos(theta)*r*.8,0,Math.sin(theta)*r*.8,Math.cos(theta)*r,0,Math.sin(theta)*r,.04,a,opacity);}p.popPose();}
            case TRAIL -> {for(int i=0;i<5;i++)bar(p,v,(i-2)*.2,i*.22,0,(i-2)*.2,i*.22,-Math.min(5,age*.4),.08,c,opacity*(1-i*.1f));}
            case BURST -> {double rr=.3+age*.09;for(int i=0;i<16;i++){double theta=i*Math.PI/8;bar(p,v,Math.cos(theta)*rr,.3,Math.sin(theta)*rr,Math.cos(theta)*(rr+.6),.7+(i%3)*.2,Math.sin(theta)*(rr+.6),.04,i%2==0?c:a,opacity);}ring(p,v,rr,.03,.06,phase,c,opacity*.6f);}
        }
        p.popPose();
    }
    public static void lit(PoseStack p,net.minecraft.client.renderer.MultiBufferSource buffers,VisualShape shape,Visual style,double age,double progress,float alpha){
        if(shape==VisualShape.TRAIL){TravelRibbon.straight(p,buffers,style,age,alpha);return;}
        render(p,buffers.getBuffer(EffectShaders.type(style.material)),shape,style,age,progress,alpha);
        if(style.glow>0){p.pushPose();p.scale(1.035f,1.035f,1.035f);render(p,buffers.getBuffer(EffectShaders.glowType()),shape,style,age,progress,alpha*(float)Math.min(3,style.glow)*.18f);p.popPose();}
    }
    private static void crescent(PoseStack p,VertexConsumer v,double r,double thickness,int color,int accent,float alpha,float glow){
        for(int layer=3;layer>=0;layer--){double w=Math.min(r*.88,Math.max(thickness,r*.34)*(1+layer*.8));float a=alpha*(layer==0?.94f:.12f*glow);for(int i=0;i<64;i++){double t=-1.35+i*2.7/64,u=-1.35+(i+1)*2.7/64,wa=w*Math.pow(Math.max(0,Math.cos(t/1.35*Math.PI/2)),.7),wb=w*Math.pow(Math.max(0,Math.cos(u/1.35*Math.PI/2)),.7);
            ribbon(p,v,t,u,r-wa,r,r-wb,r,color,accent,a);
            if(layer==0){bar(p,v,Math.sin(t)*r,.025,Math.cos(t)*r-r*.7,Math.sin(u)*r,.025,Math.cos(u)*r-r*.7,.012,0xFFFFFF,alpha);double rr=r-wa*.72,rb=r-wb*.72;bar(p,v,Math.sin(t)*rr,.018,Math.cos(t)*rr-r*.7,Math.sin(u)*rb,.018,Math.cos(u)*rb-r*.7,.012,accent,alpha*.7f);}
        }}
    }
    private static void ribbon(PoseStack p,VertexConsumer v,double t,double u,double inner,double outer,double innerNext,double outerNext,int c,int edge,float a){
        vertex(p,v,Math.sin(t)*inner,0,Math.cos(t)*inner-outer*.7,c,a*.42f);
        vertex(p,v,Math.sin(t)*outer,0,Math.cos(t)*outer-outer*.7,edge,a);
        vertex(p,v,Math.sin(u)*outerNext,0,Math.cos(u)*outerNext-outer*.7,edge,a);
        vertex(p,v,Math.sin(u)*innerNext,0,Math.cos(u)*innerNext-outer*.7,c,a*.42f);
    }
    private static void bolt(PoseStack p,VertexConsumer v,double x,double y,double z,double xx,double yy,double zz,double w,int c,int a,float alpha,double seed){double px=x,py=y,pz=z;for(int i=1;i<=12;i++){double t=i/12.0,nx=x+(xx-x)*t+Math.sin(i*17+Math.floor(seed/2))*.25,ny=y+(yy-y)*t,nz=z+(zz-z)*t+Math.cos(i*13+Math.floor(seed/2))*.18;bar(p,v,px,py,pz,nx,ny,nz,w*3,c,alpha*.3f);bar(p,v,px,py,pz,nx,ny,nz,w,c,alpha);bar(p,v,px,py,pz,nx,ny,nz,w*.2,a,alpha);if(i%3==0)bar(p,v,nx,ny,nz,nx+.7,ny-.6,nz+.2,w*.5,c,alpha*.6f);px=nx;py=ny;pz=nz;}}
    private static void dome(PoseStack p,VertexConsumer v,double r,int c,float alpha){
        for(int band=0;band<10;band++){double a=band*Math.PI/20,b=(band+1)*Math.PI/20;for(int slice=0;slice<36;slice++){double t=slice*Math.PI/18,u=(slice+1)*Math.PI/18;
            quad(p,v,r*Math.cos(a)*Math.cos(t),2.4*Math.sin(a),r*Math.cos(a)*Math.sin(t),r*Math.cos(b)*Math.cos(t),2.4*Math.sin(b),r*Math.cos(b)*Math.sin(t),r*Math.cos(b)*Math.cos(u),2.4*Math.sin(b),r*Math.cos(b)*Math.sin(u),r*Math.cos(a)*Math.cos(u),2.4*Math.sin(a),r*Math.cos(a)*Math.sin(u),c,alpha);
        }}
    }
    private static void sphere(PoseStack p,VertexConsumer v,double r,double phase,int c,float a){for(int i=0;i<8;i++){double aa=i*Math.PI/8,bb=(i+1)*Math.PI/8;for(int j=0;j<16;j++){double t=j*Math.PI/8,u=(j+1)*Math.PI/8;quad(p,v,r*Math.sin(aa)*Math.cos(t),r*Math.cos(aa),r*Math.sin(aa)*Math.sin(t),r*Math.sin(bb)*Math.cos(t),r*Math.cos(bb),r*Math.sin(bb)*Math.sin(t),r*Math.sin(bb)*Math.cos(u),r*Math.cos(bb),r*Math.sin(bb)*Math.sin(u),r*Math.sin(aa)*Math.cos(u),r*Math.cos(aa),r*Math.sin(aa)*Math.sin(u),c,a*.45f);}}}
    private static void spire(PoseStack p,VertexConsumer v,double r,double height,int c,int accent,float a){for(int i=0;i<6;i++){double theta=i*Math.PI/3,b=(i+1)*Math.PI/3;quad(p,v,Math.cos(theta)*r,0,Math.sin(theta)*r,Math.cos(b)*r,0,Math.sin(b)*r,0,height,0,0,height,0,i%2==0?c:accent,a*.65f);}}
    private static void ring(PoseStack p,VertexConsumer v,double r,double y,double w,double phase,int c,float a){arc(p,v,r,y,w,phase,Math.PI*2,c,a);}
    private static void arc(PoseStack p,VertexConsumer v,double r,double y,double w,double phase,double len,int c,float a){for(int i=0;i<64;i++){double t=phase+i*len/64,u=phase+(i+1)*len/64;quad(p,v,Math.cos(t)*(r-w),y,Math.sin(t)*(r-w),Math.cos(t)*(r+w),y,Math.sin(t)*(r+w),Math.cos(u)*(r+w),y,Math.sin(u)*(r+w),Math.cos(u)*(r-w),y,Math.sin(u)*(r-w),c,a);}}
    private static void bar(PoseStack p,VertexConsumer v,double x,double y,double z,double xx,double yy,double zz,double w,int c,float a){double dx=xx-x,dz=zz-z,len=Math.hypot(dx,dz),ox=len<1e-5?w:-dz/len*w,oz=len<1e-5?0:dx/len*w;quad(p,v,x-ox,y,z-oz,x+ox,y,z+oz,xx+ox,yy,zz+oz,xx-ox,yy,zz-oz,c,a);quad(p,v,x,y-w,z,x,y+w,z,xx,yy+w,zz,xx,yy-w,zz,c,a*.7f);}
    private static void quad(PoseStack p,VertexConsumer v,double x,double y,double z,double xx,double yy,double zz,double xxx,double yyy,double zzz,double xxxx,double yyyy,double zzzz,int c,float a){vertex(p,v,x,y,z,c,a);vertex(p,v,xx,yy,zz,c,a);vertex(p,v,xxx,yyy,zzz,c,a);vertex(p,v,xxxx,yyyy,zzzz,c,a);}
    private static void vertex(PoseStack p,VertexConsumer v,double x,double y,double z,int c,float a){v.vertex(p.last().pose(),(float)x,(float)y,(float)z).color(c>>16&255,c>>8&255,c&255,(int)(Math.max(0,Math.min(1,a))*255)).uv((float)x,(float)(z+y*.47)).endVertex();}
}
