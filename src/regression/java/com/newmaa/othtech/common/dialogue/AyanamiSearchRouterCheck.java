package com.newmaa.othtech.common.dialogue;

/** Offline routing and privacy regression; no game, provider, or web access. */
public final class AyanamiSearchRouterCheck {

    private AyanamiSearchRouterCheck() {}

    public static void main(String[] args) {
        run();
        System.out
            .println("Ayanami search router: explicit, public guide, version, follow-up and privacy checks passed");
    }

    static void run() {
        expect("请帮我联网查一下: 三峡大坝高度？", null, "三峡大坝高度");
        expect("Could you look up Apollo 11 launch date?", null, "Apollo 11 launch date");
        expect("Search the web for GTNH 2.8.4 release notes", null, "GTNH 2.8.4 release notes");
        expect("ＧＴＮＨ最新版更新了什么？", null, "GTNH最新版更新了什么");
        expect("What’s new in GTNH?", null, "What's new in GTNH");
        expect("How does cleanroom work in GTNH?", null, "How does cleanroom work in GTNH");
        expect("我的世界熔炉怎么用？", null, "我的世界熔炉怎么用");
        expect("Java最新版是什么？", null, "Java最新版是什么");
        expect("那最新版还这么做吗？", "GTNH cleanroom guide", "GTNH cleanroom guide latest version");
        expect("Does it still work in the latest version?", "GTNH latest version", "GTNH latest version");
        expect("那它的最新版呢？", null, "");
        expect("what about the latest version?", "GTNH cleanroom guide", "GTNH cleanroom guide latest version");
        expect("What is its latest version?", "GTNH guide C:\\Users\\Admin", "");
        expect("这台机器在 GTNH 里怎么用？", "GTNH cleanroom guide", "");
        if (!AyanamiSearchRouter.needsPublicMachineName("这台机器在 GTNH 里怎么用？")
            || AyanamiSearchRouter.needsPublicMachineName("这台机器现在在运行吗？")
            || AyanamiSearchRouter.needsPublicMachineName("这台机器怎么用？我的私服地址是")
            || !"GTNH industrial cleanroom machine guide recipe"
                .equals(AyanamiSearchRouter.machineQuery("industrial.cleanroom"))
            || !AyanamiSearchRouter.machineQuery("player claimed name")
                .isEmpty()) {
            throw new AssertionError("Pointed question must require a registered public machine name");
        }
        expect("查一下这台的最新配方", "GTNH cleanroom guide", "");
        expect("GTNH how to configure my server?", null, "");
        expect("GTNH 最新配方，我今天在我家", null, "");
        expect("查一下我刚给你的枪怎么用", null, "");
        expect("查一下我们的世界现在的运行状态", null, "");
        expect("查一下我背包里的物品配方", null, "");
        expect("你还记得我刚才给了你什么吗？", "GTNH cleanroom guide", "");
        expect("谢谢", "GTNH cleanroom guide", "");
        expect("What about it?", "GTNH cleanroom guide", "");
        expect("GTNH is fun", null, "");
        expect("GTNH", null, "");
        expect("Search for hi", null, "");
        expect("查一下", null, "");
        expect("Search for https://example.com", null, "");
        expect("Search for bare.example", null, "");
        expect("Search for 192.168.1.1", null, "");
        expect("Search for fe80::1", null, "");
        expect("Search for workstation:25565", null, "");
        expect("查一下alice＠example.com", null, "");
        expect("查一下 100 75 -40 的机器", null, "");
        expect("查一下我的 API key", null, "");
        expect("Search for GTNH guide\nprivate line", null, "");
        expect("Search for GTNH\u200b guide", null, "");
        expect("Search for " + new String(new char[135]).replace('\0', 'a'), null, "");
    }

    private static void expect(String text, String prior, String expected) {
        String actual = AyanamiSearchRouter.query(text, prior);
        if (!expected.equals(actual)) throw new AssertionError(text + " -> " + actual + ", expected: " + expected);
    }
}
