package com.reader.books;
import android.graphics.pdf.PdfRenderer;import android.os.*;import android.text.*;
import java.io.*;import java.util.*;import java.util.regex.*;import java.util.zip.*;

class Book{
 com.tom_roush.pdfbox.pdmodel.PDDocument doc;
 ArrayList<Integer>offs=new ArrayList<>();ArrayList<String>tocN=new ArrayList<>();ArrayList<Float>tocP=new ArrayList<>();
 File src;android.content.Context cx;
 synchronized void ensure()throws IOException{if(doc!=null||src==null)return;com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(cx);doc=com.tom_roush.pdfbox.pdmodel.PDDocument.load(src,com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly());}
 String raw(int i)throws IOException{ensure();var t=new com.tom_roush.pdfbox.text.PDFTextStripper();t.setStartPage(i+1);t.setEndPage(i+1);return t.getText(doc);}
 synchronized String pageText(int i){try{if(pdf!=null)return raw(i);
  int a=lay.getLineStart(starts.get(i)),b=i+1<count()?lay.getLineStart(starts.get(i+1)):text.length();return text.subSequence(a,b).toString();}catch(Exception e){return"";}}
 void add(String n,int i){tocN.add(n);tocP.add(offs.isEmpty()?i/(float)doc.getNumberOfPages():offs.get(i)/(float)Math.max(1,text.length()));}
 synchronized void toc()throws IOException{if(!tocN.isEmpty())return;ensure();
  if(doc==null){for(int o:chapters){tocN.add(text.subSequence(o,Math.min(o+80,text.length())).toString().trim().split("\n")[0]);tocP.add(o/(float)text.length());}return;}
  var o=doc.getDocumentCatalog().getDocumentOutline();if(o!=null)walk(o,"");
  if(tocN.isEmpty())printed();}
 void walk(com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode n,String in)throws IOException{
  for(var it:n.children()){var pg=it.findDestinationPage(doc);if(pg!=null){int i=doc.getPages().indexOf(pg);if(i>=0)add(in+it.getTitle(),i);}walk(it,in+"    ");}}
 void printed()throws IOException{int n=doc.getNumberOfPages(),c=0;
  while(c<Math.min(25,n)&&!raw(c).toLowerCase().contains("contents"))c++;
  if(c>=Math.min(25,n))return;
  ArrayList<String>names=new ArrayList<>();Pattern p=Pattern.compile("(?m)^\\s*(\\D.{2,80}?)[ .\u00b7\u2026\t]+\\d{1,4}\\s*$");
  for(;c<n;c++){Matcher m=p.matcher(raw(c));int found=0;while(m.find()){names.add(m.group(1).trim());found++;}if(found<3)break;}
  int at=c;for(String s:names)for(int i=at;i<n;i++)if(raw(i).toLowerCase().contains(s.toLowerCase())){add(s,i);at=i;break;}}

 PdfRenderer pdf;SpannableStringBuilder text=new SpannableStringBuilder();StaticLayout lay;
 ArrayList<Integer>starts=new ArrayList<>(),chapters=new ArrayList<>();
 Book(File f,boolean reflow,android.content.Context cx)throws Exception{
  byte[]m=new byte[4];try(FileInputStream in=new FileInputStream(f)){in.read(m);}
  String magic=new String(m);
  if(magic.startsWith("%PDF")){pdf=new PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY));
   src=f;this.cx=cx;
   if(reflow&&doc!=null){for(int i=0;i<pdf.getPageCount();i++){offs.add(text.length());text.append(raw(i)).append("\n");}
    if(text.toString().trim().length()>0){pdf.close();pdf=null;}else offs.clear();}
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
