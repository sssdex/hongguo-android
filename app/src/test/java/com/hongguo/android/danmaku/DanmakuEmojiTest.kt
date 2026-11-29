// SPDX-License-Identifier: GPL-3.0-only
package com.hongguo.android.danmaku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DanmakuEmojiTest {
    @Test fun `single code is replaced by its emoji`() {
        assertEquals("😄", DanmakuEmoji.display("[大笑]"))
    }

    @Test fun `consecutive repeated codes are each replaced`() {
        assertEquals("😍😍😍", DanmakuEmoji.display("[爱慕][爱慕][爱慕]"))
    }

    @Test fun `codes found in live traffic are replaced`() {
        assertEquals("😘", DanmakuEmoji.display("[飞吻]"))
        assertEquals("🥺", DanmakuEmoji.display("[没看够]"))
        assertEquals("还没看够🥺", DanmakuEmoji.display("还没看够[没看够]"))
        assertEquals("😋", DanmakuEmoji.display("[舔屏]"))
        assertEquals("😅", DanmakuEmoji.display("[尬笑]"))
        assertEquals("💕", DanmakuEmoji.display("[送心]"))
        assertEquals("❓", DanmakuEmoji.display("[什么]"))
        assertEquals("😒", DanmakuEmoji.display("[撇嘴]"))
        assertEquals("🧐", DanmakuEmoji.display("[你细品]"))
        assertEquals("🥲", DanmakuEmoji.display("[快哭了]"))
        assertEquals("😢", DanmakuEmoji.display("[伤心]"))
        assertEquals("🔍", DanmakuEmoji.display("[探究]"))
        assertEquals("🗿", DanmakuEmoji.display("[石化]"))
        assertEquals("😨", DanmakuEmoji.display("[恐惧]"))
    }

    @Test fun `codes left over from the 2026-11-22 device log are replaced`() {
        assertEquals("🥲", DanmakuEmoji.display("[泪目]"))
        assertEquals("🥰", DanmakuEmoji.display("[暖心]"))
        assertEquals("💪", DanmakuEmoji.display("[奋斗]"))
        assertEquals("🧎", DanmakuEmoji.display("[跪了]"))
        assertEquals("🤩", DanmakuEmoji.display("[惊喜]"))
        assertEquals("🥹", DanmakuEmoji.display("[感动]"))
        assertEquals("😘", DanmakuEmoji.display("[KISS]"))
        assertEquals("好🥹", DanmakuEmoji.display("好[感动]"))
    }

    @Test fun `codes imported from the desktop port table are replaced`() {
        val codes = mapOf(
            "再见" to "👋", "拜拜" to "👋", "握手" to "🤝", "拥抱" to "🤗", "亲亲" to "😘",
            "色" to "😍", "可怜" to "🥺", "难过" to "😞", "开心" to "😄", "坏笑" to "😏",
            "调皮" to "😜", "吐舌" to "😛", "皱眉" to "😣", "翻白眼" to "🙄", "鄙视" to "😒",
            "机智" to "🤓", "灵机一动" to "💡", "捂嘴笑" to "🤭", "汗" to "😓", "睡" to "😴",
            "花" to "🌸", "强" to "💪", "吐血" to "🤮", "破涕为笑" to "😂",
        )
        for ((code, emoji) in codes) assertEquals("[$code]", emoji, DanmakuEmoji.display("[$code]"))
    }

    @Test fun `unknown code is kept verbatim`() {
        assertEquals("[不存在的表情]", DanmakuEmoji.display("[不存在的表情]"))
        assertEquals("前缀[不存在的表情]后缀", DanmakuEmoji.display("前缀[不存在的表情]后缀"))
    }

    @Test fun `plain text without brackets is returned unchanged`() {
        val text = "百万富翁了真的好看"
        assertEquals(text, DanmakuEmoji.display(text))
    }

    @Test fun `surrounding text survives replacement`() {
        assertEquals("百万富翁了😍真的😄", DanmakuEmoji.display("百万富翁了[爱慕]真的[大笑]"))
        assertEquals("门给关上呀🤦🤦🤦", DanmakuEmoji.display("门给关上呀[捂脸][捂脸][捂脸]"))
    }

    @Test fun `code lookup is case insensitive`() {
        assertEquals("🐶", DanmakuEmoji.display("[Doge]"))
        assertEquals("🐶", DanmakuEmoji.display("[doge]"))
        assertEquals("👌", DanmakuEmoji.display("[OK]"))
        assertEquals("😲", DanmakuEmoji.display("[What]"))
    }

    @Test fun `unclosed bracket is kept verbatim`() {
        assertEquals("[大笑", DanmakuEmoji.display("[大笑"))
    }

    @Test fun `image sticker placeholder is dropped`() {
        assertEquals("还是躲在水里最自在", DanmakuEmoji.display("还是躲在水里\uFFFC最自在"))
        assertEquals("", DanmakuEmoji.display("\uFFFC"))
    }

    @Test fun `sticker placeholder inside bracketed text still drops`() {
        assertEquals("好看😄", DanmakuEmoji.display("好看\uFFFC[大笑]"))
    }

    @Test fun `plain text has no emoji ranges`() {
        assertEquals(emptyList<IntRange>(), DanmakuEmoji.emojiRanges("百万富翁了真的好看"))
        assertEquals(emptyList<IntRange>(), DanmakuEmoji.emojiRanges(""))
    }

    @Test fun `emoji range covers the whole surrogate pair`() {
        assertEquals(listOf(2 until 4), DanmakuEmoji.emojiRanges("哈哈😄好看"))
        assertEquals(listOf(0 until 2, 3 until 5), DanmakuEmoji.emojiRanges("😄啊😍"))
    }

    @Test fun `zwj and variation selector clusters stay one range`() {
        // 家庭 emoji（ZWJ 连接三段）与带变体选择符的红心，都要当成一个整体跳过描边。
        val family = "👨‍👩‍👧"
        assertEquals(listOf(0 until family.length), DanmakuEmoji.emojiRanges(family))
        assertEquals(listOf(1 until 3), DanmakuEmoji.emojiRanges("好❤️"))
    }

    @Test fun `ascii digits and punctuation are not emoji`() {
        assertEquals(emptyList<IntRange>(), DanmakuEmoji.emojiRanges("666!!"))
    }
}

