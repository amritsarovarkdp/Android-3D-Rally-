package com.nokia.mid.appl.rally3d;

import android.app.*;import android.content.*;import android.graphics.*;import android.os.Bundle;import android.view.*;import android.widget.*;

public class CarSelectionActivity extends Activity {
    final int[] imgs={R.drawable.car_1,R.drawable.car_2,R.drawable.car_3,R.drawable.car_4};
    final String[] names={"RALLY CLASSIC","DESERT STORM","SPEED MONSTER","THUNDERBOLT"};
    final int[] speed={70,80,90,100}; final int[] req={0,3,6,9}; int selected=0;
    LinearLayout row;
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);build();}
    TextView tv(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(17);return t;}
    void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(14,8,14,8);root.setBackgroundColor(Color.rgb(8,8,8));
        root.addView(tv("SELECT YOUR CAR",28,Color.YELLOW),new LinearLayout.LayoutParams(-1,58));
        root.addView(tv("Complete stages to unlock faster cars",15,Color.LTGRAY),new LinearLayout.LayoutParams(-1,38));
        row=new LinearLayout(this);row.setGravity(17);row.setOrientation(LinearLayout.HORIZONTAL);root.addView(row,new LinearLayout.LayoutParams(-1,0,1));
        for(int i=0;i<4;i++) addCard(i);
        Button race=new Button(this);race.setText("SELECT STAGE →");race.setTextSize(17);race.setBackgroundColor(Color.YELLOW);root.addView(race,new LinearLayout.LayoutParams(-1,62));
        race.setOnClickListener(v->{ if(!ProgressStore.carUnlocked(this,selected+1)){Toast.makeText(this,"Car locked",Toast.LENGTH_SHORT).show();return;} Intent in=new Intent(this,TrackSelectionActivity.class);in.putExtra("SELECTED_CAR_INDEX",selected+1);in.putExtra("CAR_SPEED",speed[selected]);startActivity(in);});
        setContentView(root);
    }
    void addCard(final int i){
        boolean unlocked=ProgressStore.carUnlocked(this,i+1);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(17);card.setPadding(5,5,5,5);card.setBackgroundColor(Color.rgb(27,27,27));
        ImageView im=new ImageView(this);im.setImageResource(imgs[i]);im.setScaleType(ImageView.ScaleType.FIT_CENTER);card.addView(im,new LinearLayout.LayoutParams(0,0,1));
        TextView n=tv(names[i],15,Color.WHITE);n.setTypeface(null,1);card.addView(n,new LinearLayout.LayoutParams(-1,34));
        card.addView(tv("TOP SPEED  "+speed[i],13,Color.YELLOW),new LinearLayout.LayoutParams(-1,30));
        String lock=unlocked?"✓ UNLOCKED":("🔒 UNLOCK AT STAGE "+req[i]);
        card.addView(tv(lock,12,unlocked?Color.GREEN:Color.LTGRAY),new LinearLayout.LayoutParams(-1,38));
        card.setAlpha(unlocked?1f:.52f); final int idx=i;
        card.setOnClickListener(v->{if(!ProgressStore.carUnlocked(this,idx+1)){Toast.makeText(this,"Complete Stage "+req[idx]+" to unlock",Toast.LENGTH_SHORT).show();return;} selected=idx; for(int j=0;j<row.getChildCount();j++) row.getChildAt(j).setAlpha(j==idx?1f:(ProgressStore.carUnlocked(this,j+1)?.65f:.35f));});
        row.addView(card,new LinearLayout.LayoutParams(0,-1,1));
    }
}
