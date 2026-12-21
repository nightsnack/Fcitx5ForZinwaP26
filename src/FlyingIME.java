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
    if(page>=2)turnGrid(dir);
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

 TextView pre;
 boolean capsLocked,textEditor;
 final android.util.SparseIntArray capsKeys=new android.util.SparseIntArray();
 FrameLayout frame;
 int page,workerSession,total; volatile int session; boolean initialized;
 boolean english,plain,numeric,active;
 String spelling="",clientPreedit="",panelPreedit="";
 CandidateWord[] items={};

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
  t.setAutoSizeTextTypeUniformWithConfiguration(10,20,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
  t.setOnClickListener(v->click.run());
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(width),dp(40),width==0?1:0);p.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(t,p);return t;
 }
 int selected,first,end;
 static final int PAGE_SIZE=5;
 long lastType,lastTurn,ignoreUntil;
 boolean loading;
 void resetChoice(){previous.clear();selected=first=0;loading=false;}
 boolean predicting(){return spelling.isEmpty()&&items.length>0;}
 int navCell(){return Math.max(30,Math.min(56,(getResources().getConfiguration().screenWidthDp-8)/10));}
 KeyRing quick,tools;
 static final String[] ZH_KEYS="， 。 ？ ！ 0 1 2 3 4 5 6 7 8 9".split(" ");
 static final String[] LATIN_KEYS=", . ? ! 0 1 2 3 4 5 6 7 8 9".split(" ");
 static final String[] ZH_TOOLS={"中","123","符","☺"};
 static final String[] PLAIN_TOOLS={"EN","123","符","☺"};
 static final String[] EN_TOOLS={"⇪","EN","123","符","☺"};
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
  LinearLayout bar=row();bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  base.addView(bar,-1,dp(39));bar.setPadding(0,0,dp(2*navCell()),0);
  quick=new KeyRing(false);tools=new KeyRing(true);
  bar.addView(quick,new LinearLayout.LayoutParams(0,dp(37),1));
  View divider=new View(this);divider.setBackgroundColor(0xff969696);
  LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(dp(1),dp(27));
  line.setMargins(dp(3),0,dp(3),0);bar.addView(divider,line);
  bar.addView(tools,new LinearLayout.LayoutParams(0,dp(37),1));
  renderBar();quick.move(numeric?4:0);
  frame.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.post(()->mirrorNav(v.getRootView())));
  panel(page);return frame;
 }
 static final String[] GROUP_ZH={
  "笑脸",
  "情绪",
  "手势",
  "自然",
  "美食",
  "出行",
  "常用"
 };
 static final String[] GROUP_EN={
  "Smiles",
  "Moods",
  "Hands",
  "Nature",
  "Food",
  "Travel",
  "Other"
 };
 static final String[] EMOJI={
  "😀 😃 😄 😁 😆 😅 😂 🤣 🥲 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😋 😜 🤪 😎 🥳 🤩 🤗 🤭 🫡",
  "🥹 🥺 😢 😭 😱 😳 🤯 😵 🫠 🤔 🤓 😏 😬 🙄 😑 😐 🤨 🤫 😤 😡 😷 🤢 😴 😮‍💨 😓 😔 😩",
  "👋 🤚 🖐️ ✋ 🖖 👌 🤌 🤏 ✌️ 🤞 🫶 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ 👍 👎 👏 🙌 🙏 🤝 💪 🤦",
  "🐧 🐱 🐶 🐼 🐰 🦊 🐻 🐷 🐸 🦋 🐝 🐳 🐟 🌹 🌻 🌸 🍀 🌲 ☀️ 🌙 ⭐️ 🌈 ☁️ 🌧️ ❄️ ⚡ 🔥",
  "🍎 🍊 🍋 🍉 🍇 🍓 🍒 🍑 🍌 🍞 🥚 🍔 🍟 🍕 🍜 🍚 🍣 🥟 🍲 🎂 🍰 🍦 🍫 ☕️ 🧋 🍻 🥂",
  "🚗 🚕 🚌 🚇 🚄 🚲 🏍️ 🚀 ✈️ 🚢 🚁 🚂 🚙 🛻 🚚 🚑 🚓 🚒 🏠 🏢 🏥 🏖️ 🏕️ ⛰️ 🌍 📍 🏁",
  "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💔 🎉 🎊 🎁 🎵 📷 💡 💰 💯 ✅ ❌ ⭕ ⚠️ ❓ ❗ 🔔 📱 💻 ✨"
 };
 static final String[] SYMBOLS={
  "， 。 ？ ！ 、 ： ； … ～ （ ） 【 】 《 》 “ ” · 「 」 ‘ ’ ￥ @ # % &",
  ", . ? ! : ; @ # & [ ] { } ( ) < > _ ~ $ ^ | / \\ ' \" %"
 };
 KeyRing grid;
 void toggleLanguage(){if(!plain){finishRaw();capsLocked=false;english=!english;panel(0);}}
 boolean zhUi;
 LinearLayout categories;
 void highlightCategory(){
  if(categories==null)return;
  for(int i=0;i<categories.getChildCount();i++){
   TextView tab=(TextView)categories.getChildAt(i);
   boolean selected=page==4+i;
   if(tab.isSelected()!=selected){tab.setSelected(selected);tint(tab,selected);}
  }
 }
 void addCategories(){
  categories=row();categories.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  pad.addView(categories,-1,dp(32));
  String[] names=zhUi?GROUP_ZH:GROUP_EN;
  for(int i=0;i<names.length;i++){
   final int target=4+i;
   TextView tab=btn(categories,names[i],0,()->{
    if(page>=4&&grid!=null){page=target;grid.stop();grid.move((target-4)*grid.visible);highlightCategory();}
   });
   tab.setAutoSizeTextTypeUniformWithConfiguration(9,14,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
   tab.getLayoutParams().height=dp(30);
  }
  highlightCategory();
 }
 void turnGrid(int dir){
  if(page<2)return;
  if(grid!=null){grid.stop();grid.move(gridStart());}
  selectSheet(dir);
  if(grid!=null)grid.settle(grid.position+dir*grid.visible);
 }
 int gridStart(){return (page-(page>=4?4:2))*grid.visible;}
 void selectSheet(int dir){
  int start=page>=4?4:2;
  page=start+Math.floorMod(page-start+dir,start==4?EMOJI.length:SYMBOLS.length);
  highlightCategory();
 }
 // The toolbar and three-row sheets wrap at the same seam. Duplicate
 // one viewport so that dragging across the last column stays continuous.
 final class KeyRing extends ViewGroup {
  final boolean tools;
  final int visible;
  int count;
  String[] keys={};
  float position,origin,downX,downY;
  boolean dragging,cancelled;
  final int slop=ViewConfiguration.get(FlyingIME.this).getScaledTouchSlop();
  android.animation.ValueAnimator snap;

  KeyRing(boolean tools){this(tools,4);}
  KeyRing(boolean tools,int visible){
   super(FlyingIME.this);this.visible=visible;this.tools=tools;setClickable(true);
   setLayoutDirection(LAYOUT_DIRECTION_LTR);
  }
  void setGrid(String[] sheets,int initial){
   count=visible*sheets.length;
   String[][] cells=new String[sheets.length][];
   for(int j=0;j<sheets.length;j++)cells[j]=sheets[j].split(" ");
   for(int i=0;i<count+visible;i++){
    int col=i%count;
    LinearLayout column=new LinearLayout(FlyingIME.this);
    column.setOrientation(LinearLayout.VERTICAL);
    for(int row=0;row<3;row++){
     String value=cells[col/visible][row*visible+col%visible];
     TextView key=btn(column,value,0,()->{finishRaw();commit(value);});
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);
     lp.setMargins(0,row==0?0:dp(1),0,row==2?0:dp(1));
     key.setLayoutParams(lp);
    }
    addView(column);
   }
   move(initial*visible);
  }
  void setKeys(String[] next){
   if(java.util.Arrays.equals(next,keys))return;
   float start=tools?0:Math.round(position);
   stop();removeAllViews();keys=next;count=keys.length;
   for(int i=0;i<count+visible;i++){
    String key=keys[i%keys.length];
    TextView t=label(key,18);
    t.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));
    t.setAutoSizeTextTypeUniformWithConfiguration(10,key.equals("⇪")?23:17,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
    if(key.equals("，")||key.equals("。"))t.setPadding(dp(7),0,0,dp(4));
    t.setOnClickListener(v->{
     if(!tools){finishRaw();commit(key);return;}
     switch(key){
      case "⇪":capsLocked=!capsLocked;highlight();break;
      case "EN":case "中":toggleLanguage();break;
      case "123":panel(page==1?0:1);break;
      case "符":panel(page==2||page==3?0:(english||plain?3:2));break;
      case "☺":panel(page>=4?0:4);break;
     }
    });
    if(key.equals("中")||key.equals("EN"))
     t.setOnLongClickListener(v->{getSystemService(InputMethodManager.class).showInputMethodPicker();return true;});
    if(key.equals("☺"))t.setContentDescription("表情");
    tint(t,false);addView(t);
   }
   move(start);
  }
  void highlight(){
   boolean zh=zhUi;
   for(int i=0;i<getChildCount();i++){
    TextView t=(TextView)getChildAt(i);
    String key=keys[i%keys.length];
    boolean on=key.equals("⇪")&&capsLocked||key.equals("123")&&page==1||
     key.equals("符")&&(page==2||page==3)||key.equals("☺")&&page>=4;
    if(key.equals("⇪")){
     t.setContentDescription(zh?"大写锁定":"Caps Lock");
     t.setStateDescription(zh?(capsLocked?"开":"关"):(capsLocked?"On":"Off"));
    }
    if(t.isSelected()!=on){t.setSelected(on);tint(t,on);}
   }
  }
  void stop(){if(snap!=null){snap.cancel();snap=null;}}
  void move(float p){
   if(count==0)return;
   position=p-count*(float)Math.floor(p/count);
   scrollTo(Math.round(position*getWidth()/(float)visible),0);
  }
  void settle(float target){
   stop();
   if(Math.abs(target-position)<.005f){move(target);return;}
   snap=android.animation.ValueAnimator.ofFloat(position,target);
   snap.setDuration(145);
   snap.setInterpolator(new android.view.animation.DecelerateInterpolator());
   snap.addUpdateListener(a->move((float)a.getAnimatedValue()));snap.start();
  }
  @Override protected void onMeasure(int w,int h){
   int width=MeasureSpec.getSize(w),height=MeasureSpec.getSize(h);
   setMeasuredDimension(width,height);
   for(int i=0;i<getChildCount();i++){
    int cell=Math.round((i+1)*width/(float)visible)-Math.round(i*width/(float)visible);
    getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.max(0,cell-2*dp(1)),MeasureSpec.EXACTLY),
     MeasureSpec.makeMeasureSpec(Math.max(0,height-2*dp(1)),MeasureSpec.EXACTLY));
   }
  }
  @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
   for(int i=0;i<getChildCount();i++){
    int left=Math.round(i*getWidth()/(float)visible)+dp(1);
    View v=getChildAt(i);
    v.layout(left,dp(1),left+v.getMeasuredWidth(),dp(1)+v.getMeasuredHeight());
   }
   move(position);
   if(changed)setSystemGestureExclusionRects(java.util.Collections.singletonList(
    new android.graphics.Rect(0,0,getWidth(),getHeight())));
  }
  @Override protected void onDetachedFromWindow(){
   stop();move(Math.round(position));super.onDetachedFromWindow();
  }
  @Override public boolean dispatchTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_DOWN){
    stop();if(this==grid)move(gridStart());downX=e.getX();downY=e.getY();origin=position;dragging=cancelled=false;
    super.dispatchTouchEvent(e);return true;
   }
   float dx=e.getX()-downX,dy=Math.abs(e.getY()-downY);
   if(!cancelled&&(a==MotionEvent.ACTION_CANCEL||e.getPointerCount()>1||
       (!dragging&&dy>slop&&dy>Math.abs(dx))||(!dragging&&Math.abs(dx)>slop))){
    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();
    cancelled=a==MotionEvent.ACTION_CANCEL||e.getPointerCount()>1||dy>Math.abs(dx);
    dragging=!cancelled;
   }
   if(dragging){
    float travel=-visible*dx/Math.max(1,getWidth());
    if(this==grid){
     travel=Math.max(-visible,Math.min(visible,travel));
     move(origin+travel);
     if(a==MotionEvent.ACTION_UP){
      long elapsed=Math.max(1,e.getEventTime()-e.getDownTime());
      boolean flick=Math.abs(dx)>2*slop&&Math.abs(dx)*1000/elapsed>dp(420);
      int dir=(flick||Math.abs(travel)>=visible*.18f)?(travel>0?1:-1):0;
      selectSheet(dir);
      // Keep the signed distance across the last-to-first seam.
      settle(position+dir*visible-travel);
     }
     return true;
    }
    move(origin+travel);
    if(a==MotionEvent.ACTION_UP){
     // A short flick can move one key. Longer drags follow the finger.
     float speed=travel*1000/Math.max(1,e.getEventTime()-e.getDownTime());
     float lead=Math.copySign(Math.min(.85f,Math.max(0,Math.abs(speed)-4)*.05f),speed);
     settle(Math.round(origin+travel+lead)-origin-travel+position);
    }
   }else if(!cancelled)super.dispatchTouchEvent(e);
   if(a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_UP&&!dragging)
    settle(this==grid?gridStart():Math.round(position));
   return true;
  }
 }
 void renderBar(){
  quick.setKeys(plain||english?LATIN_KEYS:ZH_KEYS);
  tools.setKeys(textEditor&&(english||plain)?EN_TOOLS:(plain||english?PLAIN_TOOLS:ZH_TOOLS));
  tools.highlight();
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
 View collapseKey(){
  View v=new View(this){
   final android.graphics.Paint stroke=new android.graphics.Paint(1);
   @Override protected void onDraw(android.graphics.Canvas c){
    stroke.setColor(0xffffffff);stroke.setStrokeWidth(dp(2));
    float x=getWidth()/2f,y=getHeight()/2f,d=dp(7);
    c.drawLine(x-d,y-d/4,x,y+d/4,stroke);
    c.drawLine(x,y+d/4,x+d,y-d/4,stroke);
   }
  };
  v.setContentDescription(zhUi?"收起面板":"Collapse panel");
  v.setBackgroundColor(0xff292929);v.setOnClickListener(key->panel(0));return v;
 }
 void panel(int p){
  page=p;if(base==null)return;
  pad.removeAllViews();grid=null;categories=null;
  if(p>=4)addCategories();
  if(p>0){
   LinearLayout sheet=row();sheet.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
   pad.addView(sheet,-1,dp(132));
   if(p==1){
    LinearLayout numbers=new LinearLayout(this);numbers.setOrientation(LinearLayout.VERTICAL);
    sheet.addView(numbers,new LinearLayout.LayoutParams(0,-1,1));
    for(String line:new String[]{"1234567890","@#%+-*/=.:","()_,$&!?~;"}){
     LinearLayout r=row();numbers.addView(r,-1,dp(44));
     for(char c:line.toCharArray())btn(r,""+c,0,()->{finishRaw();commit(""+c);});
    }
   }else{
    grid=new KeyRing(false,9);
    grid.setGrid(p>=4?EMOJI:SYMBOLS,p>=4?p-4:p-2);
    sheet.addView(grid,new LinearLayout.LayoutParams(0,-1,1));
   }
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(navCell()-2),-1);
   lp.setMargins(dp(2),dp(1),dp(1),dp(1));sheet.addView(collapseKey(),lp);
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
  syncBridge();renderBar();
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
   if(page>=2)turnGrid(dir);else turn(dir);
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
 // Chrome uses a URI editor for both URLs and search queries.
 static boolean directInput(EditorInfo e){
  if((e.inputType&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT||
     (e.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0)return true;
  switch(e.inputType&InputType.TYPE_MASK_VARIATION){
   case InputType.TYPE_TEXT_VARIATION_URI:
    return !"com.android.chrome".equals(e.packageName);
   case InputType.TYPE_TEXT_VARIATION_PASSWORD:
   case InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD:
   case InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD:
   case InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS:
   case InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS:
    return true;
   default:return false;
  }
 }
 public void onStartInput(EditorInfo e,boolean restarting){
  cancelEarlyDelete();
  super.onStartInput(e,restarting);
  if(!restarting)bridge.stop();padEditor=true;skipPad=false;
  android.content.SharedPreferences prefs=getSharedPreferences("local",0);
  LocaleList locales=Build.VERSION.SDK_INT>=33?
    getSystemService(android.app.LocaleManager.class).getApplicationLocales():
    LocaleList.forLanguageTags(prefs.getString("locale",""));
  if(locales.isEmpty())locales=getResources().getConfiguration().getLocales();
  zhUi="zh".equals(locales.get(0).getLanguage());
  optionalPad=prefs.getBoolean("shizuku",false);
  disableFly=prefs.getBoolean("basic",false);
  reverse=prefs.getBoolean("reverse",false);
  String phrases=Phrases.read(this);
  if(!loadedPhrases.equals(phrases)){custom=Phrases.parse(phrases);loadedPhrases=phrases;}
  forget();expectedCursor=-1;cursor=Math.min(e.initialSelStart,e.initialSelEnd);
  int cl=e.inputType&InputType.TYPE_MASK_CLASS;
  textEditor=cl==InputType.TYPE_CLASS_TEXT;
  if(!restarting||!textEditor)capsLocked=false;
  numeric=cl==2||cl==3||cl==4;
  plain=directInput(e);
  int id=++session;clear();panel(numeric?1:0);
  if(!restarting&&base!=null){quick.stop();tools.stop();quick.move(numeric?4:0);tools.move(0);}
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
 public void onFinishInput(){capsLocked=false;capsKeys.clear();padEditor=false;bridge.stop();cancelEarlyDelete();forget();++session;clear();post(()->{resetInputContext();focusInputContext(false);saveFcitxState();});super.onFinishInput();}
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
 // An unhandled touchpad UP moves a single-line Android editor to offset zero.
 boolean padUp(int k,KeyEvent e){
  if(k!=KeyEvent.KEYCODE_DPAD_UP||!textEditor)return false;
  InputDevice device=e.getDevice();
  return device!=null&&"touch_kbd".equals(device.getName());
 }
 @Override public boolean onKeyUp(int k,KeyEvent e){
  if(padUp(k,e)&&!e.isCtrlPressed()&&!e.isAltPressed()&&!e.isMetaPressed())return true;
  if(k==KeyEvent.KEYCODE_DEL)cancelEarlyDelete();
  if(capsKeys.indexOfKey(k)>=0&&capsKeys.get(k)==e.getDeviceId()){
   capsKeys.delete(k);return true;
  }
  return super.onKeyUp(k,e);
 }
 @Override public void onWindowHidden(){padWindow=false;if(bridge!=null)bridge.stop();cancelEarlyDelete();super.onWindowHidden();}
 public boolean onKeyDown(int k,KeyEvent e){
  if(k==KeyEvent.KEYCODE_DEL)startEarlyDelete(e);else cancelEarlyDelete();
  if(savedText!=null&&(k>=29&&k<=54||k==62||k==66))forget();
  if(e.isCtrlPressed()||e.isAltPressed()||e.isMetaPressed())return super.onKeyDown(k,e);
  if(padUp(k,e)){
   if(!plain&&!english)zoneKey(k,e);
   return true;
  }
  // A focused chat can have a live editor with no input view yet.
  // Let this same event continue through normal pinyin/English processing.
  if(!plain&&k>=KeyEvent.KEYCODE_A&&k<=KeyEvent.KEYCODE_Z&&e.getRepeatCount()==0&&
     getCurrentInputStarted()&&getCurrentInputConnection()!=null&&!isInputViewShown()){
   requestShowSelf(0);
  }
  // Lock only Latin letters in this text editor. Leave shortcuts and IME gestures alone.
  if(capsLocked&&textEditor&&(english||plain)&&k>=KeyEvent.KEYCODE_A&&k<=KeyEvent.KEYCODE_Z
     &&getCurrentInputStarted()&&getCurrentInputConnection()!=null){
   int firstLetter=e.isShiftPressed()?'a':'A';
   commit(String.valueOf((char)(firstLetter+k-KeyEvent.KEYCODE_A)));
   capsKeys.put(k,e.getDeviceId());return true;
  }
  if(page>=2&&(k==21||k==22)&&isInputViewShown()){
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
