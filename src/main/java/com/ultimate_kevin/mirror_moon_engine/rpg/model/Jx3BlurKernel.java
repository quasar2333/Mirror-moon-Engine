package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Float constants and tap layout recovered from the 9976 Window UI filter builder. */
public final class Jx3BlurKernel {
    public static final int TAPS=15;
    public static final float SIGMA=3f,GAIN=1.2f;
    private Jx3BlurKernel() {}
    private static float weight(int distance){
        float denominator=(float)Math.sqrt((float)(SIGMA*6.2831854820251465f)*SIGMA);
        float normal=(float)(1d/denominator),exponent=(float)(distance*distance)/(-2f*SIGMA*SIGMA);
        return (float)((float)((float)Math.exp(exponent)*normal)*GAIN);
    }
    public static float[] gaussian(int extent,boolean vertical){
        if(extent<1||extent>32768)throw new IllegalArgumentException("Invalid original UI blur extent");
        var values=new float[64];float step=1f/extent;
        values[2]=weight(0);values[62]=weight(0);values[34]=weight(8);
        for(int i=1;i<8;i++)values[i*4+2]=weight(i);
        for(int i=9;i<15;i++)values[i*4+2]=values[(i-7)*4+2];
        // Preserve the native constant layout, including its positive eighth tap and reserved center.
        for(int i=1;i<=8;i++)values[i*4+(vertical?1:0)]=i*step;
        for(int i=9;i<15;i++)values[i*4+(vertical?1:0)]=-(i-7)*step;
        return values;
    }
    public static float[] diamond(int width,int height){
        if(width<1||height<1||width>32768||height>32768)throw new IllegalArgumentException("Invalid original UI blur size");
        var values=new float[64];int tap=0;float total=0;
        float normal=(float)(1d/(float)Math.sqrt(6.2831854820251465f));
        for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++){
            if(Math.abs(x)+Math.abs(y)>2)continue;
            float weight=(float)((float)Math.exp((x*x+y*y)*-.5f)*normal);
            values[tap*4]=x/(float)width;values[tap*4+1]=y/(float)height;values[tap*4+2]=weight;total+=weight;tap++;
        }
        for(int i=0;i<tap;i++)values[i*4+2]/=total;
        return values;
    }
}
