package bt.device.tracker;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class LocViewer extends AppCompatActivity {

    String car_name;
    private MyApplication application;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loc_viewer);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        WebView myWebView = findViewById(R.id.webview);
        String st = getIntent().getStringExtra("filestr");
        final Uri uri = st != null ? Uri.parse(st) : null;
        car_name = getIntent().getStringExtra("name");
        this.application = (MyApplication) this.getApplication();

        FloatingActionButton fab = findViewById(R.id.fab);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (uri == null) return;
                Intent intent = new Intent();
                intent.setAction(Intent.ACTION_VIEW);
                intent.setData(uri.normalizeScheme());

                Intent shortcutIntent = new Intent();
                shortcutIntent.putExtra(Intent.EXTRA_SHORTCUT_NAME, car_name);
                shortcutIntent.putExtra(Intent.EXTRA_SHORTCUT_ICON, R.drawable.car2);
                shortcutIntent.putExtra("android.intent.extra.shortcut.ICON_RESOURCE", Intent.ShortcutIconResource.fromContext(application, R.drawable.car2));
                shortcutIntent.putExtra(Intent.EXTRA_SHORTCUT_INTENT, intent);
                shortcutIntent.setAction("com.android.launcher.action.INSTALL_SHORTCUT");
                shortcutIntent.putExtra("duplicate", false);

                sendBroadcast(shortcutIntent);
            }
        });
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            if (car_name != null && !car_name.isEmpty()) {
                getSupportActionBar().setTitle(car_name);
            }
        }

        myWebView.getSettings().setJavaScriptEnabled(true);
        myWebView.getSettings().setAllowFileAccess(true);
        myWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return openExternalMapLink(request.getUrl());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return openExternalMapLink(Uri.parse(url));
            }
        });

        if (uri != null) {
            myWebView.loadUrl(uri.toString());
        }
    }

    private boolean openExternalMapLink(Uri linkUri) {
        if (linkUri == null) return false;
        String scheme = linkUri.getScheme();
        if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
            String url = linkUri.toString();
            if (url.startsWith("http://")) {
                url = "https://" + url.substring("http://".length());
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                return true;
            } catch (Exception ignored) {}
        }
        return false;
    }
}
