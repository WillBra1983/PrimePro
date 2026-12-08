package com.primeprofast.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/** Original 2D arcade renderer. The simulation is shared with the iOS app. */
public final class ArcadeShooterView extends View {
    private static native long create(int stage, int seed);
    private static native void release(long handle);
    private static native void update(long handle, double dt, float[] output);
    private static native void move(long handle, float x, float y);
    private static native void action(long handle, int code);
    private static final String[] NAMES = {"Costa Esmeralda", "Cidade sitiada", "Estação orbital"};
    private final float[] s = new float[64 + 256 * 8];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final SharedPreferences prefs;
    private final Runnable exit;
    private long handle, previous;
    private float scale = 1, left, top, touchX, touchY, shipX, shipY;
    private int pointer = -1, lastEvent = -1, lastState = -1;
    private boolean sound = true;
    private SoundPool audio;
    private final int[] sounds = new int[10];
    private final java.util.HashSet<Integer> ready = new java.util.HashSet<>();
    private final java.util.HashMap<String,Bitmap> art = new java.util.HashMap<>();

    public ArcadeShooterView(Context context, Runnable exit) {
        super(context); this.exit = exit;
        prefs = context.getSharedPreferences("prime_resgate_arcade_v1", Context.MODE_PRIVATE);
        sound = prefs.getBoolean("sound", true);
        handle = create(Math.min(2, prefs.getInt("stage", 0)), 53197);
        for(String name:new String[]{"player","scout","interceptor","gunship","boss_core","boss_wing","coast","city","orbit","cloud"}) {
            try(java.io.InputStream input=context.getAssets().open("arcade/shooter/"+name+".png")) {
                Bitmap bitmap=BitmapFactory.decodeStream(input);if(bitmap!=null)art.put(name,bitmap);
            }catch(java.io.IOException ignored) { /* Vector fallback remains playable. */ }
        }
        audio = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        audio.setOnLoadCompleteListener((pool,id,status) -> { if(status==0) ready.add(id); });
        int hit = audio.load(context,R.raw.ppf_pm_power,1);
        sounds[1]=hit; sounds[2]=audio.load(context,R.raw.ppf_pm_prime,1); sounds[3]=hit;
        sounds[4]=audio.load(context,R.raw.ppf_pm_black,1); sounds[5]=hit;
        sounds[6]=audio.load(context,R.raw.ppf_pm_victory,1); sounds[7]=hit;
        sounds[8]=audio.load(context,R.raw.ppf_pm_tap,1); sounds[9]=sounds[8];
        setFocusable(true); setContentDescription("Resgate Espacial. Arraste a nave; tiro automático. Botões de armas e pulso na parte inferior.");
    }
    public void pausar() { if(handle!=0) action(handle,1); pointer=-1;previous=0;if(audio!=null)audio.autoPause();invalidate(); }
    @Override protected void onWindowVisibilityChanged(int visibility) {super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE)pausar();}
    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();if(handle!=0){release(handle);handle=0;}if(audio!=null){audio.release();audio=null;}}
    private void color(int c){p.setColor(c);p.setShader(null);p.setStyle(Paint.Style.FILL);}
    private int c(String hex){return Color.parseColor(hex);}
    private void box(Canvas canvas,float x,float y,float w,float h,int col,float radius){color(col);canvas.drawRoundRect(x,y,x+w,y+h,radius,radius,p);}
    private void text(Canvas canvas,String value,float x,float y,float size,int col){color(col);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(Paint.Align.LEFT);canvas.drawText(value,x,y,p);}
    private void line(Canvas canvas,float x,float y,float x2,float y2,int col,float width){color(col);p.setStrokeWidth(width);canvas.drawLine(x,y,x2,y2,p);}
    private void circle(Canvas canvas,float x,float y,float r,int col){color(col);canvas.drawCircle(x,y,r,p);}
    private void polygon(Canvas canvas,float[] points,int col){path.reset();path.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);path.close();color(col);canvas.drawPath(path,p);}

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);if(handle==0)return;
        long now=SystemClock.uptimeMillis();double dt=previous==0?0:Math.min(.1,(now-previous)/1000.0);previous=now;
        update(handle,dt,s);int state=(int)s[0],stage=(int)s[1];
        if((int)s[22]!=lastEvent){lastEvent=(int)s[22];int effect=(int)s[21];if(sound&&audio!=null&&effect>0&&effect<sounds.length&&ready.contains(sounds[effect]))audio.play(sounds[effect],.35f,.35f,1,0,1);}
        if(state!=lastState){lastState=state;if(state==3||state==4){int best=Math.max(prefs.getInt("best_"+stage,0),(int)s[5]);SharedPreferences.Editor ed=prefs.edit().putInt("best_"+stage,best);if(state==3)ed.putInt("unlocked",Math.max(prefs.getInt("unlocked",0),Math.min(2,stage+1)));ed.apply();}}
        canvas.drawColor(c("#07131F"));scale=Math.min(getWidth()/360f,getHeight()/640f);left=(getWidth()-360*scale)/2;top=(getHeight()-640*scale)/2;
        canvas.save();canvas.translate(left,top);canvas.scale(scale,scale);
        background(canvas,stage,s[2]);canvas.save();canvas.clipRect(0,72,360,590);
        for(int i=0;i<(int)s[20];i++)entity(canvas,64+i*8);
        if(s[18]<=0||((int)(s[2]*10))%2==0)ship(canvas,s[3],s[4],19,false,0);
        if(s[7]>0){color(0x445EEAFF);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);canvas.drawOval(s[3]-24,s[4]-28,s[3]+24,s[4]+25,p);p.setStyle(Paint.Style.FILL);}
        if(s[19]>0){color(0x5559E9FF);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);canvas.drawCircle(s[3],s[4],(1-s[19]/.65f)*500,p);p.setStyle(Paint.Style.FILL);}
        canvas.restore();hud(canvas,stage);
        if(state!=1)panel(canvas,state,stage);
        canvas.restore();if(state==1)postInvalidateOnAnimation();
    }
    private void background(Canvas canvas,int stage,float time){
        box(canvas,0,0,360,640,c(stage==0?"#164C65":stage==1?"#233C43":"#0C1732"),0);
        Bitmap tile=art.get(new String[]{"coast","city","orbit"}[stage]);
        if(tile!=null){float y=time*(stage==2?24:34)%640;image(canvas,tile,0,y,360,640);image(canvas,tile,0,y-640,360,640);
            if(stage<2){Bitmap cloud=art.get("cloud");if(cloud!=null)for(int i=0;i<3;i++){float cy=(time*19+i*247)%820-120;image(canvas,cloud,80+i*44,cy,190,116);}}
            else{circle(canvas,30,180+time*1.8f,90,c("#245C82"));circle(canvas,12,165+time*1.8f,64,c("#367F88"));}
            return;}
        float scroll=time*(stage==2?24:34);
        for(int i=-1;i<14;i++){
            float y=(i*67+scroll)%870-90;
            if(stage==0){polygon(canvas,new float[]{0,y-50,75,y-25,115,y+20,60,y+65,0,y+80},c(i%2==0?"#34775A":"#285F51"));line(canvas,135,y,175,y+10,0x446DCFE5,2);line(canvas,260,y+30,310,y+30,0x446DCFE5,2);}
            else if(stage==1){for(int j=0;j<4;j++){float x=j*100-15;box(canvas,x,y,68,48,c("#162D35"),2);box(canvas,x-3,y-4,64,42,c(i%2==0?"#42606A":"#344E59"),2);for(int k=0;k<4;k++)box(canvas,x+8+k*13,y+7,5,5,0xFF9CB7A5,0);}line(canvas,87,y,87,y+20,0x7775A4A4,2);}
            else{for(int j=0;j<5;j++){float x=(i*71+j*83+1070)%360;circle(canvas,x,y+j*7,1+(i+j)%2,0xFF92B8D0);}if(i%4==0){box(canvas,270,y,80,32,c("#293E5C"),2);line(canvas,270,y+10,350,y+10,c("#547590"),2);}}
        }
        if(stage==2){circle(canvas,30,180+time*1.8f,90,c("#245C82"));circle(canvas,12,165+time*1.8f,64,c("#367F88"));}
    }
    private void ship(Canvas canvas,float x,float y,float r,boolean enemy,int variant){
        Bitmap sprite=art.get(enemy?new String[]{"scout","interceptor","gunship"}[Math.min(2,variant)]:"player");
        if(sprite!=null){float flame=1+.15f*(float)Math.sin(s[2]*30);polygon(canvas,new float[]{x-r*.2f,y+(enemy?-r:r),x,y+(enemy?-1:1)*r*2*flame,x+r*.2f,y+(enemy?-r:r)},c(enemy?"#FFBB7A":"#6EF0FF"));image(canvas,sprite,x-r*1.2f,y-r*1.5f,r*2.4f,r*3);return;}
        canvas.save();canvas.translate(x,y);if(enemy)canvas.rotate(180);
        circle(canvas,0,r*.85f,r*.38f,0x9954CFFF);polygon(canvas,new float[]{-r*.26f,r*.7f,0,r*(1.5f+.2f*(float)Math.sin(s[2]*30)),r*.26f,r*.7f},c("#6EF0FF"));
        polygon(canvas,new float[]{0,-r*1.5f,-r*.35f,-r*.35f,-r,r*.7f,-r*.9f,r,-r*.2f,r*.6f,0,r*.9f,r*.2f,r*.6f,r*.9f,r,r,r*.7f,r*.35f,-r*.35f},c(enemy?"#E08059":"#B7DDE4"));
        polygon(canvas,new float[]{0,-r*1.35f,-r*.23f,r*.5f,0,r*.75f,r*.23f,r*.5f},c(enemy?"#6C3345":"#285778"));
        box(canvas,-r*.2f,-r*.6f,r*.4f,r*.55f,c(enemy?"#FFE6AB":"#70F1FF"),3);
        line(canvas,-r*.8f,r*.6f,-r*.4f,r*.2f,c("#F7C65F"),2);line(canvas,r*.8f,r*.6f,r*.4f,r*.2f,c("#F7C65F"),2);canvas.restore();
    }
    private void entity(Canvas canvas,int o){int type=(int)s[o],variant=(int)s[o+6];float x=s[o+1],y=s[o+2],r=s[o+3];
        if(type==1){ship(canvas,x,y,r,true,variant);}
        else if(type==7){Bitmap sprite=art.get(variant==1?"boss_core":"boss_wing");if(sprite!=null)image(canvas,sprite,x-r*1.3f,y-r*1.3f,r*2.6f,r*2.6f);else box(canvas,x-r,y-r,r*2,r*2,c("#547084"),5);box(canvas,x-r,y-r-12,r*2*(s[o+4]/s[o+5]),3,c("#FFBD69"),1);}
        else if(type==2){line(canvas,x,y+12,x,y-9,0x5559F0FF,8);line(canvas,x,y+8,x,y-7,c(variant==2?"#FFD17B":"#B2FBFF"),variant==1?4:2);}
        else if(type==3){circle(canvas,x,y,r+2,0x66FF7E84);circle(canvas,x,y,r,c("#FFB27A"));circle(canvas,x-1,y-1,r*.45f,c("#FFF2B3"));}
        else if(type==4){box(canvas,x-r,y-r,r*2,r*2,c("#E9EAD3"),8);text(canvas,""+(int)s[o+7],x-11,y+6,18,c("#173849"));line(canvas,x-8,y+25,x+8,y+25,c("#71F5DB"),2);}
        else if(type==5){circle(canvas,x,y,15,c("#56DCCA"));text(canvas,new String[]{"↑","S","+"}[variant],x-6,y+6,18,c("#0F3442"));}
        else if(type==6){float age=1-s[o+4]/s[o+5];circle(canvas,x,y,r*(.3f+age),Color.argb((int)(180*(1-age)),255,148,65));circle(canvas,x,y,r*(1-age)*.5f,c("#FFF1B7"));for(int i=0;i<7;i++){double a=i*Math.PI*2/7;line(canvas,x+(float)Math.cos(a)*r*age,y+(float)Math.sin(a)*r*age,x+(float)Math.cos(a)*r*(age+.25f),y+(float)Math.sin(a)*r*(age+.25f),0xFFEDC07D,1);}}
    }
    private void button(Canvas canvas,String title,float x,float y,float w,boolean selected){box(canvas,x,y,w,42,c(selected?"#287E8B":"#173346"),7);text(canvas,title,x+9,y+26,12,Color.WHITE);}
    private void hud(Canvas canvas,int stage){
        box(canvas,0,0,360,72,0xF2112537,0);text(canvas,"‹ SAIR",10,22,11,Color.WHITE);text(canvas,NAMES[stage],83,22,13,Color.WHITE);text(canvas,"PAUSA",302,22,11,Color.WHITE);
        text(canvas,"VIDAS "+(int)s[6]+"   "+(int)s[5]+" pts",10,43,12,c("#F7D17C"));text(canvas,"ARMA "+(int)s[10],260,43,12,Color.WHITE);
        text(canvas,"ESCUDO",10,62,9,c("#8FCAD6"));box(canvas,57,54,82,5,c("#173E52"),2);box(canvas,57,54,82*s[7]/100,5,c("#66DADC"),2);
        text(canvas,"CASCO",157,62,9,c("#D6B78F"));box(canvas,197,54,65,5,c("#3D3541"),2);box(canvas,197,54,65*s[8]/100,5,c("#E7BB72"),2);
        button(canvas,sound?"SOM":"MUDO",283,48,67,false);
        if(s[15]>0){box(canvas,20,96,320,7,c("#403349"),2);box(canvas,20,96,320*s[16]/Math.max(1,s[17]),7,c("#F39885"),2);text(canvas,"CHEFE • destrua os três módulos",60,89,12,Color.WHITE);}
        else{box(canvas,0,72,360*Math.min(1,s[2]/150),2,c("#77DCD1"),0);if(s[2]<6)text(canvas,"ARRASTE A NAVE • TIRO AUTOMÁTICO",44,110,12,Color.WHITE);else if(s[2]>=14&&(s[2]-14)%18<5)text(canvas,"BÔNUS: colete primos; evite compostos",47,120,12,Color.WHITE);}
        if(s[25]>0){String[] notices={"",(int)s[26]+" é primo! + bônus e escudo",(int)s[26]+" é composto • sem bônus","Arma melhorada!","Escudo recuperado!","Casco reparado!"};box(canvas,28,136,304,28,0xDD112537,6);text(canvas,notices[(int)s[24]],38,155,12,c("#A6E6D1"));}
        box(canvas,0,590,360,50,0xF2112537,0);String[] weapons={"LEQUE","LASER","MÍSSEIS"};for(int i=0;i<3;i++)button(canvas,weapons[i],5+i*83,594,79,(int)s[9]==i);button(canvas,"PULSO "+(int)s[11],257,594,98,false);
    }
    private void panel(Canvas canvas,int state,int stage){
        box(canvas,14,150,332,412,0xF20B1D2D,15);text(canvas,state==0?"RESGATE ESPACIAL":state==2?"PAUSA":state==3?"MISSÃO CONCLUÍDA":"VAMOS TENTAR DE NOVO",30,188,19,c("#F4D28D"));
        if(state<=2){text(canvas,"MISSÃO "+(stage+1)+" · "+NAMES[stage],30,220,14,Color.WHITE);String[] help={"1. Arraste para mover a nave.","2. O tiro é automático. Desvie dos tiros.","3. Troque de arma nos botões abaixo.","4. Pulso limpa tiros e atinge inimigos.","5. Colete cápsulas com números primos.","↑ melhora arma · S escudo · + reparo","Atravesse o percurso e vença o chefe.","Percurso: 2 min 30 s + batalha final."};for(int i=0;i<help.length;i++)text(canvas,help[i],30,251+i*25,12,i==4?c("#7FE5CF"):Color.WHITE);button(canvas,state==0?"INICIAR MISSÃO":"CONTINUAR",30,482,300,true);}
        else{text(canvas,(int)s[5]+" pontos · "+(int)s[12]+" inimigos",30,228,17,Color.WHITE);text(canvas,"Primos resgatados: "+(int)s[13],30,261,14,c("#7FE5CF"));text(canvas,"Compostos coletados: "+(int)s[14],30,288,14,c("#F1BE91"));StringBuilder numbers=new StringBuilder();for(int i=0;i<Math.min(12,(int)s[23]);i++)if(s[32+i]>0)numbers.append((int)s[32+i]).append("  ");text(canvas,"Acertos: "+(numbers.length()==0?"—":numbers),30,321,12,Color.WHITE);text(canvas,"Recorde: "+prefs.getInt("best_"+stage,0),30,350,14,Color.WHITE);button(canvas,"REJOGAR",30,383,300,true);if(state==3&&stage<2)button(canvas,"PRÓXIMA MISSÃO",30,435,300,true);else if(state==3)text(canvas,"Campanha vencida! Supere seu recorde.",30,461,12,c("#F4D28D"));button(canvas,"ESCOLHER MISSÃO",30,497,300,false);}
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(handle==0)return false;int index=e.getActionIndex();float x=(e.getX(index)-left)/scale,y=(e.getY(index)-top)/scale;
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN||e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){if(x<0||x>360||y<0||y>640)return true;performClick();int state=(int)s[0];
            if(y<32){if(x<75){exit.run();return true;}if(x>290){pausar();return true;}}
            if(state!=1){if(state<=2&&y>=475&&y<=530){action(handle,0);previous=0;invalidate();return true;}if(state>=3&&y>=375&&y<430){action(handle,6);invalidate();return true;}if(state==3&&s[1]<2&&y>=432&&y<485){action(handle,7);prefs.edit().putInt("stage",(int)s[1]+1).apply();invalidate();return true;}if(state>=3&&y>=490){chooseStage();return true;}return true;}
            if(y>=594){if(x<254)action(handle,3+Math.min(2,(int)(x/83)));else action(handle,2);invalidate();return true;}
            if(y>=48&&y<92&&x>280){sound=!sound;prefs.edit().putBoolean("sound",sound).apply();invalidate();return true;}
            if(pointer<0){pointer=e.getPointerId(index);touchX=x;touchY=y;shipX=s[3];shipY=s[4];getParent().requestDisallowInterceptTouchEvent(true);}return true;
        }
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&pointer>=0){int i=e.findPointerIndex(pointer);if(i>=0)move(handle,shipX+(e.getX(i)-left)/scale-touchX,shipY+(e.getY(i)-top)/scale-touchY);return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL||(e.getActionMasked()==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(index)==pointer)){pointer=-1;return true;}return true;
    }
    private void chooseStage(){String[] choices=java.util.Arrays.copyOf(NAMES,Math.min(3,prefs.getInt("unlocked",0)+1));new android.app.AlertDialog.Builder(getContext()).setTitle("Missões desbloqueadas").setItems(choices,(d,index)->{release(handle);handle=create(index,53197);prefs.edit().putInt("stage",index).apply();previous=0;invalidate();}).setNegativeButton("Voltar",null).show();}
    @Override public boolean performClick(){super.performClick();return true;}
    private void image(Canvas canvas,Bitmap bitmap,float x,float y,float w,float h){color(Color.WHITE);p.setFilterBitmap(true);canvas.drawBitmap(bitmap,null,new RectF(x,y,x+w,y+h),p);}
}
