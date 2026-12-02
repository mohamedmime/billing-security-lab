package local.billing.lab;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int bg=0xff101b24, panel=0xff1b303c, accent=0xff76dcc0, muted=0xffb8c8d0;
    private TextView status, network, totals, duration, notice;
    private Button power;
    private boolean running;
    private long start, rx0, tx0, mrx0, mtx0, startWall;
    private String initialTransport;
    private static final int EXPORT=42;
    private final Runnable tick = new Runnable(){public void run(){if(running){render();handler.postDelayed(this,1000);}}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(22),dp(24),dp(22),dp(24));scroll.addView(root);
        if(android.os.Build.VERSION.SDK_INT>=30) scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
        setContentView(scroll);
        text(root,"BILLING SECURITY LAB   /   4.0",14,accent,true);
        text(root,"Live diagnostics",32,Color.WHITE,true);
        text(root,"Read-only device measurements. No VPN or carrier billing changes.",15,muted,false);
        status=text(root,"READY",15,accent,true);
        power=new Button(this); power.setText("START MONITORING");power.setAllCaps(false);power.setTextColor(bg);power.setTextSize(17);power.setTypeface(null,Typeface.BOLD);power.setBackground(round(accent,28));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(64));pp.setMargins(0,dp(16),0,dp(16));root.addView(power,pp);power.setOnClickListener(v->{if(running)stop("Stopped by user");else begin();});
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(16),dp(12),dp(16),dp(12));card.setBackground(round(panel,18));root.addView(card,new LinearLayout.LayoutParams(-1,-2));
        network=text(card,"",16,accent,true);duration=text(card,"Session: 00:00",15,muted,false);totals=text(card,"No session yet",22,Color.WHITE,true);
        notice=text(root,"Measurements only while this screen is visible. All-interface counters may include background traffic. On a hotspot client, this is not the host phone's usage.",14,muted,false);
        button(root,"Export session CSV",()->export());
        button(root,"Open offline simulation • 30 days / 100 GB",()->{if(running)stop("Opened simulator");startActivity(new Intent(this,SimulationActivity.class));});
        text(root,"No data is uploaded. No packets are modified. Simulated quotas do not apply to real network usage.",13,muted,false);
        network.setText(transport());
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable round(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView text(LinearLayout p,String s,int sz,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sz);t.setTextColor(c);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(7),0,dp(7));p.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;}
    private void button(LinearLayout p,String s,Runnable r){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setOnClickListener(v->r.run());p.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    private String transport(){
        ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        Network n=cm.getActiveNetwork(); NetworkCapabilities c=n==null?null:cm.getNetworkCapabilities(n);
        if(c==null)return "Offline";
        String type=c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)?"VPN (existing)":c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Mobile data":"Other network";
        return type+(c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?" / Internet validated":" / Internet not validated");
    }
    private void begin(){start=SystemClock.elapsedRealtime();startWall=System.currentTimeMillis();rx0=TrafficStats.getTotalRxBytes();tx0=TrafficStats.getTotalTxBytes();mrx0=TrafficStats.getMobileRxBytes();mtx0=TrafficStats.getMobileTxBytes();initialTransport=transport();running=true;status.setText("MONITORING");power.setText("STOP MONITORING");tick.run();}
    private long delta(long now,long old){return old<0||now<old?-1:now-old;}
    private long sum(long a,long b){return a<0||b<0?-1:a+b;}
    private String mb(long b){return b<0?"Unavailable":String.format(Locale.US,"%,.2f MB",b/1000000.0);}
    private long[] values(){return new long[]{delta(TrafficStats.getTotalRxBytes(),rx0),delta(TrafficStats.getTotalTxBytes(),tx0),delta(TrafficStats.getMobileRxBytes(),mrx0),delta(TrafficStats.getMobileTxBytes(),mtx0)};}
    private void render(){long[] a=values();long seconds=(SystemClock.elapsedRealtime()-start)/1000;network.setText(transport());duration.setText(String.format(Locale.US,"Session: %02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60));totals.setText("All interfaces: "+mb(sum(a[0],a[1]))+"\nReceived: "+mb(a[0])+"\nSent: "+mb(a[1])+"\nMobile interfaces: "+mb(sum(a[2],a[3])));}
    private void stop(String why){if(!running)return;render();running=false;handler.removeCallbacks(tick);status.setText("SESSION ENDED");power.setText("START MONITORING");long[] a=values();String row=String.format(Locale.US,"%d,%d,%d,%s,%s,%d,%d,%d,%d,%s\n",startWall,System.currentTimeMillis(),SystemClock.elapsedRealtime()-start,initialTransport,transport(),a[0],a[1],a[2],a[3],why);
        try(FileOutputStream out=openFileOutput("sessions.csv",MODE_APPEND)){if(out.getChannel().size()==0)out.write("start_epoch_ms,end_epoch_ms,duration_ms,initial_network,final_network,all_rx_bytes,all_tx_bytes,mobile_rx_bytes,mobile_tx_bytes,end_reason\n".getBytes(StandardCharsets.UTF_8));out.write(row.getBytes(StandardCharsets.UTF_8));}catch(IOException e){notice.setText("Unable to save session log.");}
    }
    private void export(){if(running)stop("Export requested");if(!getFileStreamPath("sessions.csv").exists()){Toast.makeText(this,"Complete a monitoring session first.",Toast.LENGTH_SHORT).show();return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/csv");i.putExtra(Intent.EXTRA_TITLE,"network-diagnostics.csv");startActivityForResult(i,EXPORT);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==EXPORT&&result==RESULT_OK&&data!=null&&data.getData()!=null){try(InputStream in=openFileInput("sessions.csv");OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new IOException("No output");byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);Toast.makeText(this,"CSV saved",Toast.LENGTH_SHORT).show();}catch(IOException e){Toast.makeText(this,"Export failed",Toast.LENGTH_LONG).show();}}}
    @Override protected void onStop(){stop("Screen left foreground");super.onStop();}
    @Override protected void onDestroy(){handler.removeCallbacks(tick);super.onDestroy();}
}
