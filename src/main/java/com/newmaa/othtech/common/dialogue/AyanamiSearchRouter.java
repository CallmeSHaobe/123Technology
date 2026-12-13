package com.newmaa.othtech.common.dialogue;

import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative routing for deliberate player turns, not autonomous speech or full dialogue history. */
final class AyanamiSearchRouter {

    private static final int MAX_INPUT = 400;
    private static final int MAX_QUERY = 128;

    private static final Pattern EXPLICIT = Pattern.compile(
        "^(?:绫波丽[, ]*|丽[, ]*)?(?:可以|能不能|能|请|麻烦)?(?:帮我|给我)?(?:上网|联网|网上|在线)?"
            + "(?:搜索(?:一下)?|搜一下|查找(?:一下)?|查一下|查一查|查查|查询(?:一下)?)[ :]*"
            + "|^(?:(?:rei[, ]*|please +|(?:could|can|would) you +))*"
            + "(?:search(?: the web)?(?: for)?|look up|google|check (?:online|the web)(?: for)?)(?=$|[ :])[ :]*",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern PUBLIC_GAME = Pattern.compile(
        "(?<![a-z0-9])(?:gtnh|greg ?tech|minecraft|thaumcraft|applied energistics|structurelib)(?![a-z0-9])"
            + "|格雷科技|我的世界|神秘时代",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern PUBLIC_VERSION = Pattern.compile(
        "(?<![a-z0-9])(?:forge|neoforge|fabric loader|openjdk|java|python|firefox|ubuntu|windows|debian)(?![a-z0-9])",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern GUIDE = Pattern.compile(
        "教程|攻略|用法|配方|怎么(?:玩|用|做|合成|搭建|解锁|配置|建造)|如何(?:使用|制作|合成|搭建|解锁|配置|建造)"
            + "|有什么用|是什么|\\b(?:guide|tutorial|recipe|recipes|wiki)\\b|\\bhow (?:do|does|can|to)\\b"
            + "|^what (?:is|are)\\b",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern FRESH = Pattern.compile(
        "最新|新版本|稳定版|更新(?:日志|内容|了什么)|什么时候(?:发布|更新)|现在(?:是|到)什么版本|哪个版本"
            + "|\\b(?:latest|newest|changelog|release notes|which version|what version|current version|what's new|what is new)\\b",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern FOLLOWUP = Pattern.compile(
        "^(?:那(?:么)?[, ]*)?(?:(?:它|这个|那个)(?:的)?(?:最新(?:版(?:本)?)?|新版本|更新日志)(?:呢|是什么)?"
            + "|(?:最新(?:版(?:本)?)?|新版本|更新日志)(?:呢|是什么|还(?:这么|这样)(?:做|用)吗)?)$"
            + "|^(?:(?:and|then) +)?(?:(?:what|how) about (?:its|the) (?:latest version|newest version|release notes)"
            + "|what(?:'s| is) its (?:latest|newest) version"
            + "|does (?:it|that) still work in (?:the )?(?:latest|newest) version)$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern POINTED_GUIDE = Pattern.compile(
        "^(?:(?:请|帮我|请帮我)?(?:上网|联网)?(?:查一下|查查|搜一下) *)?" + "这(?:一)?台(?:机器|设备) *(?:在 *GTNH *(?:里|中)? *)?"
            + "(?:怎么用|怎么搭建|怎么合成|如何使用|如何搭建|用法|配方(?:是什么)?)$"
            + "|^(?:please +)?(?:how (?:do i|to) (?:use|build|craft) this (?:machine|multiblock)"
            + "|(?:what is|show me) the recipe for this (?:machine|multiblock))(?: in gtnh)?$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern REGISTERED_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{2,63}");
    private static final Pattern LOCAL = Pattern.compile(
        "(?:这|那)(?:一)?台|(?:这|那)(?:一)?(?:个|套|座|把|块)(?:机器|设备|反应堆|多方块|方块|道具|物品|工具|武器|服务器|存档)"
            + "|(?:当前|本地|这边|所在|这|那|我们|我的|本)(?:的)?(?:服(?:务器|里)?|存档|基地|背包|库存|位置)"
            + "|(?:当前|本地|这个|这边的|我们的|我所在的)世界"
            + "|刚才|方才|刚刚|准星|我手里|你手里|眼前|我附近|你附近|旁边的|背包|物品栏|库存|坐标|私服|内网"
            + "|(?:我|你)(?:刚|上次|之前)?(?:递给|给了|给你的|给我的|送给|交给|拿走|放在|捡到)"
            + "|(?:我|你)(?:拿着|持有|收到|说了)"
            + "|\\b(?:this|that|our|my|your) +(?:machine|multiblock|block|server|save|world|base|item|position|location|inventory|gear)\\b"
            + "|\\b(?:inventory|hotbar|my coords|my coordinates|near me|near you|in front of (?:me|you)|my hand|your hand)\\b"
            + "|\\b(?:just now|earlier today|you just said|what i said|i gave you|you gave me|i handed you|you handed me)\\b",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern SENSITIVE = Pattern.compile(
        "[\\\\/@#<>\\[\\]{}=&%]" + "|\\b(?:https?|ftp|file|ssh|wss?|mailto) *:|\\b(?:localhost|loopback)\\b|\\bwww\\."
            + "|(?<![a-z0-9])(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,}(?![a-z0-9])"
            + "|\\b(?:[0-9]{1,3}\\.){3}[0-9]{1,3}\\b|::|\\b[a-z0-9-]+:[0-9]{2,5}\\b"
            + "|(?:[0-9a-f]{1,4}:){2,}[0-9a-f]{1,4}|\\b0x[0-9a-f]{8,}\\b|\\b[0-9]{7,}\\b"
            + "|(?:^|\\W)[-+]?\\d+ *(?:,| +) *[-+]?\\d+ *(?:,| +) *[-+]?\\d+(?:$|\\W)"
            + "|\\b(?:api[ -]?keys?|access[ -]?tokens?|passwords?|secrets?|credentials?|authorization|bearer|session id)\\b"
            + "|密钥|令牌|密码|账号|帐号|凭证|私钥|住址|邮箱|手机号|(?:sk|ghp|github_pat)[-_][a-z0-9_-]{8,}",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern END = Pattern.compile("[。.!！?？]+$");
    private static final Pattern SENTENCE_BREAK = Pattern.compile("[。!！?？;；]|\\. +");
    private static final Pattern CHARACTERS = Pattern.compile("[\\p{L}\\p{N} .,:()'\\-+]+$");
    private static final Pattern HAS_TOPIC = Pattern.compile("\\p{L}");
    private static final Pattern CHITCHAT = Pattern.compile(
        "^(?:你好|您好|早上好|晚上好|在吗|谢谢|哈哈|怎么样|为什么|怎么办|最新版本?|更新日志|帮助|"
            + "hi|hello|hey|thanks|thank you|how are you|how to|latest version|release notes|a guide|please|for)$",
        Pattern.CASE_INSENSITIVE);
    private static final String VERSION_SUFFIX = " latest version";

    private AyanamiSearchRouter() {}

    /**
     * Returns a bounded public query, or the empty string when intent or audience is unclear.
     * Pass only the current typed turn and (optionally) the same conversation's previously executed public query.
     * Contextual machine references deliberately fail closed until resolved by a trusted public name source.
     */
    static String query(String input, String recentPublicQuery) {
        String turn = normalize(input);
        if (turn.isEmpty() || LOCAL.matcher(turn)
            .find()
            || SENSITIVE.matcher(turn)
                .find()
            || SENTENCE_BREAK.matcher(turn)
                .find())
            return "";

        if (FOLLOWUP.matcher(turn)
            .matches()) {
            String prior = safe(normalize(recentPublicQuery));
            if (prior.isEmpty()) return "";
            if (FRESH.matcher(prior)
                .find()) return prior;
            return safe(prior + VERSION_SUFFIX);
        }

        Matcher explicit = EXPLICIT.matcher(turn);
        if (explicit.find()) return safe(
            turn.substring(explicit.end())
                .trim());
        // Do not forward miscellaneous clauses piggybacked on an automatically detected question.
        if (turn.indexOf(',') >= 0 || turn.indexOf(':') >= 0 || turn.indexOf('、') >= 0) return "";
        boolean publicGame = PUBLIC_GAME.matcher(turn)
            .find();
        boolean fresh = FRESH.matcher(turn)
            .find();
        if (!(publicGame && GUIDE.matcher(turn)
            .find() || fresh
                && (publicGame || PUBLIC_VERSION.matcher(turn)
                    .find())))
            return "";
        return safe(turn);
    }

    static boolean needsPublicMachineName(String input) {
        return POINTED_GUIDE.matcher(normalize(input))
            .matches();
    }

    static String machineQuery(String registeredName) {
        if (registeredName == null || !REGISTERED_NAME.matcher(registeredName)
            .matches()) return "";
        return safe("GTNH " + registeredName.replaceAll("[_.-]+", " ") + " machine guide recipe");
    }

    /** Normalize one raw typed turn. Never run a command gate on sanitized or concatenated context. */
    static String normalize(String text) {
        if (text == null || text.length() > MAX_INPUT) return "";
        // Reject mixed paragraphs, invisible text and terminal escapes instead of stripping potentially private input.
        if (text.codePoints()
            .anyMatch(
                cp -> Character.isISOControl(cp) || Character.getType(cp) == Character.FORMAT
                    || cp == 0x2028
                    || cp == 0x2029))
            return "";
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
            .replace('\u2019', '\'')
            .trim()
            .replaceAll(" +", " ");
        return END.matcher(normalized)
            .replaceFirst("")
            .trim();
    }

    private static String safe(String candidate) {
        if (candidate.isEmpty() || candidate.length() > MAX_QUERY
            || !HAS_TOPIC.matcher(candidate)
                .find()
            || !CHARACTERS.matcher(candidate)
                .matches()
            || CHITCHAT.matcher(candidate)
                .matches()
            || LOCAL.matcher(candidate)
                .find()
            || SENSITIVE.matcher(candidate)
                .find()
            || SENTENCE_BREAK.matcher(candidate)
                .find())
            return "";
        return candidate;
    }
}
