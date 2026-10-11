package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import org.joml.*;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Check the actual emitted vertices against Blockbench 4.10's mesh/UV corners. */
class BlockbenchRenderTest {
    private static final Map<String,float[]> UVS=Map.of(
            "north",new float[]{1,2,5,7},"south",new float[]{8,9,13,16},
            "east",new float[]{17,18,19,22},"west",new float[]{23,24,28,29},
            "up",new float[]{30,31,37,38},"down",new float[]{39,40,43,46});
    private static AssetBundle model(boolean box,boolean mirror,boolean rotated)throws Exception{
        var output=new ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(128,128,2),"png",output);
        var project=JsonParser.parseString("""
            {"resolution":{"width":64,"height":64},"textures":[{}],
             "elements":[{"uuid":"cube","type":"cube","from":[-1,2,-3],"to":[4,8,5],"origin":[3,4,-2],"uv_offset":[0,0]}],
             "outliner":[{"uuid":"bone","name":"body","origin":[0,0,0],"children":["cube"]}]}
            """).getAsJsonObject();
        project.getAsJsonArray("textures").get(0).getAsJsonObject().addProperty("source","data:image/png;base64,"+Base64.getEncoder().encodeToString(output.toByteArray()));
        var cube=project.getAsJsonArray("elements").get(0).getAsJsonObject();cube.addProperty("box_uv",box);cube.addProperty("mirror_uv",mirror);
        if(rotated)cube.add("rotation",JsonParser.parseString("[10,20,30]"));
        var faces=new JsonObject();for(var entry:UVS.entrySet()){var face=new JsonObject();face.addProperty("texture",0);var uv=new JsonArray();for(float value:entry.getValue())uv.add(value);face.add("uv",uv);faces.add(entry.getKey(),face);}cube.add("faces",faces);
        return BlockbenchImporter.read("asymmetric",project.toString().getBytes(StandardCharsets.UTF_8));
    }
    @Test void faceUvKeepsAllSixOriginalCornerTexels()throws Exception{verify(model(false,true,false),UVS,false);}
    @Test void rotatedCubeKeepsOriginalShapeNormalsAndTexels()throws Exception{verify(model(false,false,true),UVS,true);}
    @Test void boxUvAndMirroredBoxUvKeepAllSixOriginalCornerTexels()throws Exception{
        for(boolean mirror:List.of(false,true)){
            var faces=new HashMap<String,float[]>(Map.of("east",new float[]{0,8,8,14},"west",new float[]{13,8,21,14},"up",new float[]{13,8,8,0},"down",new float[]{18,0,13,8},"south",new float[]{21,8,26,14},"north",new float[]{8,8,13,14}));
            if(mirror){faces.replaceAll((name,uv)->new float[]{uv[2],uv[1],uv[0],uv[3]});var east=faces.get("east");faces.put("east",faces.get("west"));faces.put("west",east);}
            verify(model(true,mirror,false),faces,false);
        }
    }
    private static void verify(AssetBundle asset,Map<String,float[]> faces,boolean rotated){
        var actual=new Recorder();AssetRenderer.cube(asset.model(),asset.model().bones.get("body").cubes().get(0),new PoseStack(),actual,15728880);
        // Original Three/Blockbench face order: upper-left, upper-right,
        // lower-left, lower-right. These coordinates precede any exporter flips.
        var points=Map.of(
            "east",new float[][]{{4,8,5},{4,8,-3},{4,2,5},{4,2,-3}},
            "west",new float[][]{{-1,8,-3},{-1,8,5},{-1,2,-3},{-1,2,5}},
            "up",new float[][]{{-1,8,-3},{4,8,-3},{-1,8,5},{4,8,5}},
            "down",new float[][]{{-1,2,5},{4,2,5},{-1,2,-3},{4,2,-3}},
            "south",new float[][]{{-1,8,5},{4,8,5},{-1,2,5},{4,2,5}},
            "north",new float[][]{{4,8,-3},{-1,8,-3},{4,2,-3},{-1,2,-3}});
        var normals=Map.of("east",new Vector3f(1,0,0),"west",new Vector3f(-1,0,0),"up",new Vector3f(0,1,0),"down",new Vector3f(0,-1,0),"south",new Vector3f(0,0,1),"north",new Vector3f(0,0,-1));
        var transform=new Matrix4f().scaling(-1,1,1);
        if(rotated)transform.translate(3/16f,4/16f,-2/16f).rotateZ((float)java.lang.Math.toRadians(30)).rotateY((float)java.lang.Math.toRadians(20)).rotateX((float)java.lang.Math.toRadians(10)).translate(-3/16f,-4/16f,2/16f);
        var remaining=new ArrayList<>(actual.vertices);assertEquals(24,remaining.size());
        for(var face:points.entrySet())for(int i=0;i<4;i++){
            float[] p=face.getValue()[i],uv=faces.get(face.getKey());var position=transform.transformPosition(new Vector3f(p[0]/16,p[1]/16,p[2]/16));var normal=transform.transformDirection(new Vector3f(normals.get(face.getKey())));
            var match=remaining.stream().filter(v->v.position.distance(position)<1e-5&&v.normal.distance(normal)<1e-5).findFirst().orElseThrow(()->new AssertionError("Missing original corner on "+face.getKey()+" at "+position));
            assertEquals(uv[i%2==0?0:2]/64,match.u,1e-6,face.getKey()+" U");assertEquals(uv[i<2?1:3]/64,match.v,1e-6,face.getKey()+" V");remaining.remove(match);
        }
        assertTrue(remaining.isEmpty());
    }
    private record Vertex(Vector3f position,Vector3f normal,float u,float v){}
    private static final class Recorder implements VertexConsumer {
        final List<Vertex> vertices=new ArrayList<>();Vector3f position,normal;float u,v;
        public VertexConsumer vertex(double x,double y,double z){position=new Vector3f((float)x,(float)y,(float)z);return this;}
        public VertexConsumer color(int r,int g,int b,int a){return this;}
        public VertexConsumer uv(float u,float v){this.u=u;this.v=v;return this;}
        public VertexConsumer overlayCoords(int u,int v){return this;}
        public VertexConsumer uv2(int u,int v){return this;}
        public VertexConsumer normal(float x,float y,float z){normal=new Vector3f(x,y,z);return this;}
        public void endVertex(){vertices.add(new Vertex(position,normal,u,v));}
        public void defaultColor(int r,int g,int b,int a){}
        public void unsetDefaultColor(){}
    }
}
