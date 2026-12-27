package com.patel.music;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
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
    Button search;
    WebView player;
    int white=Color.WHITE, muted=Color.rgb(170,170,180), bg=Color.rgb(15,16,22), accent=Color.rgb(29,185,84);

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);
        scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(this);
        root.setPadding(20,28,20,20);
        root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root);
        setContentView(scroll);

        TextView brand=new TextView(this);
        brand.setText("PATEL MUSIC");
        brand.setTextColor(accent);
        brand.setTextSize(25);
        brand.setTypeface(null,Typeface.BOLD);
        root.addView(brand);

        TextView subtitle=new TextView(this);
        subtitle.setText("Search and play music inside the app");
        subtitle.setTextColor(muted);
        subtitle.setTextSize(14);
        subtitle.setPadding(0,6,0,18);
        root.addView(subtitle);

        player=new WebView(this);
        player.setVisibility(View.GONE);
        player.setBackgroundColor(Color.BLACK);
        WebSettings ws=player.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(true);
        player.setWebChromeClient(new WebChromeClient());
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1, (int)(getResources().getDisplayMetrics().density*220));
        pp.bottomMargin=16;
        root.addView(player,pp);

        query=new EditText(this);
        query.setSingleLine(true);
        query.setHint("Search songs, artists...");
        query.setHintTextColor(muted);
        query.setTextColor(white);
        query.setPadding(16,12,16,12);
        query.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        root.addView(query);

        search=new Button(this);
        search.setText("SEARCH SONGS");
        search.setTextColor(Color.BLACK);
        search.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);
        bp.topMargin=10;
        root.addView(search,bp);

        results=new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);
        rp.topMargin=20;
        root.addView(results,rp);

        search.setOnClickListener(v->doSearch());
        query.setOnEditorActionListener((v,a,e)->{doSearch();return true;});
        if(BuildConfig.YOUTUBE_API_KEY.isEmpty()) showMessage("YouTube API key is not configured.");
    }

    void showMessage(String s) {
        results.removeAllViews();
        TextView t=new TextView(this);
        t.setText(s);
        t.setTextColor(muted);
        t.setTextSize(15);
        t.setPadding(0,14,0,14);
        results.addView(t);
    }

    void doSearch() {
        String q=query.getText().toString().trim();
        if(q.isEmpty()){query.setError("Enter a song or artist");return;}
        if(BuildConfig.YOUTUBE_API_KEY.isEmpty()){showMessage("YouTube API key is not configured.");return;}
        search.setEnabled(false);
        showMessage("Searching...");
        new Thread(()->{
            try {
                String u="https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=20&q="+URLEncoder.encode(q,"UTF-8")+"&key="+URLEncoder.encode(BuildConfig.YOUTUBE_API_KEY,"UTF-8");
                HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
                c.setConnectTimeout(12000);
                c.setReadTimeout(12000);
                InputStream in=c.getInputStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] buf=new byte[4096];
                int n;
                while((n=in.read(buf))>0) out.write(buf,0,n);
                JSONObject data=new JSONObject(out.toString("UTF-8"));
                JSONArray items=data.optJSONArray("items");
                c.disconnect();
                runOnUiThread(()->{
                    search.setEnabled(true);
                    results.removeAllViews();
                    if(items==null||items.length()==0){showMessage("No results found.");return;}
                    for(int i=0;i<items.length();i++){
                        JSONObject item=items.optJSONObject(i);
                        JSONObject id=item==null?null:item.optJSONObject("id");
                        JSONObject sn=item==null?null:item.optJSONObject("snippet");
                        if(id==null||sn==null) continue;
                        String video=id.optString("videoId");
                        if(video.isEmpty()) continue;
                        addResult(sn.optString("title"),sn.optString("channelTitle"),video);
                    }
                    if(results.getChildCount()==0) showMessage("No playable results found.");
                });
            } catch(Exception ex) {
                runOnUiThread(()->{search.setEnabled(true);showMessage("Search failed. Check internet, API key and quota.");});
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
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14,14,14,14);
        card.setBackgroundColor(Color.rgb(30,32,40));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.bottomMargin=10;
        results.addView(card,cp);

        TextView t=new TextView(this);
        t.setText(title);
        t.setTextColor(white);
        t.setTextSize(16);
        t.setTypeface(null,Typeface.BOLD);
        card.addView(t);

        TextView ch=new TextView(this);
        ch.setText(channel);
        ch.setTextColor(muted);
        ch.setTextSize(13);
        ch.setPadding(0,5,0,8);
        card.addView(ch);

        Button play=new Button(this);
        play.setText("PLAY IN PATEL MUSIC ▶");
        play.setOnClickListener(v->{
            playInsideApp(id);
            player.requestFocus();
        });
        card.addView(play);
    }

    @Override public void onBackPressed() {
        if(player!=null && player.getVisibility()==View.VISIBLE) {
            player.loadUrl("about:blank");
            player.setVisibility(View.GONE);
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onDestroy() {
        if(player!=null) player.destroy();
        super.onDestroy();
    }
}
