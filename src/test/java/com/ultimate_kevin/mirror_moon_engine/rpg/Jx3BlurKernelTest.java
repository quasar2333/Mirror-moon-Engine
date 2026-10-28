package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BlurKernel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BlurKernelTest {
    @Test void originalFirstPassHasThirteenDiamondSamplesAndNoCornerSamples(){
        var values=Jx3BlurKernel.diamond(200,100);int count=0;float sum=0;
        for(int i=0;i<16;i++)if(values[i*4+2]>0){
            count++;sum+=values[i*4+2];assertTrue(Math.abs(values[i*4]*200)+Math.abs(values[i*4+1]*100)<=2.00001f);
        }
        assertEquals(13,count);assertEquals(1,sum,.000001);assertEquals(-.01f,values[0]);assertEquals(0,values[1]);
        assertEquals(0,values[15*4+2]);
    }
    @Test void originalGaussianKeepsTheNativePositiveEighthTapAndReservedCenter(){
        var values=Jx3BlurKernel.gaussian(200,false);
        assertEquals(3,Jx3BlurKernel.SIGMA);assertEquals(Float.floatToIntBits(1.2f),Float.floatToIntBits(Jx3BlurKernel.GAIN));
        assertEquals(.04f,values[8*4]);assertEquals(-.01f,values[9*4]);assertEquals(-.035f,values[14*4]);
        assertEquals(values[2],values[15*4+2]);assertEquals(0,values[15*4]);
        assertEquals(.15957692f,values[2],.00000003f);
    }
    @Test void sourceAxisChangesOffsetsWithoutChangingWeightsOrNormalizingGain(){
        var horizontal=Jx3BlurKernel.gaussian(200,false);var vertical=Jx3BlurKernel.gaussian(200,true);float total=0;
        for(int i=0;i<16;i++){
            assertEquals(horizontal[i*4],vertical[i*4+1]);assertEquals(0,horizontal[i*4+1]);assertEquals(0,vertical[i*4]);
            assertEquals(horizontal[i*4+2],vertical[i*4+2]);if(i<15)total+=horizontal[i*4+2];
        }
        assertTrue(total>1.03f&&total<1.05f);
    }
    @Test void resizingKeepsTheSourcePixelRadiusAndRejectsInvalidBuffers(){
        var first=Jx3BlurKernel.gaussian(200,false);var second=Jx3BlurKernel.gaussian(400,false);
        assertEquals(first[4]/2,second[4]);assertEquals(first[6],second[6]);
        assertThrows(IllegalArgumentException.class,()->Jx3BlurKernel.gaussian(0,false));
        assertThrows(IllegalArgumentException.class,()->Jx3BlurKernel.diamond(200,0));
    }
}
