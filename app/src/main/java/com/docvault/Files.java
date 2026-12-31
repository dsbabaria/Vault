package com.docvault;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.ParcelFileDescriptor;import android.webkit.MimeTypeMap;import java.io.*;
public class Files extends ContentProvider{
 File f(Uri u)throws FileNotFoundException{File root=new File(getContext().getFilesDir(),"vault"),f=new File(root,u.getPath());
  try{if(!f.getCanonicalPath().startsWith(root.getCanonicalPath()+"/"))throw new FileNotFoundException();}catch(IOException e){throw new FileNotFoundException();}return f;}
 static String mime(String n){String m=MimeTypeMap.getSingleton().getMimeTypeFromExtension(n.substring(n.lastIndexOf('.')+1).toLowerCase());return m==null?"application/octet-stream":m;}
 public ParcelFileDescriptor openFile(Uri u,String m)throws FileNotFoundException{return ParcelFileDescriptor.open(f(u),ParcelFileDescriptor.MODE_READ_ONLY);}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){MatrixCursor c=new MatrixCursor(new String[]{"_display_name","_size"});try{File f=f(u);c.addRow(new Object[]{f.getName(),f.length()});}catch(IOException e){}return c;}
 public String getType(Uri u){return mime(u.getPath());}
 public boolean onCreate(){return true;}
 public Uri insert(Uri u,ContentValues v){return null;}public int delete(Uri u,String s,String[] a){return 0;}public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
