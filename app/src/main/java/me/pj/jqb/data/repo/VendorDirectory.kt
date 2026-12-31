package me.pj.jqb.data.repo

import androidx.compose.runtime.Immutable

@Immutable
data class VendorIdentity(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val badgeLetter: String
) {
    fun displayName(isEn: Boolean): String = if (isEn) nameEn else nameZh
}

/**
 * Lightweight offline vendor/manufacturer resolver for the Hall of Fame "厂商积分榜".
 * Reflects current independent corporate entities (e.g., Ant Group separated from Alibaba Group,
 * Zhuanzhuan separated from 58.com).
 */
object VendorDirectory {

    private val ALIBABA = VendorIdentity("alibaba", "阿里巴巴", "Alibaba Group", "阿")
    private val ANT_GROUP = VendorIdentity("ant", "蚂蚁集团", "Ant Group", "蚂")
    private val TENCENT = VendorIdentity("tencent", "腾讯", "Tencent", "腾")
    private val BYTEDANCE = VendorIdentity("bytedance", "字节跳动", "ByteDance", "字")
    private val PINDUODUO = VendorIdentity("pinduoduo", "拼多多", "PDD Holdings", "拼")
    private val MEITUAN = VendorIdentity("meituan", "美团", "Meituan", "美")
    private val JD = VendorIdentity("jd", "京东", "JD.com", "京")
    private val BAIDU = VendorIdentity("baidu", "百度", "Baidu", "百")
    private val NETEASE = VendorIdentity("netease", "网易", "NetEase", "网")
    private val KUAISHOU = VendorIdentity("kuaishou", "快手", "Kuaishou", "快")
    private val WEIBO = VendorIdentity("weibo", "新浪微博", "Sina / Weibo", "微")
    private val XIAOHONGSHU = VendorIdentity("xhs", "小红书", "Xiaohongshu", "红")
    private val BILIBILI = VendorIdentity("bilibili", "哔哩哔哩", "Bilibili", "B")
    private val TRIP = VendorIdentity("trip", "携程集团", "Trip.com", "携")
    private val DIDI = VendorIdentity("didi", "滴滴出行", "DiDi", "滴")
    private val ZHIHU = VendorIdentity("zhihu", "知乎", "Zhihu", "知")
    private val MIHOYO = VendorIdentity("mihoyo", "米哈游", "miHoYo", "米")
    private val XIAOMI = VendorIdentity("xiaomi", "小米", "Xiaomi", "M")
    private val HUAWEI = VendorIdentity("huawei", "华为", "Huawei", "华")
    private val HONOR = VendorIdentity("honor", "荣耀", "Honor", "荣")
    private val OPPO = VendorIdentity("oppo", "OPPO / 欢太", "OPPO", "O")
    private val VIVO = VendorIdentity("vivo", "vivo", "vivo", "V")
    private val SAMSUNG = VendorIdentity("samsung", "三星", "Samsung", "S")
    private val GOOGLE = VendorIdentity("google", "Google", "Google", "G")
    private val META = VendorIdentity("meta", "Meta", "Meta", "M")
    private val MICROSOFT = VendorIdentity("microsoft", "微软", "Microsoft", "W")
    private val DOUBAN = VendorIdentity("douban", "豆瓣", "Douban", "豆")
    private val DEWU = VendorIdentity("dewu", "得物", "Poizon / Dewu", "得")
    private val VIPSHOP = VendorIdentity("vipshop", "唯品会", "Vipshop", "唯")
    private val WUBA = VendorIdentity("58", "58 同城", "58.com", "58")
    private val ZHUANZHUAN = VendorIdentity("zhuanzhuan", "转转", "Zhuanzhuan", "转")
    private val IQIYI = VendorIdentity("iqiyi", "爱奇艺", "iQIYI", "爱")
    private val COOLAPK = VendorIdentity("coolapk", "酷安", "Coolapk", "酷")
    private val HELLO = VendorIdentity("hello", "哈啰", "Hello Inc.", "哈")
    private val WPS = VendorIdentity("wps", "金山办公", "Kingsoft", "金")
    private val BANKS = VendorIdentity("banks", "金融 / 银行系", "Banking", "银")
    private val CARRIERS = VendorIdentity("carriers", "国内运营商", "CN Carriers", "运")
    private val OTHER = VendorIdentity("other", "其他独立厂商", "Other Vendors", "他")

