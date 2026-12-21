package com.applock.samsungstyle

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch

data class AppItem(
    val name: String,
    val packageName: String,
    val icon: Drawable,
    var isLocked: Boolean
)

class AppListAdapter(
    private var items: List<AppItem>,
    private val onToggle: (AppItem, Boolean) -> Unit
) : RecyclerView.Adapter<AppListAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivItemIcon)
        val tvName: TextView = view.findViewById(R.id.tvItemName)
        val tvPkg: TextView = view.findViewById(R.id.tvItemPkg)
        val swLock: MaterialSwitch = view.findViewById(R.id.swAppLock)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.ivIcon.setImageDrawable(item.icon)
        holder.tvName.text = item.name
        holder.tvPkg.text = if (item.isLocked) "Locked" else "Unlocked"

        holder.swLock.setOnCheckedChangeListener(null)
        holder.swLock.isChecked = item.isLocked
        holder.swLock.setOnCheckedChangeListener { _, isChecked ->
            item.isLocked = isChecked
            holder.tvPkg.text = if (isChecked) "Locked" else "Unlocked"
            onToggle(item, isChecked)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newList: List<AppItem>) {
        items = newList
        notifyDataSetChanged()
    }
}
