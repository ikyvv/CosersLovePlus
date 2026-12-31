package app.coserslove.plus;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView web;
    private SharedPreferences prefs;
    private static final String HOME = "https://coserslove.com/";
    private static final String[] URLS = {
        HOME, "https://coserslove.com/cosers", "https://coserslove.com/reels"
    };

    private boolean isBlockedHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("use.gameossip.com")
            || h.equals("gameossip.com") || h.endsWith(".gameossip.com")
            || h.equals("bili-fun.com") || h.endsWith(".bili-fun.com")
            || h.equals("toteling.xyz") || h.endsWith(".toteling.xyz");
    }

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
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (isBlockedHost(request.getUrl().getHost())) {
                    return new WebResourceResponse("text/plain", "UTF-8", 204, "No Content",
                        new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (isBlockedHost(host)) return true;
                if (host != null && host.equalsIgnoreCase("coserslove.com")) return false;
                if ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    return true;
                }
                return true;
            }

            @Override public void onPageFinished(WebView view, String url) {
                injectAdFilter(view);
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
                else web.loadUrl(URLS[index]);
            });
        }
        root.addView(nav);
        setContentView(root);
        web.loadUrl(HOME);
    }

    private void injectAdFilter(WebView view) {
        String script =
            "(function(){"
            + "if(window.__clpAdFilterInstalled){window.__clpCleanAds&&window.__clpCleanAds();return;}"
            + "window.__clpAdFilterInstalled=true;"
            + "var badHosts=['use.gameossip.com','gameossip.com','bili-fun.com','toteling.xyz'];"
            + "function badUrl(a){try{var h=new URL(a.href,location.href).hostname.toLowerCase();return badHosts.some(function(x){return h===x||h.endsWith('.'+x);});}catch(e){return false;}}"
            + "function hide(el){if(!el||el===document.body||el===document.documentElement)return;el.style.setProperty('display','none','important');el.setAttribute('data-clp-hidden','1');}"
            + "function clean(){"
            + "document.querySelectorAll('a[href]').forEach(function(a){"
            + "var txt=(a.innerText||a.textContent||'').trim();"
            + "if(badUrl(a)){var p=a;for(var i=0;i<7&&p&&p.parentElement;i++){if(p.matches('article,li,[class*=card],[class*=item],[class*=ad],[class*=promo]'))break;p=p.parentElement;}hide(p||a);}"
            + "if(/^(成人影院|AI女友|推广|广告|赞助|Sponsored|Promotion)$/i.test(txt)){"
            + "var inNav=!!a.closest('nav,header,[role=navigation]');"
            + "if(inNav && (badUrl(a)||/^(成人影院|AI女友)$/i.test(txt)))hide(a.closest('li')||a);"
            + "if(/^(推广|广告|赞助|Sponsored|Promotion)$/i.test(txt)){var p=a;for(var j=0;j<6&&p&&p.parentElement;j++){if(p.matches('article,li,[class*=card],[class*=item],[class*=ad],[class*=promo]'))break;p=p.parentElement;}hide(p||a);}"
            + "}"
            + "});"
            + "document.querySelectorAll('[class*=ad],[id*=ad-],[class*=sponsor],[class*=promotion]').forEach(function(n){if(n.getAttribute('data-clp-hidden')!=='1'&&(n.innerText||'').length<500)hide(n);});"
            + "}"
            + "window.__clpCleanAds=clean;clean();"
            + "new MutationObserver(function(){clean();}).observe(document.documentElement,{childList:true,subtree:true});"
            + "})();";
        view.evaluateJavascript(script, null);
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