    private val exactPackageMap: Map<String, VendorIdentity> = mapOf(
        // Ant Group (independent from Alibaba Group)
        "com.eg.android.AlipayGphone" to ANT_GROUP,
        // Alibaba Group
        "com.autonavi.minimap" to ALIBABA,
        "com.wudaokou.hippo" to ALIBABA,
        "cn.damai" to ALIBABA,
        "com.Cainiao.cainiao" to ALIBABA,
        "me.ele" to ALIBABA,
        "com.youku.phone" to ALIBABA,
        // ByteDance
        "com.dragon.read" to BYTEDANCE,
        "com.lemon.lv" to BYTEDANCE,
        // Others
        "com.smile.gifmaker" to KUAISHOU,
        "com.xingin.xhs" to XIAOHONGSHU,
        "tv.danmaku.bili" to BILIBILI,
        "com.bilibili.app.in" to BILIBILI,
        "com.Qunar" to TRIP,
        "com.shizhuang.duapp" to DEWU,
        "com.achievo.vipshop" to VIPSHOP,
        "com.wuba.zhuanzhuan" to ZHUANZHUAN,
        "com.jingyao.easybike" to HELLO,
        "com.coolapk.market" to COOLAPK,
        "com.douban.frodo" to DOUBAN
    )

    private val prefixRules: List<Pair<String, VendorIdentity>> = listOf(
        // Ant Group (check before generic Alibaba prefixes)
        "com.alipay." to ANT_GROUP,
        "com.antgroup." to ANT_GROUP,
        "com.mybank." to ANT_GROUP,
        // Alibaba Group
        "com.taobao." to ALIBABA,
        "com.alibaba." to ALIBABA,
        "com.tmall." to ALIBABA,
        "com.cainiao." to ALIBABA,
        "com.uc." to ALIBABA,
        "com.ucmobile" to ALIBABA,
        "com.quark." to ALIBABA,
        "com.youku." to ALIBABA,
        // Tencent
        "com.tencent." to TENCENT,
        "com.qq." to TENCENT,
        // ByteDance
        "com.ss.android." to BYTEDANCE,
        "com.bytedance." to BYTEDANCE,
        "com.zhiliaoapp." to BYTEDANCE,
        "com.larus." to BYTEDANCE,
        // Major CN & Global Tech
        "com.xunmeng." to PINDUODUO,
        "com.sankuai." to MEITUAN,
        "com.dianping." to MEITUAN,
        "com.meituan." to MEITUAN,
        "com.jingdong." to JD,
        "com.jd." to JD,
        "com.baidu." to BAIDU,
        "com.netease." to NETEASE,
        "com.kuaishou." to KUAISHOU,
        "com.sina." to WEIBO,
        "com.weibo." to WEIBO,
        "com.xingin." to XIAOHONGSHU,
        "com.bilibili." to BILIBILI,
        "ctrip.android." to TRIP,
        "com.sdu.didi." to DIDI,
        "com.didiglobal." to DIDI,
        "com.zhihu." to ZHIHU,
        "com.mihoyo." to MIHOYO,
        "com.hoyoverse." to MIHOYO,
        "com.xiaomi." to XIAOMI,
        "com.miui." to XIAOMI,
        "com.mi." to XIAOMI,
        "com.huawei." to HUAWEI,
        "com.hihonor." to HONOR,
        "com.honor." to HONOR,
        "com.heytap." to OPPO,
        "com.oplus." to OPPO,
        "com.oppo." to OPPO,
        "com.coloros." to OPPO,
        "com.vivo." to VIVO,
        "com.bbk." to VIVO,
        "com.samsung." to SAMSUNG,
        "com.google." to GOOGLE,
        "com.facebook." to META,
        "com.instagram." to META,
        "com.whatsapp" to META,
        "com.microsoft." to MICROSOFT,
        "com.wuba.zhuanzhuan" to ZHUANZHUAN,
        "com.wuba." to WUBA,
        "com.iqiyi." to IQIYI,
        "com.qiyi." to IQIYI,
        "cn.wps." to WPS,
        "com.unionpay" to BANKS,
        "com.icbc" to BANKS,
        "com.cmbchina." to BANKS,
        "com.chinamworld." to BANKS,
        "com.abchina." to BANKS,
        "cn.com.cmbc" to BANKS,
        "com.cmcc." to CARRIERS,
        "com.chinamobile." to CARRIERS,
        "com.sinovatech.unicom." to CARRIERS,
        "com.ct.client" to CARRIERS
    )

    fun resolve(packageName: String): VendorIdentity {
        exactPackageMap[packageName]?.let { return it }
        for ((prefix, vendor) in prefixRules) {
            if (packageName.startsWith(prefix, ignoreCase = true)) {
                return vendor
            }
        }
        return OTHER
    }
}
