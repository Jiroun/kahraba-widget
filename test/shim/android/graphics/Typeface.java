package android.graphics;
public class Typeface { public java.awt.Font f; public Typeface(String p){try{f=java.awt.Font.createFont(0,new java.io.File(p));}catch(Exception e){throw new RuntimeException(e);}} }
