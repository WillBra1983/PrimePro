package com.primeprofast.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import org.json.JSONArray;
import java.util.*;

/** Two distinct gestures: equal adjacent chains, then a deliberate two-tile attempt. */
public final class PrimeChainView extends LinearLayout {
    private static native long create(int seed);
    private static native void release(long handle);
    private static native void read(long handle,long[] state);
    private static native boolean restore(long handle,long[] state);
    private static native int drag(long handle,int[] path);
    private static native int pair(long handle,int first,int second);
    private static native boolean action(long handle,int code);
    private final long[] s=new long[64];
    private long handle;
    private final SharedPreferences prefs;
    private final TextView metrics,status,next,history;
    private final Board board;
    private final Button undo,soundButton;
    private final Runnable exit;
    private int selected=-1;
    private boolean muted;
    private SoundPool audio;
    private final Map<String,int[]> sounds=new HashMap<>();
    private final Set<Integer> ready=new HashSet<>();
    private final Random random=new Random();
    private final ArrayDeque<String> calculations=new ArrayDeque<>();

    public PrimeChainView(Context context){ this(context, () -> {}); }
    public PrimeChainView(Context context,Runnable exit){
        super(context);this.exit=exit;setOrientation(VERTICAL);setPadding(dp(6),dp(4),dp(6),dp(4));setBackgroundColor(0xFFF4F7F4);
        prefs=context.getSharedPreferences("prime_chain_v1",Context.MODE_PRIVATE);muted=prefs.getBoolean("muted",false);
        handle=create(73917);try{JSONArray array=new JSONArray(prefs.getString("board","[]"));if(array.length()==64){long[] saved=new long[64];for(int i=0;i<64;i++)saved[i]=array.getLong(i);restore(handle,saved);}}catch(Exception ignored){}
        LinearLayout header=new LinearLayout(context);header.setGravity(Gravity.CENTER_VERTICAL);addView(header);
        metrics=label("",18,0xFF235C65);metrics.setTypeface(null,Typeface.BOLD);metrics.setSingleLine(true);header.addView(metrics,new LayoutParams(0,dp(44),1));
        Button back=button("‹",exit);back.setTextSize(26);back.setContentDescription("Voltar ao menu");header.addView(back,new LayoutParams(dp(44),dp(44)));
        soundButton=button("",this::toggleSound);header.addView(soundButton,new LayoutParams(dp(108),dp(44)));
        Button details=button("⋯",this::options);details.setTextSize(24);details.setContentDescription("Detalhes da partida");header.addView(details,new LayoutParams(dp(44),dp(44)));
        board=new Board(context);addView(board,new LayoutParams(LayoutParams.MATCH_PARENT,0,1));
        // These labels keep feedback for the details panel, without taking board space.
        status=label("",15,0xFF214C5E);
        next=label("",13,0xFF526675);
        undo=button("Desfazer",()->{if(action(handle,0)){if(!calculations.isEmpty())calculations.removeFirst();selected=-1;refresh("Última jogada desfeita.");}});
        history=label("",13,0xFF526675);
        audio=new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).build();
        audio.setOnLoadCompleteListener((pool,id,code)->{if(code==0)ready.add(id);});
        for(String kind:new String[]{"tap","combo","prime","composite"}){int[] variants=new int[3];for(int i=0;i<3;i++){int resource=getResources().getIdentifier("ppf_pm_"+kind+"_v"+(i+1),"raw",context.getPackageName());if(resource!=0)variants[i]=audio.load(context,resource,1);}sounds.put(kind,variants);}
        refresh("Sem cronômetro. Experimente: acumule 4 + 4 + 4 e tente combinar o resultado com um ímpar.");
    }
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView label(String text,int size,int color){TextView v=new TextView(getContext());v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(2),dp(5),dp(2),dp(5));return v;}
    private Button button(String text,Runnable clicked){Button b=new Button(getContext());b.setText(text);b.setTextSize(12);b.setAllCaps(false);b.setMinWidth(0);b.setPadding(dp(3),0,dp(3),0);b.setOnClickListener(v->{if(handle!=0)clicked.run();});return b;}
    private boolean occupied(int i){return i>=0&&i<20&&(s[1]&(1L<<i))!=0;}
    private String number(long n){return Long.toString(n).replace('-','−');}
    private String operand(long n){return n<0?"("+number(n)+")":number(n);}
    private void refresh(String message){
        if(handle==0)return;read(handle,s);
        long record=Math.max(prefs.getLong("record",0),s[2]);JSONArray saved=new JSONArray();for(long value:s)saved.put(value);
        prefs.edit().putString("board",saved.toString()).putLong("record",record).apply();
        metrics.setText(s[2]+" pontos");
        soundButton.setText(muted?"Som desligado":"Som ligado");
        soundButton.setContentDescription(muted?"Som desligado. Ligar som":"Som ligado. Desligar som");
        status.setText(message);next.setText("Próximas peças:   "+number(s[40])+"     "+number(s[41])+"     "+number(s[42]));
        undo.setEnabled(s[11]!=0);history.setText(calculations.isEmpty()?"Os cálculos das últimas jogadas aparecerão aqui.":"Últimos cálculos\n"+android.text.TextUtils.join("\n",calculations));board.invalidate();
    }
    private void play(String kind){if(muted||audio==null)return;int[] clips=sounds.get(kind);if(clips==null)return;int clip=clips[random.nextInt(3)];if(ready.contains(clip))audio.play(clip,.45f,.45f,1,0,1);}
    private void addCalculation(String line){calculations.addFirst(line);while(calculations.size()>8)calculations.removeLast();}
    private String explain(long sum){
        if(sum<2)return "Primos são inteiros maiores que 1.";
        for(long d=2;d<=1000&&d*d<=sum;d++)if(sum%d==0)return number(sum)+" = "+d+" × "+(sum/d)+".";
        return "O resultado não é primo.";
    }
    private void click(int cell){
        if(!occupied(cell))return;
        if(selected<0){selected=cell;status.setText(number(s[16+cell])+" selecionado. Toque em outra peça para somar. Se não der primo, as duas serão perdidas.");board.invalidate();return;}
        if(selected==cell){selected=-1;status.setText("Seleção cancelada.");board.invalidate();return;}
        int first=selected;long a=s[16+first],b=s[16+cell];int result=pair(handle,first,cell);selected=-1;
        if(result<0){refresh("Valor grande demais para esta versão. As peças foram mantidas.");return;}
        String equation=number(a)+" + "+operand(b)+" = "+number(a+b);
        addCalculation(equation+(result==2?" • primo":" • não primo"));board.effect(Arrays.asList(first,cell),result==2);
        board.showResult(equation,result==2?"Primo · +"+(a+b)+" pontos":(a+b>=2?"Composto · sem pontos":"Não é primo · sem pontos"),result==2);
        play(result==2?"prime":"composite");refresh(equation+(result==2?". Primo! +"+(a+b)+" pontos.":". Sem pontos: as duas peças desapareceram. "+explain(a+b)));
    }
    private void hint(){read(handle,s);if(s[44]>=0){selected=(int)s[44];int other=(int)s[45];status.setText("Experimente "+number(s[16+selected])+" + "+operand(s[16+other])+". Um ímpar com um par pode formar primo, mas não é garantido.");board.hinted=other;board.invalidate();}else{status.setText("Não há uma soma prima entre duas peças agora. Acumule iguais vizinhos ou misture para aproximá-los.");}}
    private void toggleSound(){muted=!muted;prefs.edit().putBoolean("muted",muted).apply();if(muted&&audio!=null)audio.autoPause();soundButton.setText(muted?"Som desligado":"Som ligado");soundButton.setContentDescription(muted?"Som desligado. Ligar som":"Som ligado. Desligar som");}
    private void options(){
        LinearLayout content=new LinearLayout(getContext());content.setOrientation(VERTICAL);content.setBackgroundColor(0xFFF4F7F4);content.setPadding(dp(18),dp(8),dp(18),dp(8));
        content.addView(label("Pontos: "+s[2]+"\nRecorde: "+prefs.getLong("record",0)+"\nPrimos formados: "+s[3]+"\nFaixa: "+s[4]+" • faltam "+s[12]+" primos",16,0xFF214C5E));
        content.addView(label(next.getText().toString(),14,0xFF526675));
        content.addView(label(status.getText().toString(),15,0xFF214C5E));
        ScrollView scroll=new ScrollView(getContext());scroll.addView(content);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(getContext()).setTitle("Detalhes da partida").setView(scroll).setNegativeButton("Continuar",null).create();
        Button undoAction=button("Desfazer",()->{dialog.dismiss();undo.performClick();});undoAction.setEnabled(s[11]!=0);content.addView(undoAction);
        content.addView(button("Dica",()->{dialog.dismiss();hint();}));
        content.addView(button("Misturar",()->{dialog.dismiss();action(handle,1);addCalculation("Peças reorganizadas");selected=-1;refresh("Peças reorganizadas. Os valores e seus pontos foram mantidos.");}));
        content.addView(label("Últimos cálculos\n"+(calculations.isEmpty()?"Seus cálculos aparecerão aqui.":android.text.TextUtils.join("\n\n",calculations)),14,0xFF526675));
        content.addView(button("Como jogar",()->{dialog.dismiss();help();}));
        content.addView(button("Novo quadro",()->new android.app.AlertDialog.Builder(getContext()).setTitle("Começar de novo?").setMessage("A pontuação desta sessão será zerada. Seu recorde será preservado.").setPositiveButton("Novo quadro",(d,w)->{dialog.dismiss();action(handle,2);selected=-1;calculations.clear();refresh("Novo quadro. Seu recorde foi preservado.");}).setNegativeButton("Continuar",null).show()));
        content.addView(button("Voltar ao menu",()->{dialog.dismiss();exit.run();}));
        dialog.show();
    }
    private void help(){new android.app.AlertDialog.Builder(getContext()).setTitle("Dois movimentos diferentes").setMessage("ARRASTAR\nComece numa peça e passe por iguais encostadas pela lateral, acima ou abaixo. O valor inicial continua sendo a referência: 4 → 8 → 12 → 16 ao atravessar quatro peças de 4. Não pode pular espaços, usar diagonais nem contar a mesma peça duas vezes. Voltar uma casa desfaz o último trecho. Ao soltar, fica a soma.\n\nTENTAR UM PRIMO\nToque em uma peça e depois em outra, mesmo distante. Se a soma for prima, as duas explodem e você ganha o valor do primo em pontos. Se não for prima, as duas desaparecem sem pontuar. Exemplo: 24 + 7 = 31; 6 + (−1) = 5.\n\nPeças novas caem para manter o quadro ativo. Não há tempo limite nem fim automático por pontos. Desfazer recupera a última jogada; Misturar conserva todos os valores.").setPositiveButton("Entendi",null).show();}
    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();if(handle!=0){release(handle);handle=0;}if(audio!=null){audio.release();audio=null;}}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE&&audio!=null)audio.autoPause();}

    private final class Board extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ArrayList<Integer> path=new ArrayList<>();
        private List<Integer> effectCells=Collections.emptyList();
        private long effectAt=0,resultAt=0;
        private String resultEquation="",resultLabel="";
        private boolean resultPrime;
        private boolean lightning;
        private float unit,cellWidth,cellHeight,lastX,lastY;
        private int hinted=-1;
        Board(Context context){super(context);setContentDescription("Quadro de 4 colunas e 5 linhas. Arraste peças iguais vizinhas ou toque em duas peças para tentar um primo.");}
        @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);int height=MeasureSpec.getMode(h)==MeasureSpec.EXACTLY?MeasureSpec.getSize(h):Math.round(width*1.25f);setMeasuredDimension(width,height);}
        private float x(int i){return (i%4+.5f)*cellWidth;}
        private float y(int i){return (i/4+.5f)*cellHeight;}
        private int cell(float x,float y){if(cellWidth<=0||cellHeight<=0||x<0||y<0||x>=getWidth()||y>=getHeight())return -1;return (int)(y/cellHeight)*4+(int)(x/cellWidth);}
        void showResult(String equation,String label,boolean prime){resultEquation=equation;resultLabel=label;resultPrime=prime;resultAt=SystemClock.uptimeMillis();invalidate();}
        void effect(List<Integer> cells,boolean prime){effectCells=new ArrayList<>(cells);effectAt=SystemClock.uptimeMillis();lightning=prime;invalidate();}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);cellWidth=getWidth()/4f;cellHeight=getHeight()/5f;unit=Math.min(cellWidth,cellHeight);float gap=dp(4),radius=dp(12);
            paint.setShader(null);paint.setColor(0xFF102B3A);canvas.drawRoundRect(0,0,getWidth(),getHeight(),radius,radius,paint);
            for(int i=0;i<20;i++){
                RectF r=new RectF(i%4*cellWidth+gap,i/4*cellHeight+gap,(i%4+1)*cellWidth-gap,(i/4+1)*cellHeight-gap);
                boolean has=occupied(i),active=i==selected||path.contains(i)||i==hinted;
                int col=has?(s[16+i]<0?0xFF775BA5:new int[]{0xFF306F88,0xFF2E857B,0xFF496F99,0xFF8B7046}[(int)(Math.abs(s[16+i])%4)]):0xFF193B4A;
                paint.setColor(col);paint.setStyle(Paint.Style.FILL);canvas.drawRoundRect(r,radius,radius,paint);
                if(active){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(3));paint.setColor(0xFFFFD47C);canvas.drawRoundRect(r,radius,radius,paint);paint.setStyle(Paint.Style.FILL);}
                if(has){String value=number(s[16+i]);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(Math.max(dp(14),Math.min(dp(34),unit*.42f)));while(paint.measureText(value)>cellWidth-gap*3&&paint.getTextSize()>dp(7))paint.setTextSize(paint.getTextSize()-1);paint.setTextAlign(Paint.Align.CENTER);paint.setColor(Color.WHITE);canvas.drawText(value,x(i),y(i)-(paint.ascent()+paint.descent())/2,paint);}
            }
            paint.setStrokeCap(Paint.Cap.ROUND);
            for(int n=1;n<path.size();n++){paint.setColor(0xAAFFE1A1);paint.setStrokeWidth(dp(5));canvas.drawLine(x(path.get(n-1)),y(path.get(n-1)),x(path.get(n)),y(path.get(n)),paint);}
            float age=(SystemClock.uptimeMillis()-effectAt)/500f;
            if(age<1&&!effectCells.isEmpty()){
                int alpha=(int)(255*(1-age));paint.setStrokeWidth(dp(2));paint.setStyle(Paint.Style.STROKE);
                for(int i:effectCells){paint.setColor(Color.argb(alpha,255,lightning?232:155,lightning?150:80));canvas.drawCircle(x(i),y(i),unit*(.2f+age*.6f),paint);}
                if(lightning&&effectCells.size()>1){int a=effectCells.get(0),b=effectCells.get(1);Path ray=new Path();ray.moveTo(x(a),y(a));for(int n=1;n<=12;n++){float t=n/12f,j=n==12?0:(float)Math.sin(n*39)*dp(8);ray.lineTo(x(a)+(x(b)-x(a))*t+j,y(a)+(y(b)-y(a))*t-j);}paint.setColor(Color.argb(alpha/2,68,207,255));paint.setStrokeWidth(dp(9));canvas.drawPath(ray,paint);paint.setColor(Color.argb(alpha,245,255,255));paint.setStrokeWidth(dp(2));canvas.drawPath(ray,paint);}
                paint.setStyle(Paint.Style.FILL);postInvalidateOnAnimation();
            }
            long elapsed=SystemClock.uptimeMillis()-resultAt;
            if(resultAt>0&&elapsed<2200){
                float opacity=Math.min(1f,(2200-elapsed)/250f);
                paint.setStyle(Paint.Style.FILL);paint.setColor(Color.argb((int)(238*opacity),12,31,43));
                canvas.drawRoundRect(dp(10),dp(10),getWidth()-dp(10),dp(82),dp(12),dp(12),paint);
                paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(dp(19));
                while(paint.measureText(resultEquation)>getWidth()-dp(40)&&paint.getTextSize()>dp(8))paint.setTextSize(paint.getTextSize()-1);
                paint.setColor(Color.argb((int)(255*opacity),255,255,255));canvas.drawText(resultEquation,getWidth()/2f,dp(39),paint);
                paint.setTextSize(dp(14));paint.setColor(resultPrime?Color.argb((int)(255*opacity),126,241,202):Color.argb((int)(255*opacity),255,204,135));
                canvas.drawText(resultLabel,getWidth()/2f,dp(65),paint);postInvalidateDelayed(50);
            }
        }
        private void extend(int index){
            if(!occupied(index)||path.isEmpty())return;int last=path.get(path.size()-1);
            if(path.size()>1&&index==path.get(path.size()-2)){path.remove(path.size()-1);return;}
            if(path.contains(index)||s[16+index]!=s[16+path.get(0)]||Math.abs(index/4-last/4)+Math.abs(index%4-last%4)!=1)return;
            path.add(index);selected=-1;play("tap");
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(handle==0)return false;int index=cell(e.getX(),e.getY());
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){if(!occupied(index))return false;if(selected>=0&&selected!=index)status.setText(number(s[16+selected])+" + "+operand(s[16+index])+" = "+number(s[16+selected]+s[16+index])+" • solte para tentar");path.clear();path.add(index);lastX=e.getX();lastY=e.getY();hinted=-1;getParent().requestDisallowInterceptTouchEvent(true);invalidate();return true;}
            if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&!path.isEmpty()){
                int steps=Math.max(1,(int)(Math.hypot(e.getX()-lastX,e.getY()-lastY)/(unit/8)));
                for(int n=1;n<=steps;n++)extend(cell(lastX+(e.getX()-lastX)*n/steps,lastY+(e.getY()-lastY)*n/steps));lastX=e.getX();lastY=e.getY();
                if(path.size()>1){StringBuilder preview=new StringBuilder();long base=s[16+path.get(0)];for(int n=Math.max(1,path.size()-5);n<=path.size();n++){if(preview.length()>0)preview.append(" → ");preview.append(number(base*n));}status.setText(preview+" • solte para acumular iguais de "+number(base));}invalidate();return true;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){path.clear();invalidate();return true;}
            if(e.getActionMasked()==MotionEvent.ACTION_UP){performClick();if(path.size()>=2){int[] indices=new int[path.size()];for(int i=0;i<indices.length;i++)indices[i]=path.get(i);long value=s[16+indices[0]];int result=drag(handle,indices);selected=-1;if(result>0){String equation=number(value)+" × "+indices.length+" = "+number(value*indices.length);addCalculation(equation+" • acumulado");resultAt=0;effect(path,false);play("combo");refresh(equation+". Agora selecione duas peças para tentar um primo.");}else refresh("Sequência inválida ou valor grande demais. Nada foi perdido.");}else if(!path.isEmpty()&&index==path.get(0))click(index);path.clear();invalidate();return true;}
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
