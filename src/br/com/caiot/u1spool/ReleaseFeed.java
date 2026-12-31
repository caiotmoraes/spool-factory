package br.com.caiot.u1spool;

import java.io.*;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class ReleaseFeed {
    static final String REPO = "caiotmoraes/spool-factory";
    static final long DAY = 86400000L;
    static final int LIMIT = 32 * 1024 * 1024;
    final String version, notes, url, digest;
    final long size;

    static boolean newer(String a, String b) {
        String pattern = "[0-9]{1,8}([.][0-9]{1,8}){2}";
        if (!a.matches(pattern) || !b.matches(pattern)) return false;
        String[] left=a.split("[.]"), right=b.split("[.]");
        for (int i=0;i<3;i++) {
            int delta=Integer.parseInt(left[i])-Integer.parseInt(right[i]);
            if (delta!=0) return delta>0;
        }
        return false;
    }

    static boolean due(long now, long last) {
        return last==0 || now<last || now-last>=DAY;
    }

    static ReleaseFeed parse(JSONObject r, String current) throws Exception {
        if (r.getBoolean("draft") || r.getBoolean("prerelease")) return null;
        String tag=r.getString("tag_name");
        String v=tag.replaceFirst("^v","");
        if (!newer(v,current)) return null;
        JSONArray files=r.getJSONArray("assets");
        for (int i=0;i<files.length();i++) {
            JSONObject file=files.getJSONObject(i);
            String name=file.getString("name");
            if (name.equals("Spool-Factory-"+v+".apk") || name.equals("Spool-Factory.apk"))
                return new ReleaseFeed(tag,v,r.optString("body",""),file);
        }
        throw new IOException("Missing APK");
    }

    private ReleaseFeed(String tag,String v,String body,JSONObject file) throws Exception {
        version=v;
        notes=body.length()>5000?body.substring(0,5000)+"…":body;
        size=file.getLong("size");
        digest=file.getString("digest");
        url="https://github.com/"+REPO+"/releases/download/"+tag+"/"+file.getString("name");
        if (!url.equals(file.getString("browser_download_url")) || size<=0 || size>LIMIT ||
            !digest.matches("sha256:[a-f0-9]{64}")) throw new IOException("Invalid release");
    }

    private static InputStream open(String address) throws Exception {
        URL target=new URL(address);
        for(int i=0;i<5;i++) {
            String host=target.getHost();
            if (!"https".equals(target.getProtocol()) || target.getUserInfo()!=null ||
                (target.getPort()!=-1 && target.getPort()!=443) ||
                !(host.equals("api.github.com") || host.equals("github.com") ||
                  host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com")))
                throw new IOException("Untrusted URL");
            HttpsURLConnection c=(HttpsURLConnection)target.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(20000);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent","Spool-Factory-Android");
            int status=c.getResponseCode();
            if(status==200) return c.getInputStream();
            String next=c.getHeaderField("Location");
            c.disconnect();
            if(status<300 || status>=400 || next==null) throw new IOException("HTTP "+status);
            target=new URL(target,next);
        }
        throw new IOException("Too many redirects");
    }

    static ReleaseFeed latest(String current) throws Exception {
        try(InputStream in=open("https://api.github.com/repos/"+REPO+"/releases/latest")) {
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];
            for(int n;(n=in.read(buf))!=-1;) {
                if(data.size()+n>1048576) throw new IOException("Large response");
                data.write(buf,0,n);
            }
            return parse(new JSONObject(data.toString("UTF-8")),current);
        }
    }

    void download(File dest) throws Exception {
        try(InputStream in=open(url); OutputStream out=new FileOutputStream(dest)) {
            copyVerified(in,out);
        }
    }

    void copyVerified(InputStream in,OutputStream out) throws Exception {
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        long count=0;
        byte[] buf=new byte[16384];
        for(int n;(n=in.read(buf))!=-1;) {
            if(Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            if((count+=n)>size) throw new SecurityException();
            hash.update(buf,0,n);
            out.write(buf,0,n);
        }
        StringBuilder actual=new StringBuilder("sha256:");
        for(byte b:hash.digest()) actual.append(String.format(Locale.ROOT,"%02x",b&255));
        if(count!=size || !digest.contentEquals(actual)) throw new SecurityException();
    }
}
