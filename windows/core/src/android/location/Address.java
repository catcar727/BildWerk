package android.location;
public class Address { String locality, sub, admin, country;
  public Address(String l, String s, String a, String c){locality=l;sub=s;admin=a;country=c;}
  public String getLocality(){return locality;} public String getSubAdminArea(){return sub;} public String getAdminArea(){return admin;} public String getCountryName(){return country;} }
