package org.fcitx.fcitx5.android.core;
import static org.fcitx.fcitx5.android.core.Fcitx.*;
import android.os.*;
import android.view.*;
class Check extends FlyingIME {
 @Override public boolean isInputViewShown(){return true;}
 int hit=-1;
 @Override void pick(int n,boolean fly){hit=n;}
 void test(){
  android.view.inputmethod.EditorInfo field=new android.view.inputmethod.EditorInfo();
  field.packageName="com.android.chrome";
  field.inputType=0x280011;field.imeOptions=0x12000002;
  if(directInput(field))throw new AssertionError("Chrome omnibox");
  field.imeOptions|=android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;
  if(!directInput(field))throw new AssertionError("private editor");
  field.imeOptions=0;
  for(int type:new int[]{0x81,0x91,0xe1,0x21,0xd1,2,3,4}){
   field.inputType=type;
   if(!directInput(field))throw new AssertionError("direct input "+type);
  }
  field.packageName="other";field.inputType=0x11;
  if(!directInput(field))throw new AssertionError("other URI");
  field.inputType=1;
  if(directInput(field))throw new AssertionError("plain text");
  android.util.Log.i("P26Check","Chrome omnibox and direct input PASS");
  int device=-1;
  for(int id:InputDevice.getDeviceIds())if("touch_kbd".equals(InputDevice.getDevice(id).getName()))device=id;
  if(device<0)throw new AssertionError("touch_kbd");
  int count=0;
  for(int length:new int[]{12,15}){
   items=new CandidateWord[length];total=length;active=true;
   for(int i=0;i<length;i++)items[i]=new CandidateWord("","T"+i,"",false);
   for(String text:new String[]{"test",""}){
    spelling=text;resetChoice();render();
    long base=SystemClock.uptimeMillis()+1000;
    lastTurn=lastPulse=0;pulses=0;
    for(int dir:new int[]{21,22}){
     for(int j=0;j<4;j++){
      long when=base+j*35;
      onKeyDown(dir,new KeyEvent(when,when,0,dir,0,0,device,dir==22?106:105,0,InputDevice.SOURCE_KEYBOARD));
     }
     if(first!=(dir==21?5:0))throw new AssertionError("paging "+dir+" first="+first);
     base+=500;
    }
    for(int page=0;page<3;page++){
     for(int scan:new int[]{59,60,61,62,63,103}){
      hit=-1;long t=SystemClock.uptimeMillis();
      onKeyDown(19,new KeyEvent(t,t,0,19,0,0,device,scan,0,InputDevice.SOURCE_KEYBOARD));
      int target=scan==103?-1:Math.min(length-1,5*page+scan-59);
      if(hit!=(target<length?target:-1))throw new AssertionError("wrong zone "+scan+" "+hit);
      count++;
     }
     turn(1);
    }
   }
  }
  String ten="一二三四五六七八九十";
  items=new CandidateWord[5];total=5;
  String[] data={ten,"甲","乙",ten,ten};
  for(int i=0;i<5;i++)items[i]=new CandidateWord("",data[i],"",false);
  resetChoice();render();
  if(!java.util.Arrays.equals(zoneMap,new int[]{0,0,0,1,2}))throw new AssertionError(java.util.Arrays.toString(zoneMap));
  for(int i=0;i<5;i++){
   hit=-1;long t=SystemClock.uptimeMillis();
   onKeyDown(19,new KeyEvent(t,t,0,19,0,0,device,59+i,0,InputDevice.SOURCE_KEYBOARD));
   if(hit!=zoneMap[i])throw new AssertionError("wrong hit");
  }
  turn(1);if(first!=3||end!=4)throw new AssertionError("oversize");
  turn(1);if(first!=4||end!=5)throw new AssertionError("last");
  turn(-1);turn(-1);if(first!=0||end!=3)throw new AssertionError("reverse");
  lastType=lastPulse=lastTurn=pulses=0;
  long stamp=SystemClock.uptimeMillis()+5000;
  for(int k=0;k<2;k++){
   for(int i=0;i<3;i++){
    long t=stamp+35*i;
    onKeyDown(20,new KeyEvent(t,t,0,20,0,0,device,108,0,InputDevice.SOURCE_KEYBOARD));
   }
   if(english!=(k==0))throw new AssertionError("language");
   stamp+=500;
  }
  android.util.Log.i("P26Check","3+1+1 and overflow, previous pages, language toggle PASS");
  android.util.Log.i("P26Check","Left-next/right-previous paging PASS; simulated zone events PASS "+count);
  clear();panel(4);
  for(int mode=0;mode<2;mode++){
   english=mode==1;
   for(int dir:new int[]{22,22,22,21,22}){
    int goal=4+Math.floorMod(page-4+(dir==21?1:-1),EMOJI.length);
    for(int j=0;j<4;j++){
     long t=stamp+32*j;
     onKeyDown(dir,new KeyEvent(t,t,0,dir,0,0,device,dir==22?106:105,0,InputDevice.SOURCE_KEYBOARD));
     if(page!=goal)throw new AssertionError("emoji burst "+j+" "+page);
    }
    stamp+=400;
   }
  }
  android.util.Log.i("P26Check","Emoji single pulse, debounce, wrapping and both languages PASS");
  Runner.runner.finish(0,new Bundle());
 }
 static void begin(android.content.Context context){
  Check t=new Check();
  try{
   var field=android.content.ContextWrapper.class.getDeclaredField("mBase");field.setAccessible(true);field.set(t,new ContextThemeWrapper(context,android.R.style.Theme_Material));
   t.onCreateInputView();
   int pad=-1;
   for(int id:InputDevice.getDeviceIds())if("touch_kbd".equals(InputDevice.getDevice(id).getName()))pad=id;
   if(pad<0)throw new AssertionError("No P26 pad");
   t.textEditor=true;
   android.widget.EditText box=new android.widget.EditText(t.getBaseContext());
   box.setLayoutParams(new ViewGroup.LayoutParams(1000,200));box.setSingleLine(true);box.setText("测试abcdef");box.setSelection(8);
   box.measure(1000|View.MeasureSpec.EXACTLY,200|View.MeasureSpec.EXACTLY);box.layout(0,0,1000,200);
   long now=SystemClock.uptimeMillis();
   KeyEvent up=new KeyEvent(now,now,0,19,0,0,pad,103);
   boolean took=t.onKeyDown(19,up);
   if(!took)box.onKeyDown(19,up);
   android.util.Log.i("P26Check","touch_kbd up: consumed="+took+" cursor 8 -> "+box.getSelectionStart());
   if(!took||box.getSelectionStart()!=8)throw new AssertionError("cursor jumped");
   for(int scan:new int[]{59,60,61,62,63,103}){
    for(int mode=0;mode<3;mode++){
     t.english=mode==1;t.plain=mode==2;
     KeyEvent event=new KeyEvent(now,now,0,19,0,0,pad,scan);
     if(!t.onKeyDown(19,event)||!t.onKeyUp(19,KeyEvent.changeAction(event,1)))throw new AssertionError("UP leak");
    }
   }
   t.plain=t.english=false;
   if(t.onKeyDown(19,new KeyEvent(now,now,0,19,0,0,-1,103)))throw new AssertionError("external UP");
   if(t.onKeyDown(21,new KeyEvent(now,now,0,21,0,0,pad,105)))throw new AssertionError("left blocked");
   t.test();
  }catch(Exception e){throw new RuntimeException(e);}
 }
}
