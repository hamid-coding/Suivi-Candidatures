package com.hamid.suivicandidatures;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;


public final class MainActivity extends Activity {
 private static final int EXPORT=201, IMPORT=202;
 private WebView web;
 private SharedPreferences storage;
 private String pendingExport="";
 private static final String FILE="Suivi_Candidatures_sauvegarde.json";
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  storage=getSharedPreferences("suivi_candidatures",MODE_PRIVATE);
  web=new WebView(this);
  web.setBackgroundColor(0xfff1f6f7);
  WebSettings ws=web.getSettings();
  ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(false);
  ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);
  ws.setAllowFileAccessFromFileURLs(false);ws.setAllowUniversalAccessFromFileURLs(false);
  ws.setSupportZoom(true);ws.setBlockNetworkLoads(true);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return true;}
   @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return true;}
  });
  web.setWebChromeClient(new WebChromeClient());
  web.addJavascriptInterface(new Bridge(),"CandidaturesAndroid");
  setContentView(web);
  web.loadUrl("file:///android_asset/index.html");
 }
 private String seed() throws IOException {
   try(InputStream in=getAssets().open("seed.json")){return read(in);}
 }
 private String read(InputStream in) throws IOException {
   ByteArrayOutputStream buf=new ByteArrayOutputStream();
   if(in==null)throw new IOException();byte[] chunk=new byte[8192];int n;
   while((n=in.read(chunk))!=-1){buf.write(chunk,0,n);if(buf.size()>8*1024*1024)throw new IOException();}
   return new String(buf.toByteArray(),StandardCharsets.UTF_8);
 }
 private boolean valid(String json) throws Exception{
   if(json==null||json.length()>8*1024*1024)return false;
   JSONObject o=new JSONObject(json);JSONObject rec=o.getJSONObject("records");
   if(o.optInt("version")!=1||rec.length()<1||rec.length()>50)return false;
   JSONArray categories=o.optJSONArray("categories");
   if(categories==null){if(rec.length()!=4)return false; for(String cat:new String[]{"Etat","Prive","Ecole","Entretien"})if(rec.getJSONArray(cat).length()>30000)return false;}
   else {if(categories.length()!=rec.length())return false;java.util.HashSet<String> ids=new java.util.HashSet<>();
    for(int i=0;i<categories.length();i++){JSONObject c=categories.getJSONObject(i);String id=c.getString("id"),title=c.getString("title"),template=c.getString("template");if(!id.matches("[A-Za-z0-9_-]{1,64}")||!ids.add(id)||title.trim().isEmpty()||title.length()>40||!template.matches("General|Etat|Prive|Ecole|Entretien")||rec.getJSONArray(id).length()>30000)return false;}}

   return true;
 }
 public final class Bridge {
  @JavascriptInterface public String loadRecords(){
   String saved=storage.getString("records",null);
   if(saved!=null)return saved;
   try{return seed();}catch(Exception e){return "";}
  }
  @JavascriptInterface public boolean storeRecords(String json){
   try{if(!valid(json))return false;boolean saved=storage.edit().putString("records",json).commit();return saved;}
   catch(Exception e){return false;}
  }
  @JavascriptInterface public void exportFile(String name,String data,String mime){
   if(!FILE.equals(name)&&!name.matches("Candidatures_[A-Za-z0-9_-]{1,64}\\.csv"))return;
   if(data==null||data.length()>8*1024*1024)return;
   runOnUiThread(()->{
    pendingExport=data;
    Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
    intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(name.endsWith(".csv")?"text/csv":"application/json");intent.putExtra(Intent.EXTRA_TITLE,name);
    try{startActivityForResult(intent,EXPORT);}catch(Exception e){pendingExport="";toast("Impossible d’ouvrir le sélecteur de documents.");}
   });
  }
  @JavascriptInterface public void selectBackup(){
   runOnUiThread(()->{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("*/*");try{startActivityForResult(intent,IMPORT);}catch(Exception e){toast("Impossible de choisir le fichier.");}});
  }
  @JavascriptInterface public void openLink(String raw){
   if(raw==null||raw.length()>6000)return;
   runOnUiThread(()->{try{
     Uri uri=Uri.parse(raw);String scheme=uri.getScheme();
     if("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme)){
       if(uri.getHost()==null||uri.getHost().isEmpty())return;
       startActivity(new Intent(Intent.ACTION_VIEW,uri));
     }else if("mailto".equalsIgnoreCase(scheme))startActivity(new Intent(Intent.ACTION_SENDTO,uri));
     else if("tel".equalsIgnoreCase(scheme))startActivity(new Intent(Intent.ACTION_DIAL,uri));
   }catch(Exception e){toast("Aucune application disponible pour ce lien.");}});
  }
  @JavascriptInterface public void copy(String value){
   if(value==null||value.length()>30000)return;
   runOnUiThread(()->{try{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Suivi candidatures",value));toast("Copié.");}catch(Exception e){toast("Impossible de copier.");}});
  }
 }
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(res!=RESULT_OK||data==null||data.getData()==null){pendingExport="";return;}
  Uri uri=data.getData();
  if(req==EXPORT){
   try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(pendingExport.getBytes(StandardCharsets.UTF_8));toast("Fichier enregistré.");}
   catch(Exception e){toast("Échec de l’enregistrement.");}finally{pendingExport="";}
  }else if(req==IMPORT){
   try(InputStream in=getContentResolver().openInputStream(uri)){String json=read(in);if(!valid(json))throw new IOException();if(web!=null)web.evaluateJavascript("window.restoreNative("+JSONObject.quote(json)+")",null);}
   catch(Exception e){toast("Sauvegarde incompatible ou trop volumineuse.");}
  }
 }
 @Override public void onBackPressed(){
   if(web==null){finish();return;}web.evaluateJavascript("window.handleBack && window.handleBack()",value->{if(!"true".equals(value))finish();});
 }
 @Override protected void onDestroy(){if(web!=null){web.removeJavascriptInterface("CandidaturesAndroid");web.destroy();web=null;}super.onDestroy();}
}
