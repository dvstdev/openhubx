package com.darktile.openhubx.ui.adapter;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.darktile.openhubx.R;
import com.darktile.openhubx.mvp.model.WorkflowRun;
import com.darktile.openhubx.ui.adapter.base.BaseAdapter;
import com.darktile.openhubx.ui.adapter.base.BaseViewHolder;
import com.darktile.openhubx.ui.fragment.base.BaseFragment;
import com.darktile.openhubx.util.ActionsStatus;
import com.darktile.openhubx.util.StringUtils;

import javax.inject.Inject;

/** One card per workflow run: status dot, title, workflow #number, branch · event · state. */
public class WorkflowRunsAdapter extends BaseAdapter<WorkflowRunsAdapter.ViewHolder, WorkflowRun> {

    @Inject
    public WorkflowRunsAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_workflow_run;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        WorkflowRun run = data.get(position);
        ActionsStatus.bindDot(holder.dot, run.getStatus(), run.getConclusion());
        holder.title.setText(StringUtils.isBlank(run.getDisplayTitle())
                ? run.getName() : run.getDisplayTitle());
        holder.time.setText(ActionsStatus.timeAgo(context, run.getCreatedAt()));
        holder.workflow.setText(context.getString(R.string.workflow_run_number,
                run.getName(), run.getRunNumber()));
        holder.meta.setText(context.getString(R.string.workflow_run_meta,
                run.getHeadBranch(), run.getEvent(),
                ActionsStatus.label(run.getStatus(), run.getConclusion())));
    }

    class ViewHolder extends BaseViewHolder {

        TextView dot;
        TextView title;
        TextView time;
        TextView workflow;
        TextView meta;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
        }

        @Override
        protected void bindViews(View root) {
            super.bindViews(root);
            dot = root.findViewById(R.id.status_dot);
            title = root.findViewById(R.id.run_title);
            time = root.findViewById(R.id.time);
            workflow = root.findViewById(R.id.workflow);
            meta = root.findViewById(R.id.meta);
        }
    }
}
