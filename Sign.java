import java.io.*;
import java.security.*;
import java.util.*;
import com.android.apksig.*;
class Sign {
 public static void main(String[] a)throws Exception{
  char[] pw=System.getenv("P26PASS").toCharArray();
  KeyStore k=KeyStore.getInstance("PKCS12");
  k.load(new FileInputStream("private.p12"),pw);
  var c=new ApkSigner.SignerConfig.Builder("p26",(PrivateKey)k.getKey("p26",pw),List.of((java.security.cert.X509Certificate)k.getCertificate("p26"))).build();
  new ApkSigner.Builder(List.of(c)).setInputApk(new File("aligned.apk")).setOutputApk(new File("P26-Flying.apk")).build().sign();
  if(!new ApkVerifier.Builder(new File("P26-Flying.apk")).build().verify().isVerified())throw new Exception("signature");
 }
}
