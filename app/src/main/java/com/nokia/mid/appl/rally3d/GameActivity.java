
package com.nokia.mid.appl.rally3d;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.util.*;

public class GameActivity extends Activity implements SensorEventListener {

    GameView game;
    SensorManager sensorManager;
    Sensor accelerometer;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(1024, 1024);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER);

        int stage = getIntent().getIntExtra("SELECTED_TRACK_INDEX", 1);
        int car = getIntent().getIntExtra("SELECTED_CAR_INDEX", 1);
        int speed = getIntent().getIntExtra("CAR_SPEED", 70);

        game = new GameView(this, car, stage, speed,
                () -> finishRace(stage));

        setContentView(game);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer != null) {
            sensorManager.registerListener(
                    this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (game != null) {
            game.setTilt(event.values[0]);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    void finishRace(int stage) {
        ProgressStore.complete(this, stage);

        int completed = ProgressStore.completed(this);
        String unlock = "";

        if (stage == 3) unlock = "\n\nCar 2 unlocked!";
        else if (stage == 6) unlock = "\n\nCar 3 unlocked!";
        else if (stage == 9) unlock = "\n\nCar 4 unlocked!";

        new AlertDialog.Builder(this)
                .setTitle("STAGE " + stage + " COMPLETE")
                .setMessage("Progress saved: " + completed + "/12" + unlock)
                .setPositiveButton(stage < 12 ? "NEXT STAGE" : "FINISH",
                        (d, w) -> {
                            if (stage < 12) {
                                Intent i = new Intent(this,
                                        TrackSelectionActivity.class);
                                i.putExtra("SELECTED_CAR_INDEX", game.car);
                                i.putExtra("CAR_SPEED", game.maxSpeed);
                                startActivity(i);
                            }
                            finish();
                        })
                .setNegativeButton("RACE AGAIN", null)
                .setCancelable(false)
                .show();
    }
}

class TrackProfile {
    final float[] curve;

    TrackProfile(float[] c) {
        curve = c;
    }

    static TrackProfile load(Context c, int stage) {
        byte[] data;

        try {
            InputStream in = c.getAssets().open(
                    String.format(Locale.US, "tracks/track%02d.bin", stage));

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[512];
            int n;

            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);

            data = out.toByteArray();
            in.close();

        } catch (Exception e) {
            data = new byte[256];
        }

        int samples = Math.max(48, data.length / 4);
        float[] curve = new float[samples];
        float v = 0;

        for (int i = 0; i < samples; i++) {
            int pos = (i * 3) % Math.max(1, data.length);
            int raw = (data[pos] & 255) - 128;
            v = v * .90f + raw / 128f * .55f;
            curve[i] = Math.max(-1.2f, Math.min(1.2f, v));
        }

        return new TrackProfile(curve);
    }
}

class GameView extends View {

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    final int car, stage, maxSpeed;
    final Runnable finish;

    Bitmap carBmp, background;
    TrackProfile profile;

    float playerX = 0;
    float speed = 0;
    float offset = 0;
    float distance = 0;
    float tilt = 0;

    boolean gas = false;
    boolean brake = false;
    boolean done = false;

    // One Time Stone in every stage
    final float stonePosition = 450f;
    final float stoneStart = 430f;
    final float stoneEnd = 470f;

    boolean stoneTimerStarted = false;
    boolean stoneTimerFinished = false;
    long stoneStartTime = 0;
    long stoneElapsed = 0;

    // Roadside direction man
    final float manPosition = 700f;

    long last;

    GameView(Context c, int car, int stage,
             int maxSpeed, Runnable finish) {

        super(c);

        this.car = Math.max(1, Math.min(4, car));
        this.stage = Math.max(1, Math.min(12, stage));
        this.maxSpeed = maxSpeed;
        this.finish = finish;

        profile = TrackProfile.load(c, this.stage);

        Bitmap original = BitmapFactory.decodeResource(
                getResources(),
                new int[]{
                        R.drawable.car_1,
                        R.drawable.car_2,
                        R.drawable.car_3,
                        R.drawable.car_4
                }[this.car - 1]);

        // Crop top-right section of the car sprite sheet
        if (original != null) {
            int cropX = original.getWidth() / 2;
            int cropW = original.getWidth() - cropX;
            int cropH = original.getHeight() / 3;

            carBmp = Bitmap.createBitmap(
                    original, cropX, 0, cropW, cropH);

            original.recycle();
        }

        background = loadBg(c, this.stage);

        text.setTypeface(Typeface.DEFAULT_BOLD);
        last = System.currentTimeMillis();
        setFocusable(true);
    }

    Bitmap loadBg(Context c, int s) {
        String n = s <= 3 ? "summer" :
                   s <= 6 ? "desert" :
                   s <= 9 ? "night" : "winter";

        try {
            return BitmapFactory.decodeStream(
                    c.getAssets().open(n + "/background.png"));
        } catch (Exception e) {
            return null;
        }
    }

    void setTilt(float value) {
        float v = value;

        if (Math.abs(v) < 0.35f) v = 0;

        tilt = tilt * .75f + v * .25f;
        tilt = Math.max(-3f, Math.min(3f, tilt));
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);

        float w = getWidth();
        float h = getHeight();
        float horizon = h * .38f;

        drawSky(c, w, h, horizon);

        float t = (distance / 1000f) % 1f;
        int idx = (int) (t * profile.curve.length)
                % profile.curve.length;

        float curve = profile.curve[idx];
        float cx = w / 2f + playerX + curve * w * .16f;

        // Road
        p.setColor(Color.rgb(40, 40, 40));

        Path road = new Path();
        road.moveTo(cx - w * .07f, horizon);
        road.lineTo(cx + w * .07f, horizon);
        road.lineTo(cx + w * .46f, h);
        road.lineTo(cx - w * .46f, h);
        road.close();

        c.drawPath(road, p);

        // Road markings
        p.setColor(Color.WHITE);

        for (int i = 0; i < 12; i++) {
            float z = ((i / 12f) + offset) % 1f;
            float y = horizon + z * (h - horizon);
            float half = w * (.07f + z * .39f);
            float len = 8 + z * 34;

            c.drawRect(
                    cx - half * .025f, y,
                    cx + half * .025f, y + len, p);
        }

        p.setColor(Color.YELLOW);
        c.drawRect(0, horizon - 3, w, horizon, p);

        // Time Stone
        drawTimeStone(c, cx, horizon, w, h);

        // Roadside direction man
        drawDirectionMan(c, cx, horizon, w, h);

        // Player car
        if (carBmp != null) {
            float cw = Math.min(w * .40f, 300);
            float ch = cw * carBmp.getHeight() / carBmp.getWidth();

            RectF dst = new RectF(
                    w / 2f - cw / 2f + playerX * .25f,
                    h - ch - 125,
                    w / 2f + cw / 2f + playerX * .25f,
                    h - 125);

            c.drawBitmap(carBmp, null, dst, p);
        }

        drawHud(c, w, h);
        drawControls(c, w, h);

        update();
    }

    void drawSky(Canvas c, float w, float h, float horizon) {
        if (background != null) {
            Paint b = new Paint(Paint.ANTI_ALIAS_FLAG);
            c.drawBitmap(background, null,
                    new RectF(0, 0, w, horizon), b);
        } else {
            p.setColor(Color.rgb(70, 130, 190));
            c.drawRect(0, 0, w, horizon, p);
        }

        p.setColor(stage >= 7 && stage <= 9
                ? Color.rgb(28, 48, 35)
                : Color.rgb(35, 105, 35));

        c.drawRect(0, horizon, w, h, p);
    }

    // Draw one stone on the road
    void drawTimeStone(Canvas c, float cx,
                       float horizon, float w, float h) {

        float remaining = stonePosition - distance;

        if (remaining < 0 || remaining > 250) return;

        float z = 1f - remaining / 250f;
        float y = horizon + z * (h - horizon) * .80f;
        float size = 8 + z * 35;

        float x = cx + (w * .12f * z);

        p.setColor(Color.rgb(100, 100, 100));

        Path stone = new Path();
        stone.moveTo(x - size, y);
        stone.lineTo(x - size * .65f, y - size);
        stone.lineTo(x + size * .35f, y - size * 1.2f);
        stone.lineTo(x + size, y - size * .35f);
        stone.lineTo(x + size * .65f, y + size * .25f);
        stone.close();

        c.drawPath(stone, p);

        p.setColor(Color.LTGRAY);
        c.drawCircle(x - size * .25f, y - size * .55f,
                size * .18f, p);
    }

    // Draw a person standing beside the road
    void drawDirectionMan(Canvas c, float cx,
                          float horizon, float w, float h) {

        float remaining = manPosition - distance;

        if (remaining < 0 || remaining > 300) return;

        float z = 1f - remaining / 300f;
        float y = horizon + z * (h - horizon) * .78f;
        float size = 8 + z * 42;

        float x = cx + w * (.12f + z * .37f);

        // Head
        p.setColor(Color.rgb(220, 170, 120));
        c.drawCircle(x, y - size * 2.1f, size * .32f, p);

        // Body
        p.setColor(Color.rgb(220, 40, 35));
        c.drawRect(x - size * .30f, y - size * 1.8f,
                x + size * .30f, y - size * .65f, p);

        // Legs
        p.setColor(Color.DKGRAY);
        c.drawLine(x, y - size * .65f,
                x - size * .30f, y, p);
        c.drawLine(x, y - size * .65f,
                x + size * .30f, y, p);

        // Pointing arm
        p.setColor(Color.rgb(220, 170, 120));
        p.setStrokeWidth(Math.max(2, size * .15f));
        c.drawLine(x, y - size * 1.5f,
                x + size * .9f, y - size * 1.9f, p);
        p.setStrokeWidth(1);
    }

    void drawHud(Canvas c, float w, float h) {
        p.setColor(Color.argb(175, 0, 0, 0));
        c.drawRect(0, 0, w, 110, p);

        text.setColor(Color.WHITE);
        text.setTextSize(19);

        c.drawText("STAGE " + stage, 15, 28, text);
        c.drawText("CAR " + car, 15, 55, text);

        c.drawText("SPEED " + (int) speed + "/" + maxSpeed,
                15, 82, text);

        p.setColor(Color.YELLOW);
        c.drawRect(15, 94,
                15 + (w - 30) * Math.min(1, distance / 1000f),
                101, p);

        text.setTextSize(14);
        text.setColor(Color.WHITE);

        c.drawText((int) Math.min(100, distance / 10f) + "%",
                w - 55, 82, text);

        // Time Stone result
        if (stoneTimerStarted && !stoneTimerFinished) {
            long elapsed = System.currentTimeMillis() - stoneStartTime;

            text.setTextSize(18);
            text.setColor(Color.YELLOW);
            c.drawText("STONE TIME: " +
                    String.format(Locale.US, "%.2f sec", elapsed / 1000f),
                    15, 135, text);
        }

        if (stoneTimerFinished) {
            text.setTextSize(20);
            text.setColor(Color.GREEN);

            c.drawText("STONE CROSS TIME: " +
                    String.format(Locale.US, "%.2f sec",
                            stoneElapsed / 1000f),
                    15, 135, text);
        }
    }

    void drawControls(Canvas c, float w, float h) {
        float y = h - 85;

        p.setColor(Color.argb(190, 0, 0, 0));

        c.drawCircle(w * .25f, y, 55, p);
        c.drawCircle(w * .75f, y, 55, p);

        text.setTextSize(19);
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.CENTER);

        c.drawText("BRAKE", w * .25f, y + 7, text);
        c.drawText("GAS", w * .75f, y + 7, text);

        text.setTextAlign(Paint.Align.LEFT);
    }

    void update() {
        long now = System.currentTimeMillis();
        float dt = Math.min(.05f, (now - last) / 1000f);
        last = now;

        // Accelerator
        if (gas) {
            speed = Math.min(maxSpeed, speed + 55 * dt);
        } else {
            speed = Math.max(0, speed - 10 * dt);
        }

        // Brake
        if (brake) {
            speed = Math.max(0, speed - 95 * dt);
        }

        // Tilt steering
        float steer = tilt / 3f;

        playerX += steer * (120 + speed * 1.2f) * dt;
        playerX *= .995f;

        playerX = Math.max(-getWidth() * .30f,
                Math.min(getWidth() * .30f, playerX));

        offset = (offset + speed * dt * .012f) % 1f;
        distance += speed * dt * .20f;

        // Time Stone timer starts and stops once per stage
        if (!stoneTimerStarted && distance >= stoneStart) {
            stoneTimerStarted = true;
            stoneStartTime = System.currentTimeMillis();
        }

        if (stoneTimerStarted && !stoneTimerFinished
                && distance >= stoneEnd) {
            stoneElapsed = System.currentTimeMillis() - stoneStartTime;
            stoneTimerFinished = true;
        }

        if (distance >= 1000 && !done) {
            done = true;
            postDelayed(finish, 120);
        }

        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int skip = -1;

        if (action == MotionEvent.ACTION_UP ||
            action == MotionEvent.ACTION_POINTER_UP ||
            action == MotionEvent.ACTION_CANCEL) {
            skip = e.getActionIndex();
        }

        gas = false;
        brake = false;

        if (action != MotionEvent.ACTION_CANCEL) {
            float w = getWidth();
            float h = getHeight();

            for (int i = 0; i < e.getPointerCount(); i++) {
                if (i == skip) continue;

                float x = e.getX(i);
                float y = e.getY(i);

                if (y > h * .78f) {
                    if (x > w * .55f) gas = true;
                    if (x < w * .45f) brake = true;
                }
            }
        }

        return true;
    }
}
