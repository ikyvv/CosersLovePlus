package app.coserslove.plus;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import android.content.*;
import android.graphics.Color;

public class MainActivity extends Activity {
    private WebView web;
    private SharedPreferences prefs;
    private final String HOME = "https://coserslove.com/";
    private final String[] urls = {
        "https://coserslove.com/",
        "https://coserslove.com/cosers",
        "https://coserslove.com/reels"
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        prefs = getSharedPreferences("coserslove_plus", MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSupportMultipleWindows(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("https://coserslove.com/")) return false;
                if (url.startsWith("https://") || url.startsWith("http://")) {
                    startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl()));
                    return true;
                }
                return true;
            }

            @Override public void onPageFinished(WebView view, String url) {
                // Hide only clearly labeled promotional cards; preserve ordinary gallery content.
                String script = "(function(){"
                    + "var nodes=document.querySelectorAll('article,li,[class*=ad],[class*=promo],[class*=sponsor]');"
                    + "nodes.forEach(function(n){"
                    + "var t=(n.innerText||'').trim();"
                    + "var h=(n.querySelector('a')||{}).href||'';"
                    + "if((/^(推广|广告|Sponsored|Promotion)$/i.test(t)||/use\\.gameossip\\.com/i.test(h))&&t.length<120){n.style.display='none';}"
                    + "});})();";
                view.evaluateJavascript(script, null);
            }
        });

        root.addView(web, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1
        ));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Color.WHITE);
        nav.setElevation(8);
        String[] names = {"首页", "Coser", "短视频", "收藏"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView item = new TextView(this);
            item.setText(names[i]);
            item.setTextColor(Color.rgb(30,30,35));
            item.setTextSize(13);
            item.setGravity(Gravity.CENTER);
            item.setPadding(4, 14, 4, 14);
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> {
                if (index == 3) showFavorites();
                else web.loadUrl(urls[index]);
            });
        }
        root.addView(nav);
        setContentView(root);
        web.loadUrl(HOME);
    }

    private void showFavorites() {
        String saved = prefs.getString("favorites", "");
        new AlertDialog.Builder(this)
            .setTitle("收藏")
            .setMessage(saved.isEmpty() ? "暂时没有收藏。当前版本可浏览官网内容。" : saved)
            .setPositiveButton("返回", (d, w) -> { })
            .show();
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (web != null) {
            web.loadUrl("about:blank");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
