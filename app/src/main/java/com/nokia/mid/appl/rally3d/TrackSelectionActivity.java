package com.nokia.mid.appl.rally3d;

import android.app.*;import android.content.*;import android.graphics.*;import android.os.Bundle;import android.view.*;import android.widget.*;

public class TrackSelectionActivity extends Activity {
    int car=1,speed=70;
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);car=getIntent().getIntExtra("SELECTED_CAR_INDEX",1);speed=getIntent().getIntExtra("CAR_SPEED",70);build();}
    void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(16,10,16,10);root.setBackgroundColor(Color.rgb(7,7,7));
        TextView title=new TextView(this);title.setText("SELECT STAGE   •   "+ProgressStore.completed(this)+" / 12 COMPLETE");title.setTextSize(23);title.setTextColor(Color.YELLOW);title.setGravity(17);root.addView(title,new LinearLayout.LayoutParams(-1,58));
        GridLayout grid=new GridLayout(this);grid.setColumnCount(4);grid.setRowCount(3);root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        for(int i=1;i<=12;i++){final int stage=i;Button b=new Button(this);boolean open=ProgressStore.stageUnlocked(this,i);b.setText(open?"STAGE "+i:"🔒 "+i);b.setTextSize(14);b.setEnabled(open);b.setBackgroundColor(open?Color.YELLOW:Color.DKGRAY);GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.height=0;p.columnSpec=GridLayout.spec((i-1)%4,1f);p.rowSpec=GridLayout.spec((i-1)/4,1f);p.setMargins(5,5,5,5);grid.addView(b,p);b.setOnClickListener(v->{Intent in=new Intent(this,GameActivity.class);in.putExtra("SELECTED_TRACK_INDEX",stage);in.putExtra("SELECTED_CAR_INDEX",car);in.putExtra("CAR_SPEED",speed);startActivity(in);});}
        setContentView(root);
    }
}
