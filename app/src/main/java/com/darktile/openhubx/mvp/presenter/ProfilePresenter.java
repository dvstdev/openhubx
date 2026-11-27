

package com.darktile.openhubx.mvp.presenter;

import android.os.Handler;

import com.darktile.dataautoaccess.annotation.AutoAccess;
import com.darktile.openhubx.AppData;
import com.darktile.openhubx.dao.Bookmark;
import com.darktile.openhubx.dao.BookmarkDao;
import com.darktile.openhubx.dao.DaoSession;
import com.darktile.openhubx.dao.LocalUser;
import com.darktile.openhubx.dao.Trace;
import com.darktile.openhubx.dao.TraceDao;
import com.darktile.openhubx.http.core.HttpObserver;
import com.darktile.openhubx.http.core.HttpResponse;
import com.darktile.openhubx.mvp.contract.IProfileContract;
import com.darktile.openhubx.mvp.model.User;
import com.darktile.openhubx.mvp.presenter.base.BasePresenter;

import java.util.Date;
import java.util.UUID;

import javax.inject.Inject;

import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created on 2017/7/18.
 *
 * @author ThirtyDegreesRay
 */

public class ProfilePresenter extends BasePresenter<IProfileContract.View>
        implements IProfileContract.Presenter{

    @AutoAccess String loginId;
    @AutoAccess String userAvatar;
    private User user;
    private boolean following = false;

    private boolean isTransitionComplete = false;
    private boolean isWaitForTransition = false;
    @AutoAccess boolean isTraceSaved = false;

    private boolean isBookmarkQueried = false;
    private boolean bookmarked = false;

    @Inject
    public ProfilePresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if(mView == null) return;
                isTransitionComplete = true;
                if(isWaitForTransition) mView.showProfileInfo(user);
                isWaitForTransition = false;
                getProfileInfo();
                checkFollowingStatus();
            }
        }, 500);
    }

    private void getProfileInfo(){
        mView.showLoading();
        HttpObserver<User> httpObserver = new HttpObserver<User>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
                mView.hideLoading();
            }

            @Override
            public void onSuccess(HttpResponse<User> response) {
                user = response.body();
                mView.hideLoading();
                if(isTransitionComplete){
                    mView.showProfileInfo(user);
                } else {
                    isWaitForTransition = true;
                }
                saveTrace();
            }
        };
        generalRxHttpExecute(new IObservableCreator<User>() {
            @Override
            public Observable<Response<User>> createObservable(boolean forceNetWork) {
                return getUserService().getUser(forceNetWork, loginId);
            }
        }, httpObserver, true);
    }

    public String getLoginId() {
        return loginId;
    }

    public String getUserAvatar() {
        return user != null ? user.getAvatarUrl() : userAvatar;
    }

    public User getUser() {
        return user;
    }

    public boolean isFollowing() {
        return following;
    }

    public boolean isUser(){
        return user != null && user.isUser();
    }

    public boolean isMe(){
        return user != null && user.getLogin().equals(AppData.INSTANCE.getLoggedLogin());
    }

    private void checkFollowingStatus(){
        if(AppData.INSTANCE.getLoggedLogin() == null) return;   // guest: no following list
        checkStatus(
                getUserService().checkFollowing(loginId),
                new CheckStatusCallback() {
                    @Override
                    public void onChecked(boolean status) {
                        following = status;
                        mView.invalidateOptionsMenu();
                    }
                }
        );
    }

    @Override
    public void followUser(boolean follow) {
        following = follow;
        executeSimpleRequest(follow ?
                getUserService().followUser(loginId) : getUserService().unfollowUser(loginId));
    }

    @Override
    public boolean isBookmarked() {
        if(AppData.INSTANCE.getLoggedLogin() == null) return false;   // guest: bookmarks belong to an account
        if(!isBookmarkQueried){
            bookmarked = daoSession.getBookmarkDao()
                    .findOneByUserId(user.getLogin(), AppData.INSTANCE.getLoggedUser().getLogin()) != null;
            isBookmarkQueried = true;
        }
        return bookmarked;
    }

    @Override
    public void bookmark(boolean bookmark) {
        if(AppData.INSTANCE.getLoggedLogin() == null) return;
        bookmarked = bookmark;
        Bookmark bookmarkModel = daoSession.getBookmarkDao()
                .findOneByUserId(user.getLogin(), AppData.INSTANCE.getLoggedUser().getLogin());
        if(bookmark && bookmarkModel == null){
            bookmarkModel = new Bookmark(UUID.randomUUID().toString());
            bookmarkModel.setType("user");
            bookmarkModel.setUserId(user.getLogin());
            bookmarkModel.setMarkTime(new Date());
            bookmarkModel.setOwnerLoginId(AppData.INSTANCE.getLoggedUser().getLogin());
            daoSession.getBookmarkDao().insert(bookmarkModel);
            // Persist the companion LocalUser so BookmarkPresenter can rehydrate this
            // row even if the profile was never opened. Prevents the orphaned-row crash.
            daoSession.getLocalUserDao().insert(user.toLocalUser());
        } else if(!bookmark && bookmarkModel != null){
            daoSession.getBookmarkDao().delete(bookmarkModel);
        }
    }

    private void saveTrace(){
        daoSession.runInTx(() -> {

            if(!isTraceSaved){
                Trace trace = daoSession.getTraceDao().findOneByUserId(user.getLogin());

                if(trace == null){
                    trace = new Trace(UUID.randomUUID().toString());
                    trace.setType("user");
                    trace.setUserId(user.getLogin());
                    Date curDate = new Date();
                    trace.setStartTime(curDate);
                    trace.setLatestTime(curDate);
                    trace.setTraceNum(1);
                    daoSession.getTraceDao().insert(trace);
                } else {
                    trace.setTraceNum(trace.getTraceNum() + 1);
                    trace.setLatestTime(new Date());
                    daoSession.getTraceDao().update(trace);
                }
            }

            LocalUser localUser = daoSession.getLocalUserDao().load(user.getLogin());
            LocalUser updateUser = user.toLocalUser();
            if(localUser == null){
                daoSession.getLocalUserDao().insert(updateUser);
            } else {
                daoSession.getLocalUserDao().update(updateUser);
            }

        });
        isTraceSaved = true;
    }

}
