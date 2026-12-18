// SPDX-License-Identifier: LGPL-2.1-or-later
package org.fcitx.fcitx5.android.core;
import android.content.Context;
import java.util.*;
final class Phrases {
 static String read(Context c){return c.getSharedPreferences("local",0).getString("words","");}
 static Map<String,List<String>> parse(String text){
  Map<String,List<String>> m=new LinkedHashMap<>();
  int line=0;
  for(String s:text.split("\\r?\\n")){
   line++;s=s.trim();if(s.isEmpty())continue;
   String[] a=s.split("\\s+",2);
   if(a.length!=2||!a[0].matches("[a-zA-Z]{1,64}")||a[1].length()>64||line>5000)throw new IllegalArgumentException(""+line);
   List<String> l=m.computeIfAbsent(a[0].toLowerCase(Locale.ROOT),k->new ArrayList<>());
   if(!l.contains(a[1]))l.add(a[1]);
  }
  return m;
 }
}
