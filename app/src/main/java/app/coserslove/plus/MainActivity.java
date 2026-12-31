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

    private boolean isBlockedHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        // Block only the known promotional destination, not the whole gameossip.com domain.
        return h.equals("use.gameossip.com")
            || h.equals("www.bili-fun.com") || h.equals("bili-fun.com")
            || h.equals("toteling.xyz") || h.equals("www.toteling.xyz");
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        prefs = getSharedPreferences("coserslove_plus", MODE_PRIVATE);

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setBlockNetworkImage(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSupportMultipleWindows(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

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
                if (host != null && (host.equalsIgnoreCase("coserslove.com")
                    || host.equalsIgnoreCase("www.coserslove.com")
                    || host.equalsIgnoreCase("img.coserslove.com"))) return false;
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

        setContentView(web);
        web.loadUrl(HOME);
    }

    private void injectAdFilter(WebView view) {
        // Site inspection: ad slots are exposed as standalone "广告"/"推广" markers
        // in the video feed and album pages; promo navigation links point to
        // www.bili-fun.com and toteling.xyz; homepage promoted cards link to
        // use.gameossip.com. Do not blanket-hide generic CSS classes containing "ad".
        String script =
            "(function(){"
            + "if(window.__clpAdFilterInstalled){window.__clpCleanAds&&window.__clpCleanAds();return;}"
            + "window.__clpAdFilterInstalled=true;"
            + "var promoHosts=['use.gameossip.com','www.bili-fun.com','bili-fun.com','toteling.xyz'];"
            + "function hostOf(a){try{return new URL(a.href,location.href).hostname.toLowerCase();}catch(e){return '';}}"
            + "function isPromoHost(h){return promoHosts.some(function(x){return h===x||h.endsWith('.'+x);});}"
            + "function hidePromoLink(a){var n=a;for(var i=0;i<5&&n&&n.parentElement;i++){if(n.matches('li,article'))break;n=n.parentElement;}if(n&&n!==document.body)n.remove();else a.remove();}"
            + "function markerText(el){return /^(广告|推广|Promoted|Sponsored|Advertisement)$/i.test((el.textContent||'').replace(/\\s+/g,' ').trim());}"
            + "function clean(){"
            + "document.querySelectorAll('a[href]').forEach(function(a){var h=hostOf(a);if(isPromoHost(h))hidePromoLink(a);});"
            + "var walker=document.createTreeWalker(document.body,NodeFilter.SHOW_ELEMENT);var nodes=[];while(walker.nextNode())nodes.push(walker.currentNode);"
            + "nodes.forEach(function(el){if(!markerText(el)||el.children.length>0)return;"
            + "var box=el;for(var j=0;j<4&&box.parentElement&&box.parentElement!==document.body;j++){"
            + "var p=box.parentElement;var hasPromoLink=!!p.querySelector('a[href]')&&Array.from(p.querySelectorAll('a[href]')).some(function(a){return isPromoHost(hostOf(a));});"
            + "var hasFrame=!!p.querySelector('iframe,ins[data-ad], [data-ad-slot]');"
            + "if(hasPromoLink||hasFrame){box=p;break;}"
            + "if(p.children.length>3)break;box=p;"
            + "}"
            + "if(box&&box!==document.body)box.remove();"
            + "});"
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
