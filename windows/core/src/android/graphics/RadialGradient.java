package android.graphics;
public class RadialGradient extends Shader {
  public RadialGradient(float cx,float cy,float r,int[] cs,float[] pos,TileMode m){
    float[] f=new float[cs.length]; java.awt.Color[] c=new java.awt.Color[cs.length];
    for(int i=0;i<cs.length;i++){ f[i]=pos!=null?pos[i]:(float)i/(cs.length-1); if(i>0&&f[i]<=f[i-1]) f[i]=f[i-1]+1e-4f; c[i]=new java.awt.Color(cs[i],true);} 
    awt=new java.awt.RadialGradientPaint(cx,cy,r,f,c); } }
