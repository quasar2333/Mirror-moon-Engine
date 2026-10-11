package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import org.joml.*;
import java.util.*;

/** Identical bone hierarchy transforms for preview geometry and authoritative colliders. */
public final class BoneTransforms {
    private BoneTransforms(){}
    /** Convert Bedrock's exported Euler signs to the runtime's mirrored-X space. */
    public static BedrockModel.Vec rotation(BedrockModel model,BedrockModel.Vec value){return model.blockbenchCoordinates?new BedrockModel.Vec(-value.x(),value.y(),-value.z()):value;}
    /** Native BB keyframes already use the animator's signed axes, unlike rest angles. */
    public static BedrockModel.Vec animationRotation(BedrockModel model,BedrockModel.Vec value){return model.blockbenchCoordinates?new BedrockModel.Vec(value.x(),-value.y(),-value.z()):value;}
    public static BedrockModel.Vec animationPosition(BedrockModel model,BedrockModel.Vec value){return model.blockbenchCoordinates?new BedrockModel.Vec(-value.x(),value.y(),value.z()):value;}
    public static Matrix4f matrix(BedrockModel model,String bone,String animation,float seconds){
        var b=model.bones.get(bone);if(b==null)throw new IllegalArgumentException("骨骼不存在："+bone);var clip=model.animations.get(animation);float time=clip==null?0:clip.time(seconds);
        var chain=new ArrayDeque<BedrockModel.Bone>();for(var current=b;current!=null;current=model.bones.get(current.parent()))chain.push(current);
        var m=new Matrix4f();for(var current:chain){var track=clip==null?null:clip.bones().get(current.name());var move=animationPosition(model,track==null?BedrockModel.Vec.ZERO:track.position().sample(time));var r=rotation(model,current.rotation()).add(animationRotation(model,track==null?BedrockModel.Vec.ZERO:track.rotation().sample(time)));var p=current.pivot();m.translate(move.x()/16,move.y()/16,move.z()/16).translate(p.x()/16,p.y()/16,p.z()/16).rotateZ((float)java.lang.Math.toRadians(r.z())).rotateY((float)java.lang.Math.toRadians(r.y())).rotateX((float)java.lang.Math.toRadians(r.x()));if(track!=null){var s=track.scale().sample(time);m.scale(s.x(),s.y(),s.z());}m.translate(-p.x()/16,-p.y()/16,-p.z()/16);}return m;
    }
    public static Vector3f pivot(BedrockModel model,String bone,String animation,float seconds){var p=model.bones.get(bone).pivot();return matrix(model,bone,animation,seconds).transformPosition(new Vector3f(p.x()/16,p.y()/16,p.z()/16));}
    public static OrientedBox box(Matrix4f transform,float x,float y,float z,float width,float height,float depth){
        var center=transform.transformPosition(new Vector3f(x,y,z));var axes=new Vector3f[]{transform.transformDirection(new Vector3f(1,0,0)),transform.transformDirection(new Vector3f(0,1,0)),transform.transformDirection(new Vector3f(0,0,1))};float[] half={width/2,height/2,depth/2};for(int i=0;i<3;i++){if(axes[i].lengthSquared()<1e-10f)throw new IllegalArgumentException("命中骨骼缩放为零");half[i]*=axes[i].length();axes[i].normalize();}return new OrientedBox(center,axes,half);
    }
    public record OrientedBox(Vector3f center,Vector3f[] axes,float[] half){
        public List<Vector3f> corners(){var result=new ArrayList<Vector3f>();for(int i=0;i<8;i++){var v=new Vector3f(center);for(int a=0;a<3;a++)v.fma((i>>a&1)==0?-half[a]:half[a],axes[a]);result.add(v);}return result;}
        public boolean intersects(float minX,float minY,float minZ,float maxX,float maxY,float maxZ){
            var c=new Vector3f((minX+maxX)/2,(minY+maxY)/2,(minZ+maxZ)/2);float[] h={(maxX-minX)/2,(maxY-minY)/2,(maxZ-minZ)/2};var world=new Vector3f[]{new Vector3f(1,0,0),new Vector3f(0,1,0),new Vector3f(0,0,1)};var tests=new ArrayList<Vector3f>(15);tests.addAll(Arrays.asList(world));for(int i=0;i<3;i++)tests.add(new Vector3f(axes[(i+1)%3]).cross(axes[(i+2)%3]));for(var a:axes)for(var b:world)tests.add(new Vector3f(a).cross(b));var delta=new Vector3f(c).sub(center);
            for(var axis:tests){if(axis.lengthSquared()<1e-9f)continue;float radius=0;for(int i=0;i<3;i++)radius+=half[i]*java.lang.Math.abs(axes[i].dot(axis))+h[i]*java.lang.Math.abs(world[i].dot(axis));if(java.lang.Math.abs(delta.dot(axis))>radius+1e-5)return false;}return true;
        }
    }
}
