package com.roboticlar.edu;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int REQ_BT = 40, REQ_PDF = 41;
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothAdapter adapter;
    private BluetoothSocket socket;
    private OutputStream output;
    private TextView status;
    private LinearLayout root, pdfList;
    private final ArrayList<Uri> pdfs = new ArrayList<>();
    private boolean beacon = false, led = false;
    private final Handler keepAliveHandler = new Handler(Looper.getMainLooper());
    private Runnable keepAliveTask;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        adapter = BluetoothAdapter.getDefaultAdapter();
        java.util.Set<String> saved = getSharedPreferences("roboticlar", MODE_PRIVATE).getStringSet("pdfs", new java.util.HashSet<>());
        for (String item : saved) { try { pdfs.add(Uri.parse(item)); } catch(Exception ignored) {} }
        showHome();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density); }
    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); t.setPadding(dp(8),dp(8),dp(8),dp(8)); return t;
    }
    private Button button(String s, int color) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        return b;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16),dp(14),dp(16),dp(16)); return l;
    }
    private void base(String title) {
        root = column(); root.setBackgroundColor(Color.rgb(243,246,250));
        TextView heading = text(title,25,Color.WHITE); heading.setBackgroundColor(Color.rgb(20,38,61));
        root.addView(heading, new LinearLayout.LayoutParams(-1,dp(72)));
        ScrollView sc = new ScrollView(this); sc.addView(root);
        setContentView(sc);
    }
    private void showHome() {
        base("ROBOTICLAR_EDU");
        root.addView(text("PLATAFORMA EDUCATIVA",14,Color.DKGRAY));
        Button e = button("📘  ELECTRÓNICA",0xff24558b);
        Button r = button("🤖  ROBÓTICA",0xff16804b);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,dp(76)); p.setMargins(0,dp(18),0,dp(8));
        root.addView(e,p); root.addView(r,p);
        e.setOnClickListener(v -> showElectronics());
        r.setOnClickListener(v -> showRobot());
    }
    private void showElectronics() {
        base("ELECTRÓNICA");
        root.addView(text("Biblioteca de material de estudio",17,Color.DKGRAY));
        Button add = button("+ Agregar archivo PDF",0xff24558b); root.addView(add);
        pdfList = column(); root.addView(pdfList);
        add.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/pdf");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i,REQ_PDF);
        });
        Button back = button("Volver al inicio",0xff555555); root.addView(back); back.setOnClickListener(v -> showHome());
        renderPdfs();
    }
    private void renderPdfs() {
        if (pdfList == null) return;
        pdfList.removeAllViews();
        if (pdfs.isEmpty()) pdfList.addView(text("Todavía no agregaste documentos.",14,Color.GRAY));
        for (Uri u : pdfs) {
            Button item = button("Abrir PDF: " + u.getLastPathSegment(),0xff52677d);
            pdfList.addView(item);
            item.setOnClickListener(v -> {
                try { Intent i = new Intent(Intent.ACTION_VIEW); i.setDataAndType(u,"application/pdf");
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); startActivity(i);
                } catch(Exception ex) { toast("No hay un lector PDF instalado."); }
            });
        }
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQ_PDF && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            Uri u=data.getData();
            try { getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch(Exception ignored) {}
            pdfs.add(u);
            java.util.HashSet<String> saved = new java.util.HashSet<>();
            for (Uri item : pdfs) saved.add(item.toString());
            getSharedPreferences("roboticlar", MODE_PRIVATE).edit().putStringSet("pdfs", saved).apply();
            renderPdfs();
        }
    }
    private void showRobot() {
        base("ROBÓTICA • CONTROL RC");
        status = text(isConnected() ? "● CONECTADO AL HC-05" : "● DESCONECTADO",16,isConnected()?0xff16804b:0xffb3261e);
        root.addView(status);
        Button connect = button("BUSCAR DISPOSITIVOS EMPAREJADOS / CONECTAR",0xff1769aa);
        root.addView(connect); connect.setOnClickListener(v -> chooseDevice());
        root.addView(text("Flechas: mantener presionado para mover; soltar para detener.",13,Color.DKGRAY));
        LinearLayout grid = new LinearLayout(this); grid.setOrientation(LinearLayout.VERTICAL); grid.setGravity(Gravity.CENTER);
        LinearLayout row1 = new LinearLayout(this); row1.setGravity(Gravity.CENTER);
        LinearLayout row2 = new LinearLayout(this); row2.setGravity(Gravity.CENTER);
        LinearLayout row3 = new LinearLayout(this); row3.setGravity(Gravity.CENTER);
        Button up=button("▲",0xff333333), left=button("◀",0xff333333), stop=button("■",0xff777777), right=button("▶",0xff333333), down=button("▼",0xff333333);
        int w=dp(82),h=dp(68);
        row1.addView(spacer(w,h)); row1.addView(up,new LinearLayout.LayoutParams(w,h)); row1.addView(spacer(w,h));
        row2.addView(left,new LinearLayout.LayoutParams(w,h)); row2.addView(stop,new LinearLayout.LayoutParams(w,h)); row2.addView(right,new LinearLayout.LayoutParams(w,h));
        row3.addView(spacer(w,h)); row3.addView(down,new LinearLayout.LayoutParams(w,h)); row3.addView(spacer(w,h));
        grid.addView(row1); grid.addView(row2); grid.addView(row3); root.addView(grid);
        movement(up,'U'); movement(down,'D'); movement(left,'L'); movement(right,'R');
        stop.setOnClickListener(v -> send('S'));
        root.addView(text("ACCIONES EDUCATIVAS",15,Color.DKGRAY));
        LinearLayout actions = new LinearLayout(this); actions.setGravity(Gravity.CENTER);
        Button a=roundButton("A",0xffd32f2f), b=roundButton("B",0xff1769aa), c=roundButton("C",0xff168b50), d=roundButton("D",0xffd2ad00);
        for(Button x:new Button[]{a,b,c,d}) { LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(68),1); lp.setMargins(dp(3),dp(4),dp(3),dp(4)); actions.addView(x,lp); }
        root.addView(actions);
        a.setOnClickListener(v -> send('A'));
        b.setOnClickListener(v -> resetApp());
        c.setOnClickListener(v -> { led=!led; send('C'); c.setAlpha(led?1f:0.65f); });
        d.setOnClickListener(v -> { beacon=!beacon; send('H'); d.setAlpha(beacon?1f:0.65f); });
        root.addView(text("A: buzzer  •  B: reiniciar app  •  C: LED derecha  •  D: baliza",12,Color.DKGRAY));
        Button back=button("Volver al inicio",0xff555555); root.addView(back); back.setOnClickListener(v -> { send('S'); showHome(); });
    }
    private View spacer(int w,int h) { View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(w,h)); return v; }
    private Button roundButton(String s,int color) {
        Button b=button(s,color); b.setTextSize(22); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color)); return b;
    }
    private void movement(Button b,char command) {
        b.setOnTouchListener((v,e) -> {
            if(e.getAction()==MotionEvent.ACTION_DOWN) {
                stopKeepAlive();
                send(command);
                keepAliveTask = new Runnable() {
                    @Override public void run() {
                        send(command);
                        keepAliveHandler.postDelayed(this, 250);
                    }
                };
                keepAliveHandler.postDelayed(keepAliveTask, 250);
                return true;
            }
            if(e.getAction()==MotionEvent.ACTION_UP || e.getAction()==MotionEvent.ACTION_CANCEL) {
                stopKeepAlive();
                send('S');
                return true;
            }
            return true;
        });
    }
    private void stopKeepAlive() {
        if(keepAliveTask!=null) keepAliveHandler.removeCallbacks(keepAliveTask);
        keepAliveTask=null;
    }
    private boolean isConnected() { return socket!=null && socket.isConnected() && output!=null; }
    private void chooseDevice() {
        if(adapter==null) { toast("Este equipo no dispone de Bluetooth."); return; }
        if(Build.VERSION.SDK_INT>=31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},REQ_BT); return;
        }
        if(!adapter.isEnabled()) { startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)); return; }
        try {
            Set<BluetoothDevice> paired=adapter.getBondedDevices();
            ArrayList<BluetoothDevice> devices=new ArrayList<>();
            ArrayList<String> names=new ArrayList<>();
            for(BluetoothDevice d:paired) { devices.add(d); names.add(d.getName()+"\\n"+d.getAddress()); }
            if(devices.isEmpty()) { toast("Primero emparejá el HC-05 desde Ajustes > Bluetooth del Android."); return; }
            new AlertDialog.Builder(this).setTitle("Dispositivos Bluetooth emparejados")
                .setItems(names.toArray(new String[0]),(dialog,which)->connect(devices.get(which))).setNegativeButton("Cancelar",null).show();
        } catch(SecurityException ex) { toast("Falta permiso Bluetooth."); }
    }
    private void connect(BluetoothDevice device) {
        status.setText("◌ CONECTANDO...");
        new Thread(() -> {
            try {
                closeConnection();
                BluetoothSocket s=device.createRfcommSocketToServiceRecord(SPP);
                s.connect(); OutputStream out=s.getOutputStream();
                socket=s; output=out;
                runOnUiThread(() -> { if(status!=null) { status.setText("● CONECTADO: "+device.getName()); status.setTextColor(0xff16804b); } toast("HC-05 conectado."); });
            } catch(Exception ex) {
                closeConnection();
                runOnUiThread(() -> { if(status!=null) { status.setText("● DESCONECTADO"); status.setTextColor(0xffb3261e); } toast("No se pudo conectar al HC-05."); });
            }
        }).start();
    }
    private synchronized void send(char c) {
        try { if(isConnected()) { output.write((byte)c); output.flush(); } }
        catch(Exception ex) { closeConnection(); if(status!=null) { status.setText("● DESCONECTADO"); status.setTextColor(0xffb3261e); } }
    }
    private synchronized void closeConnection() {
        try { if(output!=null) output.close(); } catch(Exception ignored) {}
        try { if(socket!=null) socket.close(); } catch(Exception ignored) {}
        output=null; socket=null;
    }
    private void resetApp() {
        send('S'); closeConnection(); led=false; beacon=false; showHome();
        toast("Aplicación reiniciada. Bluetooth desconectado.");
    }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    @Override public void onBackPressed() { send('S'); showHome(); }
    @Override protected void onDestroy() { stopKeepAlive(); send('S'); closeConnection(); super.onDestroy(); }
}
