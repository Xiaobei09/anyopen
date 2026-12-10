package com.rt334.anyopen.engine

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class SystemEntryAlias(
    val className: String,
    val titleZh: String,
    val subtitleZh: String,
    val badge: String,
    val defaultEnabled: Boolean
) {
    FILE_VIEW(
        className = "com.rt334.anyopen.FileViewAlias",
        titleZh = "接管「文件打开方式」",
        subtitleZh = "在文件管理器、聊天软件中点击任意文件时，将「任意打开」加入系统打开方式列表",
        badge = "ACTION_VIEW · */*",
        defaultEnabled = true
    ),
    WEB_LINK(
        className = "com.rt334.anyopen.WebLinkAlias",
        titleZh = "接管「网页链接打开方式」",
        subtitleZh = "点击 http / https 链接时弹出自定义应用列表，可指定任意浏览器或 App 打开",
        badge = "http:// · https://",
        defaultEnabled = true
    ),
    SHARE_TARGET(
        className = "com.rt334.anyopen.ShareTargetAlias",
        titleZh = "接管「系统分享菜单」",
        subtitleZh = "在系统分享面板中接收文字、图片与任意文件，并转发到任意指定应用",
        badge = "ACTION_SEND",
        defaultEnabled = true
    ),
    FILE_EDIT(
        className = "com.rt334.anyopen.FileEditAlias",
        titleZh = "接管「文件编辑方式」",
        subtitleZh = "当其他应用请求以编辑模式打开文件时介入并路由到任意编辑器",
        badge = "ACTION_EDIT",
        defaultEnabled = false
    )
}

class SystemAliasManager(private val context: Context) {

    fun isAliasEnabled(alias: SystemEntryAlias): Boolean {
        val component = ComponentName(context.packageName, alias.className)
        return when (context.packageManager.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> alias.defaultEnabled
        }
    }

    fun setAliasEnabled(alias: SystemEntryAlias, enabled: Boolean) {
        val component = ComponentName(context.packageName, alias.className)
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            component,
            newState,
            PackageManager.DONT_KILL_APP
        )
    }

    fun getAllStates(): Map<SystemEntryAlias, Boolean> =
        SystemEntryAlias.entries.associateWith { isAliasEnabled(it) }
}
