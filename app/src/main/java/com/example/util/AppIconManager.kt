package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.annotation.DrawableRes
import com.example.R

/**
 * Built-in adaptive launcher icon presets that the administrator can switch remotely via Firestore.
 * Each preset maps 1:1 to an <activity-alias> in AndroidManifest.xml so installed apps update
 * their home-screen launcher icon automatically without requiring a manual reinstall.
 */
enum class AppIconPreset(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val aliasClassName: String,
    @param:DrawableRes val previewResId: Int,
    val accentColorHex: String
) {
    DEFAULT(
        id = "default",
        titleAr = "الشعار الرسمي",
        subtitleAr = "تصميم وتطوير أستاذ حسين أبو إدوارد",
        aliasClassName = "com.example.IconDefault",
        previewResId = R.drawable.ic_custom_emblem,
        accentColorHex = "#010234"
    ),
    SKY_QUILL(
        id = "sky_quill",
        titleAr = "سمائي والقلم",
        subtitleAr = "ورقة امتحان وقلم حبر ذهبي",
        aliasClassName = "com.example.IconSkyQuill",
        previewResId = R.drawable.preset_icon_sky_quill,
        accentColorHex = "#0485C6"
    ),
    EMERALD_BOOK(
        id = "emerald_book",
        titleAr = "زمردي ملكي",
        subtitleAr = "كتاب مفتوح ومشعل علم",
        aliasClassName = "com.example.IconEmeraldBook",
        previewResId = R.drawable.preset_icon_emerald_book,
        accentColorHex = "#085C42"
    ),
    CRIMSON_CREST(
        id = "crimson_crest",
        titleAr = "قرمزي أكاديمي",
        subtitleAr = "درع وقلم ومسطرة ذهبية",
        aliasClassName = "com.example.IconCrimsonCrest",
        previewResId = R.drawable.preset_icon_crimson_crest,
        accentColorHex = "#7D0E2E"
    ),
    ROYAL_INDIGO(
        id = "royal_indigo",
        titleAr = "نيلي عصري",
        subtitleAr = "فرجال هندسي وورقة مطوية",
        aliasClassName = "com.example.IconRoyalIndigo",
        previewResId = R.drawable.preset_icon_royal_indigo,
        accentColorHex = "#1C1950"
    ),
    SCHOOL_GOLD(
        id = "school_gold",
        titleAr = "الهاشمية ذهبي",
        subtitleAr = "الشعار الرسمي بإطار ذهبي",
        aliasClassName = "com.example.IconSchoolGold",
        previewResId = R.drawable.preset_icon_school_gold,
        accentColorHex = "#8C6520"
    );

    companion object {
        val ALLOWED_IDS: Set<String> = entries.map { it.id }.toSet()

        fun fromId(id: String?): AppIconPreset {
            val normalized = id?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == normalized } ?: DEFAULT
        }
    }
}

object AppIconManager {
    private const val TAG = "AppIconManager"
    private const val PREFS_NAME = "hussein_abu_edward_icon_prefs"
    private const val KEY_APPLIED_ICON_ID = "applied_app_icon_id"
    private const val KEY_DESIRED_ICON_ID = "desired_app_icon_id"

    fun getDesiredIconId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppIconPreset.fromId(prefs.getString(KEY_DESIRED_ICON_ID, AppIconPreset.DEFAULT.id)).id
    }

    fun getAppliedIconId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppIconPreset.fromId(prefs.getString(KEY_APPLIED_ICON_ID, AppIconPreset.DEFAULT.id)).id
    }

    /**
     * Records the desired launcher icon received from Firestore (or selected by Admin).
     * Actual PackageManager switching runs safely in [applyPendingIconIfNeeded] on app backgrounding
     * so users are never disrupted mid-editing.
     */
    fun scheduleIconUpdate(context: Context, iconId: String) {
        val target = AppIconPreset.fromId(iconId)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DESIRED_ICON_ID, target.id).apply()
    }

    /**
     * Applies any pending launcher icon change by enabling the target <activity-alias> first
     * and disabling the others with DONT_KILL_APP. Safe to call repeatedly.
     *
     * @return true if a launcher icon change was actually performed.
     */
    fun applyPendingIconIfNeeded(context: Context): Boolean {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val target = AppIconPreset.fromId(prefs.getString(KEY_DESIRED_ICON_ID, AppIconPreset.DEFAULT.id))
        val pm = appContext.packageManager
        val pkgName = appContext.packageName

        return try {
            val targetComponent = ComponentName(pkgName, target.aliasClassName)
            val currentTargetState = pm.getComponentEnabledSetting(targetComponent)
            val targetAlreadyActive = if (target == AppIconPreset.DEFAULT) {
                currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            } else {
                currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }

            var anyOtherEnabled = false
            for (preset in AppIconPreset.entries) {
                if (preset == target) continue
                val otherComp = ComponentName(pkgName, preset.aliasClassName)
                val otherState = pm.getComponentEnabledSetting(otherComp)
                val isOtherEnabled = if (preset == AppIconPreset.DEFAULT) {
                    otherState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                        otherState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                } else {
                    otherState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }
                if (isOtherEnabled) {
                    anyOtherEnabled = true
                    break
                }
            }

            if (targetAlreadyActive && !anyOtherEnabled) {
                if (prefs.getString(KEY_APPLIED_ICON_ID, null) != target.id) {
                    prefs.edit().putString(KEY_APPLIED_ICON_ID, target.id).apply()
                }
                return false
            }

            // Enable target FIRST so the launcher never sees zero entry points.
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            // Disable all non-target aliases.
            for (preset in AppIconPreset.entries) {
                if (preset == target) continue
                val otherComp = ComponentName(pkgName, preset.aliasClassName)
                val currentState = pm.getComponentEnabledSetting(otherComp)
                if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        otherComp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }

            prefs.edit().putString(KEY_APPLIED_ICON_ID, target.id).apply()
            Log.i(TAG, "Switched launcher icon alias to ${target.id} (${target.aliasClassName})")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to switch launcher icon alias to ${target.id}", e)
            false
        }
    }
}
