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
        settings.setStandardFontFamily("sans-serif");
        settings.setSansSerifFontFamily("sans-serif");
        settings.setTextZoom(Math.round(getResources().getConfiguration().fontScale*100));
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        page.setWebChromeClient(new WebChromeClient());
        page.setWebViewClient(new WebViewClient(){
            @Override public void onPageFinished(WebView v,String url){deviceType();}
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

    private void deviceType(){
        if(Build.VERSION.SDK_INT<31)return;
        new Thread(()->{
            for(int weight:new int[]{400,700})try{
                android.graphics.Paint paint=new android.graphics.Paint();
                paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT,weight,false));
                android.graphics.fonts.Font font=android.graphics.text.TextRunShaper
                        .shapeTextRun("A",0,1,0,1,0f,0f,false,paint).getFont(0);
                java.nio.ByteBuffer bytes=font.getBuffer().duplicate();
                bytes.rewind();
                if(bytes.remaining()>3500000 || bytes.getInt(0)==0x74746366)continue;
                byte[] data=new byte[bytes.remaining()];bytes.get(data);
                String content=android.util.Base64.encodeToString(data,android.util.Base64.NO_WRAP);
                runOnUiThread(()->{if(!isDestroyed())page.evaluateJavascript("useType("+weight+",'"+content+"')",null);});
            }catch(Exception ignored){ /* WebView falls back to system-ui */ }
        }).start();
    }

    private void readExport(android.net.Uri uri,boolean tasks){
        new Thread(()->{
            try(java.io.BufferedInputStream raw=new java.io.BufferedInputStream(getContentResolver().openInputStream(uri))){
                raw.mark(4);
                boolean archive=raw.read()==80&&raw.read()==75;
                raw.reset();
                JSONArray files=new JSONArray();
                try(java.util.zip.ZipInputStream zip=new java.util.zip.ZipInputStream(raw)){
                    int remaining=8000000,entries=0;
                    do{
                        boolean keep=true;
                        if(archive){
                            java.util.zip.ZipEntry entry=zip.getNextEntry();
                            if(entry==null)break;
                            if(++entries>512)throw new java.io.IOException();
                            String name=entry.getName().toLowerCase(java.util.Locale.ROOT);
                            keep=tasks?name.endsWith(".json")&&(name.contains("task")||name.contains("مهام")):name.endsWith(".ics");
                        }
                        java.io.InputStream stream=archive?zip:raw;
                        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                        byte[] buf=new byte[8192];int count;
                        while((count=stream.read(buf))!=-1){
                            if((remaining-=count)<0)throw new java.io.IOException();
                            if(keep)out.write(buf,0,count);
                        }
                        if(keep)files.put(out.toString("UTF-8"));
                    }while(archive);
                }
                String call="previewFiles("+tasks+","+files.toString().replace("\u2028","\\u2028").replace("\u2029","\\u2029")+")";
                runOnUiThread(()->{if(!isDestroyed())page.evaluateJavascript(call,null);});
            }catch(Exception ex){
                runOnUiThread(()->Toast.makeText(this,"Choose a readable export under 8 MB uncompressed",Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    @Override public void onBackPressed(){
        page.evaluateJavascript("!!document.getElementById('modal').innerHTML",v->{
            if("true".equals(v))page.evaluateJavascript("closeSheet()",null);
            else if(page.canGoBack())page.goBack();
            else finish();
        });
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==30||request==31){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme()))
                readExport(data.getData(),request==31);
            return;
        }
        if(request!=22||result!=RESULT_OK||data==null||data.getData()==null)return;
        android.net.Uri uri=data.getData();
        new Thread(()->{
            try {
                android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds=true;
                try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                    android.graphics.BitmapFactory.decodeStream(in,null,o);
                }
                o.inSampleSize=1;
                while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>768)o.inSampleSize*=2;
                o.inJustDecodeBounds=false;
                android.graphics.Bitmap image;
                try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                    image=android.graphics.BitmapFactory.decodeStream(in,null,o);
                }
                if(image==null)throw new java.io.IOException();
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                android.media.ThumbnailUtils.extractThumbnail(image,192,192).compress(android.graphics.Bitmap.CompressFormat.JPEG,92,out);
                String encoded=android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);
                runOnUiThread(()->page.evaluateJavascript("picked('"+encoded+"')",null));
            }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Could not open photo",Toast.LENGTH_SHORT).show());}
        }).start();
    }
    private int generation;
    private boolean showing;
    private void loadDevice(boolean enable,boolean ask){
        final int id=++generation;
        showing=enable;
        if(!enable)return;
        if(checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=0){
            if(ask)requestPermissions(new String[]{android.Manifest.permission.READ_CALENDAR},11);
            else page.evaluateJavascript("deviceResult(null)",null);
            return;
        }
        new Thread(()->{
            String result;
            try{result=DeviceEvents.read(this).toString();}
            catch(Exception ignored){result="null";}
            final String payload=result;
            runOnUiThread(()->{
                if(id==generation&&!isDestroyed())page.evaluateJavascript("deviceResult("+payload+")",null);
            });
        }).start();
    }
    @Override protected void onResume(){
        super.onResume();
        DateIcon.refresh(this);
        if(showing && checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==0)loadDevice(true,false);
    }
    final class LocalActions {
        @JavascriptInterface public void dateIcon(boolean value){
            getSharedPreferences("appearance",0).edit().putBoolean("date",value).apply();
            DateIcon.refresh(MainActivity.this);
        }
        @JavascriptInterface public void device(boolean enabled,boolean ask){
            runOnUiThread(()->loadDevice(enabled,ask));
        }
        @JavascriptInterface public void buzz(boolean confirm){
            runOnUiThread(()->page.performHapticFeedback(confirm&&Build.VERSION.SDK_INT>=30?
                android.view.HapticFeedbackConstants.CONFIRM:android.view.HapticFeedbackConstants.CLOCK_TICK));
        }
        @JavascriptInterface public void chooseExport(boolean tasks){
            runOnUiThread(()->{
                Intent choose=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                try{startActivityForResult(choose,tasks?31:30);}
                catch(ActivityNotFoundException e){Toast.makeText(MainActivity.this,"No file picker available",Toast.LENGTH_SHORT).show();}
            });
        }
        @JavascriptInterface public void photo(){
            runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),22));
        }
        @JavascriptInterface public void widget(String plans,boolean clock){
            getSharedPreferences("reminders",0).edit().putString("widget",plans).putBoolean("clock",clock).apply();
            AgendaWidget.refresh(MainActivity.this);
        }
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
        if(request==11)loadDevice(true,false);
        if(request==10 && (grants.length==0||grants[0]!=0)) Toast.makeText(this,"Reminders need notification permission",Toast.LENGTH_LONG).show();
    }
}
