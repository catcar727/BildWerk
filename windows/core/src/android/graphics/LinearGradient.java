package android.graphics;
public class LinearGradient extends Shader {
  public LinearGradient(float x0,float y0,float x1,float y1,int c0,int c1,TileMode m){ awt = new java.awt.GradientPaint(x0,y0,new java.awt.Color(c0,true),x1,y1,new java.awt.Color(c1,true)); }
  public LinearGradient(float x0,float y0,float x1,float y1,int[] cs,float[] pos,TileMode m){
    float[] f = new float[cs.length]; java.awt.Color[] c = new java.awt.Color[cs.length];
    for (int i=0;i<cs.length;i++){ f[i]= pos!=null?pos[i]: (float)i/(cs.length-1); c[i]=new java.awt.Color(cs[i],true);} 
    awt = new java.awt.LinearGradientPaint(x0,y0,x1,y1,f,c); } }
