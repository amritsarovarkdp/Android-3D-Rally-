package com.nokia.mid.appl.rally3d;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private final int gold = Color.rgb(255,215,0);
    @Override public void onCreate(Bundle b) { super.onCreate(b); getWindow().setFlags(1024,1024); build(); }
    private Button btn(String text) { Button b=new Button(this); b.setText(text); b.setTextSize(17); b.setTextColor(Color.BLACK); b.setAllCaps(false); b.setBackgroundColor(gold); return b; }
    private void build() {
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setGravity(Gravity.CENTER); root.setPadding(40,20,40,20); root.setBackgroundColor(Color.rgb(5,5,5));
        TextView title=new TextView(this); title.setText("RALLY 3D"); title.setTextColor(gold); title.setTextSize(42); title.setGravity(17); title.setTypeface(null,1); root.addView(title,new LinearLayout.LayoutParams(-1,0,1));
        TextView progress=new TextView(this); progress.setText("STAGES COMPLETED: "+ProgressStore.completed(this)+" / 12"); progress.setTextColor(Color.WHITE); progress.setTextSize(16); progress.setGravity(17); root.addView(progress,new LinearLayout.LayoutParams(-1,55));
        Button start=btn("START RACE"); root.addView(start,new LinearLayout.LayoutParams(300,65));
        Button tracks=btn("SELECT STAGE"); root.addView(tracks,new LinearLayout.LayoutParams(300,65));
        Button exit=btn("EXIT"); root.addView(exit,new LinearLayout.LayoutParams(300,65));
        start.setOnClickListener(v->startActivity(new Intent(this,CarSelectionActivity.class)));
        tracks.setOnClickListener(v->{ Intent i=new Intent(this,CarSelectionActivity.class); i.putExtra("OPEN_STAGE_ONLY",true); startActivity(i); });
        exit.setOnClickListener(v->finishAffinity());
        setContentView(root);
    }
}
