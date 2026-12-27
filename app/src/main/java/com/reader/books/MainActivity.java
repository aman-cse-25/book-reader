package com.reader.books;
import android.app.*;import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.*;import android.widget.*;import java.util.*;

public class MainActivity extends Activity{
 SharedPreferences p;
 @Override protected void onResume(){super.onResume();p=getSharedPreferences("r",0);
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(48,64,48,48);
  TextView h=new TextView(this);h.setText("Your library");h.setTextSize(30);l.addView(h);
  Button add=new Button(this);add.setText("Open a book (PDF, EPUB, TXT)");l.addView(add);
  add.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
  for(String u:p.getStringSet("books",new HashSet<>())){
   Button b=new Button(this);b.setAllCaps(false);
   b.setText(p.getString("t"+u,"Book")+"\n"+Math.round(p.getFloat("pos"+u,0)*100)+"% read");
   b.setOnClickListener(v->open(u));
   b.setOnLongClickListener(v->{new AlertDialog.Builder(this).setMessage("Remove from library?").setPositiveButton("Remove",(d,w)->{Set<String>s=new HashSet<>(p.getStringSet("books",null));s.remove(u);p.edit().putStringSet("books",s).apply();recreate();}).show();return true;});
   l.addView(b);}
  ScrollView s=new ScrollView(this);s.addView(l);setContentView(s);}
 void open(String u){startActivity(new Intent(this,ReaderActivity.class).setData(Uri.parse(u)));}
 @Override protected void onActivityResult(int q,int r,Intent d){if(r!=RESULT_OK||d==null)return;Uri u=d.getData();
  getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
  String n="Book";try(Cursor c=getContentResolver().query(u,null,null,null,null)){if(c.moveToFirst())n=c.getString(c.getColumnIndexOrThrow("_display_name"));}
  Set<String>s=new HashSet<>(p.getStringSet("books",new HashSet<>()));s.add(u.toString());
  p.edit().putStringSet("books",s).putString("t"+u,n).apply();open(u.toString());}
}
