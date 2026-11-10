

package com.darktile.openhubx.mvp.presenter;

import android.content.Context;

import com.darktile.openhubx.R;
import com.darktile.openhubx.dao.DaoSession;
import com.darktile.openhubx.dao.MyTrendingLanguage;
import com.darktile.openhubx.dao.MyTrendingLanguageDao;
import com.darktile.openhubx.mvp.contract.ITrendingContract;
import com.darktile.openhubx.mvp.model.TrendingLanguage;
import com.darktile.openhubx.mvp.presenter.base.BasePresenter;
import com.darktile.openhubx.util.JSONUtils;
import com.darktile.openhubx.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

/**
 * Created on 2017/7/18.
 *
 * @author ThirtyDegreesRay
 */

public class TrendingPresenter extends BasePresenter<ITrendingContract.View>
        implements ITrendingContract.Presenter{

    private ArrayList<TrendingLanguage> languages ;

    @Inject
    public TrendingPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public ArrayList<TrendingLanguage> getLanguagesFromLocal() {
        languages = loadLocal(getContext(), daoSession);
        return languages;
    }

    /** Loads the user's trending languages (saved order), or the defaults if none are saved. */
    public static ArrayList<TrendingLanguage> loadLocal(Context context, DaoSession daoSession) {
        ArrayList<TrendingLanguage> languages;
        List<MyTrendingLanguage> myLanguages = daoSession.getMyTrendingLanguageDao().loadAllOrderByOrderAsc();
        if(StringUtils.isBlankList(myLanguages)){
            languages = JSONUtils.jsonToArrayList(context.getString(R.string.trending_languages), TrendingLanguage.class);
            languages.addAll(0, getFixedLanguages(context));
            languages = sortLanguages(languages);
        } else {
            languages = TrendingLanguage.generateFromDB(myLanguages);
            fixFixedLanguagesName(context, languages);
        }
        fixLanguagesSlug(languages);
        return languages;
    }

    private static ArrayList<TrendingLanguage> sortLanguages(ArrayList<TrendingLanguage> languages){
        for(int i = 0; i < languages.size(); i++){
            languages.get(i).setOrder(i + 1);
        }
        return languages;
    }

    public ArrayList<TrendingLanguage> getLanguages() {
        return languages;
    }

    private static ArrayList<TrendingLanguage> getFixedLanguages(Context context){
        ArrayList<TrendingLanguage> fixedLanguages = new ArrayList<>();
        fixedLanguages.add(new TrendingLanguage(context.getString(R.string.all_languages), "all"));
        fixedLanguages.add(new TrendingLanguage(context.getString(R.string.unknown_languages), "unknown"));
        return fixedLanguages;
    }

    private static void fixFixedLanguagesName(Context context, ArrayList<TrendingLanguage> languages){
        for(TrendingLanguage language : languages){
            if(language.getSlug().equals("all")){
                language.setName(context.getString(R.string.all_languages));
            } else  if(language.getSlug().equals("unknown")){
                language.setName(context.getString(R.string.unknown_languages));
            }
        }
    }

    private static void fixLanguagesSlug(ArrayList<TrendingLanguage> languages){
        for(TrendingLanguage language : languages){
            String slug = language.getSlug();
            if(slug.contains("?")){
                slug = slug.substring(0, slug.indexOf("?"));
                language.setSlug(slug);
            }
            //query all languages trending, should set "" in path, not "all" now.
            if("all".equals(slug)){
                language.setSlug("");
            }
        }
    }

}