class DanmakuPrefsTest {
    @Test fun `settings normalize every out-of-range value`() {
        val fixed = DanmakuSettings(enabled = false, coverage = 9, opacity = 66, font = 9, speed = -1).normalized()
        assertEquals(false, fixed.enabled)
        assertEquals(DanmakuPrefs.COVERAGE_LABELS.lastIndex, fixed.coverage)
        assertEquals(75, fixed.opacity)
        assertEquals(DanmakuPrefs.FONT_LABELS.lastIndex, fixed.font)
        assertEquals(0, fixed.speed)
    }

    @Test fun `labels and scales follow the selected step`() {
        assertEquals("特大", DanmakuPrefs.fontLabel(4))
        assertEquals(1.55f, DanmakuPrefs.fontScale(4))
        assertEquals("很慢", DanmakuPrefs.speedLabel(0))
        assertEquals(1.9f, DanmakuPrefs.speedScale(0))
        assertEquals("很快", DanmakuPrefs.speedLabel(4))
        assertEquals(0.42f, DanmakuPrefs.speedScale(4))
    }

    @Test fun `opacity index lines up with the stored percentage`() {
        assertEquals(0, DanmakuPrefs.opacityIndex(25))
        assertEquals(3, DanmakuPrefs.opacityIndex(100))
        assertEquals(2, DanmakuPrefs.opacityIndex(80))
    }

    @Test fun `text effects clamp to the three choices`() {
        assertEquals("白字", DanmakuPrefs.effectLabel(0))
        assertEquals("黑边", DanmakuPrefs.effectLabel(1))
        assertEquals("阴影", DanmakuPrefs.effectLabel(9))
        assertEquals(DanmakuPrefs.EFFECT_LABELS.lastIndex, DanmakuSettings(effect = 12).normalized().effect)
        assertEquals(DanmakuPrefs.EFFECT_DEFAULT, DanmakuSettings().effect)
    }

