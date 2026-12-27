package com.patel.music;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    LinearLayout results; EditText query; Button search;
    int white=Color.WHITE, muted=Color.rgb(170,170,180), bg=Color.rgb(15,16,22), accent=Color.rgb(29,185,84);
    @Override public void onCreate(Bundle b){ super.onCreate(b); getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(bg); LinearLayout root=new LinearLayout(this); root.setPadding(20,28,20,20); root.setOrientation(1); scroll.addView(root); setContentView(scroll);
        TextView brand=new TextView(this); brand.setText("PATEL MUSIC"); brand.setTextColor(accent); brand.setTextSize(25); brand.setTypeface(null,Typeface.BOLD); root.addView(brand);
        TextView subtitle=new TextView(this); subtitle.setText("Find your next favourite song"); subtitle.setTextColor(muted); subtitle.setTextSize(14); subtitle.setPadding(0,6,0,22); root.addView(subtitle);
        query=new EditText(this); query.setSingleLine(true); query.setHint("Search songs, artists..."); query.setHintTextColor(muted); query.setTextColor(white); query.setPadding(16,12,16,12); query.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent)); root.addView(query);
        search=new Button(this); search.setText("SEARCH YOUTUBE"); search.setTextColor(Color.BLACK); search.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent)); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2); bp.topMargin=12; root.addView(search,bp);
        results=new LinearLayout(this); results.setOrientation(1); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.topMargin=22; root.addView(results,rp);
        search.setOnClickListener(v->doSearch()); query.setOnEditorActionListener((v,a,e)->{doSearch();return true;});
        if(BuildConfig.YOUTUBE_API_KEY.isEmpty()) showMessage("Add your YouTube API key as GitHub Actions secret YOUTUBE_API_KEY, then rebuild.");
    }
    void showMessage(String s){ results.removeAllViews(); TextView t=new TextView(this); t.setText(s); t.setTextColor(muted); t.setTextSize(15); t.setPadding(0,14,0,14); results.addView(t); }
    void doSearch(){ String q=query.getText().toString().trim(); if(q.isEmpty()){query.setError("Enter a song or artist");return;} if(BuildConfig.YOUTUBE_API_KEY.isEmpty()){showMessage("YouTube API key is not configured yet.");return;} search.setEnabled(false); showMessage("Searching YouTube..."); new Thread(()->{ try {
        String u="https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=20&q="+URLEncoder.encode(q,"UTF-8")+"&key="+URLEncoder.encode(BuildConfig.YOUTUBE_API_KEY,"UTF-8");
        HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection(); c.setConnectTimeout(12000); c.setReadTimeout(12000); InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buf=new byte[4096]; int n; while((n=in.read(buf))>0)out.write(buf,0,n); JSONObject data=new JSONObject(out.toString("UTF-8")); JSONArray items=data.optJSONArray("items"); runOnUiThread(()->{ search.setEnabled(true); results.removeAllViews(); if(items==null||items.length()==0){showMessage("No results found.");return;} for(int i=0;i<items.length();i++){ JSONObject item=items.optJSONObject(i), id=item.optJSONObject("id"), sn=item.optJSONObject("snippet"); String video=id.optString("videoId"), title=sn.optString("title"), channel=sn.optString("channelTitle"); addResult(title,channel,video); } }); c.disconnect();
      }catch(Exception ex){runOnUiThread(()->{search.setEnabled(true);showMessage("Search failed. Check internet, API key and quota.");});}}).start(); }
    void addResult(String title,String channel,String id){ LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setPadding(14,14,14,14); card.setBackgroundColor(Color.rgb(30,32,40)); LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=10; results.addView(card,cp); TextView t=new TextView(this); t.setText(title); t.setTextColor(white); t.setTextSize(16); t.setTypeface(null,Typeface.BOLD); card.addView(t); TextView ch=new TextView(this); ch.setText(channel); ch.setTextColor(muted); ch.setTextSize(13); ch.setPadding(0,5,0,8); card.addView(ch); Button play=new Button(this); play.setText("OPEN ON YOUTUBE ▶"); play.setOnClickListener(v->{Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/watch?v="+id)); startActivity(intent);}); card.addView(play); }
}
