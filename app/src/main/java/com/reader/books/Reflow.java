package com.reader.books;
import android.graphics.*;import android.graphics.pdf.PdfRenderer;import java.util.*;

/** Re-wraps the original page's word images, so fonts, bold headings and pictures are kept. */
class Reflow{
 static Bitmap make(PdfRenderer.Page g,int W,float zoom){
  int w=(int)Math.min(2600,W*zoom*1.1f),h=w*g.getHeight()/g.getWidth();
  Bitmap s=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);s.eraseColor(-1);g.render(s,null,null,1);
  int[]px=new int[w*h],ink=new int[h];s.getPixels(px,0,w,0,0,w,h);int L=w,R=0;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((px[y*w+x]>>8&255)<220){ink[y]++;L=Math.min(L,x);R=Math.max(R,x+1);}
  List<int[]>bands=new ArrayList<>();
  for(int y=0;y<h;y++){if(ink[y]==0)continue;int a=y;while(y<h&&ink[y]>0)y++;
   int[]last=bands.isEmpty()?null:bands.get(bands.size()-1);
   if(last!=null&&a-last[1]<=w/150&&last[1]-last[0]<w/100)last[1]=y;else bands.add(new int[]{a,y});}
  List<Rect>from=new ArrayList<>();List<RectF>to=new ArrayList<>();
  float x=0,top=0,bottom=0,base=0;
  for(int i=0;i<bands.size();i++){int a=bands.get(i)[0],b=bands.get(i)[1],bh=b-a;
   boolean[]col=new boolean[w];int l=w,r=0;
   for(int y=a;y<b;y++)for(int k=L;k<R;k++)if((px[y*w+k]>>8&255)<220){col[k]=true;l=Math.min(l,k);r=Math.max(r,k+1);}
   boolean centered=l-L>w/12&&Math.abs((l-L)-(R-r))<w/40;
   if(bh>w/14||centered){float k=Math.min(1,W/(float)(r-l)),left=(W-(r-l)*k)/2,y=bottom+w/60f;
    from.add(new Rect(l,a,r,b));to.add(new RectF(left,y,left+(r-l)*k,y+bh*k));bottom=top=y+bh*k+w/60f;x=0;continue;}
   if(l-L>w/40&&x>0){x=0;top=bottom+bh*.4f;}
   int max=0,bl=b;for(int y=a;y<b;y++)max=Math.max(max,ink[y]);
   while(bl>a+1&&ink[bl-1]<max*.35f)bl--;
   for(int k=l;k<r;){int end=k,gap=0;while(end<r&&gap<Math.max(3,bh*.2f)){gap=col[end]?0:gap+1;end++;}
    int e=end-gap;float ww=e-k,sc=Math.min(1,W/ww);
    if(x>0&&x+ww>W){x=0;top=bottom+bh*.3f;}
    if(x==0)base=top+(bl-a);
    float y=base-(bl-a)*sc;
    from.add(new Rect(k,a,e,b));to.add(new RectF(x,y,x+ww*sc,y+bh*sc));
    x+=ww*sc+bh*.3f;bottom=Math.max(bottom,y+bh*sc);
    k=end;while(k<r&&!col[k])k++;}
   int next=i+1<bands.size()?bands.get(i+1)[0]-b:0;
   if(r<R-w/10||next>bh){x=0;top=bottom+(next>bh?bh:bh*.4f);}
  }
  Bitmap out=Bitmap.createBitmap(W,Math.max(1,(int)bottom+10),Bitmap.Config.ARGB_8888);out.eraseColor(-1);Canvas c=new Canvas(out);Paint p=new Paint(3);
  for(int i=0;i<from.size();i++)c.drawBitmap(s,from.get(i),to.get(i),p);
  return out;}
}
