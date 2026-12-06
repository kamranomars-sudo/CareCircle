package com.example.carecircle

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.textfield.TextInputEditText
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

open class CareActivity : AppCompatActivity() {
    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        applyInsets(findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0))
    }
    override fun setContentView(view: View?) {
        super.setContentView(view)
        view?.let { applyInsets(it) }
    }
    private fun applyInsets(view: View) {
        val left = view.paddingLeft; val top = view.paddingTop
        val right = view.paddingRight; val bottom = view.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }
    fun openExternal(intent: Intent) {
        try { startActivity(intent) } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Install an application that can open this action", Toast.LENGTH_LONG).show()
        }
    }
}

/** Shared controls keep every implementation screen consistent and accessible. */
class CareUi(val activity: CareActivity, title: String, subtitle: String = "") {
    val body = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(24))
    }
    init {
        val scroll = ScrollView(activity).apply {
            setBackgroundColor(Color.rgb(244,250,248)); isFillViewport = true
            addView(body)
        }
        activity.setContentView(scroll)
        button("Back", false) { activity.finish() }
        text(title, 30, true)
        if (subtitle.isNotBlank()) text(subtitle)
    }
    fun dp(n: Int) = (n * activity.resources.displayMetrics.density).toInt()
    fun text(value: String, size: Int = 16, bold: Boolean = false, parent: LinearLayout = body): TextView {
        return TextView(activity).apply {
            text = value; textSize = size.toFloat(); setTextColor(Color.rgb(23,59,53))
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(8)); parent.addView(this)
        }
    }
    fun field(label: String, value: String = "", multiline: Boolean = false): TextInputEditText {
        val box = TextInputLayout(activity).apply {
            hint = label; boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(12) }
        }
        val edit = TextInputEditText(activity).apply {
            id = 0x01000000 or (label.hashCode() and 0x00ffffff)
            setText(value); contentDescription = label
            inputType = InputType.TYPE_CLASS_TEXT or if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = if (multiline) 3 else 1
        }
        box.addView(edit); body.addView(box); return edit
    }
    fun button(label: String, filled: Boolean = true, parent: LinearLayout = body, action: () -> Unit): MaterialButton {
        return MaterialButton(activity).apply {
            text = label; isAllCaps = false; minHeight = dp(48)
            if (!filled) {
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)
                setTextColor(Color.rgb(40,125,108)); strokeWidth = dp(1)
                strokeColor = android.content.res.ColorStateList.valueOf(Color.rgb(40,125,108))
            }
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(8) }
            setOnClickListener { action() }; parent.addView(this)
        }
    }
    fun container(): LinearLayout = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; body.addView(this) }
    fun card(parent: LinearLayout, title: String, detail: String, action: () -> Unit): LinearLayout {
        val card = MaterialCardView(activity).apply {
            radius = dp(16).toFloat(); setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(12) }
            isClickable = true; isFocusable = true; setOnClickListener { action() }
        }
        val inner = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16),dp(8),dp(16),dp(8)) }
        text(title,18,true,inner); text(detail,15,false,inner)
        card.addView(inner);parent.addView(card);return inner
    }
    fun confirmDelete(action: () -> Unit) {
        AlertDialog.Builder(activity).setTitle("Delete this record?").setMessage("This action cannot be undone.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete") { _,_ -> action() }.show()
    }
    fun dateField(label: String, value: String = ""): TextInputEditText = field(label,value).apply {
        isFocusable = false
        setOnClickListener {
            val date = runCatching { LocalDate.parse(text.toString()) }.getOrDefault(LocalDate.now())
            DatePickerDialog(activity,{ _,y,m,d -> setText(LocalDate.of(y,m+1,d).toString()) },date.year,date.monthValue-1,date.dayOfMonth).show()
        }
    }
    fun timeField(label: String, value: String = ""): TextInputEditText = field(label,value).apply {
        isFocusable = false
        setOnClickListener {
            val time = runCatching { LocalTime.parse(text.toString()) }.getOrDefault(LocalTime.now())
            TimePickerDialog(activity,{ _,h,m -> setText(LocalTime.of(h,m).format(DateTimeFormatter.ofPattern("HH:mm"))) },time.hour,time.minute,true).show()
        }
    }
}
