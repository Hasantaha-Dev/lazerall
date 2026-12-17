package com.duello.ar;
import android.app.*; import android.os.*; import android.webkit.*; import android.content.*; import android.net.Uri;
import android.widget.Toast;
import androidx.webkit.WebViewAssetLoader; import androidx.core.content.FileProvider;
import org.json.*; import java.io.*; import java.net.*; import java.nio.file.*;

public class MainActivity extends Activity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    if (checkSelfPermission(android.Manifest.permission.CAMERA) != 0)
      requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 1);
    WebView w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.getSettings().setMediaPlaybackRequiresUserGesture(false);
    WebViewAssetLoader l = new WebViewAssetLoader.Builder()
      .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
    w.setWebViewClient(new WebViewClient() {
      public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return l.shouldInterceptRequest(r.getUrl()); }
    });
    w.setWebChromeClient(new WebChromeClient() {
      public void onPermissionRequest(PermissionRequest r) { r.grant(r.getResources()); }
    });
    setContentView(w);
    w.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    new Thread(this::kontrol).start();
  }
  public void onWindowFocusChanged(boolean f) {
    super.onWindowFocusChanged(f);
    if (f) getWindow().getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
      | android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | android.view.View.SYSTEM_UI_FLAG_FULLSCREEN);
  }
  void kontrol() {
    try (InputStream in = new URL("https://api.github.com/repos/" + BuildConfig.REPO + "/releases/latest").openStream()) {
      ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
      while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
      JSONObject j = new JSONObject(o.toString("UTF-8"));
      if (Integer.parseInt(j.getString("tag_name").substring(1)) <= BuildConfig.VERSION_CODE) return;
      String url = j.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
      runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Yeni sürüm var")
        .setPositiveButton("Güncelle", (d, i) -> new Thread(() -> indir(url)).start())
        .setNegativeButton("Sonra", null).show());
    } catch (Exception e) { /* internet yoksa ya da sürüm yoksa oyun devam eder */ }
  }
  void indir(String url) {
    runOnUiThread(() -> Toast.makeText(this, "İndiriliyor…", Toast.LENGTH_LONG).show());
    try (InputStream in = new URL(url).openStream()) {
      File f = new File(getCacheDir(), "yeni.apk");
      Files.copy(in, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
      Uri u = FileProvider.getUriForFile(this, "com.duello.ar.files", f);
      startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    } catch (Exception e) {
      runOnUiThread(() -> Toast.makeText(this, "Güncelleme indirilemedi", Toast.LENGTH_LONG).show());
    }
  }
}
