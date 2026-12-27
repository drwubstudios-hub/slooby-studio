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
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    private final int bg=Color.rgb(13,15,23), panel=Color.rgb(25,29,42), accent=Color.rgb(165,111,255), mint=Color.rgb(99,231,190);
    private final boolean[][] steps=new boolean[8][16];
    private final String[] names={"KICK","SNARE","CLAP","HAT","SUB","LEAD","PLUCK","FX"};
    private final AtomicBoolean playing=new AtomicBoolean(false);
    private Thread sequencer;
    private volatile int bpm=110;
    private TextView status,bpmLabel,playButton;
    private AudioTrack track;
    private boolean audioReady=false;
    private final Random random=new Random();
    private android.content.SharedPreferences projectStore;
    private static final String PROJECT_KEY="current_pattern_v1";

    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);projectStore=getSharedPreferences("slooby_projects",MODE_PRIVATE);if(!loadProject())seedBeat();initAudio();buildUi();}
    private void seedBeat(){for(int i=0;i<16;i+=4)steps[0][i]=true;steps[1][4]=true;steps[1][12]=true;for(int i=0;i<16;i+=2)steps[3][i]=true;}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(20,24,20,20);scroll.addView(root);
        root.addView(label("slooby studio",27,Color.WHITE));
        TextView sub=label("MAKE SOMETHING LOUD.",10,mint);sub.setLetterSpacing(.18f);root.addView(sub);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(0,22,0,16);
        status=label("YOUR FIRST LOOP",11,Color.LTGRAY);top.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        playButton=label("▶  PLAY",13,Color.WHITE);playButton.setGravity(Gravity.CENTER);playButton.setPadding(20,12,20,12);playButton.setBackground(shape(accent,18));playButton.setOnClickListener(v->toggle());top.addView(playButton);root.addView(top);
        LinearLayout tempo=new LinearLayout(this);tempo.setGravity(Gravity.CENTER_VERTICAL);tempo.setBackground(shape(panel,20));tempo.setPadding(16,9,12,9);
        bpmLabel=label("110 BPM",18,Color.WHITE);tempo.addView(bpmLabel,new LinearLayout.LayoutParams(0,-2,1));
        Button minus=button("−",panel),plus=button("+",panel);minus.setOnClickListener(v->setBpm(Math.max(60,bpm-1)));plus.setOnClickListener(v->setBpm(Math.min(180,bpm+1)));tempo.addView(minus);tempo.addView(plus);root.addView(tempo);
        TextView heading=label("BEAT MAKER",13,Color.WHITE);heading.setPadding(0,24,0,6);root.addView(heading);
        root.addView(label("Tap squares to switch sounds on and off.",11,0xffa7adbf));
        LinearLayout grid=new LinearLayout(this);grid.setOrientation(1);grid.setPadding(0,12,0,0);
        for(int r=0;r<8;r++){LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);TextView name=label(names[r],9,r<4?mint:accent);name.setWidth(45);line.addView(name);
            for(int c=0;c<16;c++){final int rr=r,cc=c;TextView cell=new TextView(this);cell.setBackground(shape(cellColor(r,c),6));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,34,1);p.setMargins(2,3,2,3);cell.setOnClickListener(v->{steps[rr][cc]=!steps[rr][cc];cell.setBackground(shape(cellColor(rr,cc),6));saveProject();});line.addView(cell,p);}grid.addView(line);}
        root.addView(grid);
        LinearLayout actions=new LinearLayout(this);actions.setPadding(0,12,0,0);
        Button clear=button("CLEAR",panel),starter=button("STARTER BEAT",panel),save=button("SAVE",panel);
        clear.setOnClickListener(v->{for(int r=0;r<8;r++)for(int c=0;c<16;c++)steps[r][c]=false;saveProject();buildUi();});
        starter.setOnClickListener(v->{for(int r=0;r<8;r++)for(int c=0;c<16;c++)steps[r][c]=false;seedBeat();saveProject();buildUi();});
        save.setOnClickListener(v->{saveProject();status.setText("SAVED ON THIS PHONE");});
        actions.addView(clear,new LinearLayout.LayoutParams(0,-2,1));actions.addView(starter,new LinearLayout.LayoutParams(0,-2,1));actions.addView(save,new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
        TextView quick=label("MADE FOR QUICK IDEAS",11,mint);quick.setPadding(0,24,0,5);root.addView(quick);
        root.addView(label("Melodies, bass design, vocal toys and glitch tools are next.",11,0xff9298aa));
        TextView foot=label("A tiny studio for big ideas.",11,0xff777f94);foot.setGravity(Gravity.CENTER);foot.setPadding(0,24,0,0);root.addView(foot);
        setContentView(scroll);
    }
    private int cellColor(int r,int c){return steps[r][c]?accent:(c%4==0?0xff34394e:panel);}
    private Button button(String s,int color){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(10);b.setAllCaps(false);b.setBackground(shape(color,16));return b;}
    private void setBpm(int n){bpm=n;bpmLabel.setText(bpm+" BPM");saveProject();}
    private void saveProject(){StringBuilder data=new StringBuilder();data.append(bpm).append("|");for(int r=0;r<8;r++)for(int c=0;c<16;c++)data.append(steps[r][c]?'1':'0');projectStore.edit().putString(PROJECT_KEY,data.toString()).apply();}
    private boolean loadProject(){try{String data=projectStore.getString(PROJECT_KEY,null);if(data==null)return false;String[] parts=data.split("\\|");if(parts.length!=2||parts[1].length()!=128)return false;bpm=Math.max(60,Math.min(180,Integer.parseInt(parts[0])));for(int r=0;r<8;r++)for(int c=0;c<16;c++)steps[r][c]=parts[1].charAt(r*16+c)=='1';return true;}catch(Exception ignored){return false;}}
    private void initAudio(){try{int rate=44100;int min=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);track=new AudioTrack(AudioManager.STREAM_MUSIC,rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,rate/2),AudioTrack.MODE_STREAM);audioReady=track.getState()==AudioTrack.STATE_INITIALIZED;}catch(Exception ignored){audioReady=false;}}
    private void toggle(){if(playing.get()){playing.set(false);if(track!=null)track.pause();status.setText("PAUSED · YOUR LOOP");playButton.setText("▶  PLAY");return;}if(!audioReady){status.setText("AUDIO UNAVAILABLE");return;}playing.set(true);track.play();status.setText("PLAYING · YOUR LOOP");playButton.setText("Ⅱ  STOP");sequencer=new Thread(()->{int step=0;while(playing.get()){long start=System.nanoTime();for(int r=0;r<8&&playing.get();r++)if(steps[r][step])playSound(r);step=(step+1)%16;long wait=60000000000L/(long)bpm/4;long remain=wait-(System.nanoTime()-start);if(remain>0)try{Thread.sleep(remain/1000000,(int)(remain%1000000));}catch(InterruptedException e){break;}}});sequencer.start();}
    private void playSound(int row){int rate=44100,count=rate/14;short[] data=new short[count];double phase=0;for(int i=0;i<count;i++){double t=(double)i/count,env=Math.exp(-t*(row==0?12:row==3?25:8)),wave;switch(row){case 0:wave=Math.sin(phase);phase+=2*Math.PI*(105-75*t)/rate;break;case 1:case 2:case 3:wave=(random.nextDouble()*2-1)*(row==3?0.65:1);break;case 4:wave=Math.sin(2*Math.PI*55*i/rate);break;case 5:wave=Math.sin(2*Math.PI*440*i/rate)+.35*Math.sin(2*Math.PI*880*i/rate);break;case 6:wave=Math.sin(2*Math.PI*660*i/rate);break;default:wave=(random.nextDouble()*2-1)*.7+Math.sin(2*Math.PI*330*i/rate)*.3;}double volume=row==0?.85:row==3?.28:.55;data[i]=(short)(Math.max(-1,Math.min(1,wave*env*volume))*12000);}if(track!=null)track.write(data,0,data.length);}
    @Override protected void onDestroy(){playing.set(false);if(sequencer!=null)sequencer.interrupt();if(track!=null){track.pause();track.flush();track.release();}super.onDestroy();}
}