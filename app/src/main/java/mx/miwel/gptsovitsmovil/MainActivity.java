package mx.miwel.gptsovitsmovil;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int PICK_FILE = 71;
    private ValueCallback<Uri[]> fileCallback;
    private WebView web;
    private EditText server;
    private TextView status;
    private android.content.SharedPreferences prefs;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("voz_mx",MODE_PRIVATE);home();}
    private void home(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(30),dp(22),dp(20));root.setBackgroundColor(Color.rgb(245,247,251));
        TextView title=new TextView(this);title.setText("Voz Mexicana 🇲🇽");title.setTextSize(26);title.setTextColor(Color.rgb(23,54,93));title.setTypeface(null,1);root.addView(title);
        TextView desc=new TextView(this);desc.setText("Síntesis de voz en español desde tu teléfono. El motor de IA se ejecuta en una computadora.");desc.setTextSize(14);desc.setTextColor(Color.rgb(71,85,105));LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(-1,-2);d.topMargin=dp(8);d.bottomMargin=dp(22);root.addView(desc,d);
        TextView label=new TextView(this);label.setText("Dirección del servidor");root.addView(label);
        server=new EditText(this);server.setSingleLine(true);server.setText(prefs.getString("server","http://192.168.1.100:8000"));server.setHint("http://IP-DE-TU-PC:8000");root.addView(server);
        Button go=new Button(this);go.setText("Conectar");root.addView(go);go.setOnClickListener(v->connect());
        status=new TextView(this);status.setText("Estado: sin conexión");LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(12);root.addView(status,st);
        TextView note=new TextView(this);note.setText("Conecta ambos equipos a la misma Wi-Fi. No expongas el servidor directamente a Internet.");LinearLayout.LayoutParams nt=new LinearLayout.LayoutParams(-1,-2);nt.topMargin=dp(24);root.addView(note,nt);setContentView(root);
    }
    private void connect(){
        String base=server.getText().toString().trim();Uri u=Uri.parse(base);
        if(!(base.startsWith("http://")||base.startsWith("https://"))||u.getHost()==null||base.contains("@")){status.setText("Dirección no válida.");return;}
        base=base.replaceAll("/$","");prefs.edit().putString("server",base).apply();open(base+"/mobile");
    }
    private void open(String url){
        web=new WebView(this);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setMediaPlaybackRequiresUserGesture(false);CookieManager.getInstance().setAcceptCookie(true);
        web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){String p=r.getUrl().getScheme();return !("http".equals(p)||"https".equals(p));}});
        web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;try{startActivityForResult(p.createIntent(),PICK_FILE);return true;}catch(Exception e){fileCallback=null;return false;}}});
        setContentView(web);web.loadUrl(url);
    }
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==PICK_FILE&&fileCallback!=null){fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res,data));fileCallback=null;}}
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else{web=null;home();}}
}
