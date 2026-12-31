package br.com.caiot.u1spool;
import java.io.*;
import org.json.*;

public class ReleaseFeedTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        check(ReleaseFeed.newer("2.10.0","2.9.9"));
        check(!ReleaseFeed.newer("2.0.3","2.1.0"));
        check(!ReleaseFeed.newer("2.1.0","2.1.0"));
        check(!ReleaseFeed.newer("2.2.0-rc","2.1.0"));
        check(!ReleaseFeed.due(ReleaseFeed.DAY,1));
        check(ReleaseFeed.due(ReleaseFeed.DAY+1,1));
        JSONObject asset=new JSONObject().put("name","Spool-Factory-2.2.0.apk").put("size",3)
            .put("browser_download_url","https://github.com/caiotmoraes/spool-factory/releases/download/v2.2.0/Spool-Factory-2.2.0.apk")
            .put("digest","sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        JSONObject r=new JSONObject().put("tag_name","v2.2.0").put("draft",false)
            .put("prerelease",true).put("assets",new JSONArray().put(asset));
        check(ReleaseFeed.parse(r,"2.1.0")==null);
        ReleaseFeed f=ReleaseFeed.parse(r.put("prerelease",false),"2.1.0");
        f.copyVerified(new ByteArrayInputStream("abc".getBytes()),new ByteArrayOutputStream());
        for(String bad:new String[]{"ab","abd","abcd"}){
            try{f.copyVerified(new ByteArrayInputStream(bad.getBytes()),new ByteArrayOutputStream());throw new AssertionError();}
            catch(SecurityException expected){}
        }
        asset.put("browser_download_url","https://example.org/app.apk");
        try{ReleaseFeed.parse(r,"2.1.0");throw new AssertionError();}catch(IOException expected){}
        System.out.println("PASS: release policy, 24h, URL, SHA-256 and size");
    }
}
