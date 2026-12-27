package com.stonejuntao.hoyoget.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.CookieManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stonejuntao.hoyoget.adb.AdbBus
import com.stonejuntao.hoyoget.adb.AdbCaptureService
import com.stonejuntao.hoyoget.adb.AdbController
import com.stonejuntao.hoyoget.adb.AdbEvent
import com.stonejuntao.hoyoget.core.Announcement
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.CookieExport
import com.stonejuntao.hoyoget.core.GameRole
import com.stonejuntao.hoyoget.core.Prefs
import com.stonejuntao.hoyoget.core.UpdateInfo
import com.stonejuntao.hoyoget.core.UserAccount
import com.stonejuntao.hoyoget.core.WxTarget
import com.stonejuntao.hoyoget.net.BackendApi
import com.stonejuntao.hoyoget.net.GachaUrl
import com.stonejuntao.hoyoget.net.Http
import com.stonejuntao.hoyoget.net.PassportApi
import com.stonejuntao.hoyoget.net.TakumiApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 全局弹窗。 */
sealed interface VmDialog {
    data class LinkResult(val url: String) : VmDialog
    data class Donate(val count: Int) : VmDialog
    data class Update(val info: UpdateInfo) : VmDialog
    data class Message(val title: String, val content: String) : VmDialog
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val prefs: Prefs = Prefs(app)
    val passport: PassportApi = PassportApi(app, prefs)

    // ---------------- 协议 ----------------
    var consented by mutableStateOf(prefs.privacyVersion >= AppInfo.PRIVACY_VERSION)

    // ---------------- 账号 ----------------
    var userList by mutableStateOf(UserAccount.listFromJson(prefs.userList))
        private set
    var currentMid by mutableStateOf(if (prefs.mid == "x") "" else prefs.mid)
        private set
    var currentStoken by mutableStateOf(if (prefs.stoken == "x") "" else prefs.stoken)
        private set
    val loggedIn: Boolean get() = currentStoken.isNotEmpty()
    val currentUser: UserAccount? get() = userList.firstOrNull { it.mid == currentMid }

    var roles by mutableStateOf(GameRole.listFromJson(prefs.gameAccountList))
        private set
    var rolesLoading by mutableStateOf(false)
        private set

    // ---------------- 通用 ----------------
    var loading by mutableStateOf(false)
        private set
    var loadingText by mutableStateOf("")
    var dialog by mutableStateOf<VmDialog?>(null)
    var toastMessage by mutableStateOf<String?>(null)
    /** 设置变更计数：累加后根布局重组以重新读取 Prefs。 */
    var settingsTick by mutableStateOf(0)
        private set

    // ---------------- ADB ----------------
    var adbRunning by mutableStateOf(false)
        private set
    var adbStatus by mutableStateOf("")
        private set

    // ---------------- 公告 / 更新 / 跳转目标 ----------------
    var announcements by mutableStateOf<List<Announcement>>(emptyList())
        private set
    var bannerText by mutableStateOf<String?>(null)
        private set
    var announcementsLoaded by mutableStateOf(false)
        private set
    var wxTargets by mutableStateOf(parseWxTargets(prefs.wxAppConfig))
        private set

    init {
        viewModelScope.launch {
            AdbBus.events.collect { e ->
                when (e) {
                    AdbEvent.Started -> {
                        adbRunning = true
                        adbStatus = ""
                    }
                    is AdbEvent.UrlDetected -> {
                        adbStatus = "已检测到抽卡链接，点击「停止获取」完成"
                    }
                    is AdbEvent.UrlFound -> {
                        adbRunning = false
                        adbStatus = ""
                        onLinkObtained(e.url, copy = true)
                    }
                    AdbEvent.StoppedEmpty -> {
                        adbRunning = false
                        adbStatus = ""
                        showToast("未获取到链接，请确认已打开抽卡历史记录页面后重试")
                    }
                    is AdbEvent.Error -> {
                        adbRunning = false
                        adbStatus = ""
                        showToast(e.message)
                    }
                    AdbEvent.Stopped -> {
                        adbRunning = false
                        adbStatus = ""
                    }
                }
            }
        }
        // 启动后刷新角色缓存（静默，失败不打扰）
        if (loggedIn) refreshRoles(silent = true)
        // 后台预取跳转目标配置（失败静默）
        if (wxTargets.isEmpty()) loadWxTargets(silent = true)
    }

