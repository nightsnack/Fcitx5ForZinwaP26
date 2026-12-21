// SPDX-License-Identifier: LGPL-2.1-or-later
package org.fcitx.fcitx5.android.core;
import android.app.*;
import android.os.*;
import android.widget.*;
import android.content.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.provider.Settings;
import android.graphics.Typeface;
import java.io.*;
import rikka.shizuku.Shizuku;
public final class SettingsPage extends Activity {
 LinearLayout root;ScrollView scroll;SharedPreferences pref;Pad pad;EditText edit;
 static String lastRun="";TextView result;
 boolean zh;int screen;TextView state,test;
 String s(String a,String b){return zh?a:b;}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void toast(String x){Toast.makeText(this,x,Toast.LENGTH_SHORT).show();}
 final Shizuku.OnRequestPermissionResultListener permission=(r,v)->runOnUiThread(()->{
  if(r==26)toast(v==0?s("授权成功","Access granted"):s("未授权，仍可用基础输入","Basic input is available"));
  status();
 });
 final Shizuku.OnBinderReceivedListener received=()->runOnUiThread(this::status);
 public void onCreate(Bundle b){
  super.onCreate(b);zh=getResources().getConfiguration().getLocales().get(0).getLanguage().equals("zh");
  pref=getSharedPreferences("local",0);pad=new Pad(this);
  scroll=new ScrollView(this);scroll.setBackgroundColor(0xff07090b);setContentView(scroll);
  scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());v.setPadding(a.left,a.top,a.right,a.bottom);return WindowInsets.CONSUMED;});
  Shizuku.addRequestPermissionResultListener(permission);Shizuku.addBinderReceivedListenerSticky(received);home();
 }
 public void onResume(){super.onResume();status();}
 public void onPause(){if(pad.link!=null&&test!=null)test.setText(s("测试五区","Test five zones"));pad.stop();super.onPause();}
 public void onDestroy(){pad.stop();Shizuku.removeRequestPermissionResultListener(permission);Shizuku.removeBinderReceivedListener(received);super.onDestroy();}
 public void onBackPressed(){if(screen!=0)home();else super.onBackPressed();}
 void begin(int n,String title){
  pad.stop();screen=n;edit=null;test=null;state=null;
  scroll.removeAllViews();root=new LinearLayout(this);root.setOrientation(1);
  root.setPadding(dp(20),dp(14),dp(20),dp(28));scroll.addView(root);
  TextView top=text(n==0?"FCITX5     /     P26      0.22  BETA":"‹    "+getString(getApplicationInfo().labelRes),14,0xff45ccff);
  if(n!=0)top.setOnClickListener(v->home());
  text(title,33,0xffffffff);scroll.scrollTo(0,0);
 }
 TextView text(String t,int size,int color){
  TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);
  v.setTypeface(Typeface.create("sans-serif-light",0));v.setPadding(0,dp(5),0,dp(5));root.addView(v,-1,-2);return v;
 }
 TextView action(String t,Runnable r){
  TextView v=text(t,17,-1);v.setPadding(dp(12),dp(9),dp(12),dp(9));v.setMinHeight(dp(44));v.setGravity(19);
  v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0xff0079a8),new android.graphics.drawable.ColorDrawable(0xff1c252c),null));
  ((LinearLayout.LayoutParams)v.getLayoutParams()).topMargin=dp(5);v.setOnClickListener(b->r.run());return v;
 }
 void hint(String t){text(t,14,0xffb5c2c9);}
 void status(){
  if(state==null)return;
  if(screen==0){
   boolean active=String.valueOf(Settings.Secure.getString(getContentResolver(),"default_input_method")).startsWith(getPackageName()+"/");
   state.setText(active?s("当前默认输入法","Selected keyboard"):s("请先启用并选择输入法","Enable and select the keyboard"));
  }else state.setText(!Pad.hardware()?s("未检测到键盘触控板","No touch_kbd device"):Pad.granted()?s("Shizuku 已授权","Shizuku authorized"):Shizuku.pingBinder()?s("Shizuku 尚未授权","Shizuku not authorized"):s("Shizuku 未运行","Shizuku offline"));
 }
 void home(){
  begin(0,getString(getApplicationInfo().labelRes));state=text("",15,0xff60d4ff);status();
  action(s("启用输入法","Enable keyboard"),()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
  action(s("切换输入法","Select keyboard"),()->getSystemService(InputMethodManager.class).showInputMethodPicker());
  action(s("手势与飞字","Gestures & flying keys"),this::gestures);
  action(s("自定义词库","Custom dictionary"),this::dictionary);
  action(s("飞字练习","Practice flying keys"),this::practice);
  action(s("操作指南","Quick guide"),this::guide);
  action(s("界面语言  ·  中文","Language  ·  English"),this::language);
  action(s("关于与联系作者","About & contact"),this::about);
 }
 void language(){
  String[] labels={s("跟随系统","System default"),"简体中文","English"};
  String[] tags={"","zh-CN","en"};
  new AlertDialog.Builder(this).setTitle("界面语言  /  Language").setItems(labels,(d,i)->{
   if(Build.VERSION.SDK_INT>=33) getSystemService(android.app.LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(tags[i]));
   else {pref.edit().putString("locale",tags[i]).apply();recreate();}
  }).show();
 }
 @Override protected void attachBaseContext(Context c){
  if(Build.VERSION.SDK_INT<33){
   String tag=c.getSharedPreferences("local",0).getString("locale","");
   if(!tag.isEmpty()){
    android.content.res.Configuration conf=new android.content.res.Configuration(c.getResources().getConfiguration());
    conf.setLocales(LocaleList.forLanguageTags(tag));c=c.createConfigurationContext(conf);
   }
  }
  super.attachBaseContext(c);
 }
 void toggle(String key,String title){
  Switch b=new Switch(this);b.setText(title);b.setTextSize(16);b.setMinHeight(dp(50));b.setChecked(pref.getBoolean(key,false));
  b.setOnCheckedChangeListener((v,on)->{
   if(key.equals("shizuku")&&on&&!Pad.granted()){b.setChecked(false);toast(s("请先授权","Authorize Shizuku first"));return;}
   pref.edit().putBoolean(key,on).apply();
  });root.addView(b,-1,-2);
 }
 void gestures(){
  begin(1,s("手势与飞字","Gestures"));
  toggle("reverse",s("反转键盘横滑翻页","Reverse page swipes"));
  toggle("basic",s("关闭飞字和长滑编辑","Disable flying & long swipes"));
  hint(s("定制驱动优先。更改在下次进入输入框时生效。","Native gestures take priority. Changes apply in the next text field."));
  state=text("",16,0xff60d4ff);status();
  hint(s("实验功能，仅支持 P26 触控模式。中文输入面板显示期间独占键盘触控板，收起后释放，不读取实体字母键。测试期间也会临时接管触控板。","Experimental. Requires P26 Touch Input Mode. Captures the keyboard touchpad while the Chinese input panel is visible or during a test. Physical typing keys are excluded."));
  action(s("授权 Shizuku","Authorize Shizuku"),()->{try{if(!Shizuku.pingBinder())toast(s("请先启动 Shizuku","Start Shizuku first"));else if(Pad.granted())status();else Shizuku.requestPermission(26);}catch(RuntimeException e){toast("Shizuku unavailable");}});
  toggle("shizuku",s("尝试 Shizuku 飞字","Try Shizuku gestures"));
  test=action(s("测试五区","Test five zones"),this::probe);
  result=text(lastRun,15,0xff60d4ff);
  result.setVisibility(lastRun.isEmpty()?View.GONE:View.VISIBLE);
  hint(s("从左到右分五次上划。数字表示分区，箭头表示横滑。定制驱动测试只估算分区，不影响真实选词。","Swipe up in five positions. Digits show zones, arrows indicate sideways movement. On native firmware this test estimates zones only."));
 }
 void probe(){
  if(pad.link!=null){pad.stop();test.setText(s("再测一次","Retry"));return;}
  if(!Pad.granted()){toast(s("请先授权","Authorize Shizuku first"));return;}
  test.setText(s("正在连接…","Connecting…"));
  result.setText("");result.setVisibility(View.VISIBLE);
  StringBuilder history=new StringBuilder();int[] count={0};
  pad.start(true,v->{
   if(v==10)test.setText(s("请上划，点此结束测试","Swipe up • tap to stop"));
   else if(v==11)test.setText(s("再测一次","Retry"));
   else if(v<0)test.setText(s("不可用，点此重试","Unavailable • retry")+" ("+v+")");
   else{
    String mark=v<=5?""+v:v==6?"←":v==7?"→":v==12?s("多指","multi-touch"):v==13?s("太快","too fast"):v==14?s("太慢","too slow"):v==15?s("斜滑","diagonal"):v==16?s("未上划","no rise"):s("距离短","too short");
    history.append(mark).append("  ");
    result.setText(lastRun=history.toString());
    if(++count[0]>=5){pad.stop();test.setText(s("再测一次","Retry"));}
    else test.setText(s("停止测试","Stop test"));
   }
  });
 }
 void dictionary(){
  begin(2,s("自定义词库","Custom dictionary"));
  hint(s("每行一个词，输入全拼、空格和词语。例如  feitian 飞天。保存后重新进入输入框。","Use one phrase per line, e.g. feitian 飞天. Refocus your text field after saving."));
  edit=new EditText(this);edit.setText(Phrases.read(this));edit.setHint("feizi 飞字");edit.setGravity(51);edit.setTextSize(17);edit.setMinLines(3);edit.setMaxLines(6);edit.setInputType(1|131072|524288);root.addView(edit,-1,-2);
  action(s("保存词库","Save dictionary"),()->{
   String t=edit.getText().toString();
   try{Phrases.parse(t);pref.edit().putString("words",t).apply();toast(s("已保存","Saved"));home();}
   catch(IllegalArgumentException e){toast(s("请检查行号 ","Check line ")+e.getMessage());}
  });
  action(s("从 TXT 追加","Append UTF-8 text file"),()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE),7));
  hint(s("最多 5000 行。只保存在本机，清空后保存即可删除。","Up to 5,000 lines. Local only. Clear and save to delete."));
 }
 protected void onActivityResult(int req,int code,Intent i){
  super.onActivityResult(req,code,i);
  if(req!=7||code!=RESULT_OK||i==null||edit==null||i.getData()==null||!"content".equals(i.getData().getScheme()))return;
  EditText target=edit;
  new Thread(()->{
   try(InputStream in=getContentResolver().openInputStream(i.getData());ByteArrayOutputStream buf=new ByteArrayOutputStream()){
    byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(buf.size()+n>1048576)throw new IOException();buf.write(b,0,n);}
    String t=buf.toString("UTF-8").replaceFirst("^\\uFEFF","");
    Phrases.parse(t);runOnUiThread(()->{if(target==edit){if(edit.length()>0)edit.append("\n");edit.append(t);}});
   }catch(Exception e){runOnUiThread(()->toast(s("请检查文件大小与格式","Check file size and format")));}
  }).start();
 }
 void practice(){
  begin(5,s("飞字练习","Practice flying keys"));
  final EditText field=new EditText(this);field.setId(View.generateViewId());
  field.setHint(s("点这里，用实体键盘输入拼音","Tap here, then type pinyin"));
  field.setTextSize(24);field.setTextColor(-1);field.setHintTextColor(0xff93a6b2);
  field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);field.setMinHeight(dp(54));field.setMaxLines(3);root.addView(field,-1,-2);
  TextView line=text(s("模拟上划   /   在下方键盘上划，选中同一区的候选词","Swipe up on the simulated keyboard to pick a candidate"),15,0xff45ccff);
  line.setPadding(0,dp(17),0,dp(10));
  View keys=new View(this){
   final android.graphics.Paint pen=new android.graphics.Paint(1);
   final String[] rows={"QWERTYUIOP","ASDFGHJKL<","ZXCV  BNM!"};
   int zone=-1;float y0,x0,progress;
   public void onDraw(android.graphics.Canvas c){
    float w=getWidth()/5f,h=getHeight(),gap=dp(2);
    pen.setTextAlign(android.graphics.Paint.Align.CENTER);
    for(int j=0;j<5;j++){
     pen.setColor(j==zone?0xff005582:0xff14212a);
     c.drawRect(w*j+gap,0,w*(j+1)-gap,h,pen);
     pen.setColor(j==zone?0xffffffff:0xff63cafa);pen.setTextSize(dp(13));
     c.drawText("0"+(j+1),w*(j+.5f),dp(20),pen);
    }
    float unit=w/2f;
    pen.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
    for(int i=0;i<3;i++)for(int j=0;j<10;j++){
     if(i==2&&j==5)continue;
     char ch=rows[i].charAt(j);
     float left=j*unit+(j%2==0?gap:dp(1)),right=(j+(ch==' '?2:1))*unit-((j%2==1||ch==' ')?gap:dp(1));
     float x=(right+left)/2,y=dp(42+28*i);
     pen.setStyle(android.graphics.Paint.Style.FILL);
     pen.setColor(j/2==zone?0xff006899:0xff223441);
     c.drawRect(left,y-dp(13),right,y+dp(13),pen);
     pen.setColor(0xffedf6fa);pen.setStrokeWidth(dp(1));pen.setTextSize(dp(15));
     if(ch==' '){
      c.drawLine(x-dp(16),y+dp(3),x+dp(16),y+dp(3),pen);
      for(int t:new int[]{-1,1})c.drawLine(x+t*dp(16),y,x+t*dp(16),y+dp(3),pen);
     }else if(ch=='<'||ch=='!'){
      c.save();c.translate(x,y);c.scale(dp(10)/10f,dp(10)/10f);
      pen.setStyle(android.graphics.Paint.Style.STROKE);pen.setStrokeWidth(1.45f);
      android.graphics.Path path=new android.graphics.Path();
      if(ch=='<'){
       path.moveTo(-10,0);path.lineTo(-5,-6);path.lineTo(9,-6);path.lineTo(9,6);path.lineTo(-5,6);path.close();
       path.moveTo(-1,-3);path.lineTo(5,3);path.moveTo(-1,3);path.lineTo(5,-3);
      }else{
       path.moveTo(8,-7);path.lineTo(8,2);path.lineTo(-8,2);path.moveTo(-4,-2);path.lineTo(-8,2);path.lineTo(-4,6);
      }
      c.drawPath(path,pen);c.restore();
     }else c.drawText(String.valueOf(ch),x,y-(pen.ascent()+pen.descent())/2,pen);
    }
    pen.setStyle(android.graphics.Paint.Style.FILL);
    if(zone>=0){
     float x=w*(zone+.5f),y=h-dp(12)-progress*(h-dp(30));
     pen.setColor(0xff59d6ff);pen.setStrokeWidth(dp(3));
     c.drawLine(x,h-dp(12),x,y,pen);c.drawCircle(x,y,dp(7),pen);
     pen.setColor(0x5059d6ff);c.drawCircle(x,y,dp(16),pen);
    }
   }
   public boolean onTouchEvent(MotionEvent e){
    int a=e.getActionMasked();
    if(a==0){getParent().requestDisallowInterceptTouchEvent(true);x0=e.getX();y0=e.getY();
     zone=Math.max(0,Math.min(4,(int)(x0*5/getWidth())));progress=0;
    }else if(a==2)progress=Math.max(0,Math.min(1,(y0-e.getY())/(getHeight()*.68f)));
    else {
     int z=zone;zone=-1;getParent().requestDisallowInterceptTouchEvent(false);
     if(a==1&&y0-e.getY()>dp(42)&&Math.abs(e.getX()-x0)<getWidth()/6f&&field.hasFocus()&&hasWindowFocus()){
      FlyingIME f=Fcitx.ui;
      android.view.inputmethod.EditorInfo info=f==null?null:f.getCurrentInputEditorInfo();
      if(info!=null&&getPackageName().equals(info.packageName)&&info.fieldId==field.getId()&&f.items.length>0)f.pickZone(z);
      else toast(s("先用小企鹅输入拼音","Type pinyin with Fcitx5 first"));
     }
    }
    invalidate();return true;
   }
  };
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(116));lp.setMargins(-dp(16),0,-dp(16),0);root.addView(keys,lp);root.setClipToPadding(false);
  TextView tip=text(s("长词可以占多个区。在其中任一区上划，就能选中整个词。","Long candidates can span several zones. Swipe up in any matching zone."),14,0xffb5c2c9);
  View.OnLayoutChangeListener fit=(v,l,t,r,b,ol,ot,or,ob)->{
   int room=scroll.getHeight()-scroll.getPaddingTop()-scroll.getPaddingBottom();
   tip.setVisibility(tip.getBottom()<=room?View.VISIBLE:View.INVISIBLE);
  };
  tip.addOnLayoutChangeListener(fit);scroll.addOnLayoutChangeListener(fit);
  tip.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){}
   public void onViewDetachedFromWindow(View v){scroll.removeOnLayoutChangeListener(fit);}
  });
 }
 void guide(){
  begin(3,s("操作指南","Quick guide"));
  hint(s("直接用实体键盘输入拼音，轻点候选词或按空格选首词。键盘左滑下一页，右滑上一页。","Type pinyin on the hardware keyboard. Tap a candidate or press space. Swipe left for next, right for previous."));
  hint(s("切到英文后，点 EN 左侧的 ⇪ 锁定大写，再点一次解除。切回中文或换输入框会自动解除。","In English, tap ⇪ to the left of EN to toggle Caps Lock. Switching to Chinese or changing text fields clears it."));
  hint(s("左边滑动标点和数字，右边滑动功能键。两边都能循环滑动，英文模式向左滑可找到表情。长按中英键切换输入法。","Scroll punctuation and digits on the left, tools on the right. Both wrap around. In English, swipe left on the right strip for emoji. Hold the language key for the keyboard picker."));
  hint(s("符号和表情每次横滑翻一页，也可直接点选表情分类。中文优先显示中文标点，英文优先显示西文标点。点右侧向下箭头收起面板。","Swipe sideways one page at a time, or tap an emoji category. Symbols start with punctuation for the current language. Tap the down arrow to collapse."));
  hint(s("支持飞字时，在候选词下方的实体键盘上划。定制固件还支持向左长滑清空、向右长滑撤销。","Swipe up below a candidate to pick it on supported hardware. Native firmware adds long swipes to clear (left) or undo (right)."));
 }
 void about(){
  begin(4,s("关于与联系作者","About & contact"));
  hint(s("基于 Fcitx5 for Android 0.1.3 的非官方修改版。感谢 Fcitx、雾凇拼音、Shizuku 的贡献者。","Unofficial modification of Fcitx5 for Android 0.1.3. Thanks to Fcitx, Rime Ice and Shizuku contributors."));
  hint(s("本应用不申请联网权限。自定义短语和学习数据保存在本机。","No Internet permission. Custom phrases and learning data stay on this device."));
  text(s("修改版作者","Maintainer"),16,0xff45ccff);
  for(String t:new String[]{"GitHub   nightsnack","nightsnackc@gmail.com",s("微信   ","WeChat   ")+"lllarrytsai"})text(t,17,-1).setTextIsSelectable(true);
  for(String f:new String[]{"fcitx-LICENSE","rime-ice-LICENSE","Shizuku-LICENSE"})action(f,()->{
   try(java.util.Scanner sc=new java.util.Scanner(getAssets().open(f),"UTF-8")){
    new AlertDialog.Builder(this).setTitle(f).setMessage(sc.useDelimiter("\\A").next()).setPositiveButton(android.R.string.ok,null).show();
   }catch(Exception e){toast(f);}
  });
 }
}
