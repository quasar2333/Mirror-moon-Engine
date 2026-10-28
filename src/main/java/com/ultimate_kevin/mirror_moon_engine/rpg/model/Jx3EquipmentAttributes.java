package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.*;

/** Original Base1–6 and Magic1–16 joins, retaining ranges and unresolved source identities. */
public final class Jx3EquipmentAttributes {
    public static final String ATTRIBUTES="settings/item/Attrib.tab",TEXT="UI/Scheme/Case/attribute.txt";
    private static final Charset CODE_PAGE=Charset.forName("GB18030");
    public record Attribute(String type,boolean magic,int originalId,double minimum,double maximum,double secondMinimum,double secondMaximum) {
        public boolean fixed(){return minimum==maximum&&secondMinimum==secondMaximum;}
    }
    public record Resolved(List<Attribute> attributes,List<Integer> missingMagicIds) {
        public Resolved {attributes=List.copyOf(attributes);missingMagicIds=List.copyOf(missingMagicIds);}
    }
    private final Jx3EquipmentCatalog.Source source;
    private Jx3TableIndex modifiers;
    private Map<String,Map<String,String>> templates;
    private final Map<Integer,Map<String,String>> cache=new LinkedHashMap<>(128,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,Map<String,String>> entry){return size()>2048;}
    };
    public Jx3EquipmentAttributes(Jx3EquipmentCatalog.Source source){this.source=source;}
    private synchronized Jx3TableIndex modifiers()throws IOException{
        if(modifiers==null)try(var input=source.open(ATTRIBUTES)){if(input==null)throw new IOException("Missing original Attrib.tab");modifiers=new Jx3TableIndex(input,CODE_PAGE,"ID");}
        return modifiers;
    }
    public int size()throws IOException{return modifiers().size();}
    public synchronized Map<String,String> modifier(int id)throws IOException{
        if(id<=0||id>1_000_000)return Map.of();var row=cache.get(id);
        if(row==null){row=modifiers().row(id);if(!row.isEmpty())cache.put(id,row);}return row;
    }
    private synchronized Map<String,Map<String,String>> templates()throws IOException{
        if(templates!=null)return templates;
        byte[] bytes;try(var input=source.open(TEXT)){if(input==null)throw new IOException("Missing original attribute.txt");bytes=input.readNBytes(262145);if(bytes.length>262144)throw new IOException("Original attribute text exceeds limit");}
        var lines=new String(bytes,CODE_PAGE).lines().toList();if(lines.isEmpty()||lines.size()>1024)throw new IllegalArgumentException("Invalid original attribute text rows");
        var fields=Jx3TableIndex.fields(lines.get(0));if(!fields.get(0).equals("ID")||fields.stream().distinct().count()!=fields.size())throw new IllegalArgumentException("Invalid original attribute text header");
        var parsed=new LinkedHashMap<String,Map<String,String>>();
        for(int i=1;i<lines.size();i++){
            if(lines.get(i).isBlank())continue;var values=Jx3TableIndex.fields(lines.get(i));
            if(values.size()!=fields.size()||!values.get(0).matches("at[A-Za-z0-9_]{1,100}"))throw new IllegalArgumentException("Invalid original attribute text row");
            var row=new LinkedHashMap<String,String>();for(int n=0;n<fields.size();n++)row.put(fields.get(n),values.get(n));
            if(parsed.putIfAbsent(values.get(0),Map.copyOf(row))!=null)throw new IllegalArgumentException("Duplicate original attribute text");
        }
        templates=Map.copyOf(parsed);return templates;
    }
    private static double value(Map<String,String> row,String field){String text=row.getOrDefault(field,"");double value=text.isBlank()?0:Double.parseDouble(text);if(!Double.isFinite(value)||Math.abs(value)>1e12)throw new IllegalArgumentException("Invalid original attribute number");return value;}
    public Resolved resolve(Jx3EquipmentCatalog.Entry item)throws IOException{
        var attributes=new ArrayList<Attribute>();var missing=new ArrayList<Integer>();
        for(int n=1;n<=6;n++){
            String type=item.value("Base"+n+"Type");if(type.isBlank()||type.equals("atInvalid"))continue;
            attributes.add(new Attribute(type,false,0,value(item.original(),"Base"+n+"Min"),value(item.original(),"Base"+n+"Max"),0,0));
        }
        for(int n=1;n<=16;n++){
            int id=item.integer("Magic"+n+"Type");if(id==0)continue;var row=modifier(id);
            if(row.isEmpty()){missing.add(id);continue;}
            String type=row.getOrDefault("ModifyType","");if(type.isBlank()||type.equals("atInvalid"))continue;
            attributes.add(new Attribute(type,true,id,value(row,"Param1Min"),value(row,"Param1Max"),value(row,"Param2Min"),value(row,"Param2Max")));
        }
        return new Resolved(attributes,missing);
    }
    public Attribute socketBase(Jx3EquipmentCatalog.Entry item,int socket)throws IOException{
        if(socket<0||socket>2)throw new IllegalArgumentException("Invalid original item socket");
        int id=item.integer("DiamondAttributeID"+(socket+1));if(id==0)return null;
        var row=modifier(id);if(row.isEmpty())throw new IOException("Missing original socket attribute "+id);
        String type=row.getOrDefault("ModifyType","");if(type.isBlank()||type.equals("atInvalid"))return null;
        return new Attribute(type,true,id,value(row,"Param1Min"),value(row,"Param1Max"),value(row,"Param2Min"),value(row,"Param2Max"));
    }
    public List<Jx3AttributeText.Fragment> describeUnknown(Attribute attribute,String placeholder)throws IOException{
        if(placeholder==null||placeholder.length()>4||placeholder.contains("\"")||placeholder.contains("<"))
            throw new IllegalArgumentException("Invalid original attribute placeholder");
        var row=templates().get(attribute.type());if(row==null)return List.of();
        String template=row.getOrDefault(attribute.magic()?"GeneratedMagic":"GeneratedBase","");
        return Jx3AttributeText.format(template.replaceAll("\\{[^{}]{1,512}}",java.util.regex.Matcher.quoteReplacement(placeholder)));
    }
    public List<Jx3AttributeText.Fragment> describe(Attribute attribute)throws IOException{
        var row=templates().get(attribute.type());if(row==null)return List.of();
        String column=(attribute.fixed()?"Generated":"Preview")+(attribute.magic()?"Magic":"Base");String template=row.getOrDefault(column,"");
        double[] values=attribute.fixed()?new double[]{attribute.minimum(),attribute.secondMinimum(),0,0}
                :new double[]{attribute.minimum(),attribute.maximum(),attribute.secondMinimum(),attribute.secondMaximum()};
        // Item.lua FormatAttributeValue applies this conversion before the text
        // template for these two native modifier identities only.
        if(attribute.type().equals("atDamageToLifeForSelf")||attribute.type().equals("atDamageToManaForSelf"))
            for(int i=0;i<values.length;i++)values[i]=Math.round(values[i]*10000/1024)/100d;
        return Jx3AttributeText.format(template,values);
    }

    /** Original attribute.txt uses atInvalid's StrengthValue as the default for ordinary modifiers. */
    public String strengthDifference(Attribute original,Attribute refined)throws IOException{
        if(!original.type().equals(refined.type())||!original.fixed()||!refined.fixed()
                ||original.minimum()==refined.minimum()&&original.secondMinimum()==refined.secondMinimum())return "";
        var row=templates().get(original.type());if(row==null)return "";
        String expression=row.getOrDefault("StrengthValue","");
        if(expression.isBlank())expression=templates().getOrDefault("atInvalid",Map.of()).getOrDefault("StrengthValue","");
        if(expression.isBlank())return "";
        var fragments=Jx3AttributeText.format("<text>text=\""+expression+"\" font=192 </text>",
                original.minimum(),original.secondMinimum(),refined.minimum(),refined.secondMinimum(),0);
        return fragments.stream().map(Jx3AttributeText.Fragment::text).collect(java.util.stream.Collectors.joining());
    }
}
