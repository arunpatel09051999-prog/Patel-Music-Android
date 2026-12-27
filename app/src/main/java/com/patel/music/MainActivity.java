package com.patel.music;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    LinearLayout results;
    EditText query;
    TextView searchIcon;
    WebView player;
    final int ink=Color.rgb(32,33,36), muted=Color.rgb(95,99,104), page=Color.WHITE;

    GradientDrawable shape(int color,int radius,int strokeColor) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if(strokeColor!=0) d.setStroke(1,strokeColor);
        return d;
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(page);
        LinearLayout root=new LinearLayout(this);
        root.setPadding(20,24,20,24);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root);
        setContentView(scroll);

        TextView brand=new TextView(this);
        brand.setText("Patel Music");
        brand.setTextColor(ink);
        brand.setTextSize(27);
        brand.setTypeface(null,Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams brandP=new LinearLayout.LayoutParams(-1,-2);
        brandP.topMargin=28;
        brandP.bottomMargin=8;
        root.addView(brand,brandP);

        TextView subtitle=new TextView(this);
        subtitle.setText("Find your favourite music");
        subtitle.setTextColor(muted);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subP=new LinearLayout.LayoutParams(-1,-2);
        subP.bottomMargin=30;
        root.addView(subtitle,subP);

        LinearLayout searchBox=new LinearLayout(this);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setPadding(16,2,8,2);
        searchBox.setBackground(shape(Color.WHITE,32,Color.rgb(218,220,224)));
        LinearLayout.LayoutParams sbp=new LinearLayout.LayoutParams(-1,54);
        sbp.bottomMargin=20;
        root.addView(searchBox,sbp);

        query=new EditText(this);
        query.setSingleLine(true);
        query.setTextSize(16);
        query.setTextColor(ink);
        query.setHintTextColor(muted);
        query.setHint("Search songs, artists...");
        query.setBackgroundColor(Color.TRANSPARENT);
        query.setPadding(0,0,8,0);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchBox.addView(query,new LinearLayout.LayoutParams(0,-1,1));

        searchIcon=new TextView(this);
        searchIcon.setText("🔍");
        searchIcon.setTextSize(22);
        searchIcon.setGravity(Gravity.CENTER);
        searchIcon.setPadding(8,0,8,0);
        searchBox.addView(searchIcon,new LinearLayout.LayoutParams(44,-1));
        searchIcon.setOnClickListener(v->doSearch());
        query.setOnEditorActionListener((v,a,e)->{doSearch();return true;});

        player=new WebView(this);
        player.setVisibility(View.GONE);
        player.setBackgroundColor(Color.BLACK);
        WebSettings ws=player.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(true);
        player.setWebChromeClient(new WebChromeClient());
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,(int)(getResources().getDisplayMetrics().density*220));
        pp.bottomMargin=18;
        root.addView(player,pp);

        results=new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        root.addView(results,new LinearLayout.LayoutParams(-1,-2));
        if(BuildConfig.YOUTUBE_API_KEY.isEmpty()) showMessage("YouTube API key is not configured.");
    }

    void showMessage(String s) {
        results.removeAllViews();
        TextView t=new TextView(this);
        t.setText(s);
        t.setTextColor(muted);
        t.setTextSize(14);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0,22,0,22);
        results.addView(t);
    }

    void doSearch() {
        String q=query.getText().toString().trim();
        if(q.isEmpty()){query.setError("Enter a song or artist");return;}
        if(BuildConfig.YOUTUBE_API_KEY.isEmpty()){showMessage("YouTube API key is not configured.");return;}
        searchIcon.setEnabled(false);
        showMessage("Searching...");
        new Thread(()->{
            try {
                String u="https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=20&q="+URLEncoder.encode(q,"UTF-8")+"&key="+URLEncoder.encode(BuildConfig.YOUTUBE_API_KEY,"UTF-8");
                HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
                c.setConnectTimeout(12000); c.setReadTimeout(12000);
                InputStream in=c.getInputStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] buf=new byte[4096]; int n;
                while((n=in.read(buf))>0) out.write(buf,0,n);
                JSONObject data=new JSONObject(out.toString("UTF-8"));
                JSONArray items=data.optJSONArray("items");
                c.disconnect();
                runOnUiThread(()->{
                    searchIcon.setEnabled(true);
                    results.removeAllViews();
                    if(items==null||items.length()==0){showMessage("No results found.");return;}
                    for(int i=0;i<items.length();i++){
                        JSONObject item=items.optJSONObject(i);
                        JSONObject id=item==null?null:item.optJSONObject("id");
                        JSONObject sn=item==null?null:item.optJSONObject("snippet");
                        if(id==null||sn==null) continue;
                        String video=id.optString("videoId");
                        if(!video.isEmpty()) addResult(sn.optString("title"),sn.optString("channelTitle"),video);
                    }
                    if(results.getChildCount()==0) showMessage("No playable results found.");
                });
            } catch(Exception ex) {
                runOnUiThread(()->{searchIcon.setEnabled(true);showMessage("Search failed. Check internet, API key and quota.");});
            }
        }).start();
    }

    void playInsideApp(String id) {
        player.setVisibility(View.VISIBLE);
        String html="<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width, initial-scale=1, maximum-scale=1'></head><body style='margin:0;background:#000'><iframe width='100%' height='220' src='https://www.youtube-nocookie.com/embed/"+id+"?playsinline=1&autoplay=1&rel=0' title='YouTube video player' frameborder='0' allow='accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share' allowfullscreen></iframe></body></html>";
        player.loadDataWithBaseURL("https://www.youtube-nocookie.com",html,"text/html","UTF-8",null);
    }

    void addResult(String title,String channel,String id) {
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(10,10,12,10);
        card.setBackground(shape(Color.WHITE,14,Color.rgb(232,234,237)));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.bottomMargin=12;
        results.addView(card,cp);

        ImageView thumb=new ImageView(this);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setBackground(shape(Color.rgb(245,245,245),9,0));
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams((int)(getResources().getDisplayMetrics().density*116),(int)(getResources().getDisplayMetrics().density*78));
        ip.rightMargin=12;
        card.addView(thumb,ip);
        loadThumbnail(thumb,"https://i.ytimg.com/vi/"+id+"/mqdefault.jpg");

        LinearLayout info=new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(info,new LinearLayout.LayoutParams(0,-2,1));

        TextView t=new TextView(this);
        t.setText(title);
        t.setTextColor(ink);
        t.setTextSize(14);
        t.setMaxLines(2);
        t.setTypeface(null,Typeface.BOLD);
        info.addView(t);

        TextView ch=new TextView(this);
        ch.setText(channel);
        ch.setTextColor(muted);
        ch.setTextSize(12);
        ch.setMaxLines(1);
        ch.setPadding(0,5,0,8);
        info.addView(ch);

        TextView play=new TextView(this);
        play.setText("PLAY ▶");
        play.setTextColor(Color.rgb(26,115,232));
        play.setTextSize(12);
        play.setTypeface(null,Typeface.BOLD);
        info.addView(play);
        View.OnClickListener listener=v->{playInsideApp(id);player.requestFocus();};
        play.setOnClickListener(listener);
        thumb.setOnClickListener(listener);
        card.setOnClickListener(listener);
    }

    void loadThumbnail(ImageView view,String url) {
        new Thread(()->{
            try {
                HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
                c.setConnectTimeout(10000); c.setReadTimeout(10000);
                Bitmap bmp=BitmapFactory.decodeStream(c.getInputStream());
                c.disconnect();
                if(bmp!=null) runOnUiThread(()->view.setImageBitmap(bmp));
            } catch(Exception ignored) {}
        }).start();
    }

    @Override public void onBackPressed() {
        if(player!=null && player.getVisibility()==View.VISIBLE) {
            player.loadUrl("about:blank");
            player.setVisibility(View.GONE);
        } else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if(player!=null) player.destroy();
        super.onDestroy();
    }
}