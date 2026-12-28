package android.graphics;
import java.awt.*; import java.awt.geom.*;
public class Canvas { static java.awt.font.FontRenderContext FRC=new java.awt.font.FontRenderContext(null,true,true); Graphics2D g; public Canvas(Graphics2D g){this.g=g;}
 void set(Paint p){g.setColor(new java.awt.Color(p.col,true)); g.setStroke(new BasicStroke(p.sw,1,1));}
 void shape(Shape s,Paint p){set(p); if(p.st==Paint.Style.FILL)g.fill(s);else g.draw(s);}
 public void drawRoundRect(RectF r,float x,float y,Paint p){shape(new RoundRectangle2D.Float(r.l,r.t,r.r-r.l,r.b-r.t,2*x,2*y),p);}
 public void drawArc(RectF r,float a,float s,boolean c,Paint p){shape(new Arc2D.Float(r.l,r.t,r.r-r.l,r.b-r.t,-a,-s,0),p);}
 public void drawPath(Path a,Paint p){shape(a.p,p);} public void drawLine(float a,float b,float c,float d,Paint p){shape(new Line2D.Float(a,b,c,d),p);}
 public void drawText(String s,float x,float y,Paint p){java.awt.font.TextLayout t=new java.awt.font.TextLayout(s,p.tf.f.deriveFont(p.size),FRC); if(p.shadow){g.setColor(new java.awt.Color(p.sc,true));t.draw(g,x+.4f,y+.6f);} set(p); t.draw(g,x,y);} }
