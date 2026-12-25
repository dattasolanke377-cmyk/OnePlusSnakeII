package com.oneplus.snake;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.content.SharedPreferences;
import java.util.*;

public class MainActivity extends Activity {
    GameView game;
    TextView score, best, status;
    Button start, pause, restart;
    SharedPreferences prefs;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("snake", MODE_PRIVATE);
        getWindow().setFlags(1024,1024);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(18,18,18,12);
        root.setBackgroundColor(Color.rgb(20,39,20));

        TextView title = new TextView(this);
        title.setText("ONEPLUS  •  SNAKE II");
        title.setTextColor(Color.rgb(220,240,160));
        title.setTextSize(22); title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        root.addView(title,new LinearLayout.LayoutParams(-1,55));

        LinearLayout stats = new LinearLayout(this);
        stats.setGravity(Gravity.CENTER);
        score = stat("SCORE  0"); best = stat("BEST  "+prefs.getInt("best",0));
        stats.addView(score,new LinearLayout.LayoutParams(0,48,1));
        stats.addView(best,new LinearLayout.LayoutParams(0,48,1));
        root.addView(stats);

        game = new GameView(this);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1,0,1);
        gp.setMargins(0,6,0,10); root.addView(game,gp);

        status = stat("READY"); root.addView(status,new LinearLayout.LayoutParams(-1,35));
        LinearLayout actions = new LinearLayout(this); actions.setGravity(Gravity.CENTER);
        start = button("START"); pause = button("PAUSE"); restart = button("RESTART");
        actions.addView(start); actions.addView(pause); actions.addView(restart);
        root.addView(actions);

        TextView hint = new TextView(this);
        hint.setText("SWIPE TO TURN  •  TUNNELS ON  •  AVOID YOUR TAIL");
        hint.setTextColor(Color.rgb(180,205,115)); hint.setTextSize(10);
        hint.setGravity(Gravity.CENTER); hint.setPadding(0,14,0,2);
        root.addView(hint);
        setContentView(root);

        start.setOnClickListener(v -> { game.start(); status.setText("PLAYING"); });
        pause.setOnClickListener(v -> { game.pause(); status.setText(game.paused ? "PAUSED" : "PLAYING"); });
        restart.setOnClickListener(v -> { game.reset(); status.setText("READY"); });
    }
    TextView stat(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.rgb(35,65,25));t.setTextSize(14);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.MONOSPACE,1);t.setBackgroundColor(Color.rgb(155,188,15));return t;}
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setTextColor(Color.rgb(225,240,170));b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(48,78,38)));return b;}
    void updateStats(int s,int b){score.setText("SCORE  "+s);best.setText("BEST  "+b);}
    void gameOver(int s){status.setText("GAME OVER  •  SCORE "+s);}

    class GameView extends View {
        final int GREEN=Color.rgb(155,188,15), DARK=Color.rgb(38,65,25), HEAD=Color.rgb(20,48,18);
        final int COLS=20, ROWS=24;
        ArrayList<Point> snake=new ArrayList<>();
        Point food=new Point(12,10);
        int dx=1,dy=0,scoreValue=0,bestValue;
        boolean running=false,paused=false,dead=false;
        float cell,ox,oy,downX,downY;
        Paint p=new Paint(); Handler handler=new Handler();
        Runnable loop=new Runnable(){public void run(){if(running&&!paused&&!dead){step();invalidate();handler.postDelayed(this,Math.max(65,145-scoreValue/5*7));}}};

        GameView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);bestValue=prefs.getInt("best",0);reset();}
        void reset(){handler.removeCallbacks(loop);snake.clear();snake.add(new Point(7,12));snake.add(new Point(6,12));snake.add(new Point(5,12));dx=1;dy=0;scoreValue=0;running=false;paused=false;dead=false;placeFood();updateStats(scoreValue,bestValue);invalidate();}
        void start(){if(dead)reset();if(!running){running=true;paused=false;handler.removeCallbacks(loop);handler.post(loop);}else if(paused){paused=false;handler.post(loop);}invalidate();}
        void pause(){if(running&&!dead){paused=!paused;if(paused)handler.removeCallbacks(loop);else handler.post(loop);}invalidate();}
        void placeFood(){Random r=new Random();do{food.set(r.nextInt(COLS),r.nextInt(ROWS));}while(contains(food.x,food.y));}
        boolean contains(int x,int y){for(Point q:snake)if(q.x==x&&q.y==y)return true;return false;}
        void step(){
            Point h=snake.get(0);int nx=h.x+dx,ny=h.y+dy;
            if(nx<0)nx=COLS-1;if(nx>=COLS)nx=0;if(ny<0)ny=ROWS-1;if(ny>=ROWS)ny=0;
            boolean eating=nx==food.x&&ny==food.y;
            int limit=snake.size()-(eating?0:1);
            for(int i=0;i<limit;i++){Point q=snake.get(i);if(q.x==nx&&q.y==ny){die();return;}}
            snake.add(0,new Point(nx,ny));
            if(eating){scoreValue+=10;bestValue=Math.max(bestValue,scoreValue);prefs.edit().putInt("best",bestValue).apply();placeFood();updateStats(scoreValue,bestValue);}
            else snake.remove(snake.size()-1);
        }
        void die(){dead=true;running=false;handler.removeCallbacks(loop);gameOver(scoreValue);invalidate();}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){cell=Math.min(w/(float)COLS,h/(float)ROWS);ox=(w-COLS*cell)/2;oy=(h-ROWS*cell)/2;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);c.drawColor(GREEN);p.setColor(Color.argb(35,30,60,10));p.setStrokeWidth(1);
            for(int x=0;x<=COLS;x++)c.drawLine(ox+x*cell,oy,ox+x*cell,oy+ROWS*cell,p);
            for(int y=0;y<=ROWS;y++)c.drawLine(ox,oy+y*cell,ox+COLS*cell,oy+y*cell,p);
            p.setColor(DARK);c.drawRect(ox,oy,ox+COLS*cell,oy+ROWS*cell,p);
            p.setColor(GREEN);c.drawRect(ox+2,oy+2,ox+COLS*cell-2,oy+ROWS*cell-2,p);
            p.setColor(DARK);c.drawRect(ox+food.x*cell+cell*.2f,oy+food.y*cell+cell*.2f,ox+(food.x+1)*cell-cell*.2f,oy+(food.y+1)*cell-cell*.2f,p);
            for(int i=snake.size()-1;i>=0;i--){Point q=snake.get(i);p.setColor(i==0?HEAD:DARK);float pad=cell*.09f;c.drawRect(ox+q.x*cell+pad,oy+q.y*cell+pad,ox+(q.x+1)*cell-pad,oy+(q.y+1)*cell-pad,p);}
            if(!running){p.setColor(Color.rgb(30,55,15));p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));p.setTextSize(cell*1.25f);String label=dead?"GAME OVER":(paused?"PAUSED":"ONEPLUS SNAKE II");c.drawText(label,getWidth()/2f,getHeight()/2f,p);p.setTextSize(cell*.65f);if(!dead)c.drawText(paused?"TAP START TO RESUME":"TAP START TO PLAY",getWidth()/2f,getHeight()/2f+cell*1.6f,p);}
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP){float ax=e.getX()-downX,ay=e.getY()-downY;if(Math.max(Math.abs(ax),Math.abs(ay))>18){if(Math.abs(ax)>Math.abs(ay)){if(ax>0&&dx!=-1){dx=1;dy=0;}else if(ax<0&&dx!=1){dx=-1;dy=0;}}else{if(ay>0&&dy!=-1){dx=0;dy=1;}else if(ay<0&&dy!=1){dx=0;dy=-1;}}if(!running&&!dead)start();}return true;}return true;
        }
    }
}