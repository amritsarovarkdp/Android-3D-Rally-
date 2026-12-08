package com.nokia.mid.appl.rally3d;

import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.io.*;import java.util.*;

public class GameActivity extends Activity {
    GameView game;
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);int stage=getIntent().getIntExtra("SELECTED_TRACK_INDEX",1);int car=getIntent().getIntExtra("SELECTED_CAR_INDEX",1);int speed=getIntent().getIntExtra("CAR_SPEED",70);game=new GameView(this,car,stage,speed,()->finishRace(stage));setContentView(game);}
    void finishRace(int stage){ProgressStore.complete(this,stage);int completed=ProgressStore.completed(this);String unlock="";if(stage==3)unlock="\n\n🚗 Car 2 unlocked!";else if(stage==6)unlock="\n\n🚗 Car 3 unlocked!";else if(stage==9)unlock="\n\n🚗 Car 4 unlocked!";new AlertDialog.Builder(this).setTitle("🏁 STAGE "+stage+" COMPLETE").setMessage("Progress saved: "+completed+"/12"+unlock).setPositiveButton(stage<12?"NEXT STAGE":"FINISH",(d,w)->{if(stage<12){Intent i=new Intent(this,TrackSelectionActivity.class);i.putExtra("SELECTED_CAR_INDEX",game.car);i.putExtra("CAR_SPEED",game.maxSpeed);startActivity(i);}finish();}).setNegativeButton("RACE AGAIN",null).setCancelable(false).show();}
}

class TrackProfile {
    final float[] curve; TrackProfile(float[] c){curve=c;}
    static TrackProfile load(Context c,int stage){
        byte[] data;try{InputStream in=c.getAssets().open(String.format(Locale.US,"tracks/track%02d.bin",stage));ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[512];int n;while((n=in.read(buf))>0)out.write(buf,0,n);data=out.toByteArray();}catch(Exception e){data=new byte[256];}
        int samples=Math.max(48,data.length/4);float[] curve=new float[samples];
        float v=0;for(int i=0;i<samples;i++){int p=(i*3)%Math.max(1,data.length);int raw=(data[p]&255)-128;v=v*.90f+raw/128f*.55f;curve[i]=Math.max(-1.2f,Math.min(1.2f,v));}
        return new TrackProfile(curve);
    }
}

class GameView extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG), text=new Paint(Paint.ANTI_ALIAS_FLAG); final int car,stage,maxSpeed; final Runnable finish;
    Bitmap carBmp,background; TrackProfile profile; float playerX=0,speed=0,offset=0,distance=0; boolean gas=false,brake=false,left=false,right=false; long last; boolean done=false;
    GameView(Context c,int car,int stage,int maxSpeed,Runnable finish){super(c);this.car=Math.max(1,Math.min(4,car));this.stage=Math.max(1,Math.min(12,stage));this.maxSpeed=maxSpeed;this.finish=finish;profile=TrackProfile.load(c,this.stage);carBmp=BitmapFactory.decodeResource(getResources(),new int[]{R.drawable.car_1,R.drawable.car_2,R.drawable.car_3,R.drawable.car_4}[this.car-1]);background=loadBg(c,this.stage);text.setTypeface(Typeface.DEFAULT_BOLD);last=System.currentTimeMillis();setFocusable(true);}
    Bitmap loadBg(Context c,int s){String n=s<=3?"summer":s<=6?"desert":s<=9?"night":"winter";try{return BitmapFactory.decodeStream(c.getAssets().open(n+"/background.png"));}catch(Exception e){return null;}}
    protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),hor=h*.38f;drawSky(c,w,h,hor);float t=(distance/1000f)%1f;int idx=(int)(t*profile.curve.length)%profile.curve.length;float curve=profile.curve[idx];float cx=w/2f+playerX+curve*w*.16f;
        p.setColor(Color.rgb(40,40,40));Path road=new Path();road.moveTo(cx-w*.07f,hor);road.lineTo(cx+w*.07f,hor);road.lineTo(cx+w*.46f,h);road.lineTo(cx-w*.46f,h);road.close();c.drawPath(road,p);
        p.setColor(Color.WHITE);for(int i=0;i<12;i++){float z=((i/12f)+offset)%1f;float y=hor+z*(h-hor);float half= w*(.07f+z*.39f);float len=8+z*34;c.drawRect(cx-half*.025f,y,cx+half*.025f,y+len,p);}p.setColor(Color.YELLOW);c.drawRect(0,hor-3,w,hor,p);
        if(carBmp!=null){float cw=Math.min(w*.40f,300),ch=cw*carBmp.getHeight()/carBmp.getWidth();RectF dst=new RectF(w/2f-cw/2f+playerX*.25f,h-ch-42,w/2f+cw/2f+playerX*.25f,h-42);c.drawBitmap(carBmp,null,dst,p);}
        drawHud(c,w,h);drawControls(c,w,h);update();
    }
    void drawSky(Canvas c,float w,float h,float hor){if(background!=null){Paint b=new Paint(Paint.ANTI_ALIAS_FLAG);b.setAlpha(255);c.drawBitmap(background,null,new RectF(0,0,w,hor),b);}else{p.setColor(Color.rgb(70,130,190));c.drawRect(0,0,w,hor,p);}p.setColor(stage>=7&&stage<=9?Color.rgb(28,48,35):Color.rgb(35,105,35));c.drawRect(0,hor,w,h,p);}
    void drawHud(Canvas c,float w,float h){p.setColor(Color.argb(175,0,0,0));c.drawRect(0,0,w,82,p);text.setColor(Color.WHITE);text.setTextSize(21);c.drawText("STAGE "+stage,18,30,text);text.setTextSize(15);c.drawText("CAR "+car,18,56,text);c.drawText("SPEED "+(int)speed+" / "+maxSpeed,170,30,text);c.drawText("DISTANCE",170,56,text);p.setColor(Color.YELLOW);c.drawRect(260,45,260+(w-430)*Math.min(1,distance/1000f),58,p);text.setColor(Color.WHITE);c.drawText((int)Math.min(100,distance/10f)+"%",w-120,56,text);}
    void drawControls(Canvas c,float w,float h){float y=h-92; p.setColor(Color.argb(165,0,0,0));c.drawCircle(80,y,58,p);c.drawCircle(w-80,y,58,p);c.drawCircle(w/2,y,58,p);text.setTextSize(28);text.setColor(Color.YELLOW);c.drawText("◀",57,y+10,text);c.drawText("▶",w-103,y+10,text);c.drawText("▲",w/2-12,y+10,text);}
    void update(){long now=System.currentTimeMillis();float dt=Math.min(.05f,(now-last)/1000f);last=now;if(gas)speed=Math.min(maxSpeed,speed+55*dt);else speed=Math.max(0,speed-10*dt);if(brake)speed=Math.max(0,speed-95*dt);float steer=(right?1:0)-(left?1:0);playerX+=steer*(120+speed*1.2f)*dt;playerX*=.995f;playerX=Math.max(-getWidth()*.30f,Math.min(getWidth()*.30f,playerX));offset=(offset+speed*dt*.012f)%1f;distance+=speed*dt*.20f;if(distance>=1000&&!done){done=true;postDelayed(finish,120);}invalidate();}
    public boolean onTouchEvent(MotionEvent e){float x=e.getX(),y=e.getY(),w=getWidth(),h=getHeight();if(y<h*.68f)return true;int a=e.getActionMasked();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_MOVE){left=x<w*.25f;right=x>w*.75f;gas=x>w*.38f&&x<w*.62f;}
        else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){left=right=gas=false;}return true;}
}
