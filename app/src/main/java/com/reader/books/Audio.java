package com.reader.books;
import android.app.*;import android.content.*;import android.media.*;import android.media.session.*;import android.os.*;import android.speech.tts.*;

public class Audio extends Service{
 static Audio self;static android.media.MediaPlayer mp;static int take=1;static TextToSpeech tts;static Book book;static String id,title,line="";static int page,n,token;static float pos,rate=1;static boolean playing,ready;static Runnable ui;
 static String[]parts={};static final Handler h=new Handler(Looper.getMainLooper());
 static final Runnable stopper=()->pause();
 MediaSession session;AudioFocusRequest focus;
 final BroadcastReceiver noisy=new BroadcastReceiver(){public void onReceive(Context c,Intent i){pause();}};
 static void open(Context c,Book b,String i,String t,int p){book=b;id=i;title=t;seek(p);command(c,"play");}
 static void command(Context c,String a){c.startForegroundService(new Intent(c,Audio.class).setAction(a));}
 static void seek(int p){page=p;pos=book.pos(p);n=0;line="";
  String t=book.pageText(p).replaceAll("-\\n","").replaceAll("\\s+"," ").trim();parts=t.isEmpty()?new String[0]:t.split("(?<=[.!?\u0964]) ");
  if(self!=null)self.getSharedPreferences("r",0).edit().putFloat("pos"+id,pos).apply();
  if(playing)speak();else update();}
 static void stopAi(){if(mp!=null){mp.release();mp=null;}}
 static void speak(){if(!playing||!ready)return;stopAi();
  if(n>=parts.length){if(page+1<book.count())seek(page+1);else pause();return;}
  line=parts[n];take=1;var p=self.getSharedPreferences("r",0);String key=p.getString("key","");
  if(key.isEmpty()){tts.setSpeechRate(rate);tts.speak(line.substring(0,Math.min(line.length(),3900)),0,null,""+(++token));}
  else{while(n+take<parts.length&&line.length()<500)line+=" "+parts[n+take++];tts.stop();ai(key,p.getString("voice",""),line,++token);}update();}
 static void ai(String key,String voice,String text,int t){java.io.File f=new java.io.File(self.getCacheDir(),"ai"+t+".mp3");
  new Thread(()->{try{var c=(java.net.HttpURLConnection)new java.net.URL("https://api.elevenlabs.io/v1/text-to-speech/"+voice+"?output_format=mp3_44100_128").openConnection();
    c.setDoOutput(true);c.setRequestProperty("xi-api-key",key);c.setRequestProperty("Content-Type","application/json");
    c.getOutputStream().write(new org.json.JSONObject().put("text",text).put("model_id","eleven_v3").toString().getBytes("UTF-8"));
    try(var in=c.getInputStream()){java.nio.file.Files.copy(in,f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
    h.post(()->{if(t!=token||!playing||self==null)return;try{stopAi();mp=new android.media.MediaPlayer();mp.setDataSource(f.getPath());mp.prepare();f.delete();mp.setOnCompletionListener(m->{n+=take;speak();});mp.start();mp.setPlaybackParams(mp.getPlaybackParams().setSpeed(rate));}catch(Exception e){pause();}});
   }catch(Exception e){h.post(()->{if(t!=token||self==null)return;android.widget.Toast.makeText(self,"AI voice failed. Check key, credits and internet.",1).show();pause();});}}).start();}
 static void step(int d){if(book==null)return;n=Math.max(0,n+d);if(playing)speak();}
 static void speed(float r){rate=r;speak();}
 static void voice(Voice v){tts.setVoice(v);speak();}
 static void sleep(int min){h.removeCallbacks(stopper);if(min>0)h.postDelayed(stopper,min*60000L);}
 static void pause(){playing=false;stopAi();if(tts!=null)tts.stop();update();}
 static void update(){if(self!=null)self.show();if(ui!=null)ui.run();}
 @Override public void onCreate(){self=this;
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("a","Audiobook",2));
  session=new MediaSession(this,"a");session.setCallback(new MediaSession.Callback(){
   public void onPlay(){command(self,"play");}public void onPause(){pause();}public void onSkipToNext(){step(1);}public void onSkipToPrevious(){step(-1);}});session.setActive(true);
  focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setOnAudioFocusChangeListener(f->{if(f<0)pause();}).build();
  registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
  tts=new TextToSpeech(this,s->{ready=s==0;if(!ready)return;
   tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
    public void onStart(String u){}public void onError(String u){h.post(Audio::pause);}
    public void onDone(String u){h.post(()->{if(u.equals(""+token)){n++;speak();}});}});speak();});}
 PendingIntent act(String a){return PendingIntent.getService(this,a.hashCode(),new Intent(this,Audio.class).setAction(a),PendingIntent.FLAG_IMMUTABLE);}
 Notification note(){
  session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS).setState(playing?3:2,0,1).build());
  return new Notification.Builder(this,"a").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText("Page "+(page+1))
   .addAction(android.R.drawable.ic_media_rew,"Back",act("back"))
   .addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,"Play or pause",act(playing?"pause":"play"))
   .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",act("stop"))
   .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2)).build();}
 void show(){getSystemService(NotificationManager.class).notify(1,note());}
 @Override public int onStartCommand(Intent i,int f,int s){startForeground(1,note());String a=i==null?"stop":i.getAction();
  if(a.equals("play")&&book!=null){getSystemService(AudioManager.class).requestAudioFocus(focus);playing=true;speak();update();}
  else if(a.equals("pause"))pause();else if(a.equals("back"))step(-1);else if(a.equals("stop")){pause();stopForeground(true);stopSelf();}
  return START_NOT_STICKY;}
 @Override public void onDestroy(){unregisterReceiver(noisy);session.release();tts.shutdown();tts=null;ready=playing=false;self=null;}
 @Override public IBinder onBind(Intent i){return null;}
}
