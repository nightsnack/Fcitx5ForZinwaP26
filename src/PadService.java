// SPDX-License-Identifier: LGPL-2.1-or-later
package org.fcitx.fcitx5.android.core;
import android.os.*;
import android.content.Context;
import java.util.concurrent.atomic.AtomicInteger;

// Shizuku user service. No command execution, text, editor or arbitrary device paths.
public final class PadService extends Binder {
 private static native int acquire(int test);
 private static native int next();
 private static native int finish();
 private final int owner;
 private final AtomicInteger gen=new AtomicInteger();
 private final Object gate=new Object();
 public PadService(Context c){owner=c.getApplicationInfo().uid;}
 protected boolean onTransact(int code,Parcel in,Parcel out,int flags)throws RemoteException{
  if(code==16777115){gen.incrementAndGet();System.exit(0);return true;}
  if(getCallingUid()!=owner)return false;
  if(code==2){gen.incrementAndGet();return true;}
  if(code!=1)return super.onTransact(code,in,out,flags);
  IBinder listener=in.readStrongBinder();
  if(listener==null)return false;
  int id=gen.incrementAndGet();boolean test=in.readInt()==1;
  new Thread(()->{synchronized(gate){monitor(id,test,listener);}},"P26-pad").start();
  return true;
 }
 private void signal(IBinder target,int what)throws RemoteException{
  Parcel p=Parcel.obtain();
  try{p.writeInt(what);target.transact(1,p,null,IBinder.FLAG_ONEWAY);}finally{p.recycle();}
 }
 private void monitor(int id,boolean test,IBinder cb){
  boolean loaded=false;
  try{
   if(id!=gen.get()||!cb.isBinderAlive())return;
   System.loadLibrary("p26touch");loaded=true;
   int status=acquire(test?1:0);
   if(status!=1){signal(cb,status);return;}
   signal(cb,10);
   long end=SystemClock.elapsedRealtime()+45000;
   while(gen.get()==id&&cb.isBinderAlive()&&(!test||SystemClock.elapsedRealtime()<end)){
    int v=next();
    if(v==0)continue;
    if(gen.get()!=id)break;
    signal(cb,v);if(v<0)return;
   }
   if(id==gen.get())signal(cb,11);
  }catch(RemoteException ignored){}catch(LinkageError e){
   try{signal(cb,-7);}catch(RemoteException ignored){}
  }finally{if(loaded)finish();}
 }
}
