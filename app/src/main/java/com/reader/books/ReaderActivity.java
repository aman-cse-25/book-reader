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
  LinearLayout row=new LinearLayout(this);bar.addView(row);
  String[]names={"Library","Contents","Search","Bookmark","Display"};
  Runnable[]acts={this::finish,this::contents,this::search,this::bookmark,this::display};
  for(int i=0;i<5;i++){int n=i;Button x=new Button(this,null,android.R.attr.borderlessButtonStyle);x.setText(names[i]);x.setTextSize(11);x.setAllCaps(false);x.setOnClickListener(v->acts[n].run());row.addView(x,new LinearLayout.LayoutParams(0,-2,1));}
  root.addView(bar,new FrameLayout.LayoutParams(-1,-2,80));setContentView(root);load();}
 void load(){book=null;new Thread(()->{try{
   File f=new File(getCacheDir(),"book"+id.hashCode());
   if(!f.exists()){File t=new File(f+".tmp");try(InputStream in=getContentResolver().openInputStream(getIntent().getData())){Files.copy(in,t.toPath(),StandardCopyOption.REPLACE_EXISTING);}t.renameTo(f);}
   Book k=new Book(f,pref("reflow",0)==1);runOnUiThread(()->{book=k;refresh();});
  }catch(Exception e){runOnUiThread(()->{Toast.makeText(this,"Couldn't open this book. Use an unlocked PDF, EPUB or TXT file.",1).show();finish();});}}).start();}
 void refresh(){int w=view.getWidth(),h=view.getHeight();if(book==null||w==0)return;
  view.host=this;view.mode=pref("turn",0);view.warm=Math.max(pref("warm",0),night()?30:0);view.paper=theme()[0];
  WindowManager.LayoutParams a=getWindow().getAttributes();a.screenBrightness=pref("bright",0)==0?-1:pref("bright",0)/100f;getWindow().setAttributes(a);
  TextPaint tp=new TextPaint(1);tp.setColor(theme()[1]);tp.setTextSize((pref("size",6)+12)*getResources().getDisplayMetrics().scaledDensity);
  tp.setTypeface(new Typeface[]{Typeface.SERIF,Typeface.SANS_SERIF,Typeface.MONOSPACE}[pref("font",0)]);
  book.layout(tp,w-2*margin(),h-2*margin()-60,1+pref("space",3)/10f);
  slider.setMax(book.count()-1);view.reset(book.page(pos));}
 int margin(){return 30+pref("margin",3)*12;}
 public int count(){return book==null?0:book.count();}
 public Bitmap render(int i){int w=view.getWidth(),h=view.getHeight(),bg=theme()[0],fg=theme()[1];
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
 public void changed(int i){pos=book.pos(i);slider.setProgress(i);p.edit().putFloat("pos"+id,pos).apply();}
 public void menu(){boolean show=bar.getVisibility()!=0;bar.setVisibility(show?0:8);}
 SeekBar.OnSeekBarChangeListener on(IntConsumer f,boolean live){return new SeekBar.OnSeekBarChangeListener(){
  public void onProgressChanged(SeekBar s,int v,boolean user){if(user&&live)f.accept(v);}
  public void onStartTrackingTouch(SeekBar s){}
  public void onStopTrackingTouch(SeekBar s){if(!live)f.accept(s.getProgress());}};}
 void list(String title,List<String>items,IntConsumer f){new AlertDialog.Builder(this).setTitle(title).setItems(items.toArray(new String[0]),(d,i)->f.accept(i)).show();}
 void contents(){if(book==null)return;List<String>n=new ArrayList<>();List<Float>at=new ArrayList<>();
  for(String s:p.getStringSet("bm"+id,new HashSet<>())){at.add(Float.parseFloat(s));n.add("Bookmark at "+Math.round(at.get(at.size()-1)*100)+"%");}
  if(book.pdf==null)for(int o:book.chapters){String s=book.text.subSequence(o,Math.min(o+80,book.text.length())).toString().trim();at.add(o/(float)book.text.length());n.add(s.split("\n")[0]);}
  if(n.isEmpty())Toast.makeText(this,"Add a bookmark to see it here",0).show();else list("Contents and bookmarks",n,i->view.go(book.page(at.get(i))));}
 void bookmark(){Set<String>s=new HashSet<>(p.getStringSet("bm"+id,new HashSet<>()));s.add(""+pos);p.edit().putStringSet("bm"+id,s).apply();Toast.makeText(this,"Bookmarked",0).show();}
 void search(){if(book==null)return;if(book.pdf!=null){Toast.makeText(this,"Search works in EPUB, TXT and PDF text view",0).show();return;}
  EditText e=new EditText(this);e.setText(query);
  new AlertDialog.Builder(this).setTitle("Find next").setView(e).setPositiveButton("Find",(d,w)->{query=e.getText().toString().toLowerCase();
   int from=view.page+1<book.count()?book.lay.getLineStart(book.starts.get(view.page+1)):0;
   String t=book.text.toString().toLowerCase();int at=t.indexOf(query,from);if(at<0)at=t.indexOf(query);
   if(at<0)Toast.makeText(this,"Not found",0).show();else view.go(book.page(at/(float)t.length()));}).show();}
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
  if(Build.VERSION.SDK_INT>=35)pick(l,"PDF view (text view allows font changes)","reflow",i->load(),"Original pages","Text");
  pick(l,"Remind me to sleep","sleep",i->{timer.removeCallbacksAndMessages(null);if(i>0)timer.postDelayed(()->new AlertDialog.Builder(this).setMessage("Time to rest your eyes. Your place is saved.").setPositiveButton("OK",null).show(),new int[]{0,15,30,60}[i]*60000L);},"Off","15 min","30 min","60 min");

  ScrollView s=new ScrollView(this);s.addView(l);Dialog d=new AlertDialog.Builder(this).setView(s).show();
  d.getWindow().setGravity(80);d.getWindow().setDimAmount(.1f);d.getWindow().setLayout(-1,view.getHeight()/2);}
 @Override public boolean onKeyDown(int k,KeyEvent e){if(book!=null&&(k==24||k==25)){view.turn(k==25);return true;}return super.onKeyDown(k,e);}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override protected void onDestroy(){timer.removeCallbacksAndMessages(null);super.onDestroy();}
}
