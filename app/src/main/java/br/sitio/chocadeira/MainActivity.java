package br.sitio.chocadeira;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PEDIDO_PERMISSAO = 1;
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Ponte(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");

        // Pede permissão para gravar na pasta do tablet (fica salva mesmo se desinstalar o app)
        if (Build.VERSION.SDK_INT >= 23 && !temPermissao()) {
            requestPermissions(new String[]{
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE}, PEDIDO_PERMISSAO);
        }
    }

    private boolean temPermissao() {
        return Build.VERSION.SDK_INT < 23 ||
                checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == PEDIDO_PERMISSAO) {
            // recarrega para puxar os dados que já estavam guardados na pasta
            web.reload();
        }
    }

    static File pasta() {
        return new File(Environment.getExternalStorageDirectory(), "MinhaChocadeira");
    }

    static void gravar(File f, String txt) throws Exception {
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        FileOutputStream o = new FileOutputStream(tmp);
        o.write(txt.getBytes("UTF-8"));
        o.getFD().sync();
        o.close();
        if (f.exists()) f.delete();
        if (!tmp.renameTo(f)) throw new Exception("rename");
    }

    class Ponte {
        @JavascriptInterface
        public boolean podeSalvar() {
            return temPermissao();
        }

        @JavascriptInterface
        public String onde() {
            return pasta().getAbsolutePath();
        }

        @JavascriptInterface
        public boolean salvar(String json) {
            if (!temPermissao()) return false;
            try {
                File d = pasta();
                d.mkdirs();
                gravar(new File(d, "dados.json"), json);
                // uma cópia por dia, guardando os últimos 30 dias
                File b = new File(d, "copias");
                b.mkdirs();
                String dia = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                gravar(new File(b, "dados-" + dia + ".json"), json);
                File[] lista = b.listFiles();
                if (lista != null && lista.length > 30) {
                    Arrays.sort(lista);
                    for (int i = 0; i < lista.length - 30; i++) lista[i].delete();
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public String ler() {
            try {
                File f = new File(pasta(), "dados.json");
                if (!temPermissao() || !f.exists()) return "";
                FileInputStream in = new FileInputStream(f);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close();
                return out.toString("UTF-8");
            } catch (Exception e) {
                return "";
            }
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript(
            "(function(){var d=document.getElementById('dlg'),m=document.getElementById('modal');" +
            "if(d&&d.style.display==='flex'){d.style.display='none';return 1;}" +
            "if(m&&m.style.display==='flex'){m.style.display='none';return 1;}return 0;})()",
            v -> { if (!"1".equals(v)) MainActivity.super.onBackPressed(); });
    }
}
