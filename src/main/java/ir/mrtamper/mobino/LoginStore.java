package ir.mrtamper.mobino;
import android.security.keystore.*;
import java.net.*;
import java.security.KeyStore;
import java.io.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class LoginStore {
 private static final String NAME="mobino.login.v1";
 private final android.util.AtomicFile file;
 LoginStore(android.content.Context app){file=new android.util.AtomicFile(new File(app.getNoBackupFilesDir(),NAME));}
 private SecretKey key() throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(NAME))return (SecretKey)ks.getKey(NAME,null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(NAME,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());return g.generateKey();
 }
 synchronized void clear(CookieManager jar){file.delete();jar.getCookieStore().removeAll();}
 synchronized void save(CookieManager jar,URI site){
  FileOutputStream out=null;
  try{
   for(HttpCookie c:jar.getCookieStore().get(site)){
    if(!c.getName().startsWith("wordpress_logged_in_")||c.hasExpired()||c.getValue().isEmpty())continue;
    byte[] data;
    try(ByteArrayOutputStream buf=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(buf)){
     d.writeUTF(c.getName());d.writeUTF(c.getValue());d.writeUTF(c.getPath()==null?"/":c.getPath());d.writeInt(c.getVersion());data=buf.toByteArray();
    }
    Cipher aes=Cipher.getInstance("AES/GCM/NoPadding");aes.init(Cipher.ENCRYPT_MODE,key());
    byte[] sealed=aes.doFinal(data);out=file.startWrite();out.write(aes.getIV());out.write(sealed);file.finishWrite(out);return;
   }
   file.delete();
  }catch(Exception e){if(out!=null)file.failWrite(out);file.delete();}
 }
 synchronized void restore(CookieManager jar,URI site){
  if(!file.getBaseFile().exists())return;
  try{
   byte[] b=file.readFully();Cipher aes=Cipher.getInstance("AES/GCM/NoPadding");aes.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,b,0,12));
   DataInputStream d=new DataInputStream(new ByteArrayInputStream(aes.doFinal(b,12,b.length-12)));
   HttpCookie c=new HttpCookie(d.readUTF(),d.readUTF());c.setPath(d.readUTF());c.setVersion(d.readInt());c.setSecure(true);c.setHttpOnly(true);c.setDomain(site.getHost());jar.getCookieStore().add(site,c);
  }catch(Exception e){file.delete();}
 }
}
