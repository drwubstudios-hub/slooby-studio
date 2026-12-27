package com.slooby.studio;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    private final int bg=Color.rgb(13,15,23), panel=Color.rgb(25,29,42), accent=Color.rgb(165,111,255), mint=Color.rgb(99,231,190);
    private final boolean[][] steps=new boolean[8][16];
    private final int[] notes={55,62,65,69,74,77,81,86};
    private final AtomicBoolean playing=new AtomicBoolean(false);
    private Thread sequencer;
    private int bpm=110, currentStep=-1;
    private TextView status, bpmLabel;
    private AudioTrack track;
    private volatile boolean audioReady=false;

    @Override public void onCreate(Bundle b){ super.onCreate(b); getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg); buildUi(); initAudio(); }
    private GradientDrawable shape(int color,int radius){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d; }
    private TextView label(String s,int size,int color){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private void buildUi(){
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(22,28,22,16); root.setBackgroundColor(bg);
        TextView brand=label("slooby studio",27,Color.WHITE); root.addView(brand);
        TextView sub=label("MAKE SOMETHING LOUD.",10,mint); sub.setLetterSpacing(.18f); root.addView(sub);
        LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(0,22,0,16);
        status=label("YOUR NEW IDEA",12,Color.LTGRAY); top.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        Button play=button("▶  PLAY",accent); play.setOnClickListener(v->toggle()); top.addView(play); root.addView(top);
        LinearLayout tempo=new LinearLayout(this); tempo.setGravity(Gravity.CENTER_VERTICAL); tempo.setBackground(shape(panel,22)); tempo.setPadding(16,10,16,10);
        bpmLabel=label("110 BPM",18,Color.WHITE); tempo.addView(bpmLabel,new LinearLayout.LayoutParams(0,-2,1));
        Button minus=button("−",panel), plus=button("+",panel);
        minus.setOnClickListener(v->setBpm(Math.max(60,bpm-1))); plus.setOnClickListener(v->setBpm(Math.min(180,bpm+1)));
        tempo.addView(minus); tempo.addView(plus); root.addView(tempo);
        TextView heading=label("BEAT MAKER",13,Color.WHITE); heading.setPadding(0,24,0,10); root.addView(heading);
        TextView hint=label("Tap the squares to build your loop",11,Color.LTGRAY); root.addView(hint);
        String[] names={"KICK","SNARE","CLAP","HAT","BASS","LEAD","PLUCK","FX"};
        LinearLayout grid=new LinearLayout(this); grid.setOrientation(1); grid.setPadding(0,12,0,0);
        for(int r=0;r<8;r++){
            LinearLayout line=new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=label(names[r],9,r<4?mint:accent); name.setWidth(48); line.addView(name);
            for(int c=0;c<16;c++){ final int rr=r,cc=c; TextView cell=new TextView(this); cell.setText(" "); cell.setBackground(shape(steps[r][c]?accent:(c%4==0?0xff34394e:panel),7)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,35,1); p.setMargins(2,3,2,3); cell.setOnClickListener(v->{steps[rr][cc]=!steps[rr][cc]; cell.setBackground(shape(steps[rr][cc]?accent:(cc%4==0?0xff34394e:panel),7));}); line.addView(cell,p); }
            grid.addView(line);
        }
        root.addView(grid);
        TextView tools=label("QUICK START",13,Color.WHITE); tools.setPadding(0,24,0,10); root.addView(tools);
        LinearLayout cards=new LinearLayout(this);
        cards.addView(tile("＋","New track","Coming next"),new LinearLayout.LayoutParams(0,92,1));
        cards.addView(tile("♫","Melodies","Piano roll next"),new LinearLayout.LayoutParams(0,92,1));
        root.addView(cards);
        TextView foot=label("A tiny studio for big ideas.",11,0xff858ba0); foot.setGravity(Gravity.CENTER); foot.setPadding(0,22,0,0); root.addView(foot);
        setContentView(root);
    }
    private Button button(String s,int color){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(11); b.setAllCaps(false); b.setBackground(shape(color,18)); return b; }
    private View tile(String icon,String title,String desc){ LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setPadding(12,10,8,8); box.setBackground(shape(panel,18)); TextView i=label(icon,19,mint); box.addView(i); box.addView(label(title,12,Color.WHITE)); box.addView(label(desc,9,0xff9298aa)); LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)box.getLayoutParams(); return box; }
    private void setBpm(int n){bpm=n;bpmLabel.setText(bpm+" BPM");}
    private void initAudio(){ try{int rate=44100; int min=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT); track=new AudioTrack(AudioManager.STREAM_MUSIC,rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,rate/4),AudioTrack.MODE_STREAM); audioReady=track.getState()==AudioTrack.STATE_INITIALIZED;}catch(Exception ignored){} }
    private void toggle(){ if(playing.get()){playing.set(false);status.setText("PAUSED · YOUR LOOP");return;} if(!audioReady){status.setText("AUDIO UNAVAILABLE");return;} playing.set(true);status.setText("PLAYING · YOUR LOOP"); sequencer=new Thread(()->{int step=0; while(playing.get()){long start=System.currentTimeMillis(); for(int r=0;r<8;r++) if(steps[r][step]) tone(r,step); currentStep=step; step=(step+1)%16; long wait=60000L/bpm/4; try{Thread.sleep(Math.max(10,wait-(System.currentTimeMillis()-start)));}catch(InterruptedException e){break;}}}); sequencer.start(); }
    private void tone(int row,int step){int rate=44100; double freq=notes[row]*2.0; int count=rate/12; short[] data=new short[count]; for(int i=0;i<count;i++){double env=Math.exp(-i/(rate*(row<4?.055:.18))); double wave=row==0?Math.sin(2*Math.PI*(freq-i*.5)*i/rate):Math.sin(2*Math.PI*freq*i/rate); data[i]=(short)(Math.sin(2*Math.PI*freq*i/rate)*env*5000); } track.write(data,0,data.length); }
    @Override protected void onDestroy(){playing.set(false); if(track!=null){track.pause();track.flush();track.release();} super.onDestroy();}
}
