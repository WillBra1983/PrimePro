package com.primeprofast.app;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.WindowManager;
import android.widget.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;

/** Experimental APK only: the real native job, in the Android app process. */
public final class DiagnosticActivity extends Activity {
    static { System.loadLibrary("super_primos"); }
    private static native boolean nativeStart(int bits, int count, int threads, String file);
    private static native String nativeStatus();
    private static native String nativeResult();
    private static native boolean nativeDone();
    private static native void nativeCancel();
    private static native String nativeShort(int bits, int count, int threads);
    private static native String nativeBuildInfo();
    private static final String TAG = "PPF_DIAG";
    private static final AtomicBoolean BUSY = new AtomicBoolean(false);
    private final AtomicBoolean stop = new AtomicBoolean(false);
    private TextView status;
    private EditText bits, quantity;
    private Spinner threads;
    private Button start, benchmark, cancel;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(28,28,28,28);
        ScrollView scroll = new ScrollView(this); scroll.addView(box); setContentView(scroll);
        TextView title = new TextView(this); title.setText("PrimeProFast — Experimental"); title.setTextSize(22); box.addView(title);
        label(box,nativeBuildInfo());
        label(box, "Bits"); bits = number(box, "8192"); label(box, "Quantidade"); quantity = number(box, "50");
        label(box, "Threads"); threads = new Spinner(this);
        threads.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"1","2","3","4","5","6","7","8"}));
        threads.setSelection(Math.max(1, Math.min(8, getPreferences(MODE_PRIVATE).getInt("threads",6)))-1); box.addView(threads);
        start = button(box, "Gerar primos"); benchmark = button(box, "Diagnóstico automático (1–8 threads)"); cancel = button(box, "Cancelar");
        cancel.setEnabled(false); status = new TextView(this); status.setTextIsSelectable(true); box.addView(status);
        start.setOnClickListener(v -> {
            try { int b = Integer.parseInt(bits.getText().toString()), q = Integer.parseInt(quantity.getText().toString()), t = threads.getSelectedItemPosition()+1;
                if (b<2 || b>33000 || q<1 || q>50) throw new IllegalArgumentException("Bits 2–33000; quantidade 1–50.");
                getPreferences(MODE_PRIVATE).edit().putInt("threads",t).apply();
                launch(() -> { if(b<=12) show(nativeShort(b,q,t)); else runJob(b,q,t,0,0,false); });
            } catch(Exception e) { show(e.getMessage()); }
        });
        benchmark.setOnClickListener(v -> launch(() -> suite(20,1,0)));
        cancel.setOnClickListener(v -> stop.set(true));
        Intent intent = getIntent();
        if (intent.getBooleanExtra("benchmark",false)) {
            int sec = Math.max(5,Math.min(180,intent.getIntExtra("seconds",20)));
            int rounds = Math.max(1,Math.min(3,intent.getIntExtra("rounds",1)));
            int only = Math.max(0,Math.min(8,intent.getIntExtra("onlyThreads",0)));
            int b = Math.max(13,Math.min(8192,intent.getIntExtra("bits",8192)));
            int q = Math.max(1,Math.min(50,intent.getIntExtra("quantity",50)));
            launch(() -> suite(sec,rounds,only,b,q));
        }
    }
    private void label(LinearLayout box,String text) { TextView v = new TextView(this); v.setText(text); box.addView(v); }
    private EditText number(LinearLayout box,String value) { EditText v = new EditText(this); v.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); v.setText(value); box.addView(v); return v; }
    private Button button(LinearLayout box,String value) { Button v = new Button(this); v.setText(value); box.addView(v); return v; }
    private void show(String value) { runOnUiThread(() -> status.setText(value)); }
    private void launch(Runnable task) {
        if(!BUSY.compareAndSet(false,true)) return;
        stop.set(false); start.setEnabled(false); benchmark.setEnabled(false); cancel.setEnabled(true);
        new Thread(() -> {
            try { task.run(); }
            catch(Throwable e) { Log.e(TAG,"ERROR",e); show("Erro: "+e); }
            finally { BUSY.set(false); runOnUiThread(() -> {start.setEnabled(true);benchmark.setEnabled(true);cancel.setEnabled(false);}); }
        }, "PPF-diagnostic").start();
    }
    private int temperature() {
        Intent b = registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b==null ? -1 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);
    }
    private void suite(int seconds,int rounds,int only) {
        suite(seconds,rounds,only,8192,50);
    }
    private void suite(int seconds,int rounds,int only,int bits,int quantity) {
        Log.i(TAG,"SUITE_START bits="+bits+" quantity="+quantity+" seconds="+seconds+" rounds="+rounds+" only="+only+" cpus="+Runtime.getRuntime().availableProcessors()+" "+nativeBuildInfo());
        for(int r=1;r<=rounds && !stop.get();r++) {
            for(int i=1;i<=8 && !stop.get();i++) {
                int t = r%2==1 ? i : 9-i;
                if(only>0 && only!=t) continue;
                int temp = temperature();
                if(temp<0 || temp>=400) { Log.i(TAG,"SUITE_STOP battery_temp="+temp); show("Diagnóstico interrompido: temperatura da bateria."); return; }
                runJob(bits,quantity,t,seconds,r,true);
                if(stop.get()) break;
                SystemClock.sleep(1000);
            }
        }
        Log.i(TAG,"SUITE_END cancelled="+stop.get()); show(stop.get()?"Diagnóstico cancelado.":"Diagnóstico concluído. Relatório disponível via USB.");
    }
    private void runJob(int b,int q,int t,int seconds,int round,boolean diag) {
        File file = null;
        boolean started = false;
        try {
            file = File.createTempFile("ppf_diag_", ".txt",getCacheDir());
            int temp0=temperature();
            Log.i(TAG,"RUN bits="+b+" quantity="+q+" threads="+t+" round="+round+" target_s="+seconds+" temp_before="+temp0);
            long initial=SystemClock.elapsedRealtime();
            if(!nativeStart(b,q,t,file.getAbsolutePath())) throw new IllegalStateException("Falha ao iniciar motor nativo");
            started=true;
            boolean timed=false;
            long cutoff=-1, join=-1;
            while(!nativeDone()) {
                long elapsed=SystemClock.elapsedRealtime()-initial;
                if(stop.get() || (seconds>0 && elapsed>=seconds*1000L)) {
                    timed=!stop.get(); cutoff=elapsed;
                    Log.i(TAG,"CUTOFF round="+round+" requested_threads="+t+" elapsed_ms="+cutoff+" "+nativeStatus().replace('\n','|'));
                    long cancelStart=SystemClock.elapsedRealtime(); nativeCancel(); join=SystemClock.elapsedRealtime()-cancelStart; break;
                }
                String text=nativeStatus();
                if(elapsed>=120000) text += "\nA busca ultrapassou 120 segundos. Você pode cancelar e tentar outras threads.";
                show(text); SystemClock.sleep(250);
            }
            String report=nativeResult();
            started=false;
            String summary=report.split("PRIMOS \\(resumo",2)[0].replace('\n','|');
            Log.i(TAG,"RESULT round="+round+" requested_threads="+t+" timed="+timed+" cutoff_ms="+cutoff+" join_ms="+join+" pss_kib="+android.os.Debug.getPss()+" temp_after="+temperature()+" "+summary);
            if(!diag) show(report+"\n"+new String(Files.readAllBytes(file.toPath()),StandardCharsets.UTF_8));
        } catch(Exception e) { throw new IllegalStateException(e); }
        finally { if(started) nativeCancel(); if(file!=null) file.delete(); }
    }
    @Override protected void onDestroy() { stop.set(true); super.onDestroy(); }
}
