package com.cobrachris.radiofixture;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.zip.*;

/** No real personal data. Screenshot must not be opened by receiver. */
public final class FixtureProvider extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    @Override public String getType(Uri uri){return "/bugreport.zip".equals(uri.getPath())?"application/zip":"image/png";}
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"/bugreport.zip".equals(uri.getPath())||!"r".equals(mode))throw new FileNotFoundException();
        try{
            File f=new File(getContext().getCacheDir(),"synthetic.zip");
            try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(f))){
                zip.putNextEntry(new ZipEntry("bugreport.txt"));zip.write("SYNTHETIC_PRIVATE_MARKER".getBytes(java.nio.charset.StandardCharsets.UTF_8));zip.closeEntry();
                zip.putNextEntry(new ZipEntry("FS/data/misc/bluetooth/logs/btsnoop_hci.log"));
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(bytes);
                d.writeBytes("btsnoop");d.writeByte(0);d.writeInt(1);d.writeInt(1002);
                packet(d,false,0,new byte[]{2,1,0,12,0,8,0,1,0,2,1,4,0,0x17,0,0x40,0});
                packet(d,true,1,new byte[]{2,1,0,16,0,12,0,1,0,3,1,8,0,0x41,0,0x40,0,0,0,0,0});
                packet(d,true,100,new byte[]{2,1,0,12,0,8,0,0x40,0,0,0x11,0x0e,0,0x48,0x7c,0x49,0});
                packet(d,true,5100,new byte[]{2,1,0,12,0,8,0,0x40,0,0x10,0x11,0x0e,0,0x48,0x7c,(byte)0xc9,0});
                zip.write(bytes.toByteArray());zip.closeEntry();
            }
            return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
        }catch(IOException e){throw new FileNotFoundException("synthetic fixture unavailable");}
    }
    private static void packet(DataOutputStream d,boolean rx,long ms,byte[] p)throws IOException{
        // Fail on malformed synthetic H4 ACL/L2CAP lengths instead of
        // accidentally testing an unconfirmed channel with valid-looking keys.
        if(p.length<9 || p[0]!=2 || ((p[3]&255)|((p[4]&255)<<8))!=p.length-5
                || ((p[5]&255)|((p[6]&255)<<8))!=p.length-9)
            throw new IOException("invalid synthetic ACL fixture");
        d.writeInt(p.length);d.writeInt(p.length);d.writeInt(rx?1:0);d.writeInt(0);d.writeLong(ms*1000);d.write(p);
    }
}
