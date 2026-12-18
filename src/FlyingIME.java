// SPDX-License-Identifier: LGPL-2.1-or-later
package org.fcitx.fcitx5.android.core;
import android.inputmethodservice.InputMethodService;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import static org.fcitx.fcitx5.android.core.Fcitx.*;
public class FlyingIME extends InputMethodService {
 Pad bridge;
 boolean optionalPad,skipPad,disableFly,reverse;
 java.util.Map<String,java.util.List<String>> custom=java.util.Collections.emptyMap();
 int added;String loadedPhrases="";
 boolean padWindow,padEditor;
 boolean padWanted(){
  return optionalPad&&!skipPad&&!plain&&!english&&!disableFly&&padWindow&&padEditor;
 }
 void syncBridge(){
  if(bridge==null)return;
  if(!padWanted()){bridge.stop();return;}
  if(bridge.link!=null)return;
  bridge.start(false,v->{
   if(v<0||v==11){skipPad=true;return;}
   if(!padWanted()||!isInputViewShown()||getCurrentInputConnection()==null)return;
   long now=SystemClock.uptimeMillis();
   if(v>=1&&v<=5&&page==0&&items.length>0&&now-lastType>=180){
    pickZone(v-1);
   }else if((v==6||v==7)&&now-lastType>130){
    int dir=(v==6?1:-1)*(reverse?-1:1);
    if(page>=4)turnEmoji(dir);
    else if(page==0&&items.length>0)turn(dir);
    else if(page==0&&spelling.isEmpty()&&!active)
     sendDownUpKeyEvents(v==6?KeyEvent.KEYCODE_DPAD_LEFT:KeyEvent.KEYCODE_DPAD_RIGHT);
   }
  });
 }
 @Override public void onWindowShown(){super.onWindowShown();padWindow=true;skipPad=false;syncBridge();}
 @Override public void onStartInputView(EditorInfo info,boolean restarting){
  super.onStartInputView(info,restarting);padWindow=true;syncBridge();
 }
 @Override public void onFinishInputView(boolean finishing){
  padWindow=false;bridge.stop();super.onFinishInputView(finishing);
 }
 final Handler main=new Handler(Looper.getMainLooper());
 LinearLayout base,words,pad;

