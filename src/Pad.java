// SPDX-License-Identifier: LGPL-2.1-or-later
package org.fcitx.fcitx5.android.core;
import android.content.*;
import android.os.*;
import android.view.InputDevice;
import java.util.function.IntConsumer;
import rikka.shizuku.Shizuku;
final class Pad {
 static boolean granted(){
  try{return Shizuku.pingBinder()&&Shizuku.getVersion()>=13&&Shizuku.checkSelfPermission()==0;}
  catch(RuntimeException e){return false;}
 }
 static boolean hardware(){
  for(int id:InputDevice.getDeviceIds()){
   InputDevice d=InputDevice.getDevice(id);if(d!=null&&"touch_kbd".equals(d.getName()))return true;
  }
  return false;
 }
 static final Handler main=new Handler(Looper.getMainLooper());
 final Shizuku.UserServiceArgs args;
 Link link;
 Pad(Context c){args=new Shizuku.UserServiceArgs(new ComponentName(c,PadService.class)).daemon(false).processNameSuffix("flypad").version(15);}
 final class Link implements ServiceConnection{
  IBinder remote;
  final boolean test;
  final IntConsumer result;
  final Runnable expiry=()->receive(-8);
  Link(boolean t,IntConsumer cb){test=t;result=cb;}
  final Binder listener=new Binder(){
   protected boolean onTransact(int c,Parcel p,Parcel r,int f){
    if(c!=1)return false;
    int v=p.readInt();main.post(()->receive(v));return true;
   }
  };
  void receive(int v){
   if(link!=this)return;
   main.removeCallbacks(expiry);
   if(v<0||v==11)stop();
   result.accept(v);
  }
  public void onServiceConnected(ComponentName name,IBinder b){
   if(link!=this)return;
   remote=b;Parcel p=Parcel.obtain();
   try{p.writeStrongBinder(listener);p.writeInt(test?1:0);b.transact(1,p,null,IBinder.FLAG_ONEWAY);}
   catch(Exception e){receive(-8);}finally{p.recycle();}
  }
  public void onServiceDisconnected(ComponentName name){receive(-8);}
 }
 void start(boolean test,IntConsumer cb){
  if(link!=null)return;
  if(!granted()||!hardware()){cb.accept(-1);return;}
  Link l=link=new Link(test,cb);main.postDelayed(l.expiry,5000);
  try{Shizuku.bindUserService(args,l);}catch(RuntimeException e){l.receive(-8);}
 }
 void stop(){
  Link l=link;if(l==null)return;link=null;main.removeCallbacks(l.expiry);
  if(l.remote!=null){
   Parcel p=Parcel.obtain();
   try{l.remote.transact(2,p,null,IBinder.FLAG_ONEWAY);}catch(Exception ignored){}finally{p.recycle();}
  }
  try{Shizuku.unbindUserService(args,l,true);}catch(RuntimeException ignored){}
 }
}
