package com.newmaa.othtech;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.dialogue.AyanamiDialogue;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.VoltageIndex;

public class Config {

    private static final String ENTANGLEMENT_CATEGORY = "entanglement";
    private static final long DEFAULT_ENTANGLEMENT_EUT = GTValues.V[VoltageIndex.UHV];

    public static String greeting = "Hello World";
    public static long orbitalEntanglementLaunchEUt = DEFAULT_ENTANGLEMENT_EUT;
    public static long exoticEntanglementResolverEUt = DEFAULT_ENTANGLEMENT_EUT;

    public static void synchronizeConfiguration(File suggestedFile) {
        File configFile = ModConfigDirectory.configFile(suggestedFile);
        Configuration configuration = new Configuration(configFile);
        is_TT_Boom = configuration.getBoolean("OTHTechnology : 控制TT模版机器爆炸", "憋憋", is_TT_Boom, "憋憋");
        NEIFrontend = configuration
            .getBoolean("OTHTechnology : 123机器配方池界面使用铱锇钐合金粉替换GT齿轮, true为是, false为替换成憋憋", "A", NEIFrontend, "A");
        is_MISA_IMBA_Recipes_Enabled = configuration.getBoolean(
            "OTHTechnology : 艾萨集成工厂超模配方是否开启(e.g. 无尽催化剂矿出无尽粉 黑钚矿出黑中子粉), true为是, false为否",
            "A",
            is_MISA_IMBA_Recipes_Enabled,
            "A");
        is_EggMachine_Recipes_For_NHU = configuration.getBoolean(
            "OTHTechnology : 丰矿的NHU配方兼容从123大龙研机(e.g. 一步到位顶级蛋机 龙蛋馄饨龙蛋远古龙蛋配方), true为是, false为否",
            "A",
            is_EggMachine_Recipes_For_NHU,
            "A");
        ENQING_MULTI = configuration
            .getFloat("OTHTechnology : 恩情工厂配方产物倍率(float) , 倍率四舍五入", "不憋憋", ENQING_MULTI, 1.0f, 114514f, "不憋憋");
        tier_Antimonia = configuration.getInt("OTHTechnology : 锑星登陆需求等级(Tier)", "不憋憋", tier_Antimonia, 1, 10, "笑笑");
        tier_Ross123b = configuration.getInt("OTHTechnology : 锑罗斯登陆需求等级(Tier)", "不憋憋", tier_Ross123b, 1, 10, "笑笑");
        enableAntimoniaFarLands = configuration.getBoolean(
            "OTHTechnology : 锑星边境之地(Far Lands)是否开启, 越过边界坐标后地形会被人为溢出破坏, true为是, false为否",
            "不憋憋",
            enableAntimoniaFarLands,
            "笑笑");
        farLandsBoundary = configuration.getInt(
            "OTHTechnology : 锑星边境之地边界坐标(默认12550820, 即噪声坐标顶到2^31的经典far lands)",
            "不憋憋",
            farLandsBoundary,
            1000,
            Integer.MAX_VALUE,
            "笑笑");
        is_Enqing_Song_Play = configuration
            .getBoolean("OTHTechnology : 开启将军工厂的开机音效, true为是, false为否", "A", is_Enqing_Song_Play, "A");
        enableQuestInjection = configuration.getBoolean(
            "OTHTechnology : 开启123Technology任务线注入(需要BetterQuesting), true为是, false为否",
            "A",
            enableQuestInjection,
            "A");
        enableFPChating = configuration
            .getBoolean("OTHTechnology : 开启123Technology自行复制体复读机功能, true为是, false为否", "A", enableFPChating, "A");
        fishtorioFullPoolItemBlacklist = configuration.getStringList(
            "OTHTechnology : 渔场全物品池物品黑名单(匹配 注册名/未本地化名 的子串, 不区分大小写)",
            "渔场",
            DEFAULT_FISHTORIO_FULL_POOL_ITEM_BLACKLIST,
            "默认屏蔽: AE2 创造ME存储元件/创造ME流体存储元件, 源质元件, ExU2 漆黑之门, 储物抽屉 创造模式取出升级.\n" + "改完需要重新进入世界或重启游戏(池子是启动后构建一次并缓存的).");
        is_Abstract_Sanctum_HAHAHAH = configuration
            .getBoolean("OTHTechnology : 开启奈隆圣地的诡异大笑, true为是, false为否", "A", is_Abstract_Sanctum_HAHAHAH, "A");
        enableTrueEndOfReincarnation = configuration.getBoolean(
            "enableTrueEndOfReincarnation",
            "voidnexus",
            false,
            "开启真 - 轮回之终末的终极工作台配方, 并允许虚境链接矩阵消耗它. 到期或移除任一参与主机将清空全服无线电网, 玩家背包及强加载区块内的 ME 驱动器, "
                + "并在所有参与主机原址引发混沌水晶爆炸. 关闭时暂停已有契约及离线补清, 重新开启后继续. 修改后重启服务端或游戏生效.");
        renderFullVoidNexusPreview = configuration.getBoolean(
            "renderFullVoidNexusPreview",
            "client",
            false,
            "是否在 NEI 中渲染虚境链接矩阵的完整结构。关闭时仅显示主机，仍列出当前档位的全部材料。修改后需重启客户端。");
        renderDeepSeikoRiceBowl = configuration
            .getBoolean("renderDeepSeikoRiceBowl", "client", true, "是否显示迪普西科装配机的米饭投影。仅影响客户端画面，修改后需重启客户端。");
        speakingStoneFfmpeg = configuration
            .getString(
                "ffmpegPath",
                "speaking_stone",
                "",
                "Client only. Optional absolute path to FFmpeg. Empty uses the built-in HLS AAC-LC decoder.")
            .trim();
        speakingStoneStream = configuration.getString(
            "streamUrl",
            "speaking_stone",
            DEFAULT_RADIO_STREAM,
            "Client only. Exact trusted stream URL additionally allowed in multiplayer. Empty disables radio playback.")
            .trim();
        speakingStoneAllowServerUrls = configuration.getBoolean(
            "allowServerUrls",
            "speaking_stone",
            false,
            "Client only. Allow multiplayer worlds to make this client load custom radio URLs. Enable only on trusted servers; URLs or redirects can contact services reachable from your network.");
        allowFreeMusicUploads = configuration.getBoolean(
            "allowFreeUploads",
            "music_broadcast",
            false,
            "Server: allow all nearby players to publish scores. False restricts publishing to operators and the single-player owner.");
        musicUploadLimit = configuration.getInt(
            "uploadsPerPlayer",
            "music_broadcast",
            16,
            0,
            256,
            "Server: maximum published songs per player. Zero disables all uploads, including operators.");
        allowMusicTransfer = configuration.getBoolean(
            "serveScores",
            "music_broadcast",
            true,
            "Server: allow nearby listeners to request temporary playback copies of active scores.");
        receiveMusicScores = configuration.getBoolean(
            "receiveScores",
            "music_broadcast",
            true,
            "Client: request missing scores for local synthesis. Never installs files in the private library.");
        broadcastVolume = configuration.getInt(
            "volume",
            "music_broadcast",
            100,
            0,
            100,
            "Client: public player volume in percent. Zero disables listening.");
        broadcastLabels = configuration
            .getBoolean("labels", "music_broadcast", true, "Client: show public player titles.");
        orbitalEntanglementLaunchEUt = readEntanglementEUt(
            configuration,
            "orbitalEntanglementLaunchEUt",
            "Orbital Entanglement Launch Module");
        exoticEntanglementResolverEUt = readEntanglementEUt(
            configuration,
            "exoticEntanglementResolverEUt",
            "Exotic Entanglement Resolver Station");
        AyanamiDialogue.configure(
            configuration,
            configFile.getParentFile()
                .toPath());
        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    private static long readEntanglementEUt(Configuration configuration, String key, String module) {
        // Forge 1.7.10 integer properties are int-backed; store a decimal string to preserve long values.
        String defaultValue = Long.toString(DEFAULT_ENTANGLEMENT_EUT);
        Property property = configuration.get(
            ENTANGLEMENT_CATEGORY,
            key,
            defaultValue,
            "Server-side base EU/t per parallel for " + module
                + ". Enter a positive decimal long; default is 1 A UHV. Restart the server or game after changing.");
        try {
            long value = Long.parseLong(
                property.getString()
                    .trim());
            if (value > 0L) return value;
        } catch (NumberFormatException ignored) {
            // Invalid and out-of-range values are restored to the default below.
        }
        property.set(defaultValue);
        return DEFAULT_ENTANGLEMENT_EUT;
    }

    /** 渔场全物品池的默认物品黑名单(注册名 / 未本地化名 的子串, 小写匹配) */
    private static final String[] DEFAULT_FISHTORIO_FULL_POOL_ITEM_BLACKLIST = new String[] {
        // AE2 创造ME存储元件 (Creative ME Storage Cell)
        "creativestoragecell",
        // AE2FC 创造ME流体存储元件 (Creative ME Fluid Storage Cell)
        "creative_fluid_storage",
        // 神秘能源 源质元件 (ME Essentia Storage Cell, 含创造版)
        "essentia.cell", "essentia_cell",
        // ExU2 漆黑之门 (Deep Dark Portal)
        "darkportal", "dark_portal",
        // 储物抽屉 创造模式取出升级 (Creative Vending Upgrade)
        "upgradecreative", "creativevending", "creative_vending" };

    public static String[] fishtorioFullPoolItemBlacklist = DEFAULT_FISHTORIO_FULL_POOL_ITEM_BLACKLIST;

    private static final String DEFAULT_RADIO_STREAM = "https://apicnrapp.cnr.cn/html/play.html?channelId=1";
    public static String speakingStoneFfmpeg = "";
    public static String speakingStoneStream = DEFAULT_RADIO_STREAM;
    public static boolean speakingStoneAllowServerUrls;
    public static boolean allowFreeMusicUploads, allowMusicTransfer, receiveMusicScores, broadcastLabels;
    public static int musicUploadLimit, broadcastVolume;
    public static boolean renderDeepSeikoRiceBowl = true;
    public static boolean renderFullVoidNexusPreview = false;
    public static boolean enableTrueEndOfReincarnation = false;
    public static boolean DEFAULT_BATCH_MODE = false;
    public static boolean NEIFrontend = true;
    public static boolean is_TT_Boom = true;
    public static float ENQING_MULTI = 1f;
    public static boolean is_MISA_IMBA_Recipes_Enabled = true;
    public static boolean is_EggMachine_Recipes_For_NHU = true;
    public static int tier_Antimonia = 4;
    public static int tier_Ross123b = 3;
    public static boolean enableAntimoniaFarLands = true;
    public static int farLandsBoundary = 12_550_820;
    public static boolean is_Enqing_Song_Play = true;
    public static boolean enableQuestInjection = true;
    public static boolean enableFPChating = true;
    public static boolean is_Abstract_Sanctum_HAHAHAH = true;
}
