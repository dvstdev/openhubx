package com.darktile.openhubx.mvp.contract;

import com.darktile.openhubx.mvp.contract.base.IBaseContract;

/** Plain-text log of one Actions job. */
public interface IJobLogContract {

    interface View extends IBaseContract.View {
        void showLog(String text);
        void showLogHint(String hint);
    }

    interface Presenter extends IBaseContract.Presenter<IJobLogContract.View> {
        void loadLog();
    }
}
