package local.billing.lab;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public class SimulationActivity extends Activity {
    private static final String HOST = "billing-lab.invalid";
    private static final int EXPORT = 81;
    private String pending;
    private WebView web;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) pending = state.getString("pending");
        web = new WebView(this);
        web.setBackgroundColor(0xff101b24);
        // Keep content below system bars on recent Android versions.
        web.setOnApplyWindowInsetsListener((v, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            }
            return insets;
        });
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        web.addJavascriptInterface(new ExportBridge(), "AndroidLab");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri uri = r.getUrl();
                if ("https".equals(uri.getScheme()) && HOST.equals(uri.getHost()) && "GET".equals(r.getMethod())) {
                    String path = uri.getPath();
                    if ("/index.html".equals(path) || "/model.js".equals(path)) {
                        try {
                            String mime = path.endsWith(".js") ? "application/javascript" : "text/html";
                            return new WebResourceResponse(mime, "UTF-8", getAssets().open(path.substring(1)));
                        } catch (IOException ignored) { }
                    }
                }
                return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
        });
        web.loadUrl("https://" + HOST + "/index.html");
    }
    public class ExportBridge {
        @JavascriptInterface public void saveCsv(String csv) {
            if (csv == null || csv.length() > 1500000) return;
            runOnUiThread(() -> {
                if (pending != null) return;
                pending = csv;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/csv");
                i.putExtra(Intent.EXTRA_TITLE, "billing-lab-history.csv");
                try { startActivityForResult(i, EXPORT); }
                catch (Exception e) { pending = null; Toast.makeText(SimulationActivity.this,"Unable to open file picker",Toast.LENGTH_LONG).show(); }
            });
        }
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("pending", pending);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if (request != EXPORT) return;
        String csv = pending; pending = null;
        if (result != RESULT_OK || data == null || data.getData() == null || csv == null) return;
        try (OutputStream stream = getContentResolver().openOutputStream(data.getData(), "wt")) {
            if (stream == null) throw new IOException("No stream");
            stream.write(csv.getBytes(StandardCharsets.UTF_8));
            Toast.makeText(this,"CSV saved",Toast.LENGTH_SHORT).show();
        } catch (IOException e) { Toast.makeText(this,"Export failed",Toast.LENGTH_LONG).show(); }
    }
}
