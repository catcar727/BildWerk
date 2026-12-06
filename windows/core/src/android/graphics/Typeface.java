package android.graphics;
/** Schrift: lädt TTF-Dateien aus dem Programmpaket (/web/...). */
public class Typeface { public final java.awt.Font font;
  public Typeface(java.awt.Font f){font=f;}
  static final java.util.Map<String,Typeface> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
  public static Typeface load(String res){
    return CACHE.computeIfAbsent(res, r -> {
      try (java.io.InputStream in = Typeface.class.getResourceAsStream(r)) {
        if (in == null) return DEFAULT;
        return new Typeface(java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, in));
      } catch (Exception e) { return DEFAULT; }
    });
  }
  public static final Typeface SERIF = new Typeface(new java.awt.Font("Serif",0,10)), DEFAULT = new Typeface(new java.awt.Font("SansSerif",0,10)), DEFAULT_BOLD = new Typeface(new java.awt.Font("SansSerif",1,10));
  public static Typeface createFromAsset(Object a, String p){ return load("/web/" + p); } }
