package android.graphics;
import java.awt.geom.*;
public class Path { public Path2D.Float p = new Path2D.Float(); float lx, ly;
  public enum Direction { CW, CCW } public enum Op { DIFFERENCE, INTERSECT, UNION } public enum FillType { WINDING, EVEN_ODD }
  public void reset(){ p = new Path2D.Float(); }
  public void moveTo(float x,float y){p.moveTo(x,y);lx=x;ly=y;} public void lineTo(float x,float y){p.lineTo(x,y);lx=x;ly=y;}
  public void quadTo(float a,float b,float c,float d){p.quadTo(a,b,c,d);lx=c;ly=d;}
  public void rQuadTo(float dx1,float dy1,float dx2,float dy2){p.quadTo(lx+dx1,ly+dy1,lx+dx2,ly+dy2);lx+=dx2;ly+=dy2;}
  public void cubicTo(float a,float b,float c,float d,float e,float f){p.curveTo(a,b,c,d,e,f);lx=e;ly=f;}
  public void close(){p.closePath();}
  public void addRect(float l,float t,float r,float b,Direction d){ p.append(new Rectangle2D.Float(l,t,r-l,b-t), false); }
  public void addRoundRect(RectF r,float rx,float ry,Direction d){ p.append(new RoundRectangle2D.Float(r.left,r.top,r.width(),r.height(),rx*2,ry*2), false); }
  public void addCircle(float x,float y,float r,Direction d){ p.append(new Ellipse2D.Float(x-r,y-r,2*r,2*r), false); }
  public boolean op(Path o, Op op){ Area a=new Area(p); Area b=new Area(o.p); if(op==Op.DIFFERENCE) a.subtract(b); else if(op==Op.INTERSECT) a.intersect(b); else a.add(b); p=new Path2D.Float(a); return true; }
  public void setFillType(FillType f){ p.setWindingRule(f==FillType.EVEN_ODD?Path2D.WIND_EVEN_ODD:Path2D.WIND_NON_ZERO); }
  public void offset(float dx,float dy){ p.transform(AffineTransform.getTranslateInstance(dx,dy)); } }
