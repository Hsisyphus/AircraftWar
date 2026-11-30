package edu.hitsz;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.List;

import edu.hitsz.rank.PlayerRecord;

/**
 * 排行榜适配器（实验四 · 课件 p7–p9「Adapter / BaseAdapter / getView」）。
 * <p>
 * 为什么用 {@link BaseAdapter}：课件 p7 的三栏对比里，ArrayAdapter 只能绑字符串、
 * SimpleAdapter 只能绑 Map 且「无法在 Adapter 内部绑定控件的交互事件」；
 * 排行榜每行末尾有删除按钮，属于「带交互的列表」，正好对应 BaseAdapter 的
 * 「支持任意自定义类型 + 可在内部直接给控件绑定交互事件」。
 * <p>
 * 课件 p8 的 4 个抽象方法全部重写；课件 p9 的 getView 三件事也都做了：
 * 创建/复用行视图（convertView + ViewHolder）、绑定数据、绑定控件事件。
 */
public class RankAdapter extends BaseAdapter {

    /** 删除回调：把「哪条记录被点了删除」交给 Activity 处理，Adapter 不直接碰 DAO */
    public interface OnRecordDeleteListener {
        void onDelete(PlayerRecord record);
    }

    /** 课件 p9 提到的「内部类，缓存行控件，提高性能」 */
    private static class ViewHolder {
        TextView tvRank;
        TextView tvName;
        TextView tvScore;
        Button btnDelete;
    }

    private final LayoutInflater inflater;
    private final List<PlayerRecord> records;
    private final OnRecordDeleteListener deleteListener;

    private final int colorFirst = Color.parseColor("#C62828");
    private final int colorNormal = Color.parseColor("#333333");

    public RankAdapter(Context context, List<PlayerRecord> records, OnRecordDeleteListener listener) {
        this.inflater = LayoutInflater.from(context);
        this.records = records;
        this.deleteListener = listener;
    }

    /** ① 返回数据行数 */
    @Override
    public int getCount() {
        return records == null ? 0 : records.size();
    }

    /** ② 返回指定位置的数据 */
    @Override
    public Object getItem(int position) {
        return records.get(position);
    }

    /** ③ 返回指定行的 ID（这里直接用下标） */
    @Override
    public long getItemId(int position) {
        return position;
    }

    /** ④ 核心方法：创建/复用行 View、绑定数据、绑定控件事件 */
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            // 没有可复用的行，就一次性 inflate 单行布局并缓存里面的控件
            convertView = inflater.inflate(R.layout.item_rank, parent, false);
            holder = new ViewHolder();
            holder.tvRank = convertView.findViewById(R.id.tvItemRank);
            holder.tvName = convertView.findViewById(R.id.tvItemName);
            holder.tvScore = convertView.findViewById(R.id.tvItemScore);
            holder.btnDelete = convertView.findViewById(R.id.btnItemDelete);
            convertView.setTag(holder);
        } else {
            // 复用：直接从 tag 里取回控件的引用，避免重复 findViewById
            holder = (ViewHolder) convertView.getTag();
        }

        // 绑定数据
        PlayerRecord record = records.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));
        holder.tvName.setText(record.getPlayerName());
        holder.tvScore.setText(String.valueOf(record.getScore()));

        // 课件 p4 的要求：第一名高亮显示
        boolean isFirst = position == 0;
        int color = isFirst ? colorFirst : colorNormal;
        holder.tvRank.setTextColor(color);
        holder.tvName.setTextColor(color);
        holder.tvScore.setTextColor(color);
        holder.tvRank.setTypeface(null, isFirst ? Typeface.BOLD : Typeface.NORMAL);
        holder.tvName.setTypeface(null, isFirst ? Typeface.BOLD : Typeface.NORMAL);

        // 绑定控件事件：行末删除按钮（课件 p4 的 ③ 删除榜单记录）
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(record);
            }
        });

        return convertView;
    }
}
