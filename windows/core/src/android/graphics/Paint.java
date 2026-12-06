package android.graphics;
public class Paint { public static final int ANTI_ALIAS_FLAG=1, FILTER_BITMAP_FLAG=2;
  public enum Style { FILL, STROKE } public enum Cap { BUTT, ROUND, SQUARE } public enum Align { LEFT, CENTER, RIGHT } public enum Join { MITER, ROUND }
  public static class FontMetrics { public float ascent, descent; }
  public int color = 0xFF000000; public Style style = Style.FILL; public float sw = 1; public Cap cap = Cap.BUTT; public PathEffect fx; public Typeface tf = Typeface.DEFAULT; public Align align = Align.LEFT; public float size = 12; public Shader shader; public int alpha = -1;
  public Paint(){} public Paint(int f){} public Paint(Paint o){join=o.join;alpha=o.alpha;ls=o.ls;color=o.color;style=o.style;sw=o.sw;cap=o.cap;fx=o.fx;tf=o.tf;align=o.align;size=o.size;shader=o.shader;}
  public void setColor(int c){color=c;} public void setStyle(Style s){style=s;} public void setStrokeWidth(float w){sw=w;} public void setStrokeCap(Cap c){cap=c;}
  public Join join = Join.ROUND; public void setStrokeJoin(Join j){join=j;} public PathEffect setPathEffect(PathEffect e){fx=e;return e;} public Typeface setTypeface(Typeface t){tf=t;return t;}
  public void setTextAlign(Align a){align=a;} public float ls=0; public void setLetterSpacing(float l){ls=l;} public void setTextSize(float s){size=s;} public float getTextSize(){return size;} public Shader setShader(Shader s){shader=s;return s;} public void setAlpha(int a){alpha=a;}
  java.awt.Font font(){ java.awt.Font f=tf.font.deriveFont(size); if(ls!=0){ java.util.Map<java.awt.font.TextAttribute,Object> m=new java.util.HashMap<>(); m.put(java.awt.font.TextAttribute.TRACKING, ls); f=f.deriveFont(m);} return f; }
  static final java.awt.image.BufferedImage SCRATCH = new java.awt.image.BufferedImage(1,1,2);
  public float measureText(String s){ java.awt.Graphics2D g=SCRATCH.createGraphics(); return (float) g.getFontMetrics(font()).getStringBounds(s,g).getWidth(); }
  public FontMetrics getFontMetrics(){ java.awt.Graphics2D g=SCRATCH.createGraphics(); java.awt.FontMetrics m=g.getFontMetrics(font()); FontMetrics f=new FontMetrics(); f.ascent=-m.getAscent(); f.descent=m.getDescent(); return f; } }
