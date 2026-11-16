package com.darktile.openhubx.http;

import android.Manifest;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;

import androidx.core.content.ContextCompat;
import android.widget.Toast;

import com.orhanobut.logger.Logger;
import com.tbruyelle.rxpermissions3.RxPermissions;
import com.darktile.openhubx.R;
import com.darktile.openhubx.ui.activity.base.BaseActivity;
import com.darktile.openhubx.util.AppUtils;
import com.darktile.openhubx.util.StringUtils;

import es.dmoral.toasty.Toasty;

/**
 * Created by ThirtyDegreesRay on 2017/9/16 18:09:03
 */

public class Downloader {

    private DownloadManager downloadManager;
    private Context mContext;
    private long downloadId;

    private String url;
    private String fileName;

    public static Downloader create(Context context){
        return new Downloader(context);
    }

    private Downloader(Context context){
        this.mContext = context;
        AppUtils.updateAppLanguage(context);
    }

    public void start(String url, String fileName) {
        try{
            if(StringUtils.isBlank(url) || StringUtils.isBlank(fileName)){
                Toasty.error(mContext, mContext.getString(R.string.download_empty_tip)).show();
                return;
            }

            this.url = url;
            this.fileName = fileName;

            if(!AppUtils.checkDownloadServiceEnabled(mContext)){
                Toasty.warning(mContext, mContext.getString(R.string.enable_download_service_tip),
                        Toast.LENGTH_LONG).show();
                AppUtils.showDownloadServiceSetting(mContext);
                return ;
            }
            if(BaseActivity.getCurActivity() == null){
                Toasty.error(mContext, mContext.getString(R.string.download_failed), Toast.LENGTH_SHORT).show();
                return;
            }
            // Android 10+ lets DownloadManager write to Downloads with no permission, and
            // Android 13+ never grants WRITE_EXTERNAL_STORAGE, so asking would always fail.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startSafely();
                return;
            }
            new RxPermissions(BaseActivity.getCurActivity())
                    .request(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    .subscribe(granted -> {
                        if (granted) {
                            startSafely();
                        } else {
                            Toasty.error(mContext, mContext.getString(R.string.permission_storage_denied),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        }catch (Exception e){
            Toasty.error(mContext, e.getMessage()).show();
        }
    }

    private void startSafely() {
        try {
            start();
        } catch (Exception e) {
            Logger.e(e, "download start failed");
            Toasty.error(mContext, mContext.getString(R.string.download_failed)).show();
        }
    }

    private void start() {

        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
        //移动网络情况下是否允许漫游
        request.setAllowedOverRoaming(false);

        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        String title = mContext.getString(R.string.downloading);
        if(fileName.contains("/")){
            title = title.concat(" ").concat(fileName.substring(fileName.lastIndexOf("/") + 1));
        }else{
            title = title.concat(" ").concat(fileName);
        }
        request.setTitle(title);
//        request.setDescription("Apk Downloading");
        request.setVisibleInDownloadsUi(true);

        request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);

        downloadManager = (DownloadManager) mContext.getSystemService(Context.DOWNLOAD_SERVICE);
        downloadId = downloadManager.enqueue(request);

        // The download provider is another app, so the receiver must be exported.
        // Android 14 throws if no export flag is given.
        ContextCompat.registerReceiver(mContext, receiver,
                new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED);

        Toasty.success(mContext, mContext.getString(R.string.download_start)).show();
    }

    private BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            checkStatus();
        }
    };

    private void checkStatus() {
        //cause SQLiteException at 乐视 LE X820 Android 6.0.1,level 23
        try{
            DownloadManager.Query query = new DownloadManager.Query();
            query.setFilterById(downloadId);
            Cursor c = downloadManager.query(query);
            if (c.moveToFirst()) {
                int status = c.getInt(c.getColumnIndex(DownloadManager.COLUMN_STATUS));
                switch (status) {
                    case DownloadManager.STATUS_PAUSED:
                        break;
                    case DownloadManager.STATUS_PENDING:
                        break;
                    case DownloadManager.STATUS_RUNNING:
                        break;
                    case DownloadManager.STATUS_SUCCESSFUL:
                        String tip = mContext.getString(R.string.download_complete)
                                .concat("\n").concat(getFilePath());
                        Toasty.success(mContext, tip).show();
                        unregister();
                        break;
                    case DownloadManager.STATUS_FAILED:
                        Toasty.error(mContext, mContext.getString(R.string.download_failed)).show();
                        unregister();
                        break;
                }
            }
            c.close();
        }catch (SQLiteException e){
            Logger.d(e);
            unregister();
        }

    }

    private String getFilePath(){
        return Environment.getExternalStorageDirectory().getAbsolutePath()
                .concat("/Download").concat("/").concat(fileName);
    }

    private void unregister(){
        mContext.unregisterReceiver(receiver);
        mContext = null;
    }

}
