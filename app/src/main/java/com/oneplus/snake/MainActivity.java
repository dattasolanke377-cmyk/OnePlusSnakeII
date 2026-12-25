package com.oneplus.snake;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.widget.FrameLayout;
import android.content.SharedPreferences;
import java.util.*;

public class MainActivity extends Activity {
    GameView game;
    TextView score, best, status;
    SharedPreferences prefs;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("snake",MODE_PRIVATE);
        getWindow().setFlags(1024,1024);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);
        root.setPadding(14,14,14,10);root.setBackgroundColor(Color.rgb(20,39,20));
        ImageView logo=new ImageView(this);logo.setImageResource(com.oneplus.snake.R.drawable.game_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams=new LinearLayout.LayoutParams(112,112);
        logoParams.gravity=Gravity.CENTER;root.addView(logo,logoParams);
        TextView title=new TextView(this);title.setText("ONEPLUS  •  SNAKE XENZIA");
        title.setTextColor(Color.rgb(220,240,160));title.setTextSize(18);
        title.setGravity(Gravity.CENTER);title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        root.addView(title,new LinearLayout.LayoutParams(-1,38));
        LinearLayout stats=new LinearLayout(this);stats.setGravity(Gravity.CENTER);
        score=stat("SCORE  0");best=stat("BEST  "+prefs.getInt("best",0));
        stats.addView(score,new LinearLayout.LayoutParams(0,44,1));
        stats.addView(best,new LinearLayout.LayoutParams(0,44,1));root.addView(stats);
        game=new GameView(this);
        LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,0,1);
        gp.setMargins(0,6,0,8);root.addView(game,gp);
        status=stat("READY");root.addView(status,new LinearLayout.LayoutParams(-1,32));
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);
        Button start=button("START"),pause=button("PAUSE"),restart=button("RESTART");
        actions.addView(start);actions.addView(pause);actions.addView(restart);root.addView(actions);
        TextView hint=new TextView(this);
        hint.setText("TOUCH ANY DIRECTION  •  360° STEERING  •  TUNNELS ON");
        hint.setTextColor(Color.rgb(180,205,115));hint.setTextSize(10);
        hint.setGravity(Gravity.CENTER);hint.setPadding(0,12,0,2);root.addView(hint);
        // Show an arcade-style welcome screen before entering the game.
        LinearLayout intro=new LinearLayout(this);
        intro.setOrientation(LinearLayout.VERTICAL);
        intro.setGravity(Gravity.CENTER);
        intro.setPadding(24,30,24,30);
        intro.setBackgroundColor(Color.rgb(10,24,8));
        ImageView introLogo=new ImageView(this);
        introLogo.setImageResource(com.oneplus.snake.R.drawable.game_logo);
        introLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams introLogoParams=new LinearLayout.LayoutParams(210,210);
        introLogoParams.gravity=Gravity.CENTER;
        intro.addView(introLogo,introLogoParams);
        TextView introTitle=new TextView(this);
        introTitle.setText("ONEPLUS SNAKE II");
        introTitle.setTextColor(Color.rgb(190,235,55));
        introTitle.setTextSize(26);
        introTitle.setGravity(Gravity.CENTER);
        introTitle.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        intro.addView(introTitle);
        TextView introSub=new TextView(this);
        introSub.setText("THE CLASSIC SNAKE ARCADE\n360° TOUCH • GROW • SURVIVE");
        introSub.setTextColor(Color.rgb(190,215,135));
        introSub.setTextSize(13);
        introSub.setGravity(Gravity.CENTER);
        introSub.setPadding(0,18,0,28);
        intro.addView(introSub);
        Button enter=button("▶  PLAY GAME");
        enter.setTextSize(16);
        LinearLayout.LayoutParams enterParams=new LinearLayout.LayoutParams(-1,58);
        enterParams.setMargins(22,10,22,10);
        intro.addView(enter,enterParams);
        TextView introFooter=new TextView(this);
        introFooter.setText("OFFLINE ARCADE EXPERIENCE");
        introFooter.setTextColor(Color.rgb(130,165,75));
        introFooter.setTextSize(10);
        introFooter.setGravity(Gravity.CENTER);
        intro.addView(introFooter);
        setContentView(intro);
        enter.setOnClickListener(v->{setContentView(root);game.start();status.setText("PLAYING");});
        start.setOnClickListener(v->{game.start();status.setText("PLAYING");});
        pause.setOnClickListener(v->{game.pause();status.setText(game.paused?"PAUSED":"PLAYING");});
        restart.setOnClickListener(v->{game.reset();status.setText("READY");});
    }
    TextView stat(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.rgb(35,65,25));t.setTextSize(14);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.MONOSPACE,1);t.setBackgroundColor(Color.rgb(155,188,15));return t;}
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setTextColor(Color.rgb(225,240,170));b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(48,78,38)));return b;}
    void updateStats(int s,int b){score.setText("SCORE  "+s);best.setText("BEST  "+b);}
    void gameOver(int s){status.setText("GAME OVER  •  SCORE "+s);}

    class GameView extends View {
        final int LCD=Color.rgb(155,188,15),INK=Color.rgb(38,65,25),HEAD=Color.rgb(20,48,18);
        final int COLS=20,ROWS=24;
        ArrayList<PointF> body=new ArrayList<>();
        PointF food=new PointF();
        float cell,ox,oy,bw,bh,headX,headY,angle=0,speed=4.0f,segmentGap=0;
        int scoreValue=0,bestValue;
        boolean running=false,paused=false,dead=false;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Handler handler=new Handler();Random random=new Random();
        Runnable loop=new Runnable(){public void run(){if(running&&!paused&&!dead){step();invalidate();handler.postDelayed(this,Math.max(35,75-scoreValue/50*3));}}};
        GameView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);bestValue=prefs.getInt("best",0);}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){
            cell=Math.min(w/(float)COLS,h/(float)ROWS);bw=COLS*cell;bh=ROWS*cell;
            ox=(w-bw)/2;oy=(h-bh)/2;segmentGap=cell*.72f;
            if(body.isEmpty())reset();
        }
        void reset(){
            handler.removeCallbacks(loop);body.clear();scoreValue=0;angle=0;
            headX=ox+bw*.43f;headY=oy+bh*.5f;
            for(int i=0;i<5;i++)body.add(new PointF(headX-i*segmentGap,headY));
            running=false;paused=false;dead=false;placeFood();updateStats(0,bestValue);invalidate();
        }
        void start(){if(dead)reset();if(!running||paused){running=true;paused=false;handler.removeCallbacks(loop);handler.post(loop);}invalidate();}
        void pause(){if(running&&!dead){paused=!paused;if(paused)handler.removeCallbacks(loop);else handler.post(loop);}invalidate();}
        void placeFood(){
            food.set(ox+cell*(1+random.nextInt(COLS-2)),oy+cell*(1+random.nextInt(ROWS-2)));
        }
        void step(){
            headX+=Math.cos(angle)*speed;headY+=Math.sin(angle)*speed;
            if(headX<ox)headX=ox+bw;if(headX>=ox+bw)headX=ox;
            if(headY<oy)headY=oy+bh;if(headY>=oy+bh)headY=oy;
            PointF previous=body.get(0);body.set(0,new PointF(headX,headY));
            for(int i=1;i<body.size();i++){
                PointF cur=body.get(i),lead=body.get(i-1);
                float dx=lead.x-cur.x,dy=lead.y-cur.y;
                float d=(float)Math.hypot(dx,dy);
                if(d>segmentGap){cur.x+=dx/d*(d-segmentGap);cur.y+=dy/d*(d-segmentGap);}
            }
            for(int i=5;i<body.size();i++){PointF q=body.get(i);if(Math.hypot(headX-q.x,headY-q.y)<cell*.48f){die();return;}}
            if(Math.hypot(headX-food.x,headY-food.y)<cell*.62f){
                scoreValue+=10;bestValue=Math.max(bestValue,scoreValue);
                prefs.edit().putInt("best",bestValue).apply();
                PointF tail=body.get(body.size()-1);body.add(new PointF(tail.x,tail.y));
                placeFood();updateStats(scoreValue,bestValue);
            }
        }
        void die(){dead=true;running=false;handler.removeCallbacks(loop);gameOver(scoreValue);invalidate();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);c.drawColor(LCD);
            p.setColor(Color.argb(32,30,60,10));p.setStrokeWidth(1);
            for(int x=0;x<=COLS;x++)c.drawLine(ox+x*cell,oy,ox+x*cell,oy+bh,p);
            for(int y=0;y<=ROWS;y++)c.drawLine(ox,oy+y*cell,ox+bw,oy+y*cell,p);
            p.setColor(INK);c.drawRect(ox,oy,ox+bw,oy+bh,p);
            p.setColor(LCD);c.drawRect(ox+2,oy+2,ox+bw-2,oy+bh-2,p);
            p.setColor(INK);c.drawCircle(food.x,food.y,cell*.27f,p);
            for(int i=body.size()-1;i>=0;i--){PointF q=body.get(i);p.setColor(i==0?HEAD:INK);c.drawCircle(q.x,q.y,i==0?cell*.38f:cell*.34f,p);}
            if(!running){p.setColor(Color.rgb(30,55,15));p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));p.setTextSize(cell*1.15f);
                c.drawText(dead?"GAME OVER":(paused?"PAUSED":"SNAKE XENZIA"),getWidth()/2f,getHeight()/2f,p);
                p.setTextSize(cell*.58f);if(!dead)c.drawText("TOUCH + DRAG TO STEER",getWidth()/2f,getHeight()/2f+cell*1.5f,p);}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN||e.getAction()==MotionEvent.ACTION_MOVE){
                float tx=e.getX(),ty=e.getY();
                float dx=tx-headX,dy=ty-headY;
                if(Math.hypot(dx,dy)>cell*.35f)angle=(float)Math.atan2(dy,dx);
                if(e.getAction()==MotionEvent.ACTION_DOWN&&!running&&!dead)start();
                return true;
            }
            return true;
        }
    }
}