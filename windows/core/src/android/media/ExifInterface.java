package android.media;
import java.io.*; import java.nio.*; import java.util.*;
/** Kleiner EXIF-Leser für JPEG: Aufnahmezeit und GPS-Position. */
public class ExifInterface { public static final String TAG_DATETIME_ORIGINAL="DateTimeOriginal", TAG_DATETIME="DateTime";
  final Map<String,String> tags = new HashMap<>(); double[] gps;
  public ExifInterface(InputStream in){ try { parse(in.readAllBytes()); } catch (Exception ignored) {} }
  public String getAttribute(String t){ return tags.get(t); }
  public boolean getLatLong(float[] f){ if (gps == null) return false; f[0]=(float)gps[0]; f[1]=(float)gps[1]; return true; }
  void parse(byte[] b){
    int i = 2; if (b.length < 4 || (b[0]&255) != 0xFF || (b[1]&255) != 0xD8) return;
    while (i + 4 < b.length) {
      if ((b[i]&255) != 0xFF) return; int m = b[i+1]&255, len = ((b[i+2]&255)<<8)|(b[i+3]&255);
      if (m == 0xE1 && i + 10 < b.length && b[i+4]=='E' && b[i+5]=='x' && b[i+6]=='i' && b[i+7]=='f') { tiff(ByteBuffer.wrap(b, i+10, Math.min(len-8, b.length-i-10)).slice()); return; }
      if (m == 0xDA) return; i += 2 + len; } }
  void tiff(ByteBuffer t){
    t.order(t.get(0)=='I' ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
    int ifd0 = t.getInt(4); Map<Integer,int[]> e0 = ifd(t, ifd0);
    if (e0.containsKey(0x0132)) tags.put(TAG_DATETIME, str(t, e0.get(0x0132)));
    if (e0.containsKey(0x8769)) { Map<Integer,int[]> ex = ifd(t, e0.get(0x8769)[2]); if (ex.containsKey(0x9003)) tags.put(TAG_DATETIME_ORIGINAL, str(t, ex.get(0x9003))); }
    if (e0.containsKey(0x8825)) { Map<Integer,int[]> g = ifd(t, e0.get(0x8825)[2]);
      if (g.containsKey(2) && g.containsKey(4)) { double la = dms(t, g.get(2)), lo = dms(t, g.get(4));
        if (g.containsKey(1) && str(t, g.get(1)).startsWith("S")) la = -la; if (g.containsKey(3) && str(t, g.get(3)).startsWith("W")) lo = -lo;
        if (la != 0 || lo != 0) gps = new double[]{la, lo}; } } }
  Map<Integer,int[]> ifd(ByteBuffer t, int off){ Map<Integer,int[]> m = new HashMap<>(); int n = t.getShort(off)&0xFFFF;
    for (int k = 0; k < n; k++) { int p = off + 2 + k*12; int tag = t.getShort(p)&0xFFFF, type = t.getShort(p+2)&0xFFFF, cnt = t.getInt(p+4);
      int size = cnt * (type==5||type==10?8:type==3?2:type==4||type==9?4:1);
      int val = size <= 4 ? p + 8 : t.getInt(p+8); if (type==4 && cnt==1) m.put(tag, new int[]{type,cnt,t.getInt(p+8),p+8}); else m.put(tag, new int[]{type,cnt,val,val}); }
    return m; }
  String str(ByteBuffer t, int[] e){ StringBuilder s = new StringBuilder(); for (int k = 0; k < e[1]; k++) { int c = t.get(e[3]+k)&255; if (c == 0) break; s.append((char)c); } return s.toString().trim(); }
  double dms(ByteBuffer t, int[] e){ double r = 0, f = 1; for (int k = 0; k < 3 && k < e[1]; k++) { long a = t.getInt(e[3]+k*8)&0xFFFFFFFFL, b = t.getInt(e[3]+k*8+4)&0xFFFFFFFFL; r += (b == 0 ? 0 : (double)a/b) / f; f *= 60; } return r; } }
