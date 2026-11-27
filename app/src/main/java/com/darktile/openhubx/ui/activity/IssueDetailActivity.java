package com.darktile.openhubx.ui.activity;

import android.app.Activity;
import com.darktile.openhubx.ui.widget.BottomBar;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.core.app.ActivityOptionsCompat;
import androidx.fragment.app.Fragment;
import androidx.core.util.Pair;
import androidx.appcompat.app.AlertDialog;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.darktile.openhubx.AppData;
import com.darktile.openhubx.R;
import com.darktile.openhubx.common.GlideApp;
import com.darktile.openhubx.inject.component.AppComponent;
import com.darktile.openhubx.inject.component.DaggerActivityComponent;
import com.darktile.openhubx.inject.module.ActivityModule;
import com.darktile.openhubx.mvp.contract.IIssueDetailContract;
import com.darktile.openhubx.mvp.model.Issue;
import com.darktile.openhubx.mvp.model.IssueEvent;
import com.darktile.openhubx.mvp.presenter.IssueDetailPresenter;
import com.darktile.openhubx.ui.activity.base.BaseActivity;
import com.darktile.openhubx.ui.fragment.IssueTimelineFragment;
import com.darktile.openhubx.ui.fragment.base.ListFragment;
import com.darktile.openhubx.ui.widget.ZoomAbleFloatingActionButton;
import com.darktile.openhubx.util.AppOpener;
import com.darktile.openhubx.util.AppUtils;
import com.darktile.openhubx.util.BundleHelper;
import com.darktile.openhubx.util.PrefUtils;
/**
 * Created by ThirtyDegreesRay on 2017/9/26 19:27:11
 */

