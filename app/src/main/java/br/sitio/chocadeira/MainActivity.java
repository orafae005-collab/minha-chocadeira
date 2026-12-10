package br.sitio.chocadeira;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);   // guarda os dados (localStorage) na memória do tablet
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onPause() {
        super.onPause();
        // força gravar os dados no disco quando o app sai da tela
        android.webkit.CookieManager.getInstance().flush();
    }

    @Override
    public void onBackPressed() {
        // fecha janelinhas do app em vez de sair dele
        web.evaluateJavascript(
            "(function(){var d=document.getElementById('dlg'),m=document.getElementById('modal');" +
            "if(d&&d.style.display==='flex'){d.style.display='none';return 1;}" +
            "if(m&&m.style.display==='flex'){m.style.display='none';return 1;}return 0;})()",
            v -> { if (!"1".equals(v)) MainActivity.super.onBackPressed(); });
    }
}
