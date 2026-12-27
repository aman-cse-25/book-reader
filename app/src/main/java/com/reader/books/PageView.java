package com.reader.books;
import android.animation.*;import android.content.Context;import android.graphics.*;import android.util.LruCache;import android.view.*;

class PageView extends View{
 interface Host{Bitmap render(int i);int count();void changed(int i);void menu();}
 Host host;int page,mode,warm,paper=-1;
 LruCache<Integer,Bitmap>cache=new LruCache<>(3);
 float sy;Bitmap top,under;boolean fwd,drag,busy,pinched;float tx,ty,cy,dx0,dy0,zoom=1,px,py,lx,ly;
 final Paint paint=new Paint(3);final ScaleGestureDetector pinch;
 PageView(Context c,Host h){super(c);host=h;
  pinch=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){public boolean onScale(ScaleGestureDetector d){zoom=Math.max(1,Math.min(4,zoom*d.getScaleFactor()));pan(0,0);return true;}});}
 void pan(float x,float y){px=Math.max(getWidth()*(1-zoom),Math.min(0,px+x));py=Math.max(getHeight()*(1-zoom),Math.min(0,py+y));invalidate();}
 Bitmap get(int i){Bitmap b=cache.get(i);if(b==null){b=host.render(i);cache.put(i,b);}return b;}
 int max(){return get(page).getHeight()-getHeight();}
 Bitmap win(int i,float off){Bitmap b=get(i);return b.getHeight()==getHeight()?b:Bitmap.createBitmap(b,0,(int)off,b.getWidth(),getHeight());}
 void go(int i){sy=0;if(host==null||host.count()==0)return;page=Math.max(0,Math.min(host.count()-1,i));zoom=1;px=py=0;top=under=null;invalidate();host.changed(page);}
 void reset(int i){cache.evictAll();go(i);}
 boolean begin(boolean f,float y){int t=page+(f?1:-1);if(t<0||t>=host.count()||(f?sy<max():sy>0))return false;
  fwd=f;zoom=1;px=py=0;top=f?win(page,sy):win(t,0);under=f?win(t,0):win(page,0);
  cy=y<getHeight()/2f?0:getHeight();tx=f?getWidth():-getWidth();ty=cy;return true;}
 void move(float x,float y){float w=getWidth();x=Math.min(w-1,fwd?x:2*x-w);
  boolean mid=dy0>getHeight()/3f&&dy0<getHeight()*2/3f;y=mid?cy:y;
  double d=Math.hypot(x,y-cy);if(d>w){x*=w/d;y=(float)(cy+(y-cy)*w/d);}
  tx=x;ty=y;invalidate();}
 void finish(boolean commit){int target=page+(commit?(fwd?1:-1):0);
  float sx=tx,sy=ty,ex=(fwd==commit)?-getWidth():getWidth();busy=true;
  ValueAnimator a=ValueAnimator.ofFloat(0,1);a.setDuration(mode==2?0:420);
  a.addUpdateListener(v->{float f=(float)v.getAnimatedValue();tx=sx+(ex-sx)*f;ty=(float)(sy+(cy-sy)*f-(mode==0?Math.sin(f*Math.PI)*getHeight()*.04*(cy>0?1:-1):0));invalidate();});
  a.addListener(new AnimatorListenerAdapter(){public void onAnimationEnd(Animator x){busy=false;top=under=null;if(commit){page=target;PageView.this.sy=0;host.changed(page);}invalidate();}});a.start();}
 void turn(boolean f){if(!busy&&(f?sy<max():sy>0)){sy=Math.max(0,Math.min(max(),sy+(f?.85f:-.85f)*getHeight()));invalidate();return;}if(!busy&&begin(f,getHeight())){dy0=getHeight();finish(true);}}
 @Override public boolean onTouchEvent(MotionEvent e){if(busy||host==null||host.count()==0)return true;
  pinch.onTouchEvent(e);float x=e.getX(),y=e.getY(),w=getWidth();int a=e.getActionMasked();
  if(a==0){dx0=lx=x;dy0=ly=y;pinched=drag=false;}
  if(e.getPointerCount()>1){pinched=true;if(drag){drag=false;finish(false);}}
  if(pinched)return true;
  boolean moved=Math.hypot(x-dx0,y-dy0)>24;
  if(a==2){if(zoom>1)pan(x-lx,y-ly);else if(!drag&&max()>0&&Math.abs(y-dy0)>Math.abs(x-dx0)){sy=Math.max(0,Math.min(max(),sy+ly-y));invalidate();}else{if(!drag&&Math.abs(x-dx0)>24)drag=begin(x<dx0,dy0);if(drag)move(x,y);}lx=x;ly=y;}
  if(a==1){if(drag)finish(fwd?x<dx0-w*.15f:x>dx0+w*.15f);
   else if(Math.abs(x-dx0)>w*.15f&&Math.abs(x-dx0)>Math.abs(y-dy0))turn(x<dx0);
   else if(!moved){if(zoom>1||(x>w*.3f&&x<w*.7f))host.menu();else turn(x>w/2);}drag=false;}
  if(a==3&&drag){drag=false;finish(false);}
  return true;}
 void shade(Canvas c,float mx,float my,float nx,float ny,float s,int color){paint.setShader(new LinearGradient(mx,my,mx+nx*s,my+ny*s,color,0,Shader.TileMode.CLAMP));c.drawRect(-getWidth()*3,-getHeight()*3,getWidth()*4,getHeight()*4,paint);paint.setShader(null);}
 @Override protected void onDraw(Canvas c){if(host==null||host.count()==0)return;float w=getWidth(),h=getHeight();
  if(top==null){c.save();c.translate(px,py);c.scale(zoom,zoom);c.drawBitmap(get(page),0,-sy,paint);c.restore();
   post(()->{if(!busy&&page+1<host.count())get(page+1);});}
  else{c.drawBitmap(under,0,0,paint);
   float vx=w-tx,vy=cy-ty,d=(float)Math.hypot(vx,vy);
   if(mode!=0)c.drawBitmap(top,-(w-tx)/2,0,paint);
   else if(d<1)c.drawBitmap(top,0,0,paint);
   else{float nx=vx/d,ny=vy/d,mx=(w+tx)/2,my=(cy+ty)/2,L=4*(w+h),ax=-ny*L,ay=nx*L;
    Path half=new Path();half.moveTo(mx+ax,my+ay);half.lineTo(mx-ax,my-ay);half.lineTo(mx-ax+nx*L,my-ay+ny*L);half.lineTo(mx+ax+nx*L,my+ay+ny*L);half.close();
    c.save();c.clipPath(half);shade(c,mx,my,nx,ny,w*.12f,0x66000000);c.restore();
    c.save();c.clipOutPath(half);c.drawBitmap(top,0,0,paint);shade(c,mx,my,-nx,-ny,w*.08f,0x55000000);c.restore();
    float k=mx*nx+my*ny;Matrix m=new Matrix();m.setValues(new float[]{1-2*nx*nx,-2*nx*ny,2*k*nx,-2*nx*ny,1-2*ny*ny,2*k*ny,0,0,1});
    c.save();c.concat(m);c.clipPath(half);c.clipRect(0,0,w,h);c.drawBitmap(top,0,0,paint);c.drawColor(paper&0x00ffffff|0xd8000000);shade(c,mx,my,nx,ny,w*.15f,0x44000000);c.restore();}}
  c.drawColor(Color.argb(warm,255,130,0));}
}
