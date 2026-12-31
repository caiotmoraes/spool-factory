package br.com.caiot.u1spool;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import java.io.File;
import java.util.Arrays;

final class AppUpdates {
    private final Activity activity;
    private final SharedPreferences prefs;
    private final String current;
    private boolean busy, checking, showResult;
    private ReleaseFeed available;
    private Thread worker;

    AppUpdates(Activity a,String version){
        activity=a;
        current=version;
        prefs=a.getSharedPreferences("updates",0);
    }

    boolean automatic(){return prefs.getBoolean("automatic",true);}
    void automatic(boolean on){prefs.edit().putBoolean("automatic",on).apply();}
    void stop(){if(worker!=null)worker.interrupt();}
    private boolean active(){return !activity.isDestroyed()&&!activity.isFinishing();}
    private void notice(String key){Toast.makeText(activity,L10n.t(key),Toast.LENGTH_LONG).show();}

    void check(boolean manual){
        if(!activity.getPackageName().equals("br.com.caiot.u1spool")){
            if(manual)notice("updates.preview");
            return;
        }
        if(busy){
            if(manual){if(checking)showResult=true;notice(checking?"updates.checking":"updates.downloading");}
            return;
        }
        long now=System.currentTimeMillis();
        if(!manual && (!automatic() || !ReleaseFeed.due(now,prefs.getLong("last",0))))return;
        prefs.edit().putLong("last",now).apply();
        busy=checking=true;
        showResult=manual;
        if(manual)notice("updates.checking");
        worker=new Thread(()->{
            try {
                ReleaseFeed release=ReleaseFeed.latest(current);
                activity.runOnUiThread(()->{
                    busy=checking=false;
                    if(!active())return;
                    available=release;
                    if(release==null){if(showResult)notice("updates.current");}
                    else if(showResult || automatic())present();
                });
            } catch(Exception e){
                activity.runOnUiThread(()->{
                    busy=checking=false;
                    if(active() && showResult)notice("updates.failed");
                });
            }
        },"release-check");
        worker.start();
    }

    private void present(){
        ReleaseFeed r=available;
        if(r==null || !activity.hasWindowFocus())return;
        available=null;
        new AlertDialog.Builder(activity).setTitle(L10n.t("updates.available")+" "+r.version)
            .setMessage(r.notes+"\n\n"+L10n.t("updates.hint"))
            .setNegativeButton(L10n.t("common.cancel"),null)
            .setPositiveButton(L10n.t("updates.install"),(dialog,which)->install(r)).show();
    }
    void focused(){if(available!=null && (automatic()||showResult))present();}

    private void install(ReleaseFeed release){
        if(busy)return;
        if(!activity.getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(activity).setTitle(L10n.t("updates.title"))
                .setMessage(L10n.t("updates.permission"))
                .setNegativeButton(L10n.t("common.cancel"),null)
                .setPositiveButton(L10n.t("nav.settings"),(d,i)->{
                    try{
                        available=release;
                        showResult=true;
                        activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:"+activity.getPackageName())));
                    }catch(ActivityNotFoundException e){available=null;notice("updates.failed");}
                }).show();
            return;
        }
        busy=true;
        notice("updates.downloading");
        worker=new Thread(()->{
            File tmp=null;
            String failure="updates.failed";
            try{
                tmp=File.createTempFile("release-",".apk",activity.getCacheDir());
                release.download(tmp);
                verify(tmp,release.version);
                if(Thread.currentThread().isInterrupted() || !tmp.renameTo(UpdateProvider.apk(activity)))
                    throw new java.io.IOException();
                activity.runOnUiThread(()->{
                    busy=false;
                    if(!active())return;
                    try{
                        activity.startActivity(new Intent(Intent.ACTION_VIEW)
                            .setDataAndType(UpdateProvider.uri(activity),UpdateProvider.MIME)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                    }catch(RuntimeException e){notice("updates.failed");}
                });
                return;
            }catch(SecurityException e){failure="updates.invalid";}
            catch(Exception ignored){}
            finally{if(tmp!=null)tmp.delete();}
            final String key=failure;
            activity.runOnUiThread(()->{busy=false;if(active())notice(key);});
        },"release-download");
        worker.start();
    }

    private void verify(File apk,String version)throws Exception{
        PackageManager pm=activity.getPackageManager();
        boolean modern=Build.VERSION.SDK_INT>=28;
        int flags=modern?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        PackageInfo installed=pm.getPackageInfo(activity.getPackageName(),flags);
        PackageInfo next=pm.getPackageArchiveInfo(apk.getAbsolutePath(),flags);
        if(next==null || !installed.packageName.equals(next.packageName) || !version.equals(next.versionName)
            || (modern?next.getLongVersionCode()<=installed.getLongVersionCode():next.versionCode<=installed.versionCode))
            throw new SecurityException();
        if(modern && (installed.signingInfo==null || next.signingInfo==null))throw new SecurityException();
        Signature[] trusted=modern?installed.signingInfo.getApkContentsSigners():installed.signatures;
        Signature[] received=modern?next.signingInfo.getApkContentsSigners():next.signatures;
        if(trusted==null || trusted.length==0 || !Arrays.equals(trusted,received))throw new SecurityException();
    }
}
