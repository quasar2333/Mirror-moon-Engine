package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3EquipmentAttributesTest {
    private static final Charset CODE_PAGE=Charset.forName("GB18030");
    private static Jx3EquipmentCatalog.Entry item(Map<String,String> fields){return new Jx3EquipmentCatalog.Entry(7,1,1,fields,Map.of());}
    private static String text(List<Jx3AttributeText.Fragment> fragments){return fragments.stream().map(Jx3AttributeText.Fragment::text).reduce("",String::concat);}
    @Test void nativeParametersKeepModifierIdentityRangeAndMissingJoins()throws Exception{
        String table="ID\tModifyType\tParam1Min\tParam1Max\tParam2Min\tParam2Max\n0\tatInvalid\t0\t0\t0\t0\n9\tatVitalityBase\t3\t7\t0\t0\n";
        var attributes=new Jx3EquipmentAttributes(path->new ByteArrayInputStream(table.getBytes(CODE_PAGE)));
        var result=attributes.resolve(item(Map.of("Base1Type","atPhysicsShieldBase","Base1Min","36","Base1Max","36","Magic1Type","9","Magic2Type","123")));
        assertEquals(List.of(123),result.missingMagicIds());assertEquals(2,result.attributes().size());
        assertEquals(new Jx3EquipmentAttributes.Attribute("atPhysicsShieldBase",false,0,36,36,0,0),result.attributes().get(0));
        assertEquals(new Jx3EquipmentAttributes.Attribute("atVitalityBase",true,9,3,7,0,0),result.attributes().get(1));
        assertFalse(result.attributes().get(1).fixed());assertTrue(attributes.modifier(0).isEmpty());
    }
    @Test void expressionsPreserveSourceUnitsConditionalsRangesAndFontScheme(){
        assertEquals("加速等级提高277",text(Jx3AttributeText.format("<text>text=\"加速等级提高{D0}\" font=105 </text>",277)));
        assertEquals("1.5-3",text(Jx3AttributeText.format("<text>text=\"{D0=D1?D0/100:D0/100~\\-~D1/100}\" font=106 </text>",150,300)));
        var negative=Jx3AttributeText.format("<text>text=\"{D1<0?降低~D1/(-1024)*100#1:提高~D1/1024*100#1}%\" font=105 </text>",0,-512);
        assertEquals("降低50.0%",text(negative));assertEquals(105,negative.get(0).fontScheme());
        assertEquals("不可",text(Jx3AttributeText.format("<text>text=\"{D0=0?不可:可}\" font=106 </text>",0)));
        assertEquals("提高50%",text(Jx3AttributeText.format("<text>text=\"{D0>0?提高~D0*100/1024~\\%:降低~D0*100/(-1024)~\\%}\" font=105 </text>",512)));
    }
    @Test void malformedUnknownOrUnboundedExpressionsAreRejectedWithoutEvaluation(){
        for(String expression:List.of("os.execute(1)","D8","D0/0","((D0)","D0?x:y","D0#12","D0~\\x"))
            assertThrows(IllegalArgumentException.class,()->Jx3AttributeText.format("<text>text=\"{"+expression+"}\" font=105 </text>",3));
        assertThrows(IllegalArgumentException.class,()->Jx3AttributeText.format("<script>bad</script>",1));
        assertThrows(IllegalArgumentException.class,()->Jx3AttributeText.format("x".repeat(8193),1));
        assertThrows(IllegalArgumentException.class,()->Jx3AttributeText.format("",Double.NaN));
    }
    @Test void actualOriginalArmorJoinsRealMagicAndAllOriginalTemplatesUseSupportedGrammar()throws Exception{
        String directory=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(directory!=null);var root=Path.of(directory);
        var attributes=new Jx3EquipmentAttributes(path->Files.newInputStream(root.resolve(path)));
        var catalog=new Jx3EquipmentCatalog(path->Files.newInputStream(root.resolve(path)));
        assertEquals(115519,attributes.size());var resolved=attributes.resolve(catalog.find(7,1));
        assertTrue(resolved.missingMagicIds().isEmpty());
        assertEquals(List.of("atPhysicsShieldBase","atMagicShield","atVitalityBase","atBasePotentialAdd"),resolved.attributes().stream().map(Jx3EquipmentAttributes.Attribute::type).toList());
        var descriptions=new ArrayList<String>();for(var value:resolved.attributes())descriptions.add(text(attributes.describe(value)));
        assertEquals(List.of("外功防御等级提高36","内功防御等级提高36","体质提高277","全属性提高71点"),descriptions);
        int templates=0;
        for(String line:Files.readAllLines(root.resolve(Jx3EquipmentAttributes.TEXT),CODE_PAGE)){
            if(line.startsWith("ID\t")||line.isBlank())continue;var fields=line.split("\t",-1);
            for(int column=2;column<=5;column++)if(!fields[column].isEmpty()){
                var rendered=Jx3AttributeText.format(fields[column],512,1024,512,1024);
                assertFalse(rendered.isEmpty(),fields[0]);assertTrue(rendered.stream().allMatch(f->!f.text().contains("{D")),fields[0]);templates++;
            }
        }
        assertEquals(310,templates);
    }
}
