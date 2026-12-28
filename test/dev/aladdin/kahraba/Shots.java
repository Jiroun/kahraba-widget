package dev.aladdin.kahraba;
import java.awt.*; import java.awt.image.BufferedImage; import java.util.*; import java.util.List;
/** Paints the pictures of the README with the widget's own code, on a made-up log. */
public class Shots {
 static final long M=60000,H=60*M,D=24*H;
 static Painter.Look look(boolean dark){Painter.Look k=Try.look("plex",80,1,dark,false);k.name="خطي";return k;}
 static void shot(String file,float w,float h,Predictor.Forecast f,long now) throws Exception {
  float s=3,m=16;BufferedImage im=new BufferedImage((int)((w+2*m)*s),(int)((h+2*m)*s),1);Graphics2D g=im.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setPaint(new GradientPaint(0,0,new Color(0x26306B),im.getWidth(),im.getHeight(),new Color(0xC8643C)));g.fillRect(0,0,im.getWidth(),im.getHeight());g.scale(s,s);g.translate(m,m);
  Painter.draw(new android.graphics.Canvas(g),w,h,look(true),f,now);javax.imageio.ImageIO.write(im,"png",new java.io.File(file));}
 public static void main(String[] a) throws Exception {
  TimeZone.setDefault(TimeZone.getTimeZone("Asia/Damascus"));Calendar c=Calendar.getInstance();c.set(2026,10,2,0,0,0);c.set(Calendar.MILLISECOND,0);long t0=c.getTimeInMillis();
  Random r=new Random(4);int[][] day={{30,1},{330,0},{480,1},{630,0},{900,1},{1050,0},{1330,1}};List<Predictor.Event> l=new ArrayList<>();for(int d=0;d<4;d++)for(int[] x:day)l.add(new Predictor.Event(t0+d*D+x[0]*M+(long)(r.nextGaussian()*12*M),x[1]==1));
  // the night runs from 22:10 into the next day, so the first entry of days 2 to 4 is dropped
  for(int d=3;d>0;d--)l.remove(d*day.length);
  Predictor p=new Predictor(0,0,false);List<Predictor.Event> on=new ArrayList<>(l.subList(0,l.size()-2)),off=new ArrayList<>(l.subList(0,l.size()-1));
  long n1=on.get(on.size()-1).t+44*M,n2=off.get(off.size()-1).t+100*M,n3=off.get(off.size()-1).t+6*H;
  shot("docs/on.png",360,300,p.forecast(on,n1),n1);shot("docs/off.png",360,300,p.forecast(off,n2),n2);shot("docs/ask.png",360,300,p.forecast(off,n3),n3);
 } }
