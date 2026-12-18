// SPDX-License-Identifier: LGPL-2.1-or-later
package org.fcitx.fcitx5.android.core;
import android.content.Context;
import java.io.*;
import java.util.concurrent.*;
class Fcitx {
 static native void startupFcitx(String l,String d,String lib,String ext,String cache,String[] domains);
 static native void loopOnce();
 static native void scheduleEmpty();
 static native void activateInputContext(int uid,String pkg);
 static native void focusInputContext(boolean focus);
 static native void resetInputContext();
 static native void setInputMethod(String name);
 static native void setEnabledInputMethods(String[] names);
 static native void sendKeySymToFcitx(int sym,int state,int code,boolean up,int time);
 static native boolean selectCandidate(int i);
 static native CandidateWord[] getFcitxCandidates(int offset,int limit);
 static native void saveFcitxState();
 static native void setFcitxCandidatePagingMode(int mode);
 static void showToast(String s){}
 static volatile FlyingIME ui;
 static volatile boolean ready;
 static boolean launched;
 static final ConcurrentLinkedQueue<Runnable> jobs=new ConcurrentLinkedQueue<>();
 static void post(Runnable r){jobs.add(r);if(ready)scheduleEmpty();}
 static void handleFcitxEvent(int type,Object[] args){
  FlyingIME f=ui;
  if(f!=null) f.event(type,args);
 }
 static void copy(Context c,String path)throws IOException{
  String[] list=c.getAssets().list(path);
  File dest=new File(c.getFilesDir(),path);
  if(list.length>0){dest.mkdirs();for(String s:list)copy(c,path+"/"+s);}
  else try(InputStream in=c.getAssets().open(path);OutputStream out=new FileOutputStream(dest)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)out.write(buf,0,n);}
 }
 static void start(Context c){
  if(launched)return;
  launched=true;
  new Thread(()->{
   try{
    File flag=new File(c.getFilesDir(),"ready013");
    if(!flag.exists()){copy(c,"usr");flag.createNewFile();}
    File phrases=new File(c.getFilesDir(),"data/pinyin/customphrase");
    if(!phrases.exists()){
     phrases.getParentFile().mkdirs();
     try(InputStream f=c.getAssets().open("customphrase")){java.nio.file.Files.copy(f,phrases.toPath());}
    }
    File extra=new File(c.getFilesDir(),"data/pinyin/dictionaries/p26-ice-v1.dict");
    if(!extra.exists()){
     extra.getParentFile().mkdirs();
     File temp=new File(extra.getParentFile(),"p26.tmp");
     try(InputStream f=c.getAssets().open("p26.dict")){
      java.nio.file.Files.copy(f,temp.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      java.nio.file.Files.move(temp.toPath(),extra.toPath(),java.nio.file.StandardCopyOption.ATOMIC_MOVE);
     }catch(IOException ex){android.util.Log.w("FlyingIME","Optional dictionary unavailable",ex);}
    }
    System.loadLibrary("native-lib");
    startupFcitx("zh_CN",c.getFilesDir().getPath(),c.getApplicationInfo().nativeLibraryDir,c.getFilesDir().getPath(),c.getCacheDir().getPath(),new String[0]);
    ready=true;
    while(true){Runnable r;while((r=jobs.poll())!=null)r.run();loopOnce();}
   }catch(Throwable t){android.util.Log.e("FlyingIME","startup",t);}
  },"Fcitx5").start();
 }
}
// JNI_OnLoad ABI for the stock native engine. Unused settings/UI payloads are discarded.
class InputMethodEntry{
 InputMethodEntry(String a,String b,String c,String d,String e,String f,String g,boolean h){}
 InputMethodEntry(String a,String b,String c,String d,String e,String f,String g,boolean h,String i,String j,String k){}
}
class RawConfig{
 String name,value;RawConfig[] subItems;
 RawConfig(String a,String b,String c,RawConfig[] arr){name=a;value=b;subItems=arr;}
 void setSubItems(RawConfig[] arr){subItems=arr;}
}
class AddonInfo{AddonInfo(String a,String b,String c,int i,boolean d,boolean e,boolean f,boolean g,String[] h,String[] j){}}
class Action{Action(int a,boolean b,boolean c,boolean d,String e,String f,String g,String h,Action[] i){}}
class Key{Key(int a,int b,String c,String d){}}
class FormattedText{
 String text;
 static FormattedText fromByteCursor(String[] a,int[] b,int c){FormattedText f=new FormattedText();f.text=String.join("",a);return f;}
}
class CandidateAction{CandidateAction(int i,String a,boolean b,String c,boolean d,boolean e){}}
class CandidateWord{String text;CandidateWord(String l,String t,String c,boolean b){text=t;}}
