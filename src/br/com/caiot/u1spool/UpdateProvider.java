package br.com.caiot.u1spool;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class UpdateProvider extends ContentProvider {
    static final String MIME="application/vnd.android.package-archive";
    static Uri uri(Context c){return Uri.parse("content://"+c.getPackageName()+".updates/update.apk");}
    static File apk(Context c){return new File(c.getCacheDir(),"update.apk");}
    public boolean onCreate(){return true;}
    public String getType(Uri u){return uri(getContext()).equals(u)?MIME:null;}
    public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        if(!"r".equals(mode)||getType(u)==null)throw new FileNotFoundException();
        return ParcelFileDescriptor.open(apk(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri u,String[] projection,String selection,String[] args,String order){
        if(getType(u)==null)return null;
        String[] cols=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor c=new MatrixCursor(cols);
        MatrixCursor.RowBuilder row=c.newRow();
        for(String col:cols){
            if(OpenableColumns.DISPLAY_NAME.equals(col))row.add("update.apk");
            else if(OpenableColumns.SIZE.equals(col))row.add(apk(getContext()).length());
            else row.add(null);
        }
        return c;
    }
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] args){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] args){throw new UnsupportedOperationException();}
}
