package com.docvault;
import android.app.*;import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.*;import android.text.*;import android.view.*;import android.widget.*;
import java.io.*;import java.text.SimpleDateFormat;import java.util.*;import java.util.zip.*;
import net.lingala.zip4j.ZipFile;import net.lingala.zip4j.model.ZipParameters;import net.lingala.zip4j.model.enums.*;

public class Main extends Activity{
 static boolean open;static long left;
 static final int LOCK=1,PICK=2,SAVE=3,LOAD=4;
 File vault;SharedPreferences sp;LinearLayout list;String folder,query="";char[] pass;boolean asking;
 interface Ok{void run(String s);}

 public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  vault=new File(getFilesDir(),"vault");sp=getSharedPreferences("v",0);
  vault.mkdirs();
  if(b!=null){folder=b.getString("f");}draw();}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("f",folder);}
 protected void onStart(){super.onStart();if(open&&SystemClock.elapsedRealtime()-left>60000)open=false;if(!open)lock();draw();}
 protected void onStop(){super.onStop();if(open)left=SystemClock.elapsedRealtime();}
 void lock(){if(asking)return;KeyguardManager k=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
  Intent i=k.createConfirmDeviceCredentialIntent("DocVault","Unlock your documents");
  if(i==null){toast("Set a screen lock on your phone first");finish();return;}asking=true;startActivityForResult(i,LOCK);}
 public void onBackPressed(){if(!screen.equals("home"))go("home");else if(folder!=null){folder=null;query="";draw();}else super.onBackPressed();}

 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 static final int BLUE=-1,INK=-1,GREY=0xffA8B0BD,BG=0xff14181E,PANEL=0xff262D36,DARK=0xff101418;
 String member,screen="home",newName="",newExp="",newCat="ID",ext="",into;File doc;Uri picked;
 android.graphics.drawable.GradientDrawable shape(int c,int r){android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 LinearLayout.LayoutParams lp(int w,int h){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(w,h);l.setMargins(0,0,0,dp(12));return l;}
 TextView text(LinearLayout p,String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);if(size>20)v.setTypeface(null,1);p.addView(v,lp(-1,-2));return v;}
 void click(View v,final Runnable r){v.setOnClickListener(new View.OnClickListener(){public void onClick(View x){r.run();}});}
 TextView button(LinearLayout p,String t,boolean main,Runnable r){TextView b=text(p,t,16,main?DARK:BLUE);b.setGravity(17);b.setTypeface(null,1);android.graphics.drawable.GradientDrawable g=shape(main?-1:PANEL,24);if(!main)g.setStroke(dp(1),BLUE);b.setBackground(g);b.getLayoutParams().height=dp(52);click(b,r);return b;}
 EditText input(LinearLayout p,String hint,String value,final Ok set){EditText e=new EditText(this);e.setHint(hint);e.setSingleLine();e.setText(value);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(GREY);android.graphics.drawable.GradientDrawable g=shape(PANEL,24);g.setStroke(dp(1),0xffC9CFDD);e.setBackground(g);e.setPadding(dp(16),0,dp(16),0);p.addView(e,lp(-1,dp(50)));
  e.addTextChangedListener(new TextWatcher(){public void afterTextChanged(Editable x){set.run(x.toString());}public void beforeTextChanged(CharSequence c,int a,int b,int d){}public void onTextChanged(CharSequence c,int a,int b,int d){}});return e;}
 void go(String sc){screen=sc;draw();}
 LinearLayout hbox(LinearLayout p,int h){LinearLayout r=new LinearLayout(this);p.addView(r,lp(-1,h));return r;}
 void chips(LinearLayout p,String[] names,final String sel,final Ok pick){LinearLayout r=hbox(p,dp(42));for(final String n:names){TextView t=new TextView(this);t.setText(n);t.setGravity(17);t.setTextColor(n.equals(sel)?-1:BLUE);t.setBackground(shape(n.equals(sel)?BLUE:-1,14));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-1,1);l.setMargins(0,0,dp(6),0);r.addView(t,l);click(t,new Runnable(){public void run(){pick.run(n);}});}}

 void draw(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);root.setPadding(dp(20),dp(24),dp(20),dp(8));root.setFitsSystemWindows(true);setContentView(root);
  getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  LinearLayout.LayoutParams fill=new LinearLayout.LayoutParams(-1,0,1);
  if(!open){root.addView(new View(this),fill);ImageView ic=new ImageView(this);ic.setImageResource(getApplicationInfo().icon);root.addView(ic,lp(-1,dp(96)));
   text(root,"DocVault",28,INK).setGravity(17);text(root,"Your documents, only on this phone",15,GREY).setGravity(17);root.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));
   button(root,"Unlock with fingerprint or PIN",true,new Runnable(){public void run(){lock();}});return;}
  String title=screen.equals("add")?"Add document":screen.equals("backup")?"Backup & Restore":screen.equals("doc")?doc.getName():folder==null?"My Vault":folder;
  text(root,title,26,INK);
  ScrollView sv=new ScrollView(this);final LinearLayout body=new LinearLayout(this);body.setOrientation(1);sv.addView(body);
  if(screen.equals("home")){input(root,folder==null?"Search all documents":"Search documents",query,new Ok(){public void run(String v){query=v;fill();}});
   if(folder==null)members(root);}
  root.addView(sv,fill);list=body;
  if(screen.equals("home")){
   if(folder==null){if(member!=null)button(root,"+ Add folder",true,new Runnable(){public void run(){ask("Folder name","",false,new Ok(){public void run(String n){if(!new File(new File(vault,member),clean(n)).mkdirs())toast("Could not add that name");draw();}});}});
    button(root,sp.getBoolean("remind",true)&&System.currentTimeMillis()-sp.getLong("last",0)>30L*86400000?"Backup & Restore (backup due)":"Backup & Restore",false,new Runnable(){public void run(){go("backup");}});}
   else button(root,"+ Add document",true,new Runnable(){public void run(){picked=null;newName=newExp="";go("add");}});
   fill();}
  else if(screen.equals("add"))addScreen(body,root);else if(screen.equals("backup"))backupScreen(body);else docScreen(body,root);}
 File[] kids(File d){File[] f=d.listFiles();if(f==null)return new File[0];Arrays.sort(f);return f;}
 void members(LinearLayout root){File[] m=kids(vault);if(member==null||!new File(vault,member).exists())member=m.length>0?m[0].getName():null;
  HorizontalScrollView h=new HorizontalScrollView(this);LinearLayout r=new LinearLayout(this);h.addView(r);root.addView(h,lp(-1,dp(46)));
  for(final File d:m){TextView t=chip(r,d.getName(),d.getName().equals(member));click(t,new Runnable(){public void run(){member=d.getName();draw();}});
   t.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){edit(d);return true;}});}
  click(chip(r,"+ Member",false),new Runnable(){public void run(){ask("Member name","",false,new Ok(){public void run(String n){if(new File(vault,clean(n)).mkdir())member=clean(n);else toast("Could not add that name");draw();}});}});}
 TextView chip(LinearLayout r,String n,boolean on){TextView t=new TextView(this);t.setText(n);t.setGravity(17);t.setPadding(dp(18),0,dp(18),0);t.setTextColor(on?DARK:-1);t.setBackground(shape(on?-1:PANEL,23));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-2,-1);l.setMargins(0,0,dp(8),0);r.addView(t,l);return t;}
 List<File> docs(File d){List<File> out=new ArrayList<File>();for(File f:kids(d))if(f.isDirectory())out.addAll(docs(f));else out.add(f);return out;}
 void moved(File from,File to){String a=rel(from),b=rel(to);SharedPreferences.Editor e=sp.edit();for(String k:sp.getAll().keySet())if(k.startsWith("x:"+a+"/"))e.putString("x:"+b+k.substring(2+a.length()),sp.getString(k,"")).remove(k);e.apply();}
 void edit(final File d){new AlertDialog.Builder(this).setTitle(d.getName()).setItems(new String[]{"Rename","Delete (empty only)"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int w){
   if(w==1){if(!d.delete())toast("Remove its contents first");draw();}
   else ask("New name",d.getName(),false,new Ok(){public void run(String n){File to=new File(d.getParentFile(),clean(n));if(!to.exists()&&d.renameTo(to)){moved(d,to);if(d.getName().equals(member))member=to.getName();}else toast("Could not rename");draw();}});}}).show();}
 static final int[] TINT={0xffA9D8F0,0xffB9E4B0,0xffF5DC8E,0xffE9BFD9,0xffEDE9E0};
 void fill(){list.removeAllViews();
  if(query.trim().length()>0){for(File f:docs(vault))if(matches(rel(f)))row(f,0);if(list.getChildCount()==0)text(list,"Nothing found",15,GREY);return;}
  if(folder!=null){int i=0;for(File f:docs(new File(new File(vault,member),folder)))row(f,i++);return;}
  if(member==null){text(list,"Tap + Member to begin.",16,GREY);return;}
  int i=0;for(final File d:kids(new File(vault,member))){LinearLayout r=hbox(list,dp(80));r.setBackground(shape(TINT[i++%5],22));r.setGravity(16);
   TextView t=new TextView(this);t.setText(d.getName()+"\n"+docs(d).size()+" documents");t.setTextColor(DARK);t.setTextSize(16);t.setPadding(dp(18),0,0,0);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
   TextView p=new TextView(this);p.setText("✎");p.setTextSize(22);p.setTextColor(DARK);p.setGravity(17);r.addView(p,new LinearLayout.LayoutParams(dp(56),-1));
   click(t,new Runnable(){public void run(){folder=d.getName();draw();}});click(p,new Runnable(){public void run(){edit(d);}});}}
 String rel(File f){return f.getPath().substring(vault.getPath().length()+1);}
 boolean matches(String text){String[] words=text.toLowerCase().split("[^\\p{L}\\p{M}\\p{N}]+");String all=TextUtils.join("",words);
  for(String t:query.toLowerCase().replaceAll("['’]s\\b","").split("\\s+")){
   if(t.equals("card")||t.equals("of")||t.length()==0)continue;
   if(t.equals("papa")||t.equals("father"))t="dad";if(t.equals("mom")||t.equals("mummy")||t.equals("maa")||t.equals("mother"))t="mum";
   boolean hit=false;for(String w:words)if(w.startsWith(t))hit=true;
   if(!hit&&!(t.length()>4&&all.contains(t)))return false;}return true;}
 String key(File f){return rel(f);}
 String expiry(File f){String d=sp.getString("x:"+key(f),"");if(d.length()==0)return "";
  try{long n=(date(d).getTime()-System.currentTimeMillis())/86400000;return "\n"+(n<0?"EXPIRED ":n<60?"Expires soon ":"Expires ")+d;}catch(Exception e){return "";}}
 Date date(String d)throws java.text.ParseException{SimpleDateFormat x=new SimpleDateFormat("dd/MM/yyyy",Locale.US);x.setLenient(false);return x.parse(d);}
 android.graphics.Bitmap thumb(File f,int width){try{if(f.getName().toLowerCase().endsWith(".pdf")){android.graphics.pdf.PdfRenderer r=new android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(f,0x10000000));android.graphics.pdf.PdfRenderer.Page g=r.openPage(0);android.graphics.Bitmap m=android.graphics.Bitmap.createBitmap(width,width*g.getHeight()/g.getWidth(),android.graphics.Bitmap.Config.ARGB_8888);m.eraseColor(-1);g.render(m,null,null,1);g.close();r.close();return m;}
   android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();o.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeFile(f.getPath(),o);o.inSampleSize=1;while(o.outWidth/o.inSampleSize>width*2||o.outHeight/o.inSampleSize>width*3)o.inSampleSize*=2;o.inJustDecodeBounds=false;return android.graphics.BitmapFactory.decodeFile(f.getPath(),o);}catch(Exception e){return null;}}
 void row(final File f,int i){final LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setBackground(shape(0xffFBFAF6,20));c.setClipToOutline(true);c.setElevation(dp(2+i));
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,dp(190));l.setMargins(0,i==0?0:-dp(60),0,0);list.addView(c,l);
  TextView t=new TextView(this);t.setText(f.getName()+(query.length()>0?"  ·  "+f.getParentFile().getParentFile().getName():"")+expiry(f).replace("\n","  ·  "));t.setTextColor(DARK);t.setSingleLine();t.setPadding(dp(16),dp(10),dp(16),dp(10));t.setBackgroundColor(TINT[i%5]);c.addView(t,-1,-2);
  ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.CENTER_CROP);v.setImageBitmap(thumb(f,400));c.addView(v,-1,-1);
  c.setTranslationY(dp(500));c.animate().translationY(0).setStartDelay(Math.min(i,6)*70L).setDuration(350).start();
  click(c,new Runnable(){public void run(){c.animate().translationY(-dp(40)).setStartDelay(0).setDuration(150).withEndAction(new Runnable(){public void run(){doc=f;go("doc");}}).start();}});}
 void docScreen(LinearLayout body,LinearLayout root){
  ImageView v=new ImageView(this);v.setAdjustViewBounds(true);v.setImageBitmap(thumb(doc,1000));body.addView(v,lp(-1,-2));click(v,new Runnable(){public void run(){send(doc,false);}});
  if(expiry(doc).length()>0)text(body,expiry(doc).trim(),14,INK);
  button(body,"Set expiry date",false,new Runnable(){public void run(){ask("Expiry DD/MM/YYYY (blank to clear)",sp.getString("x:"+key(doc),""),false,new Ok(){public void run(String x){try{if(x.length()>0)date(x);sp.edit().putString("x:"+key(doc),x).apply();draw();}catch(Exception e){toast("Use DD/MM/YYYY");}}});}});
  button(root,"Share a copy",true,new Runnable(){public void run(){send(doc,true);}});
  button(root,"Delete",false,new Runnable(){public void run(){new AlertDialog.Builder(Main.this).setMessage("Delete "+doc.getName()+"?").setPositiveButton("Delete",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){sp.edit().remove("x:"+key(doc)).apply();doc.delete();go("home");}}).setNegativeButton("Cancel",null).show();}});}
 void send(File f,boolean share){Uri.Builder ub=new Uri.Builder().scheme("content").authority("com.docvault.files");for(String part:rel(f).split("/"))ub.appendPath(part);Uri u=ub.build();
  Intent i=new Intent(share?Intent.ACTION_SEND:Intent.ACTION_VIEW);if(share){i.setType(Files.mime(f.getName()));i.putExtra(Intent.EXTRA_STREAM,u);i.setClipData(ClipData.newRawUri("",u));}else i.setDataAndType(u,Files.mime(f.getName()));
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(share?Intent.createChooser(i,"Share"):i);}catch(ActivityNotFoundException e){toast("No app can open this file");}}
 void ask(String title,String value,boolean secret,final Ok ok){final EditText e=new EditText(this);e.setSingleLine();e.setText(value);if(secret)e.setInputType(129);
  new AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("OK",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){ok.run(e.getText().toString().trim());}}).setNegativeButton("Cancel",null).show();}
 static String clean(String n){n=n.replaceAll("[\\\\/:*?\"<>|\\t\\n]","_").trim();return n.length()==0||n.startsWith(".")?"file"+n:n;}

 void pick(boolean gallery){Intent i=new Intent(gallery?Intent.ACTION_GET_CONTENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(gallery?"image/*":"*/*");
  if(!gallery)i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/pdf","image/*"});startActivityForResult(i,PICK);}
 void addScreen(LinearLayout body,LinearLayout root){
  button(body,"Import a file (PDF or image)",false,new Runnable(){public void run(){pick(false);}});
  button(body,"From gallery",false,new Runnable(){public void run(){pick(true);}});
  text(body,picked==null?"No file chosen":"File chosen ✓",14,GREY);
  input(body,"Name, e.g. PAN card",newName,new Ok(){public void run(String v){newName=v;}});
  input(body,"Expiry DD/MM/YYYY (optional)",newExp,new Ok(){public void run(String v){newExp=v;}});
  button(root,"Save to vault",true,new Runnable(){public void run(){save();}});}
 void save(){if(picked==null||newName.trim().length()==0){toast("Choose a file and enter a name");return;}
  try{if(newExp.trim().length()>0)date(newExp.trim());}catch(Exception e){toast("Use DD/MM/YYYY");return;}
  final File f=new File(new File(new File(vault,member),folder),clean(newName)+ext);if(f.exists()){toast("That name already exists");return;}
  final Uri u=picked;query="";screen="home";
  job("Saved",new Job(){public void run()throws Exception{try{copy(getContentResolver().openInputStream(u),new FileOutputStream(f));}catch(Exception e){f.delete();throw e;}sp.edit().putString("x:"+key(f),newExp.trim()).apply();}});}
 String pw="",pw2="";
 void backupScreen(LinearLayout body){pw=pw2="";
  text(body,"All family folders saved in one password-protected ZIP.",15,GREY);
  long last=sp.getLong("last",0);text(body,"Last backup: "+(last==0?"never":new SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new Date(last))),15,INK).setBackground(shape(PANEL,18));
  input(body,"Backup password (min 6)","",new Ok(){public void run(String v){pw=v;}}).setInputType(129);
  input(body,"Confirm password","",new Ok(){public void run(String v){pw2=v;}}).setInputType(129);
  text(body,"A forgotten password cannot be recovered.",14,INK).setBackground(shape(PANEL,14));
  button(body,"Create backup",true,new Runnable(){public void run(){if(pw.length()<6||!pw.equals(pw2)){toast("Passwords must match, at least 6 characters");return;}pass=pw.toCharArray();
   startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"DocVault_Backup_"+new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date())+".zip"),SAVE);}});
  button(body,"Restore from backup",false,new Runnable(){public void run(){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),LOAD);}});
  CheckBox c=new CheckBox(this);c.setText("Monthly reminder");c.setTextColor(INK);c.setChecked(sp.getBoolean("remind",true));body.addView(c);
  c.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean x){sp.edit().putBoolean("remind",x).apply();}});}

 protected void onActivityResult(int req,int res,Intent data){
  if(req==LOCK){asking=false;if(res==RESULT_OK){open=true;left=SystemClock.elapsedRealtime();draw();}else finish();return;}
  if(res!=RESULT_OK||data==null)return;final Uri u=data.getData();
  if(req==PICK){String n="document";Cursor c=getContentResolver().query(u,null,null,null,null);if(c!=null){int x=c.getColumnIndex("_display_name");if(c.moveToFirst()&&x>=0)n=c.getString(x);c.close();}
   int dot=n.lastIndexOf('.');ext=dot<0?"":n.substring(dot);if(dot<0){String e=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(getContentResolver().getType(u));if(e!=null)ext="."+e;}
   picked=u;if(newName.length()==0)newName=dot<0?n:n.substring(0,dot);draw();}
  else if(req==SAVE){if(pass==null){toast("Please create the backup again");return;}job("Backup created",new Job(){public void run()throws Exception{backup(u);}});}
  else ask("Backup password","",true,new Ok(){public void run(final String p){job("Restored",new Job(){public void run()throws Exception{restore(u,p.toCharArray());}});}});}

 interface Job{void run()throws Exception;}
 void job(final String done,final Job j){final ProgressDialog d=ProgressDialog.show(this,null,"Please wait…");
  new Thread(){public void run(){String m=done;try{j.run();}catch(Exception e){m="Failed: "+e.getMessage();}final String r=m;runOnUiThread(new Runnable(){public void run(){d.dismiss();toast(r);if(open)draw();}});}}.start();}
 static void pipe(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[65536];for(int n;(n=in.read(b))>0;)out.write(b,0,n);}
 static void copy(InputStream in,OutputStream out)throws IOException{try{pipe(in,out);}finally{in.close();out.close();}}

 void backup(Uri u)throws Exception{File inner=new File(getCacheDir(),"documents.zip"),outer=new File(getCacheDir(),"backup.zip");outer.delete();
  try{ZipOutputStream z=new ZipOutputStream(new FileOutputStream(inner));StringBuilder x=new StringBuilder();
   pack(z,vault,x);
   z.putNextEntry(new ZipEntry("expiry.txt"));z.write(x.toString().getBytes("UTF-8"));z.close();
   ZipParameters p=new ZipParameters();p.setEncryptFiles(true);p.setEncryptionMethod(EncryptionMethod.AES);p.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);p.setCompressionMethod(CompressionMethod.STORE);
   new ZipFile(outer,pass).addFile(inner,p);copy(new FileInputStream(outer),getContentResolver().openOutputStream(u,"wt"));sp.edit().putLong("last",System.currentTimeMillis()).apply();
  }finally{inner.delete();outer.delete();}}
 void pack(ZipOutputStream z,File d,StringBuilder x)throws Exception{for(File f:kids(d)){if(f.isDirectory()){z.putNextEntry(new ZipEntry(rel(f)+"/"));pack(z,f,x);}else{z.putNextEntry(new ZipEntry(rel(f)));InputStream in=new FileInputStream(f);pipe(in,z);in.close();String v=sp.getString("x:"+rel(f),"");if(v.length()>0)x.append(rel(f)+"\t"+v+"\n");}}}
 void restore(Uri u,char[] p)throws Exception{File outer=new File(getCacheDir(),"restore.zip"),inner=new File(getCacheDir(),"documents.zip");
  try{copy(getContentResolver().openInputStream(u),new FileOutputStream(outer));new ZipFile(outer,p).extractFile("documents.zip",getCacheDir().getPath());
   java.util.zip.ZipFile z=new java.util.zip.ZipFile(inner);
   for(ZipEntry e:Collections.list(z.entries())){String n=e.getName();
    if(n.equals("expiry.txt")){BufferedReader r=new BufferedReader(new InputStreamReader(z.getInputStream(e),"UTF-8"));for(String l;(l=r.readLine())!=null;){String[] a=l.split("\t");if(a.length==2)sp.edit().putString("x:"+a[0],a[1]).apply();}continue;}
    File f=new File(vault,n);if(!f.getCanonicalPath().startsWith(vault.getCanonicalPath()+"/"))continue;
    if(e.isDirectory())f.mkdirs();else{f.getParentFile().mkdirs();copy(z.getInputStream(e),new FileOutputStream(f));}}
   z.close();
  }finally{outer.delete();inner.delete();}}
}
