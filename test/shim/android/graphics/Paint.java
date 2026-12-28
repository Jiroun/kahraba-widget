package android.graphics;
public class Paint { public static final int ANTI_ALIAS_FLAG=1,SUBPIXEL_TEXT_FLAG=128; public enum Style{FILL,STROKE} public enum Cap{ROUND} public enum Align{LEFT}
 public Style st=Style.FILL; public int col; public float size=12,sw=1; public Typeface tf; public boolean shadow; public int sc;
 public Paint(int f){} public void setTypeface(Typeface t){tf=t;} public void setStyle(Style s){st=s;} public void setColor(int c){col=c;} public void setTextSize(float s){size=s;} public float getTextSize(){return size;}
 public void setTextAlign(Align a){} public void setStrokeWidth(float w){sw=w;} public void setStrokeCap(Cap c){} public void setShadowLayer(float r,float x,float y,int c){shadow=true;sc=c;} public void clearShadowLayer(){shadow=false;}
 public float measureText(String s){return (float)new java.awt.font.TextLayout(s,tf.f.deriveFont(size),Canvas.FRC).getAdvance();} }
