package com.flux.calendar;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.Color;
import android.os.*;
import android.provider.CalendarContract;
import android.webkit.*;
import android.view.View;
import android.widget.Toast;
import org.json.*;
import java.time.*;

public final class MainActivity extends Activity {
    private WebView page;
    private int tone(String name) {
        int id = getResources().getIdentifier(name,"color","android");
        return id == 0 ? 0 : getColor(id);
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true);
        page = new WebView(this);
        WebSettings settings = page.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        page.setWebChromeClient(new WebChromeClient());
        page.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                return !"file:///android_asset/index.html".equals(r.getUrl().buildUpon().clearQuery().fragment(null).build().toString());
            }
        });
        page.addJavascriptInterface(new LocalActions(),"Flux");
        setContentView(page);
        StringBuilder url = new StringBuilder("file:///android_asset/index.html?");
        String[] colors = {"system_accent1_200","system_neutral1_900","system_neutral2_800",
                           "system_accent1_800","system_accent2_700","system_accent1_100"};
        for (int i=0; i<colors.length; i++) {
            if(i>0) url.append(",");
            url.append(tone(colors[i]));
        }
        page.loadUrl(url.toString());
    }
    @Override public void onBackPressed(){
        page.evaluateJavascript("!!document.getElementById('modal').innerHTML",v->{
            if("true".equals(v))page.evaluateJavascript("closeSheet()",null);
            else if(page.canGoBack())page.goBack();
            else finish();
        });
    }
    final class LocalActions {
        @JavascriptInterface public boolean dark(){
            return (getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        }
        @JavascriptInterface public void bars(String bg,String dock,boolean dark){
            runOnUiThread(()->{
                getWindow().setStatusBarColor(Color.parseColor(bg));
                getWindow().setNavigationBarColor(Color.parseColor(dock));
                getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            });
        }
        @JavascriptInterface public void schedule(String items,boolean prompt){
            Reminders.update(MainActivity.this,items);
            if(prompt && Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)
                runOnUiThread(()->requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},10));
        }
        @JavascriptInterface public void calendar(String json){
            runOnUiThread(()->{
                try {
                    JSONObject item=new JSONObject(json);
                    boolean all=item.getBoolean("all");
                    ZonedDateTime from=LocalDate.parse(item.getString("date")).atStartOfDay(all?ZoneOffset.UTC:ZoneId.systemDefault()).plusMinutes(all?0:item.getInt("time"));
                    Intent i=new Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.Events.TITLE,item.getString("name"))
                        .putExtra(CalendarContract.Events.EVENT_LOCATION,item.optString("place"))
                        .putExtra(CalendarContract.Events.DESCRIPTION,item.optString("notes"))
                        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY,all)
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,from.toInstant().toEpochMilli())
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,from.plusMinutes(all?1440:item.getInt("len")).toInstant().toEpochMilli());
                    startActivity(i);
                } catch(Exception ex){Toast.makeText(MainActivity.this,"No calendar editor available",Toast.LENGTH_SHORT).show();}
            });
        }
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(request,permissions,grants);
        if(request==10 && (grants.length==0||grants[0]!=0)) Toast.makeText(this,"Reminders need notification permission",Toast.LENGTH_LONG).show();
    }
}