 TextView lang,num,sym,pre,emoji;
 FrameLayout frame;
 int page,workerSession,total; volatile int session; boolean initialized;
 boolean english,plain,numeric,active;
 String spelling="",clientPreedit="",panelPreedit="";
 CandidateWord[] items={};
 LinearLayout bar;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 final int accent=0xff00b5f1, ink=0xffffffff, bg=0xff000000;
 public void onCreate(){super.onCreate();bridge=new Pad(this);ui=this;start(getApplicationContext());}
 public void onDestroy(){if(bridge!=null)bridge.stop();cancelEarlyDelete();forget();if(ui==this)ui=null;super.onDestroy();}
 public boolean onEvaluateInputViewShown(){return true;}
 public boolean onEvaluateFullscreenMode(){return false;}
 public boolean onShowInputRequested(int flags,boolean config){return true;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(17);return l;}
 TextView label(String s,int size){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(ink);v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,Math.min(android.util.TypedValue.applyDimension(2,size,getResources().getDisplayMetrics()),dp(size+2)));
  v.setGravity(17);v.setMaxLines(1);v.setEllipsize(android.text.TextUtils.TruncateAt.END);v.setIncludeFontPadding(false);return v;
 }
 void tint(TextView t,boolean on){
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  states.addState(new int[]{android.R.attr.state_pressed},new android.graphics.drawable.ColorDrawable(0xff0078a8));
  states.addState(new int[0],new android.graphics.drawable.ColorDrawable(on?0xff006da0:0xff242424));
  t.setBackground(states);t.setTextColor(ink);
 }
 TextView btn(LinearLayout row,String s,int width,Runnable click){
  TextView t=label(s,18);tint(t,false);
  t.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));
  t.setAutoSizeTextTypeUniformWithConfiguration(10,row==bar?17:20,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
  t.setOnClickListener(v->click.run());
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(width),dp(row==bar||row==quick?35:40),width==0?1:0);p.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(t,p);return t;
 }
 int selected,first,end;
 static final int PAGE_SIZE=5;
 long lastType,lastTurn,ignoreUntil;
 boolean loading;
 void resetChoice(){previous.clear();selected=first=0;loading=false;}
 boolean predicting(){return spelling.isEmpty()&&items.length>0;}
 int navCell(){return Math.max(30,Math.min(56,(getResources().getConfiguration().screenWidthDp-8)/10));}
 LinearLayout quick;
 static final String[] QUICK_NUMBERS={"","0123","4567","89"};
 int quickIndex;
 String quickKeys="";
 // Scale just the drawable. Keep the system button's hit area and ripple intact.
 final View.OnLayoutChangeListener navSize=(v,l,t,r,b,ol,ot,or,ob)->sizeIcon((ImageView)v);
 void sizeIcon(ImageView v){
  android.graphics.drawable.Drawable icon=v.getDrawable();
  if(icon==null||v.getWidth()==0||v.getHeight()==0)return;
  int w=icon.getIntrinsicWidth(),h=icon.getIntrinsicHeight();
  if(w<=0||h<=0)return;
  float k=.78f;
  // The system frame is mirrored; place each key in its matching toolbar cell.
  View nav=v;
  while(nav.getParent() instanceof View&&!nav.getClass().getName().endsWith(".NavigationBarFrame"))nav=(View)nav.getParent();
  if(nav.getScaleX()==-1f&&nav.getWidth()==dp(2*navCell()+4)&&v.getId()!=View.NO_ID){
   String key=v.getResources().getResourceEntryName(v.getId());
   if(key.equals("input_method_nav_back")||key.equals("input_method_nav_ime_switcher")){
    float x=v.getWidth()*.5f;
    for(View q=v;q!=nav&&q.getParent() instanceof View;q=(View)q.getParent())x+=q.getLeft();
    float center=dp(4)+(key.endsWith("_back")?.5f:1.5f)*dp(navCell());
    v.setTranslationX(center-x);
   }
  }
  android.graphics.Matrix m=new android.graphics.Matrix();
  m.setScale(k,k);
  m.postTranslate((v.getWidth()-v.getPaddingLeft()-v.getPaddingRight()-w*k)/2f,
   (v.getHeight()-v.getPaddingTop()-v.getPaddingBottom()-h*k)/2f);
  if(v.getScaleType()!=ImageView.ScaleType.MATRIX)v.setScaleType(ImageView.ScaleType.MATRIX);
  if(!m.equals(v.getImageMatrix()))v.setImageMatrix(m);
 }
 void fitNavKeys(View v){
  if(v.getClass().getName().equals("android.inputmethodservice.navigationbar.KeyButtonView")){
   ViewGroup.LayoutParams p=v.getLayoutParams();
   if(p.width!=dp(navCell())){p.width=dp(navCell());v.setLayoutParams(p);}
   if(v instanceof ImageView){
    v.removeOnLayoutChangeListener(navSize);v.addOnLayoutChangeListener(navSize);
    sizeIcon((ImageView)v);
   }
  }
  if(v instanceof ViewGroup){
   ViewGroup g=(ViewGroup)v;
   for(int i=0;i<g.getChildCount();i++)fitNavKeys(g.getChildAt(i));
  }
 }
 void mirrorNav(View v){
  if(v.getClass().getName().equals("android.inputmethodservice.navigationbar.NavigationBarFrame")){
   if(v.getScaleX()!=-1f)v.setScaleX(-1f);
   fitNavKeys(v);
   if(v.getLayoutParams() instanceof FrameLayout.LayoutParams){
    FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)v.getLayoutParams();
    if(p.width!=dp(2*navCell()+4)||p.gravity!=(Gravity.BOTTOM|Gravity.RIGHT)){
     p.width=dp(2*navCell()+4);p.gravity=Gravity.BOTTOM|Gravity.RIGHT;v.setLayoutParams(p);v.post(()->fitNavKeys(v));
    }
   }
   return;
  }
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)mirrorNav(g.getChildAt(i));}
 }
 public View onCreateInputView(){
  frame=new FrameLayout(this);frame.setBackgroundColor(bg);
  base=row();base.setOrientation(1);frame.addView(base,-1,-2);
  base.setPadding(dp(4),dp(2),dp(4),dp(3));
  pre=label("",14);pre.setGravity(19);pre.setTextColor(accent);pre.setPadding(dp(8),0,0,0);base.addView(pre,-1,dp(22));
  words=row();base.addView(words,-1,dp(45));
  words.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
   if(r-l>0&&b-t>0){
    v.setSystemGestureExclusionRects(java.util.Collections.singletonList(new android.graphics.Rect(0,0,r-l,b-t)));
    if(r-l!=or-ol)v.post(this::render);
   }
  });
  pad=row();pad.setOrientation(1);base.addView(pad,-1,-2);
  bar=new ActionBar();base.addView(bar,-1,dp(39));bar.setPadding(0,0,dp(2*navCell()),0);
  quick=row();bar.addView(quick,new LinearLayout.LayoutParams(0,dp(37),1));
  quickKeys="";
  quick.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
   if(r>l)v.setSystemGestureExclusionRects(java.util.Collections.singletonList(new android.graphics.Rect(0,0,r-l,b-t)));
  });
  int key=navCell()-2;
  lang=btn(bar,"中",key,this::toggleLanguage);
  lang.setOnLongClickListener(v->{getSystemService(InputMethodManager.class).showInputMethodPicker();return true;});
  num=btn(bar,"123",key,()->panel(page==1?0:1));
  sym=btn(bar,"符",key,()->panel(page==2?0:2));
  emoji=btn(bar,"☺",key,()->panel(page>=4?0:4));
  emoji.setContentDescription("表情");
  frame.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.post(()->mirrorNav(v.getRootView())));
  panel(page);return frame;
 }
 static final String[][] EMOJI={
  {"😀 😂 🤣 😅 😊 😍 😘 😎 🥹 🤔","😄 🙃 😭 😱 😤 😴 🫠 😏 😬 🙄","换 👋 👍 🙏 🤝 ❤️ 🎉 🔥 ⌫ 收"},
  {"🥰 🥳 😆 😜 😋 😁 🤭 🥲 🤗 🫡","🤓 😇 😳 🤯 😵 😷 🤢 🥺 😢 😡","换 👌 💪 👏 🫶 🤞 🤦 ✌️ ⌫ 收"},
  {"🌹 🍀 ☀️ 🌙 ⭐️ 🌈 🐧 🐱 🐶 🐼","☕️ 🍻 🍉 🍜 🎂 🎁 🚗 ✈️ 📷 🎵","换 💯 ✅ ❌ 💡 🚀 💰 🏁 ⌫ 收"}
 };
 void toggleLanguage(){if(!plain){finishRaw();english=!english;panel(0);}}
 void turnEmoji(int dir){
  if(page<4)return;
  pad.animate().cancel();
  panel(4+Math.floorMod(page-4+dir,EMOJI.length));
  if(pad.isAttachedToWindow()){
   pad.setTranslationX(dir*pad.getWidth()*.42f);pad.setAlpha(.45f);
   pad.animate().translationX(0).alpha(1).setDuration(145).setInterpolator(new android.view.animation.DecelerateInterpolator());
  }
 }
 void emojiPanel(int p){
  for(String line:EMOJI[p-4]){
   LinearLayout r=row();pad.addView(r,-1,dp(44));
   for(String key:line.split(" "))btn(r,key,0,()->{
    if(key.equals("换"))turnEmoji(1);
    else if(key.equals("收"))panel(0);
    else if(key.equals("⌫"))erase();
    else{finishRaw();commit(key);}
   });
  }
 }
 void fillQuick(){
  String keys=quickIndex>0?QUICK_NUMBERS[quickIndex]:(plain||english?",.?!":"，。？！");
  if(quick==null||keys.equals(quickKeys))return;
  quickKeys=keys;quick.removeAllViews();
  for(char ch:keys.toCharArray()){
   String value=String.valueOf(ch);
   TextView t=btn(quick,value,0,()->{finishRaw();commit(value);});
   if(ch=='，'||ch=='。')t.setPadding(dp(7),0,0,dp(4));
  }
 }
 void quickPage(boolean right){
  int next=Math.floorMod(quickIndex+(right?1:-1),QUICK_NUMBERS.length);
  quickIndex=next;quick.animate().cancel();fillQuick();
  quick.setTranslationX(dp(right?-24:24));quick.setAlpha(.45f);
  quick.animate().translationX(0).alpha(1).setDuration(135);
 }
 class ActionBar extends LinearLayout {
  boolean fromQuick;
  float x,y;boolean moved,cancelled;
  ActionBar(){super(FlyingIME.this);setGravity(17);}
  @Override public boolean dispatchTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();fromQuick=x<quick.getRight();moved=false;cancelled=false;}
   float dx=e.getX()-x,dy=Math.abs(e.getY()-y);
   if(a==MotionEvent.ACTION_CANCEL||dy>dp(22)||e.getPointerCount()!=1)cancelled=true;
   if(!moved&&(Math.abs(dx)>dp(10)||cancelled)){
    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();moved=true;
   }
   if(moved){
    if(a==MotionEvent.ACTION_UP&&!cancelled&&e.getEventTime()-e.getDownTime()<1600){
     if(fromQuick){
      if(Math.abs(dx)>=dp(30)&&Math.abs(dx)>2*dy)quickPage(dx>0);
     }else if(Math.abs(dx)>=getWidth()*.70f)editGesture(dx<0);
    }
    return true;
   }
   return super.dispatchTouchEvent(e)||fromQuick;
  }
 }
 String savedText,savedSpelling;
 int savedStart,savedEnd;
 final Runnable discard=()->{savedText=null;savedSpelling=null;};
 void forget(){main.removeCallbacks(discard);discard.run();}
 void notice(String s){
  if(pre==null||!spelling.isEmpty())return;
  pre.setText(s);pre.setVisibility(View.VISIBLE);
  pre.postDelayed(()->{if(pre!=null&&pre.getText().toString().equals(s))render();},1500);
 }
 ExtractedText snapshot(InputConnection c){
  ExtractedTextRequest r=new ExtractedTextRequest();r.hintMaxChars=32769;
  ExtractedText t=c.getExtractedText(r,0);
  if(t==null||t.text==null||t.startOffset!=0||t.partialStartOffset>=0||t.text.length()>32768||
   t.selectionStart<0||t.selectionEnd<0||Math.max(t.selectionStart,t.selectionEnd)>t.text.length())return null;
  CharSequence before=c.getTextBeforeCursor(32769,0),after=c.getTextAfterCursor(32769,0);
  if(before==null||after==null||before.length()!=Math.min(t.selectionStart,t.selectionEnd)||
     after.length()+Math.max(t.selectionStart,t.selectionEnd)!=t.text.length())return null;
  return t;
 }
 void editGesture(boolean delete){
  InputConnection c=getCurrentInputConnection();
  if(plain||c==null||!isInputViewShown())return;
  if(!delete&&savedText==null){
   if(!spelling.isEmpty()){erase();return;}
   if(predicting())reset();
   if(!c.performContextMenuAction(android.R.id.undo))notice("当前应用不支持撤销");
   return;
  }
  ExtractedText t=snapshot(c);
  if(t==null){notice("无法确认完整内容，未更改");return;}
  if(delete){
   if(t.text.length()==0&&spelling.isEmpty())return;
   String raw=spelling.replace(" ","");
   c.beginBatchEdit();
   try{
    if(t.text.length()!=0&&(!c.setSelection(0,t.text.length())||!c.commitText("",1))){
     c.setSelection(t.selectionStart,t.selectionEnd);return;
    }
    reset();forget();savedText=t.text.toString();savedSpelling=raw;
    savedStart=t.selectionStart;savedEnd=t.selectionEnd;
    main.postDelayed(discard,60000);
   }finally{c.endBatchEdit();}
   notice("已清空 · 右滑撤销");
  }else{
   if(t.text.length()!=0||!spelling.isEmpty()){forget();return;}
   String raw=savedSpelling;
   c.beginBatchEdit();
   try{
    if(!savedText.isEmpty()&&!c.commitText(savedText,1))return;
    c.setSelection(savedStart,savedEnd);forget();
   }finally{c.endBatchEdit();}
   if(raw.isEmpty())render();else if(raw.matches("[a-z']+"))for(int i=0;i<raw.length();i++)send(raw.charAt(i));
   else if(!raw.isEmpty())commit(raw);
  }
 }
 boolean editScan(int k,KeyEvent e){
  int scan=e.getScanCode();
  if(!((scan==64&&k==21)||(scan==65&&k==22)))return false;
  InputDevice d=e.getDevice();if(d==null||!"touch_kbd".equals(d.getName()))return false;
  if(e.getRepeatCount()==0&&e.getEventTime()-lastType>=180)editGesture(scan==64);
  return true;
 }
 void panel(int p){
  page=p;if(base==null)return;
  pad.animate().cancel();pad.setAlpha(1);pad.setTranslationX(0);
  
  pad.removeAllViews();tint(num,p==1);tint(sym,p==2||p==3);tint(emoji,p>=4);
  if(p>=4){emojiPanel(p);render();return;}
  String[] lines=p==1?new String[]{"1234567890","@#%+-*/=.:","()_+空⌫收"}:
   p==2?new String[]{"，。？！、：；…～·","「」【】《》（）“”","换@#￥%&空⌫收"}:
   new String[]{",.?!:;@#&%","[]{}()<>_~","换$^|/\\'\"⌫收"};
  if(p!=0)for(String line:lines){
   LinearLayout r=row();pad.addView(r,-1,dp(44));
   for(char c:line.toCharArray())btn(r,""+c,0,()->{
    if(c=='收'){panel(0);return;}if(c=='换'){panel(page==2?3:2);return;}
    if(c=='⌫'){erase();return;}finishRaw();commit(c=='空'?" ":""+c);
   });
  }
  render();
 }
 final int[] zoneMap=new int[5];
 final java.util.ArrayDeque<Integer> previous=new java.util.ArrayDeque<>();
 int pageWidth;
 int available(){return words.getWidth()>0?words.getWidth():getResources().getDisplayMetrics().widthPixels-dp(8);}
 TextView candidateLabel(String text){
  TextView v=label(text,21);v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,21);return v;
 }
 int slots(TextView tv,int width){
  float measured=android.text.Layout.getDesiredWidth(tv.getText(),tv.getPaint())+dp(14);
  return Math.min(5,Math.max(1,(int)Math.ceil(5*measured/width)));
 }
 void render(){
  if(base==null)return;
  syncBridge();fillQuick();
  lang.setText(plain||english?"EN":"中");
  pre.setText(spelling);pre.setVisibility(spelling.isEmpty()?View.GONE:View.VISIBLE);
  words.removeAllViews();java.util.Arrays.fill(zoneMap,-1);
  words.setVisibility(items.length==0?View.GONE:View.VISIBLE);
  if(items.length==0){first=selected=end=0;return;}
  int width=available();
  if(pageWidth!=width){pageWidth=width;previous.clear();first=selected=0;}
  end=first;
  int used=0;
  int height=dp(42);
  while(end<items.length&&used<5){
   final int n=end;
   TextView v=candidateLabel(items[n].text);
   int units=slots(v,width);
   if(used+units>5)break;
   end++;
   v.setPadding(dp(4),0,dp(4),0);
   v.setEllipsize(null);
   if(units==5){
    v.setMaxLines(Integer.MAX_VALUE);
    v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,18);
    v.measure(View.MeasureSpec.makeMeasureSpec(width-dp(4),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
    height=Math.max(height,v.getMeasuredHeight()+dp(6));
   }
   int start=used;
   used+=units;
   if(end==items.length||used<5&&slots(candidateLabel(items[end].text),width)>5-used)used=5;
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,used-start);
   words.addView(v,lp);
   for(int j=start;j<used;j++)zoneMap[j]=n;
   v.setOnClickListener(x->pick(n,false));
   v.setOnTouchListener(new View.OnTouchListener(){
    float x,y;boolean cancel,moved;
    public boolean onTouch(View a,MotionEvent m){
     int action=m.getActionMasked();
     if(action==MotionEvent.ACTION_DOWN){x=m.getRawX();y=m.getRawY();cancel=moved=false;return true;}
     float dy=Math.abs(y-m.getRawY()),dx=m.getRawX()-x;
     if(m.getPointerCount()!=1||dy>dp(22)||action==MotionEvent.ACTION_CANCEL)cancel=true;
     if(dy>dp(8)||Math.abs(dx)>dp(8))moved=true;
     if(action==MotionEvent.ACTION_UP&&!cancel&&a.getParent()==words){
      if(Math.abs(dx)>dp(42)&&Math.abs(dx)>2*dy)turn(dx<0?1:-1);
      else if(!moved)a.performClick();
     }
     return true;
    }
   });
  }
  if(used<5)words.addView(new View(this),new LinearLayout.LayoutParams(0,-1,5-used));
  if(words.getLayoutParams().height!=height){words.getLayoutParams().height=height;words.requestLayout();}
  highlight();
  if(end+6>=items.length)more();
 }
 void highlight(){
  if(words==null)return;
  for(int i=0;i<end-first;i++){
   TextView v=(TextView)words.getChildAt(i);
   if(first+i==selected){tint(v,true);}
   else{v.setBackground(null);v.setTextColor(ink);}
  }
 }
 void more(){
  if(loading||items.length==0||(total>=0&&items.length>=total))return;
  CandidateWord[] prev=items;int offset=prev.length-added;loading=true;
  post(()->{
   CandidateWord[] extra=getFcitxCandidates(offset,24);
   main.post(()->{
    if(prev!=items)return;
    loading=false;
    if(extra==null||extra.length==0){total=prev.length;return;}
    items=java.util.Arrays.copyOf(prev,prev.length+extra.length);
    System.arraycopy(extra,0,items,prev.length,extra.length);
    if(extra.length<24)total=items.length;
    render();
   });
  });
 }
 void turn(int dir){
  if(items.length==0||dir==0)return;
  int target;
  if(dir<0){
   if(previous.isEmpty())return;
   target=previous.pop();
  }else{
   if(end>=items.length){more();return;}
   previous.push(first);target=end;
  }
  words.animate().cancel();
  words.setTranslationX(0);
  int w=words.getWidth(),h=words.getHeight();
  if(w>0&&h>0&&h<dp(150)&&words.isAttachedToWindow()){
   android.graphics.Bitmap shot=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
   words.draw(new android.graphics.Canvas(shot));
   ImageView old=new ImageView(this);old.setImageBitmap(shot);
   frame.addView(old,w,h);
   old.setX(words.getLeft());old.setY(words.getTop()+base.getPaddingTop());
   old.animate().translationXBy(-dir*w).alpha(0.25f).setDuration(155).setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->{
    if(old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
   });
  }
  selected=first=target;render();
  if(w>0&&words.isAttachedToWindow()){
   words.setTranslationX(dir*w);
   words.animate().translationX(0).setDuration(155).setInterpolator(new android.view.animation.DecelerateInterpolator());
  }
 }
 int lastDirection,pulses;
 long lastPulse;
 void direction(int k,KeyEvent e){
  if(e.getRepeatCount()!=0)return;
  long now=e.getEventTime();
  if(k!=lastDirection||now-lastPulse>125||now<lastPulse)pulses=0;
  lastDirection=k;lastPulse=now;
  boolean horizontal=k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT;
  // One detent to page. Still require two for a language change.
  if(++pulses!=(horizontal?1:2)||now-lastType<130||now-lastTurn<150)return;
  lastTurn=now;
  if(horizontal){
   int dir=(k==KeyEvent.KEYCODE_DPAD_LEFT?1:-1)*(reverse?-1:1);
   if(page>=4)turnEmoji(dir);else turn(dir);
  }else if(k==KeyEvent.KEYCODE_DPAD_DOWN){
   ignoreUntil=now+300;toggleLanguage();
  }
  // A plain UP carries no position. Never guess which candidate was intended.
 }
 boolean zoneKey(int k,KeyEvent e){
  int scan=e.getScanCode();
  if(disableFly||k!=KeyEvent.KEYCODE_DPAD_UP||scan<59||scan>63||items.length==0)return false;
  InputDevice device=e.getDevice();
  if(device==null||!"touch_kbd".equals(device.getName()))return false;
  int index=zoneMap[scan-59];
  if(e.getRepeatCount()==0&&items.length>0&&index>=first&&index<end&&page==0&&e.getEventTime()-lastType>=180){
   pick(index,true);
  }
  return true;
 }
 void pickZone(int zone){
  if(zone<0||zone>=5||page!=0||!isInputViewShown())return;
  int i=zoneMap[zone];if(i>=first&&i<end&&i<items.length)pick(i,true);
 }
 void pick(int index,boolean fly){
  if(index<0||index>=items.length)return;
  
  if(fly&&words!=null){
   View from=words.getChildAt(index-first);
   if(from!=null){
    TextView t=label(items[index].text,19);t.setTextColor(accent);
    frame.addView(t,from.getWidth(),from.getHeight());t.setX(words.getLeft()+from.getLeft());t.setY(words.getTop()+base.getPaddingTop());
    t.animate().translationY(-dp(12)).alpha(0).setDuration(180).withEndAction(()->{if(t.getParent()!=null)((ViewGroup)t.getParent()).removeView(t);});
   }
  }
  int nativeIndex=index<nativeOrder.length?nativeOrder[index]:index-added;
  if(nativeIndex<0){String value=items[index].text;reset();commit(value);return;}
  active=true;post(()->selectCandidate(nativeIndex));
 }
 int expectedCursor=-1,cursor=-1;
 void commit(String s){forget();
  InputConnection c=getCurrentInputConnection();
  if(c!=null){expectedCursor=cursor<0?-1:cursor+s.length();c.commitText(s,1);}
 }
 void clear(){resetChoice();items=new CandidateWord[0];spelling=clientPreedit=panelPreedit="";active=false;render();}
 void finishRaw(){if(active){if(!spelling.isEmpty())commit(spelling.replace(" ",""));reset();}}
 void reset(){int id=++session;post(()->{resetInputContext();workerSession=id;});clear();}
 int[] nativeOrder=new int[0];
 // Keep the native LM's top sentence. Favor words matching all syllables,
 // then native rank, and put emoji after actual Chinese text.
 void rank(CandidateWord[] list){
  added=0;int n=list.length;
  if(n==0){items=list;nativeOrder=new int[0];return;}
  String py=spelling.trim();
  int syllables=py.isEmpty()?0:py.split("[ ']+").length;
  Integer[] order=new Integer[n];int[] score=new int[n];
  for(int i=0;i<n;i++){
   order[i]=i;
   String s=list[i].text;
   int cp=s.isEmpty()?0:s.codePointAt(0);
   boolean emoji=cp>=0x1f000&&cp<=0x1faff||cp>=0x2600&&cp<=0x27ff;
   boolean han=Character.UnicodeScript.of(cp)==Character.UnicodeScript.HAN;
   score[i]=i*10;
   if(i==0)score[i]=-100;
   else if(emoji)score[i]+=120;
   else if(han&&syllables>1&&s.codePointCount(0,s.length())==syllables)score[i]-=16;
  }
  java.util.Arrays.sort(order,java.util.Comparator.comparingInt(i->score[i]));
  java.util.List<String> lead=custom.get(py.replace(" ","").replace("'",""));
  if(lead!=null&&!py.isEmpty())added=lead.size();
  if(total>=0)total+=added;
  nativeOrder=new int[n+added];items=new CandidateWord[n+added];
  for(int i=0;i<added;i++){nativeOrder[i]=-1;items[i]=new CandidateWord("",lead.get(i),"",false);}
  for(int i=0;i<n;i++){nativeOrder[i+added]=order[i];items[i+added]=list[order[i]];}
 }
 void event(int type,Object[] args){
  int id=workerSession;
  if(type==0){
   CandidateWord[] list=(CandidateWord[])args[1];
   main.post(()->{if(id==session){resetChoice();total=(int)args[0];rank(list);active=list.length>0||!spelling.isEmpty();render();}});
  }else if(type==1){
   String s=(String)args[0];main.post(()->{if(id==session){commit(s);clear();}});
  }else if(type==2||type==3){
   String s=((FormattedText)args[0]).text;
   // Fcitx sends the panel before refreshing candidates. Old candidates
   // must never veto an empty preedit, including on the last backspace.
   main.post(()->{
    if(id!=session)return;
    if(type==2)clientPreedit=s;else panelPreedit=s;
    spelling=panelPreedit.isEmpty()?clientPreedit:panelPreedit;
    active=!spelling.isEmpty()||items.length>0;
    render();
   });
  }else if(type==5&&(int)args[0]==0xff08&&!(boolean)args[3]){
   // During rapid deletion the engine may have finished composition before
   // the UI. Deliver each unhandled backspace once to the same editor.
   main.post(()->{if(id==session&&ui==this&&getCurrentInputConnection()!=null)
     sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);});
  }
 }
 public void onStartInput(EditorInfo e,boolean restarting){
  cancelEarlyDelete();
  super.onStartInput(e,restarting);
  if(!restarting)bridge.stop();padEditor=true;skipPad=false;
  android.content.SharedPreferences prefs=getSharedPreferences("local",0);
  optionalPad=prefs.getBoolean("shizuku",false);
  disableFly=prefs.getBoolean("basic",false);
  reverse=prefs.getBoolean("reverse",false);
  String phrases=Phrases.read(this);
  if(!loadedPhrases.equals(phrases)){custom=Phrases.parse(phrases);loadedPhrases=phrases;}
  forget();expectedCursor=-1;cursor=Math.min(e.initialSelStart,e.initialSelEnd);
  int cl=e.inputType&15,v=e.inputType&0xff0;
  numeric=cl==2||cl==3||cl==4;quickIndex=numeric?1:0;
  plain=cl!=1||v==128||v==144||v==224||v==16||v==32||v==208||(e.imeOptions&0x1000000)!=0;
  int id=++session;clear();panel(numeric?1:0);
  String pkg=e.packageName;int uid=getCurrentInputBinding()==null?0:getCurrentInputBinding().getUid();
  post(()->{resetInputContext();focusInputContext(false);workerSession=id;
    if(id!=session||plain)return;
    activateInputContext(uid,pkg);if(!initialized){setEnabledInputMethods(new String[]{"pinyin"});initialized=true;}setInputMethod("pinyin");setFcitxCandidatePagingMode(0);focusInputContext(true);
  });
 }

 public void onUpdateSelection(int os,int oe,int ns,int ne,int cs,int ce){
  super.onUpdateSelection(os,oe,ns,ne,cs,ce);cursor=Math.min(ns,ne);
  if(predicting()&&(ns!=os||ne!=oe)&&ns>=0){
   if(expectedCursor==ns&&ns==ne){expectedCursor=-1;return;}
   reset();
  }
 }
 public void onFinishInput(){padEditor=false;bridge.stop();cancelEarlyDelete();forget();++session;clear();post(()->{resetInputContext();focusInputContext(false);saveFcitxState();});super.onFinishInput();}
 void send(int sym){forget();pulses=0;lastType=SystemClock.uptimeMillis();active=true;post(()->sendKeySymToFcitx(sym,0,0,false,(int)SystemClock.uptimeMillis()));}
 void erase(){if(predicting())reset();if(active)send(0xff08);else sendDownUpKeyEvents(67);}
 // Bridge only the last 200 ms before Android takes over key repeat.
 final Object deleteToken=new Object();
 void cancelEarlyDelete(){main.removeCallbacksAndMessages(deleteToken);}
 void startEarlyDelete(KeyEvent e){
  cancelEarlyDelete();
  if(plain||!getCurrentInputStarted()||getCurrentInputConnection()==null||
     !e.hasNoModifiers()||e.getRepeatCount()!=0)return;
  int timeout=android.provider.Settings.Secure.getInt(getContentResolver(),"key_repeat_timeout",1000);
  int step=android.provider.Settings.Secure.getInt(getContentResolver(),"key_repeat_delay",50);
  if(timeout!=1000||step!=50)return;
  final InputConnection editor=getCurrentInputConnection();
  for(int ms=800;ms<timeout;ms+=step){
   final long at=e.getDownTime()+ms;
   main.postAtTime(()->{
    if(SystemClock.uptimeMillis()-at<step&&getCurrentInputStarted()&&getCurrentInputConnection()==editor)erase();
   },deleteToken,at);
  }
 }
 @Override public boolean onKeyUp(int k,KeyEvent e){
  if(k==KeyEvent.KEYCODE_DEL)cancelEarlyDelete();
  return super.onKeyUp(k,e);
 }
 @Override public void onWindowHidden(){padWindow=false;if(bridge!=null)bridge.stop();cancelEarlyDelete();super.onWindowHidden();}
 public boolean onKeyDown(int k,KeyEvent e){
  if(k==KeyEvent.KEYCODE_DEL)startEarlyDelete(e);else cancelEarlyDelete();
  if(savedText!=null&&(k>=29&&k<=54||k==62||k==66))forget();
  if(e.isCtrlPressed()||e.isAltPressed()||e.isMetaPressed())return super.onKeyDown(k,e);
  // A focused chat can have a live editor with no input view yet.
  // Let this same event continue through normal pinyin/English processing.
  if(!plain&&k>=KeyEvent.KEYCODE_A&&k<=KeyEvent.KEYCODE_Z&&e.getRepeatCount()==0&&
     getCurrentInputStarted()&&getCurrentInputConnection()!=null&&!isInputViewShown()){
   requestShowSelf(0);
  }
  if(page>=4&&(k==21||k==22)&&isInputViewShown()){
   direction(k,e);return true;
  }
  if(!plain&&!disableFly&&editScan(k,e))return true;
  if(!plain&&k==20&&isInputViewShown()){
   InputDevice d=e.getDevice();
   if((d!=null&&"touch_kbd".equals(d.getName()))||items.length>0){direction(k,e);return true;}
  }
  if(!plain&&!english){
   if(zoneKey(k,e))return true;
   if(k>=19&&k<=22){
    if(items.length>0||!spelling.isEmpty()){direction(k,e);return true;}
    if(e.getEventTime()<ignoreUntil)return true;
   }
   if(predicting()&&(k==67||k==66||k==62)){reset();return super.onKeyDown(k,e);}
   if(k>=29&&k<=54&&!e.isShiftPressed()){if(page>0)panel(0);send(k-29+97);return true;}
   if(active){
    if(k==67){erase();return true;}
    if(k==62){if((selected>0||added>0)&&selected<items.length)pick(selected,false);else send(32);return true;}
    if(k==66){finishRaw();return true;}
    if(k==75){send(39);return true;}

   }
  }
  return super.onKeyDown(k,e);
 }
}
