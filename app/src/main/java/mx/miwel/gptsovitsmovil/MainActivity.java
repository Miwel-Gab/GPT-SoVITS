package mx.miwel.gptsovitsmovil;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int PICK_FILE = 71;
    private ValueCallback<Uri[]> fileCallback;
    private WebView web;
    private EditText server;
    private TextView status;
    private Button connectButton;
    private android.content.SharedPreferences prefs;
    private final ExecutorService network = Executors.newSingleThreadExecutor();

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("voz_mx", MODE_PRIVATE);
        home();
    }

    private void home() {
        web = null;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(22), dp(30), dp(22), dp(20));
        root.setBackgroundColor(Color.rgb(245,247,251));

        TextView title = new TextView(this);
        title.setText("Voz Mexicana 🇲🇽");
        title.setTextSize(26);
        title.setTextColor(Color.rgb(23,54,93));
        title.setTypeface(null, 1);
        root.addView(title);

        TextView desc = new TextView(this);
        desc.setText("Síntesis de voz en español desde tu teléfono. El motor de IA se ejecuta en una computadora.");
        desc.setTextSize(14);
        desc.setTextColor(Color.rgb(71,85,105));
        LinearLayout.LayoutParams d = new LinearLayout.LayoutParams(-1,-2);
        d.topMargin = dp(8); d.bottomMargin = dp(22);
        root.addView(desc,d);

        TextView label = new TextView(this);
        label.setText("Dirección del servidor");
        root.addView(label);

        server = new EditText(this);
        server.setSingleLine(true);
        server.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI );
        server.setText(prefs.getString("server",""));
        server.setHint("http://IP-DE-TU-PC:8000");
        root.addView(server);

        connectButton = new Button(this);
        connectButton.setText("COMPROBAR Y CONECTAR");
        root.addView(connectButton);
        connectButton.setOnClickListener(v -> connect());

        status = new TextView(this);
        status.setText("Estado: introduce la dirección real del servidor.");
        status.setTextSize(14);
        status.setTextColor(Color.rgb(71,85,105));
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1,-2);
        st.topMargin = dp(12);
        root.addView(status,st);

        TextView note = new TextView(this);
        note.setText("La computadora debe tener iniciado Voz Mexicana (XTTS-v2) y estar conectada a la misma Wi-Fi. No uses una IP de ejemplo.");
        note.setTextSize(13);
        note.setTextColor(Color.rgb(71,85,105));
        LinearLayout.LayoutParams nt = new LinearLayout.LayoutParams(-1,-2);
        nt.topMargin = dp(24);
        root.addView(note,nt);
        setContentView(root);
    }

    private void connect() {
        String base = server.getText().toString().trim().replaceAll("/+$","");
        Uri u = Uri.parse(base);
        if (!(base.startsWith("http://") || base.startsWith("https://")) ||
                u.getHost() == null || base.contains("@") || u.getPort() == 0) {
            status.setText("Dirección no válida. Ejemplo: http://192.168.1.25:8000");
            return;
        }
        prefs.edit().putString("server",base).apply();
        connectButton.setEnabled(false);
        status.setText("Comprobando conexión con el servidor…");
        final String target = base;
        network.execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection)new URL(target + "/health").openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setInstanceFollowRedirects(false);
                int response = conn.getResponseCode();
                if (response < 200 || response >= 300) {
                    throw new Exception("El servidor respondió HTTP " + response + ".");
                }
                runOnUiThread(() -> {
                    status.setText("Servidor encontrado. Abriendo la aplicación…");
                    connectButton.setEnabled(true);
                    open(target + "/mobile");
                });
            } catch (Exception e) {
                String reason = e.getMessage();
                if (reason == null || reason.trim().isEmpty()) reason = e.getClass().getSimpleName();
                final String message = reason;
                runOnUiThread(() -> {
                    connectButton.setEnabled(true);
                    status.setText("Sin conexión: " + message +
                            "\nVerifica que XTTS esté iniciado, la IP sea correcta y ambos equipos usen la misma Wi-Fi.");
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private void open(String url) {
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        CookieManager.getInstance().setAcceptCookie(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                return !("http".equals(scheme) || "https".equals(scheme));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) {
                    runOnUiThread(() -> {
                        web = null;
                        home();
                        status.setText("No se pudo abrir /mobile. Comprueba que el backend esté activo.");
                    });
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    startActivityForResult(p.createIntent(),PICK_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
        });
        setContentView(web);
        web.loadUrl(url);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req,res,data);
        if (req == PICK_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res,data));
            fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else home();
    }

    @Override protected void onDestroy() {
        network.shutdownNow();
        super.onDestroy();
    }
}