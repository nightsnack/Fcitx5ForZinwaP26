package org.fcitx.fcitx5.android.data.pinyin;
public class PinyinDictManager{
 static native void pinyinDictConv(String in,String out,boolean decode);
 public static void main(String[] a){
  System.load(a[0]+"/lib/arm64-v8a/libnative-lib.so");
  pinyinDictConv(a[1],a[2],a[3].equals("decode"));
 }
}