public class IssueDetailActivity extends BaseActivity<IssueDetailPresenter>
        implements IIssueDetailContract.View,
        ListFragment.ListScrollListener{

        @Override
        protected void bindViews(android.view.View root) {
            super.bindViews(root);
            userImageView = root.findViewById(R.id.user_avatar);
            issueTitle = root.findViewById(R.id.issue_title);
            issueStateImg = root.findViewById(R.id.issue_state_img);
            issueStateText = root.findViewById(R.id.issue_state_text);
            commentBn = root.findViewById(R.id.comment_bn);
            editBn = root.findViewById(R.id.edit_bn);
            loader = root.findViewById(R.id.loader);
            root.findViewById(R.id.comment_bn).setOnClickListener(v -> onCommentBnClicked());
            root.findViewById(R.id.edit_bn).setOnClickListener(v -> onEditBnClicked());
            root.findViewById(R.id.user_avatar).setOnClickListener(v -> onUserAvatarClick());
        }

    public static void show(@NonNull Activity activity, @NonNull View avatarView,
                            @NonNull View titleView, @NonNull Issue issue) {
        Intent intent = new Intent(activity, IssueDetailActivity.class);
        Pair<View, String> avatarPair = Pair.create(avatarView, "userAvatar");
        Pair<View, String> titlePair = Pair.create(titleView, "issueTitle");
        ActivityOptionsCompat optionsCompat = ActivityOptionsCompat
                .makeSceneTransitionAnimation(activity, avatarPair, titlePair);
        intent.putExtras(BundleHelper.builder().put("issue", issue).build());
        activity.startActivity(intent, optionsCompat.toBundle());
    }

    public static void show(@NonNull Activity activity, @NonNull Issue issue) {
        Intent intent = new Intent(activity, IssueDetailActivity.class);
        intent.putExtras(BundleHelper.builder().put("issue", issue).build());
        activity.startActivity(intent);
    }

    public static void show(@NonNull Activity activity, @NonNull String issueUrl) {
        Intent intent = new Intent(activity, IssueDetailActivity.class);
        intent.putExtras(BundleHelper.builder().put("issueUrl", issueUrl).build());
        activity.startActivity(intent);
    }

    public static void show(@NonNull Activity activity, @NonNull String owner,
                            @NonNull String repoName, int issueNumber) {
        Intent intent = createIntent(activity, owner, repoName, issueNumber);
        activity.startActivity(intent);
    }

    public static Intent createIntent(@NonNull Activity activity, @NonNull String owner,
                                      @NonNull String repoName, int issueNumber) {
        return new Intent(activity, IssueDetailActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("owner", owner)
                        .put("repoName", repoName)
                        .put("issueNumber", issueNumber).build());
    }

     ImageView userImageView;
     TextView issueTitle;
     ImageView issueStateImg;
     TextView issueStateText;
     ZoomAbleFloatingActionButton commentBn;
     FloatingActionButton editBn;
     ProgressBar loader;

    private IssueTimelineFragment issueTimelineFragment;

    private final int ADD_COMMENT_REQUEST_CODE = 100;
    public static final int EDIT_COMMENT_REQUEST_CODE = 101;
    public static final int EDIT_ISSUE_REQUEST_CODE = 102;

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(this))
                .build()
                .inject(this);
    }

    @Override
    protected int getContentView() {
        return R.layout.activity_issue_detail;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        BottomBar.attach(this);
        setToolbarBackEnable();
        setToolbarTitle(getString(R.string.issue));
        commentBn.setVisibility(View.GONE);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (mPresenter.getIssue() != null) {
            getMenuInflater().inflate(R.menu.menu_issue_detail, menu);
            String me = AppData.INSTANCE.getLoggedLogin();   // null for a guest
            boolean isCanToggle = me != null && (me.equals(mPresenter.getIssue().getUser().getLogin())
                    || me.equals(mPresenter.getIssue().getRepoAuthorName()));
            boolean isOpen = mPresenter.getIssue().getState().equals(Issue.IssueState.open);
            if (isCanToggle) {
                MenuItem item = menu.findItem(R.id.action_issue_toggle);
                item.setTitle(isOpen ? R.string.close : R.string.reopen);
            } else {
                menu.removeItem(R.id.action_issue_toggle);
            }
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == android.R.id.home) {
            editBn.setVisibility(View.GONE);
            supportFinishAfterTransition();
            return true;
        } else if (itemId == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getIssue().getHtmlUrl());
            return true;
        } else if (itemId == R.id.action_share) {
            AppOpener.shareText(getActivity(), mPresenter.getIssue().getHtmlUrl());
            return true;
        } else if (itemId == R.id.action_copy_url) {
            AppUtils.copyToClipboard(getActivity(), mPresenter.getIssue().getHtmlUrl());
            return true;
        } else if (itemId == R.id.action_issue_toggle) {
            showToggleIssueWarning();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void showIssue(final Issue issue) {
        setToolbarTitle(getString(R.string.issue).concat(" #").concat(String.valueOf(issue.getNumber())));
        GlideApp.with(getActivity())
                .load(issue.getUser().getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(userImageView);
        issueTitle.setText(issue.getTitle());
        commentBn.setVisibility(issue.isLocked() ? View.GONE : View.VISIBLE);

        String commentStr = String.valueOf(issue.getCommentNum()).concat(" ")
                .concat(getString(R.string.comments).toLowerCase());
        if (Issue.IssueState.open.equals(issue.getState())) {
            issueStateImg.setImageResource(R.drawable.ic_issues);
            issueStateText.setText(getString(R.string.open).concat("    ").concat(commentStr));
        } else {
            issueStateImg.setImageResource(R.drawable.ic_issues_closed);
            issueStateText.setText(getString(R.string.closed).concat("    ").concat(commentStr));
        }
        invalidateOptionsMenu();

        if (issueTimelineFragment == null) {
            issueTimelineFragment = IssueTimelineFragment.create(issue);
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isAlive) return;
                    getSupportFragmentManager()
                            .beginTransaction()
                            .add(R.id.container, issueTimelineFragment)
                            .commitAllowingStateLoss();
                }
            }, 500);
            issueTimelineFragment.setListScrollListener(this);
        }

        String loggedUser = AppData.INSTANCE.getLoggedLogin();   // null for a guest
        boolean editAble = loggedUser != null && (loggedUser.equals(issue.getUser().getLogin())
                || loggedUser.equals(issue.getRepoAuthorName()));
        editBn.setVisibility(editAble ? View.VISIBLE : View.GONE);
        commentBn.setVisibility(loggedUser != null ? View.VISIBLE : View.GONE);

    }

    @Override
    public void onAttachFragment(Fragment fragment) {
        super.onAttachFragment(fragment);
        if (fragment instanceof IssueTimelineFragment) {
            issueTimelineFragment = (IssueTimelineFragment) fragment;
        }
    }

    @Override
    public void showAddedComment(@NonNull IssueEvent event) {
        issueTimelineFragment.addComment(event);
    }

    @Override
    public void showAddCommentPage(@Nullable String text) {
        MarkdownEditorActivity.show(getActivity(), R.string.comment, ADD_COMMENT_REQUEST_CODE,
                text, issueTimelineFragment == null ? null : issueTimelineFragment.getIssueUsersExceptMe());
    }

    public void onCommentBnClicked() {
        showAddCommentPage(null);
    }

    public void onEditBnClicked() {
        EditIssueActivity.showForEdit(getActivity(), mPresenter.getIssue(), EDIT_ISSUE_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != RESULT_OK) return;
        if (requestCode == ADD_COMMENT_REQUEST_CODE) {
            String text = data.getExtras().getString("text");
            mPresenter.addComment(text);
            return;
        } else if (requestCode == EDIT_COMMENT_REQUEST_CODE) {
            String text = data.getExtras().getString("text");
            issueTimelineFragment.onEditComment(text);
            return;
        } else if (requestCode == EDIT_ISSUE_REQUEST_CODE) {
            Issue issue = data.getParcelableExtra("issue");
            mPresenter.setIssue(issue);
            issueTitle.setText(issue.getTitle());
            issueTimelineFragment.onEditIssue(issue);
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        editBn.setVisibility(View.GONE);
        super.onBackPressed();
    }

    @Override
    public void showLoading() {
        super.showLoading();
        loader.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideLoading() {
        super.hideLoading();
        loader.setVisibility(View.GONE);
    }

    public void onUserAvatarClick() {
        if (mPresenter.getIssue() != null) {
            Issue issue = mPresenter.getIssue();
            ProfileActivity.show(getActivity(), userImageView,
                    issue.getUser().getLogin(), issue.getUser().getAvatarUrl());
        }
    }

    @Override
    protected void onToolbarDoubleClick() {
        super.onToolbarDoubleClick();
        if (issueTimelineFragment != null) issueTimelineFragment.scrollToTop();
    }

    @Override
    public void onScrollUp() {
        commentBn.zoomIn();
    }

    @Override
    public void onScrollDown() {
        commentBn.zoomOut();
    }

    private void showToggleIssueWarning(){
        String msg = String.format(getString(R.string.toggle_issue_warning),
                mPresenter.getIssue().getState().equals(Issue.IssueState.open) ?
                getString(R.string.close) : getString(R.string.reopen));
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.warning_dialog_tile)
                .setMessage(msg)
                .setPositiveButton(R.string.confirm, (dialog, which) -> mPresenter.toggleIssueState())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

}
