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
    private final Button undo;
    private int selected=-1;
    private boolean muted;
    private SoundPool audio;
    private final Map<String,int[]> sounds=new HashMap<>();
    private final Set<Integer> ready=new HashSet<>();
    private final Random random=new Random();
    private final ArrayDeque<String> calculations=new ArrayDeque<>();

    public PrimeChainView(Context context){
        super(context);setOrientation(VERTICAL);setPadding(dp(10),dp(10),dp(10),dp(18));setBackgroundColor(0xFFF4F7F4);
        prefs=context.getSharedPreferences("prime_chain_v1",Context.MODE_PRIVATE);muted=prefs.getBoolean("muted",false);
        handle=create(73917);try{JSONArray array=new JSONArray(prefs.getString("board","[]"));if(array.length()==64){long[] saved=new long[64];for(int i=0;i<64;i++)saved[i]=array.getLong(i);restore(handle,saved);}}catch(Exception ignored){}
        TextView title=label("Trilha dos Primos",24,0xFF183C49);title.setTypeface(null,Typeface.BOLD);addView(title);
        addView(label("Arraste iguais vizinhos para acumular. Toque em duas peças para tentar formar um primo.",14,0xFF526675));
        metrics=label("",14,0xFF235C65);addView(metrics);
        board=new Board(context);addView(board,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.WRAP_CONTENT));
        status=label("",15,0xFF214C5E);status.setMinHeight(dp(62));addView(status);
        next=label("",13,0xFF526675);addView(next);
        LinearLayout row=new LinearLayout(context);addView(row);
        undo=button("Desfazer",()->{if(action(handle,0)){if(!calculations.isEmpty())calculations.removeFirst();selected=-1;refresh("Última jogada desfeita.");}});row.addView(undo,new LayoutParams(0,dp(48),1));
        row.addView(button("Dica",this::hint),new LayoutParams(0,dp(48),1));
        row.addView(button("Misturar",()->{action(handle,1);addCalculation("Peças reorganizadas");selected=-1;refresh("Peças reorganizadas. Os valores e seus pontos foram mantidos.");}),new LayoutParams(0,dp(48),1));
        LinearLayout options=new LinearLayout(context);addView(options);
        options.addView(button("Como jogar",this::help),new LayoutParams(0,dp(48),1));
        options.addView(button(muted?"Som desligado":"Som ligado",()->{muted=!muted;prefs.edit().putBoolean("muted",muted).apply();((Button)options.getChildAt(1)).setText(muted?"Som desligado":"Som ligado");if(muted&&audio!=null)audio.autoPause();}),new LayoutParams(0,dp(48),1));
        options.addView(button("Novo quadro",()->new android.app.AlertDialog.Builder(context).setTitle("Começar de novo?").setMessage("A pontuação desta sessão será zerada. Seu recorde será preservado.").setPositiveButton("Novo quadro",(d,w)->{action(handle,2);selected=-1;calculations.clear();refresh("Comece acumulando os 4 vizinhos. Há um 7 para tentar formar um primo depois.");}).setNegativeButton("Continuar",null).show()),new LayoutParams(0,dp(48),1));
        history=label("",13,0xFF526675);addView(history);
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
        metrics.setText(s[2]+" pontos  •  Recorde "+record+"\nFaixa "+s[4]+"  •  "+s[3]+" primos formados  •  "+s[12]+" até a próxima faixa");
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
        play(result==2?"prime":"composite");refresh(equation+(result==2?". Primo! +"+(a+b)+" pontos.":". Sem pontos: as duas peças desapareceram. "+explain(a+b)));
    }
    private void hint(){read(handle,s);if(s[44]>=0){selected=(int)s[44];int other=(int)s[45];status.setText("Experimente "+number(s[16+selected])+" + "+operand(s[16+other])+". Um ímpar com um par pode formar primo, mas não é garantido.");board.hinted=other;board.invalidate();}else{status.setText("Não há uma soma prima entre duas peças agora. Acumule iguais vizinhos ou misture para aproximá-los.");}}
    private void help(){new android.app.AlertDialog.Builder(getContext()).setTitle("Dois movimentos diferentes").setMessage("ARRASTAR\nComece numa peça e passe por iguais encostadas pela lateral, acima ou abaixo. O valor inicial continua sendo a referência: 4 → 8 → 12 → 16 ao atravessar quatro peças de 4. Não pode pular espaços, usar diagonais nem contar a mesma peça duas vezes. Voltar uma casa desfaz o último trecho. Ao soltar, fica a soma.\n\nTENTAR UM PRIMO\nToque em uma peça e depois em outra, mesmo distante. Se a soma for prima, as duas explodem e você ganha o valor do primo em pontos. Se não for prima, as duas desaparecem sem pontuar. Exemplo: 24 + 7 = 31; 6 + (−1) = 5.\n\nPeças novas caem para manter o quadro ativo. Não há tempo limite nem fim automático por pontos. Desfazer recupera a última jogada; Misturar conserva todos os valores.").setPositiveButton("Entendi",null).show();}
    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();if(handle!=0){release(handle);handle=0;}if(audio!=null){audio.release();audio=null;}}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE&&audio!=null)audio.autoPause();}

    private final class Board extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ArrayList<Integer> path=new ArrayList<>();
        private List<Integer> effectCells=Collections.emptyList();
        private long effectAt=0;
        private boolean lightning;
        private float unit,lastX,lastY;
        private int hinted=-1;
        Board(Context context){super(context);setContentDescription("Quadro de 4 colunas e 5 linhas. Arraste peças iguais vizinhas ou toque em duas peças para tentar um primo.");}
        @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,Math.round(width*1.25f));}
        private float x(int i){return (i%4+.5f)*unit;}
        private float y(int i){return (i/4+.5f)*unit;}
        private int cell(float x,float y){if(x<0||y<0||x>=getWidth()||y>=getHeight())return -1;return (int)(y/unit)*4+(int)(x/unit);}
        void effect(List<Integer> cells,boolean prime){effectCells=new ArrayList<>(cells);effectAt=SystemClock.uptimeMillis();lightning=prime;invalidate();}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);unit=getWidth()/4f;float gap=dp(4),radius=dp(12);
            paint.setShader(null);paint.setColor(0xFF102B3A);canvas.drawRoundRect(0,0,getWidth(),getHeight(),radius,radius,paint);
            for(int i=0;i<20;i++){
                RectF r=new RectF(i%4*unit+gap,i/4*unit+gap,(i%4+1)*unit-gap,(i/4+1)*unit-gap);
                boolean has=occupied(i),active=i==selected||path.contains(i)||i==hinted;
                int col=has?(s[16+i]<0?0xFF775BA5:new int[]{0xFF306F88,0xFF2E857B,0xFF496F99,0xFF8B7046}[(int)(Math.abs(s[16+i])%4)]):0xFF193B4A;
                paint.setColor(col);paint.setStyle(Paint.Style.FILL);canvas.drawRoundRect(r,radius,radius,paint);
                if(active){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(3));paint.setColor(0xFFFFD47C);canvas.drawRoundRect(r,radius,radius,paint);paint.setStyle(Paint.Style.FILL);}
                if(has){String value=number(s[16+i]);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(dp(27));while(paint.measureText(value)>unit-gap*3&&paint.getTextSize()>dp(7))paint.setTextSize(paint.getTextSize()-1);paint.setTextAlign(Paint.Align.CENTER);paint.setColor(Color.WHITE);canvas.drawText(value,x(i),y(i)-(paint.ascent()+paint.descent())/2,paint);}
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
            if(e.getActionMasked()==MotionEvent.ACTION_UP){performClick();if(path.size()>=2){int[] indices=new int[path.size()];for(int i=0;i<indices.length;i++)indices[i]=path.get(i);long value=s[16+indices[0]];int result=drag(handle,indices);selected=-1;if(result>0){String equation=number(value)+" × "+indices.length+" = "+number(value*indices.length);addCalculation(equation+" • acumulado");effect(path,false);play("combo");refresh(equation+". Agora selecione duas peças para tentar um primo.");}else refresh("Sequência inválida ou valor grande demais. Nada foi perdido.");}else if(!path.isEmpty()&&index==path.get(0))click(index);path.clear();invalidate();return true;}
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
