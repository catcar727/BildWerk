package android.graphics;
import java.awt.*; import java.awt.geom.*; import java.util.ArrayDeque;
public class Canvas { public final Graphics2D g; final ArrayDeque<Object[]> st = new ArrayDeque<>();
  public Canvas(Graphics2D g){ this.g=g; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE); }
  public int save(){ st.push(new Object[]{g.getTransform(), g.getClip()}); return st.size(); }
  public void restore(){ Object[] o=st.pop(); g.setTransform((AffineTransform)o[0]); g.setClip((Shape)o[1]); }
  public void translate(float x,float y){g.translate(x,y);} public void scale(float sx,float sy){g.scale(sx,sy);} public void rotate(float d){g.rotate(Math.toRadians(d));} public void rotate(float d,float px,float py){g.rotate(Math.toRadians(d),px,py);}
  public boolean clipRect(float l,float t,float r,float b){g.clip(new Rectangle2D.Float(l,t,r-l,b-t));return true;}
  public boolean clipRect(RectF r){return clipRect(r.left,r.top,r.right,r.bottom);}
  public boolean clipPath(Path p){g.clip(p.p);return true;}
  public void drawColor(int c){ Shape cl=g.getClip(); g.setColor(new java.awt.Color(c,true)); g.fill(cl!=null?cl:new Rectangle(-10000,-10000,20000,20000)); }
  void paint(Shape s, Paint p){ java.awt.Color col=new java.awt.Color(p.color,true); if(p.alpha>=0) col=new java.awt.Color(col.getRed(),col.getGreen(),col.getBlue(),p.alpha*col.getAlpha()/255);
    if(p.style==Paint.Style.STROKE){ g.setColor(col); float[] dash = p.fx instanceof DashPathEffect ? ((DashPathEffect)p.fx).iv : null;
      g.setStroke(new BasicStroke(p.sw, p.cap==Paint.Cap.ROUND?BasicStroke.CAP_ROUND:p.cap==Paint.Cap.SQUARE?BasicStroke.CAP_SQUARE:BasicStroke.CAP_BUTT, p.join==Paint.Join.MITER?BasicStroke.JOIN_MITER:BasicStroke.JOIN_ROUND, 10f, dash, 0)); g.draw(s); }
    else { g.setPaint(p.shader!=null? p.shader.awt : col); g.fill(s); } }
  public void drawRect(float l,float t,float r,float b,Paint p){paint(new Rectangle2D.Float(l,t,r-l,b-t),p);}
  public void drawRect(RectF r,Paint p){drawRect(r.left,r.top,r.right,r.bottom,p);}
  public void drawRoundRect(float l,float t,float r,float b,float rx,float ry,Paint p){paint(new RoundRectangle2D.Float(l,t,r-l,b-t,rx*2,ry*2),p);}
  public void drawRoundRect(RectF r,float rx,float ry,Paint p){drawRoundRect(r.left,r.top,r.right,r.bottom,rx,ry,p);}
  public void drawCircle(float x,float y,float r,Paint p){paint(new Ellipse2D.Float(x-r,y-r,2*r,2*r),p);}
  public void drawOval(RectF r,Paint p){paint(new Ellipse2D.Float(r.left,r.top,r.width(),r.height()),p);}
  public void drawLine(float a,float b,float c,float d,Paint p){ Paint q=new Paint(p); q.style=Paint.Style.STROKE; paint(new Line2D.Float(a,b,c,d),q);}
  public void drawArc(RectF r,float start,float sweep,boolean center,Paint p){ paint(new Arc2D.Float(r.left,r.top,r.width(),r.height(),-start,-sweep,center?Arc2D.PIE:Arc2D.OPEN),p);}
  public void drawPath(Path s,Paint p){paint(s.p,p);}
  public void drawText(String t,float x,float y,Paint p){
    if (t == null || t.isEmpty()) return;
    float w=p.measureText(t); if(p.align==Paint.Align.CENTER) x-=w/2; else if(p.align==Paint.Align.RIGHT) x-=w;
    java.awt.font.TextLayout tl = new java.awt.font.TextLayout(t, p.font(), g.getFontRenderContext());
    Shape outline = tl.getOutline(AffineTransform.getTranslateInstance(x, y));
    if (p.style == Paint.Style.STROKE) paint(outline, p);
    else { Paint q = new Paint(p); q.alpha = p.alpha; paint(outline, q); } }
  /** Bild mit Transformation zeichnen (für Fotos in Fenster und Collage-Feldern). */
  public void drawImage(java.awt.image.BufferedImage im, AffineTransform t, float alpha){
    Composite old = g.getComposite();
    if (alpha < 1f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g.drawImage(im, t, null);
    g.setComposite(old); } }
