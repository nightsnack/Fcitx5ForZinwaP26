package org.fcitx.fcitx5.android.core;
public class Runner extends android.app.Instrumentation{
 static Runner runner;
 public void onCreate(android.os.Bundle b){runner=this;start();}
 public void onStart(){runOnMainSync(()->Check.begin(getTargetContext()));}
}
