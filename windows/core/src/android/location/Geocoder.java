package android.location;
import org.json.JSONObject;
/** Ortsname aus Koordinaten über den freien Dienst von BigDataCloud (am PC gibt es keinen Android-Geocoder). */
public class Geocoder { public static boolean isPresent(){return true;} public Geocoder(android.content.Context c, java.util.Locale l){}
  public java.util.List<Address> getFromLocation(double lat,double lon,int n){
    try {
      java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(String.format(java.util.Locale.ROOT,
        "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=de", lat, lon)).openConnection();
      c.setConnectTimeout(8000); c.setReadTimeout(10000);
      String s = new String(c.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
      JSONObject o = new JSONObject(s);
      String city = o.optString("city", ""); if (city.isEmpty()) city = o.optString("locality", "");
      return java.util.List.of(new Address(city, "", o.optString("principalSubdivision", ""), o.optString("countryName", "")));
    } catch (Exception e) { return null; } } }
