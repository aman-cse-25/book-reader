package com.reader.books;
import android.app.*;import android.content.SharedPreferences;import android.graphics.*;import android.graphics.pdf.PdfRenderer;import android.os.*;import android.text.TextPaint;import android.view.*;import android.widget.*;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.function.IntConsumer;

public class ReaderActivity extends Activity implements PageView.Host{
 static final int[][]THEMES={{0xffffffff,0xff1b1b1f},{0xfff3e7cf,0xff4a3826},{0xff22252b,0xffc9ccd3},{0xff000000,0xff8f887c}};
 SharedPreferences p;String id;Book book;File file;PageView view;LinearLayout bar;SeekBar slider;float pos;String query="";
 final Handler timer=new Handler(Looper.getMainLooper());
 int pref(String k,int d){return p.getInt(k,d);}
 boolean night(){int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);return pref("auto",0)==1&&(h>=19||h<6);}
 int[]theme(){return THEMES[night()?2:pref("theme",0)];}
 @Override protected void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("r",0);id=getIntent().getDataString();pos=p.getFloat("pos"+id,0);p.edit().remove("sleep").apply();
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  FrameLayout root=new FrameLayout(this);
  view=new PageView(this,this){@Override protected void onSizeChanged(int w,int h,int a,int c){post(ReaderActivity.this::refresh);}};
  root.addView(view);bar=new LinearLayout(this);bar.setOrientation(1);bar.setBackgroundColor(0xffffffff);bar.setVisibility(8);
  slider=new SeekBar(this);bar.addView(slider);
  slider.setOnSeekBarChangeListener(on(i->view.go(i),true));
  bar.setBackground(MainActivity.box(0xff1c2431,48));bar.setPadding(16,24,16,16);
  LinearLayout row=new LinearLayout(this);bar.addView(row);
  String[]names={"\u2630\nContents","\u2315\nSearch","\u2605\nMark","\u263e\nNight","Aa\nDisplay","\u266b\nListen"};
  Runnable[]acts={this::contents,this::search,this::bookmark,()->{p.edit().putInt("warm",pref("warm",0)>0?0:55).apply();refresh();},this::display,this::listen};
  for(int i=0;i<6;i++){int n=i;row.addView(btn(names[i],()->acts[n].run()),new LinearLayout.LayoutParams(0,-2,1));}
  player=new LinearLayout(this);player.setOrientation(1);player.setBackground(MainActivity.box(0xff1c2431,48));player.setPadding(32,24,32,16);player.setVisibility(8);
  caption=new TextView(this);caption.setMaxLines(3);caption.setTextColor(0xfff3e7cf);player.addView(caption);
  LinearLayout a=new LinearLayout(this),z=new LinearLayout(this);player.addView(a);player.addView(z);
  play=btn("\u25b6",()->Audio.command(this,Audio.playing?"pause":"play"));
  for(View v:new View[]{btn("\u23ee",()->view.go(view.page-1)),btn("\u23ea",()->Audio.step(-1)),play,btn("\u23e9",()->Audio.step(1)),btn("\u23ed",()->view.go(view.page+1))})a.addView(v,new LinearLayout.LayoutParams(0,-2,1));
  String[]sp={"0.75","1","1.25","1.5","2","2.5"},sl={"Off","15","30","60"};
  for(View v:new View[]{btn("Speed",()->list("Speed",Arrays.asList(sp),i->Audio.speed(Float.parseFloat(sp[i])))),btn("Voice",this::voices),btn("\u2728 AI voice",this::ai),btn("Sleep",()->list("Stop after (minutes)",Arrays.asList(sl),i->Audio.sleep(i==0?0:Integer.parseInt(sl[i])))),btn("Close",()->{Audio.command(this,"stop");player.setVisibility(8);})})z.addView(v,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);bottom.addView(player);bottom.addView(bar);
  head=btn("",this::finish);head.setTextSize(16);head.setSingleLine();head.setText("\u2039   "+p.getString("t"+id,"Book"));head.setBackground(MainActivity.box(0xff1c2431,48));head.setPadding(32,32,32,32);head.setVisibility(8);root.addView(head,new FrameLayout.LayoutParams(-1,-2,48));
  root.addView(bottom,new FrameLayout.LayoutParams(-1,-2,80));setContentView(root);load();
  if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);}
 LinearLayout player;TextView caption;Button play,head;
 Button btn(String s,Runnable r){Button x=new Button(this,null,android.R.attr.borderlessButtonStyle);x.setText(s);x.setTextSize(12);x.setTextColor(0xffe8a849);x.setAllCaps(false);x.setMinWidth(0);x.setMinimumWidth(0);x.setPadding(0,8,0,8);x.setOnClickListener(v->r.run());return x;}
 void listen(){if(book==null)return;player.setVisibility(0);bar.setVisibility(8);
  Audio.open(this,book,id,getSharedPreferences("r",0).getString("t"+id,"Book"),view.page);}
 void voices(){if(Audio.tts==null||Audio.tts.getVoices()==null)return;List<android.speech.tts.Voice>v=new ArrayList<>();List<String>n=new ArrayList<>();
  for(var x:Audio.tts.getVoices())if(x.getLocale().getLanguage().equals(Locale.getDefault().getLanguage())){v.add(x);n.add(x.getLocale().getDisplayName()+" "+v.size());}
  list("Voice",n,i->Audio.voice(v.get(i)));}
 void follow(){if(book==null||Audio.book!=book||Audio.self==null)return;if(Audio.playing)player.setVisibility(0);caption.setText(Audio.line);play.setText(Audio.playing?"\u23f8":"\u25b6");
  if(view.page!=Audio.page){if(view.page+1==Audio.page&&hasWindowFocus()){view.sy=view.max();view.turn(true);}else view.go(Audio.page);}}
 @Override protected void onResume(){super.onResume();Audio.ui=this::follow;follow();}
 void load(){book=null;new Thread(()->{try{
   File f=new File(getCacheDir(),"book"+id.hashCode());
   if(!f.exists()){File t=new File(f+".tmp");try(InputStream in=getContentResolver().openInputStream(getIntent().getData())){Files.copy(in,t.toPath(),StandardCopyOption.REPLACE_EXISTING);}t.renameTo(f);}
   Book k=new Book(f,false,this);runOnUiThread(()->{book=k;refresh();});
  }catch(Exception e){runOnUiThread(()->{Toast.makeText(this,"Couldn't open this book. Use an unlocked PDF, EPUB or TXT file.",1).show();finish();});}}).start();}
 void refresh(){int w=view.getWidth(),h=view.getHeight();if(book==null||w==0)return;
  view.host=this;view.mode=pref("turn",0);view.warm=Math.max(pref("warm",0),night()?30:0);view.paper=theme()[0];
  WindowManager.LayoutParams a=getWindow().getAttributes();a.screenBrightness=pref("bright",0)==0?-1:pref("bright",0)/100f;getWindow().setAttributes(a);
  TextPaint tp=new TextPaint(1);tp.setColor(theme()[1]);tp.setTextSize((pref("size",6)+12)*getResources().getDisplayMetrics().scaledDensity);
  tp.setTypeface(new Typeface[]{Typeface.SERIF,Typeface.SANS_SERIF,Typeface.MONOSPACE}[pref("font",0)]);
  book.layout(tp,w-2*margin(),h-2*margin()-60,1+pref("space",3)/10f);
  boolean mine=id.equals(Audio.id);if(mine){Audio.book=book;Audio.page=book.page(Audio.pos);pos=Audio.pos;}
  slider.setMax(book.count()-1);view.reset(book.page(pos));if(mine)follow();}
 int margin(){return 30+pref("margin",3)*12;}
 public int count(){return book==null?0:book.count();}
 public Bitmap render(int i){int w=view.getWidth(),h=view.getHeight(),bg=theme()[0],fg=theme()[1];
   if(book.pdf!=null&&pref("reflow",0)==1)try(PdfRenderer.Page g=book.pdf.openPage(i)){Bitmap q=Reflow.make(g,w-60,1+pref("size",6)/16f);
   Bitmap z=Bitmap.createBitmap(w,Math.max(h,q.getHeight()+100),Bitmap.Config.ARGB_8888);Canvas d=new Canvas(z);d.drawColor(bg);
   float[]m=new float[20];m[18]=1;int[]sh={16,8,0};for(int k=0;k<3;k++){int f=fg>>sh[k]&255;m[k*6]=((bg>>sh[k]&255)-f)/255f;m[k*5+4]=f;}
   Paint pt=new Paint(3);pt.setColorFilter(new ColorMatrixColorFilter(m));d.drawBitmap(q,30,30,pt);return z;}
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(bg);
  if(book.pdf!=null)try(PdfRenderer.Page g=book.pdf.openPage(i)){
   float s=Math.min(w/(float)g.getWidth(),(h-60f)/g.getHeight());int pw=(int)(g.getWidth()*s),ph=(int)(g.getHeight()*s);
   Bitmap q=Bitmap.createBitmap(pw,ph,Bitmap.Config.ARGB_8888);q.eraseColor(-1);g.render(q,null,null,1);
   float[]m=new float[20];m[18]=1;int[]sh={16,8,0};
   for(int k=0;k<3;k++){int f=fg>>sh[k]&255;m[k*6]=((bg>>sh[k]&255)-f)/255f;m[k*5+4]=f;}
   Paint pt=new Paint(3);pt.setColorFilter(new ColorMatrixColorFilter(m));c.drawBitmap(q,(w-pw)/2f,(h-60-ph)/2f,pt);}
  else{int l=book.starts.get(i),top=book.lay.getLineTop(l),end=i+1<book.count()?book.lay.getLineTop(book.starts.get(i+1)):book.lay.getHeight();
   c.save();c.translate(margin(),margin()-top);c.clipRect(0,top,w,Math.min(end,top+h-2*margin()-60));book.lay.draw(c);c.restore();}
  Paint f=new Paint(1);f.setColor(fg);f.setAlpha(140);f.setTextSize(28);f.setTextAlign(Paint.Align.CENTER);
  int left=book.pdf!=null?book.count()-i-1:(int)((1-book.pos(i))*book.text.length()/1200);
  c.drawText((i+1)+" of "+book.count()+",  about "+left+" min left",w/2f,h-22,f);return b;}
 public void changed(int i){if(Audio.book==book&&i!=Audio.page)Audio.seek(i);pos=book.pos(i);slider.setProgress(i);p.edit().putFloat("pos"+id,pos).apply();}
 public void menu(){boolean show=bar.getVisibility()!=0;bar.setVisibility(show?0:8);head.setVisibility(show?0:8);}
 SeekBar.OnSeekBarChangeListener on(IntConsumer f,boolean live){return new SeekBar.OnSeekBarChangeListener(){
  public void onProgressChanged(SeekBar s,int v,boolean user){if(user&&live)f.accept(v);}
  public void onStartTrackingTouch(SeekBar s){}
  public void onStopTrackingTouch(SeekBar s){if(!live)f.accept(s.getProgress());}};}
 void list(String title,List<String>items,IntConsumer f){new AlertDialog.Builder(this).setTitle(title).setItems(items.toArray(new String[0]),(d,i)->f.accept(i)).show();}
 void contents(){Book k=book;if(k==null)return;Toast.makeText(this,"Loading contents",0).show();
  new Thread(()->{try{k.toc();}catch(Exception e){}runOnUiThread(()->{if(isFinishing())return;
   List<String>n=new ArrayList<>(k.tocN);List<Float>at=new ArrayList<>(k.tocP);
   for(String s:p.getStringSet("bm"+id,new HashSet<>())){at.add(Float.parseFloat(s));n.add("\u2605 Bookmark at "+Math.round(at.get(at.size()-1)*100)+"%");}
   if(n.isEmpty())Toast.makeText(this,"This book has no readable contents list",1).show();else sheet(n,at,k);});}).start();}
 void ai(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);EditText a=new EditText(this),b=new EditText(this);a.setHint("ElevenLabs API key (empty = phone voice)");b.setHint("Voice ID");a.setText(p.getString("key",""));b.setText(p.getString("voice","JBFqnCBsd6RMkjVDRZzb"));l.addView(a);l.addView(b);
  new AlertDialog.Builder(this).setTitle("Expressive AI voice").setView(l).setPositiveButton("Save",(d,w)->{p.edit().putString("key",a.getText().toString().trim()).putString("voice",b.getText().toString().trim()).apply();Audio.speak();}).show();}
 void sheet(List<String>n,List<Float>at,Book k){Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,48,32,48);
  TextView h=new TextView(this);h.setText("Contents");h.setTextSize(30);h.setTypeface(Typeface.SERIF);h.setTextColor(0xffe8a849);h.setPadding(24,0,0,32);l.addView(h);
  int cur=-1;for(int i=0;i<n.size();i++)if(!n.get(i).startsWith("\u2605")&&at.get(i)<=pos+1e-4f)cur=i;
  for(int i=0;i<n.size();i++){int j=i;LinearLayout row=new LinearLayout(this);row.setPadding(24,32,24,32);if(i==cur)row.setBackground(MainActivity.box(0x40e8a849,32));
   TextView t=new TextView(this),g=new TextView(this);t.setText(n.get(i));t.setTextSize(17);t.setTypeface(Typeface.SERIF,n.get(i).startsWith(" ")?0:1);t.setTextColor(0xfff3e7cf);g.setText(""+(k.page(at.get(i))+1));g.setTextColor(0xff8d99ae);
   row.addView(t,new LinearLayout.LayoutParams(0,-2,1));row.addView(g);row.setOnClickListener(v->{view.go(k.page(at.get(j)));d.dismiss();});l.addView(row);
   View line=new View(this);line.setBackgroundColor(0x22ffffff);l.addView(line,-1,2);}
  ScrollView s=new ScrollView(this);s.setBackgroundColor(0xff141a24);s.addView(l);d.setContentView(s);d.show();}
 void bookmark(){Set<String>s=new HashSet<>(p.getStringSet("bm"+id,new HashSet<>()));s.add(""+pos);p.edit().putStringSet("bm"+id,s).apply();Toast.makeText(this,"Bookmarked",0).show();}
 void search(){Book k=book;if(k==null)return;EditText e=new EditText(this);e.setText(query);
  new AlertDialog.Builder(this).setTitle("Find next").setView(e).setPositiveButton("Find",(d,w)->{query=e.getText().toString().toLowerCase();int from=view.page;
   new Thread(()->{int hit=-1;for(int j=1;j<=k.count()&&hit<0;j++){int i=(from+j)%k.count();if(k.pageText(i).toLowerCase().contains(query))hit=i;}
    int h=hit;runOnUiThread(()->{if(h<0)Toast.makeText(this,"Not found",0).show();else view.go(h);});}).start();}).show();}
 void label(LinearLayout l,String s){TextView t=new TextView(this);t.setText(s);t.setPadding(0,24,0,0);l.addView(t);}
 void seek(LinearLayout l,String n,String k,int max,int def){label(l,n);SeekBar s=new SeekBar(this);s.setMax(max);s.setProgress(pref(k,def));s.setOnSeekBarChangeListener(on(v->{p.edit().putInt(k,v).apply();refresh();},false));l.addView(s);}
 void pick(LinearLayout l,String n,String k,IntConsumer after,String...o){label(l,n);RadioGroup g=new RadioGroup(this);g.setOrientation(0);
  for(int i=0;i<o.length;i++){RadioButton r=new RadioButton(this);r.setId(i+1);r.setText(o[i]);g.addView(r);}
  g.check(pref(k,0)+1);g.setOnCheckedChangeListener((x,v)->{p.edit().putInt(k,v-1).apply();after.accept(v-1);});
  HorizontalScrollView h=new HorizontalScrollView(this);h.addView(g);l.addView(h);}
 void display(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(40,0,40,30);IntConsumer r=i->refresh();
  pick(l,"Theme","theme",r,"Day","Sepia","Dusk","Night");
  pick(l,"Auto Dusk, 7 pm to 6 am","auto",r,"Off","On");
  seek(l,"Warm night light","warm",90,0);seek(l,"Brightness (far left follows phone)","bright",100,0);
  seek(l,"Font size","size",24,6);seek(l,"Line spacing","space",10,3);seek(l,"Margins","margin",8,3);
  pick(l,"Font","font",r,"Serif","Sans","Mono");
  pick(l,"Page turn","turn",r,"Curl","Slide","Instant");
  pick(l,"PDF view (text view allows font changes)","reflow",r,"Original pages","Zoomed text");
  ScrollView s=new ScrollView(this);s.addView(l);Dialog d=new AlertDialog.Builder(this).setView(s).show();
  d.getWindow().setGravity(80);d.getWindow().setDimAmount(.1f);d.getWindow().setLayout(-1,view.getHeight()/2);}

 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override protected void onDestroy(){Audio.ui=null;timer.removeCallbacksAndMessages(null);super.onDestroy();}
}