    @Test fun `typeface steps map to bundled fonts`() {
        // 每一档都指向一个随包字体文件：早先直接用系统字体族名，
        // 中文在 Android 上会被回退成同一个黑体，等于换了个寂寞。
        assertEquals("黑体", DanmakuPrefs.typefaceLabel(0))
        assertEquals(DanmakuPrefs.TYPEFACE_DEFAULT, 0)
        assertEquals("fonts/SourceHanSansSC-Regular.otf", DanmakuPrefs.typefaceAsset(0))
        assertEquals("宋体", DanmakuPrefs.typefaceLabel(1))
        assertEquals("fonts/SourceHanSerifSC-Regular.otf", DanmakuPrefs.typefaceAsset(1))
        assertEquals("楷体", DanmakuPrefs.typefaceLabel(2))
        assertEquals("fonts/LXGWWenKai-Regular.ttf", DanmakuPrefs.typefaceAsset(2))
        assertEquals("鸿蒙", DanmakuPrefs.typefaceLabel(3))
        assertEquals("fonts/HarmonyOS_Sans_SC_Regular.ttf", DanmakuPrefs.typefaceAsset(3))
        // 越界与负数都夹回两端，旧版本写入的任意整数不会让面板空选。
        assertEquals(DanmakuPrefs.TYPEFACE_LABELS.lastIndex, DanmakuPrefs.typeface(9))
        assertEquals(0, DanmakuPrefs.typeface(-3))
        assertEquals(DanmakuPrefs.TYPEFACE_LABELS.lastIndex, DanmakuSettings(typeface = 12).normalized().typeface)
        assertEquals(DanmakuPrefs.TYPEFACE_DEFAULT, DanmakuSettings().typeface)
    }

    @Test fun `dm24 typeface index maps onto the dm25 choices`() {
        assertEquals(0, DanmakuPrefs.typefaceFromLegacy(0)) // B站（思源黑体）→ 黑体
        assertEquals(3, DanmakuPrefs.typefaceFromLegacy(1)) // 鸿蒙 → 鸿蒙
        assertEquals(0, DanmakuPrefs.typefaceFromLegacy(2)) // 系统 → 黑体
        assertEquals(1, DanmakuPrefs.typefaceFromLegacy(3)) // 宋体 → 宋体
        assertEquals(0, DanmakuPrefs.typefaceFromLegacy(4)) // 等宽 → 黑体
        assertEquals(0, DanmakuPrefs.typefaceFromLegacy(99))
    }

    @Test fun `coverage steps map onto screen fractions`() {
        assertEquals("1/6", DanmakuPrefs.coverageLabel(0))
        assertEquals(0.133f, DanmakuPrefs.coverageFraction(0))
        assertEquals("1/4", DanmakuPrefs.coverageLabel(1))
        assertEquals(0.2f, DanmakuPrefs.coverageFraction(1))
        assertEquals(0.2f, DanmakuPrefs.coverageFraction(DanmakuPrefs.COVERAGE_DEFAULT))
        assertEquals(0.25f, DanmakuPrefs.coverageFraction(2))
        assertEquals(0.4f, DanmakuPrefs.coverageFraction(3))
        assertEquals(1f, DanmakuPrefs.coverageFraction(4))
        // 旧存档是四档，读进来要把整组往后挪一格，1/4（旧 0）不能变成 1/5。
        assertEquals(1, DanmakuPrefs.coverageFromLegacy(0))
        assertEquals(2, DanmakuPrefs.coverageFromLegacy(1))
        assertEquals(DanmakuPrefs.COVERAGE_LABELS.lastIndex, DanmakuPrefs.coverageFromLegacy(3))
        // 新存档用千分数，任何一个值都能吸附回最近的一档。
        assertEquals(0, DanmakuPrefs.coverageFromPermille(133))
        assertEquals(1, DanmakuPrefs.coverageFromPermille(200))
        assertEquals(2, DanmakuPrefs.coverageFromPermille(250))
        assertEquals(DanmakuPrefs.COVERAGE_LABELS.lastIndex, DanmakuPrefs.coverageFromPermille(1000))
    }
}
