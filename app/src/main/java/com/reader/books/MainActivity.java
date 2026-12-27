package com.reader.books;
import android.app.*;import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.*;import android.widget.*;import java.util.*;

public class MainActivity extends Activity{
 SharedPreferences p;
 static android.graphics.drawable.GradientDrawable box(int c,int r){var g=new android.graphics.drawable.GradientDrawable();g.setColor(c);g.setCornerRadius(r);return g;}
 TextView text(String s,int size,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(c);t.setPadding(8,12,8,12);return t;}
 @Override protected void onResume(){super.onResume();p=getSharedPreferences("r",0);
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(40,64,40,48);
  l.addView(text("Lamplight",34,0xfff3e7cf));l.addView(text("Your library",14,0xffe8a849));
  TextView add=text("+  Add a book",16,0xff141a24);add.setGravity(17);add.setPadding(0,32,0,32);add.setBackground(box(0xffe8a849,64));l.addView(add);
  add.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
  GridLayout g=new GridLayout(this);g.setColumnCount(2);l.addView(g);int w=(getResources().getDisplayMetrics().widthPixels-80)/2;
  for(String u:p.getStringSet("books",new HashSet<>())){
   LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(16,32,16,0);
   ImageView im=new ImageView(this);im.setBackground(box(0xff2b3648,16));im.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(im,w-32,(w-32)*4/3);
   try(var r=new android.graphics.pdf.PdfRenderer(ParcelFileDescriptor.open(new java.io.File(getCacheDir(),"book"+u.hashCode()),ParcelFileDescriptor.MODE_READ_ONLY));var pg=r.openPage(0)){
    var b=android.graphics.Bitmap.createBitmap(w,w*pg.getHeight()/pg.getWidth(),android.graphics.Bitmap.Config.ARGB_8888);b.eraseColor(-1);pg.render(b,null,null,1);im.setImageBitmap(b);}catch(Exception e){}
   TextView t=text(p.getString("t"+u,"Book"),14,0xfff3e7cf);t.setMaxLines(2);card.addView(t,w-32,-2);
   card.addView(text(Math.round(p.getFloat("pos"+u,0)*100)+"% read",12,0xff8d99ae));
   card.setOnClickListener(v->open(u));
   card.setOnLongClickListener(v->{new AlertDialog.Builder(this).setMessage("Remove from library?").setPositiveButton("Remove",(d,x)->{Set<String>s=new HashSet<>(p.getStringSet("books",null));s.remove(u);p.edit().putStringSet("books",s).apply();recreate();}).show();return true;});
   g.addView(card);}
  ScrollView s=new ScrollView(this);s.setBackgroundColor(0xff141a24);s.addView(l);setContentView(s);}
 void open(String u){startActivity(new Intent(this,ReaderActivity.class).setData(Uri.parse(u)));}
 @Override protected void onActivityResult(int q,int r,Intent d){if(r!=RESULT_OK||d==null)return;Uri u=d.getData();
  getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
  String n="Book";try(Cursor c=getContentResolver().query(u,null,null,null,null)){if(c.moveToFirst())n=c.getString(c.getColumnIndexOrThrow("_display_name"));}
  Set<String>s=new HashSet<>(p.getStringSet("books",new HashSet<>()));s.add(u.toString());
  p.edit().putStringSet("books",s).putString("t"+u,n).apply();open(u.toString());}
}