    // ---------------- 基础工具 ----------------

    fun showToast(msg: String) {
        toastMessage = msg
    }

    fun clearToast() {
        toastMessage = null
    }

    fun bumpSettings() {
        settingsTick++
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun consent() {
        prefs.privacyVersion = AppInfo.PRIVACY_VERSION
        prefs.privacyUpdateTime = System.currentTimeMillis()
        consented = true
    }

    // ---------------- 登录 ----------------

    fun loginWithStoken(mid: String, stoken: String) {
        if (loading) return
        loading = true
        loadingText = "正在登录……"
        viewModelScope.launch {
            try {
                val profile = withContext(Dispatchers.IO) { passport.fetchProfile(mid, stoken) }
                val nickname = profile.nickname.ifBlank { "米游社用户${profile.uid.takeLast(4)}" }
                val user = UserAccount(
                    mid = mid,
                    stoken = stoken,
                    nickname = nickname,
                    avatar = profile.avatar,
                    uid = profile.uid,
                )
                val list = userList.filterNot { it.mid == mid } + user
                saveUsers(list)
                prefs.mid = mid
                prefs.stoken = stoken
                currentMid = mid
                currentStoken = stoken
                prefs.gameAccountList = "[]"
                roles = emptyList()
                showToast("已登录到米游社")
                refreshRoles(silent = false)
            } catch (e: Exception) {
                showToast(e.message ?: "登录失败")
            } finally {
                loading = false
                loadingText = ""
            }
        }
    }

    fun loginWithCookie(raw: String) {
        val pair = passport.parseCookie(raw)
        if (pair == null) {
            showToast("无法解析Cookie，请检查格式")
            return
        }
        loginWithStoken(pair.first, pair.second)
    }

    fun switchUser(user: UserAccount) {
        prefs.mid = user.mid
        prefs.stoken = user.stoken
        currentMid = user.mid
        currentStoken = user.stoken
        prefs.gameAccountList = "[]"
        roles = emptyList()
        showToast("已切换账号")
        refreshRoles(silent = false)
    }

    fun deleteUser(user: UserAccount) {
        val list = userList.filterNot { it.mid == user.mid }
        saveUsers(list)
        if (user.mid == currentMid) logout(showMessage = false)
        showToast("已删除账号")
    }

    fun logout(showMessage: Boolean = true) {
        prefs.mid = "x"
        prefs.stoken = "x"
        prefs.gameAccountList = "[]"
        currentMid = ""
        currentStoken = ""
        roles = emptyList()
        if (showMessage) showToast("已退出登录")
    }

    private fun saveUsers(list: List<UserAccount>) {
        userList = list
        prefs.userList = UserAccount.listToJson(list)
    }

    // ---------------- 游戏角色 / 抽卡链接 ----------------

    fun refreshRoles(silent: Boolean) {
        if (currentStoken.isEmpty()) {
            roles = emptyList()
            return
        }
        if (rolesLoading) return
        rolesLoading = true
        viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) { TakumiApi.roles(currentMid, currentStoken) }
                roles = list
                prefs.gameAccountList = GameRole.listToJson(list)
                if (!silent) showToast(if (list.isEmpty()) "没有查询到符合条件的游戏账号" else "游戏账号数据已刷新")
            } catch (e: Exception) {
                if (!silent) showToast(e.message ?: "获取游戏账号失败")
            } finally {
                rolesLoading = false
            }
        }
    }

    fun getLink(role: GameRole) {
        if (loading) return
        loading = true
        loadingText = "正在获取链接……"
        viewModelScope.launch {
            try {
                val url = withContext(Dispatchers.IO) {
                    val key = TakumiApi.genAuthKey(currentMid, currentStoken, role)
                    GachaUrl.build(role, key) ?: throw Http.ApiException(-1, "暂不支持该游戏")
                }
                onLinkObtained(url, copy = true)
            } catch (e: Exception) {
                showToast(e.message ?: "获取链接失败")
            } finally {
                loading = false
                loadingText = ""
            }
        }
    }

    private fun onLinkObtained(url: String, copy: Boolean) {
        if (copy) copyToClipboard("HoYoGet", url)
        prefs.getUrlCount = prefs.getUrlCount + 1
        dialog = VmDialog.LinkResult(url)
    }

    /** 链接结果弹窗关闭后：按设置显示赞助提示。 */
    fun finishLinkDialog() {
        dialog = if (prefs.showDonateTip) VmDialog.Donate(prefs.getUrlCount) else null
    }

    // ---------------- Cookies 导出 ----------------

    fun exportCookies(user: UserAccount) {
        viewModelScope.launch {
            try {
                var uid = user.uid
                if (uid.isBlank()) {
                    uid = withContext(Dispatchers.IO) { passport.getUidByStoken(user.mid, user.stoken) }
                    saveUsers(userList.map { if (it.mid == user.mid) it.copy(uid = uid) else it })
                }
                val text = CookieExport.build(user.mid, user.stoken, uid)
                copyToClipboard("HoYoGet", text)
                showToast("Cookies已复制到剪贴板")
            } catch (e: Exception) {
                showToast("Cookies 导出失败：${e.message ?: "未知错误"}")
            }
        }
    }

    // ---------------- ADB ----------------

    fun startAdb() {
        if (adbRunning) return
        val method = prefs.adbExecMethod
        val compat = prefs.adbExecMode == 1
        viewModelScope.launch {
            // Root 检测可能等待 su 最多 2.5s，必须放到 IO 线程，避免卡住主线程
            val ready = withContext(Dispatchers.IO) {
                if (method == AdbController.METHOD_SHIZUKU) {
                    AdbController.shizukuState(getApplication()) == AdbController.State.READY
                } else {
                    AdbController.rootState() == AdbController.RootState.READY
                }
            }
            if (!ready) {
                showToast(if (method == AdbController.METHOD_SHIZUKU) "Shizuku 尚未就绪" else "Root 尚未就绪")
                return@launch
            }
            if (adbRunning) return@launch
            adbStatus = "正在连接……服务，请稍等……"
            AdbCaptureService.start(getApplication(), method, compat)
        }
    }

    fun stopAdb() {
        AdbCaptureService.stop(getApplication())
    }

    // ---------------- 公告 / 更新 / 跳转目标 ----------------

    fun loadAnnouncements() {
        viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    BackendApi.checkAnnouncements(prefs.randomId, AdbController.shizukuVersion())
                }
                announcements = list
                bannerText = list.firstOrNull { it.important }?.title ?: list.firstOrNull()?.title
            } catch (_: Exception) {
                announcements = emptyList()
                bannerText = null
            } finally {
                announcementsLoaded = true
            }
        }
    }

    fun checkUpdate() {
        if (loading) return
        loading = true
        loadingText = "正在检查更新……"
        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) { BackendApi.checkUpdate() }
                if (info.hasUpdate(AppInfo.VERSION_CODE)) {
                    dialog = VmDialog.Update(info)
                } else {
                    showToast("当前已是最新版本")
                }
            } catch (e: Exception) {
                showToast("检查更新失败，请检查网络连接")
            } finally {
                loading = false
                loadingText = ""
            }
        }
    }

    fun loadWxTargets(silent: Boolean = false) {
        viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) { BackendApi.fetchWxTargets() }
                if (list.isNotEmpty()) {
                    wxTargets = list
                    val arr = JSONArray()
                    list.forEach { t ->
                        arr.put(
                            JSONObject().put("id", t.id).put("name", t.name).put("type", t.type)
                                .put("appId", t.appId).put("path", t.path).put("url", t.url)
                        )
                    }
                    prefs.wxAppConfig = arr.toString()
                }
            } catch (_: Exception) {
                if (!silent) showToast("获取跳转目标失败")
            }
        }
    }

    private fun parseWxTargets(raw: String): List<WxTarget> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            WxTarget(
                id = o.optString("id"),
                name = o.optString("name"),
                type = o.optInt("type"),
                appId = o.optString("appId"),
                path = o.optString("path"),
                url = o.optString("url"),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    // ---------------- 清除数据 ----------------

    fun clearWebViewCookies() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
        showToast("已清除 WebView Cookies")
    }

    fun clearAppData() {
        prefs.clearAll()
        showToast("已清除本地数据，应用将重启")
        val ctx = getApplication<Application>()
        val intent = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
        if (intent != null) {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
            ctx.startActivity(intent)
        }
        Runtime.getRuntime().exit(0)
    }
}