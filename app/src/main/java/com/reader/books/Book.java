package com.reader.books;
import android.graphics.pdf.PdfRenderer;import android.os.*;import android.text.*;
import java.io.*;import java.util.*;import java.util.regex.*;import java.util.zip.*;

class Book{
 PdfRenderer pdf;SpannableStringBuilder text=new SpannableStringBuilder();StaticLayout lay;
 ArrayList<Integer>starts=new ArrayList<>(),chapters=new ArrayList<>();
 Book(File f,boolean reflow)throws Exception{
  byte[]m=new byte[4];try(FileInputStream in=new FileInputStream(f)){in.read(m);}
  String magic=new String(m);
  if(magic.startsWith("%PDF")){pdf=new PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY));
   if(reflow&&Build.VERSION.SDK_INT>=35){
    for(int i=0;i<pdf.getPageCount();i++)try(PdfRenderer.Page pg=pdf.openPage(i)){for(var t:pg.getTextContents())text.append(t.getText()).append("\n");}
    if(text.toString().trim().length()>0){pdf.close();pdf=null;}}
  }else if(magic.startsWith("PK"))epub(f);
  else try(FileInputStream in=new FileInputStream(f)){text.append(slurp(in));}
 }
 static String slurp(InputStream in)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[]b=new byte[8192];for(int n;(n=in.read(b))>0;)o.write(b,0,n);return o.toString("UTF-8");}
 static String read(ZipFile z,String n)throws Exception{ZipEntry e=z.getEntry(n);if(e==null)return"";try(InputStream in=z.getInputStream(e)){return slurp(in);}}
 static String attr(String tag,String a){Matcher m=Pattern.compile("\\s"+a+"\\s*=\\s*[\"']([^\"']*)").matcher(tag);return m.find()?m.group(1):"";}
 void epub(File f)throws Exception{try(ZipFile z=new ZipFile(f)){
  String opf=attr(read(z,"META-INF/container.xml"),"full-path"),x=read(z,opf),dir=opf.substring(0,opf.lastIndexOf('/')+1);
  HashMap<String,String>ids=new HashMap<>();
  Matcher m=Pattern.compile("<(?:opf:)?item\\s[^>]*>").matcher(x);
  while(m.find())ids.put(attr(m.group(),"id"),attr(m.group(),"href"));
  m=Pattern.compile("<(?:opf:)?itemref\\s[^>]*>").matcher(x);
  while(m.find()){String h=read(z,dir+android.net.Uri.decode(ids.get(attr(m.group(),"idref"))));
   h=h.replaceAll("(?is)<(head|style|script)[ >].*?</\\1>","");
   Spanned s=Html.fromHtml(h,Html.FROM_HTML_MODE_LEGACY);
   if(s.toString().replace("\uFFFC","").trim().length()>0){chapters.add(text.length());text.append(s);}}
  for(int i=text.length()-1;i>=0;i--)if(text.charAt(i)=='\uFFFC')text.delete(i,i+1);
 }}
 void layout(TextPaint tp,int w,int h,float space){if(pdf!=null)return;
  lay=StaticLayout.Builder.obtain(text,0,text.length(),tp,w).setLineSpacing(0,space).build();
  starts.clear();starts.add(0);int top=0;
  for(int i=0;i<lay.getLineCount();i++)if(lay.getLineBottom(i)-top>h&&i>starts.get(starts.size()-1)){starts.add(i);top=lay.getLineTop(i);}}
 int count(){return pdf!=null?pdf.getPageCount():starts.size();}
 float pos(int i){return pdf!=null?i/(float)count():lay.getLineStart(starts.get(i))/(float)Math.max(1,text.length());}
 int page(float p){int i=0;while(i<count()-1&&pos(i+1)<=p+1e-6f)i++;return i;}
}
