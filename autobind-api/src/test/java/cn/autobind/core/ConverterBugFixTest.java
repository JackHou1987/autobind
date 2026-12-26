package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/**
 * 转换器缺陷修复回归测试：
 * Locale 空源类型错误、primitive 数组转 String 强转崩溃、UUID 空源随机副作用、byte[]/char[] 按字符集解码
 *
 * @author houqq
 * @version 1.0.0
 */
public class ConverterBugFixTest {

    // ==================== Locale 空源 ====================

    @Test
    public void testNullSourceToLocale() {
        // 此前误返回 StandardCharsets.UTF_8（Charset 对象），写入 Locale 字段必抛 ClassCastException
        Locale locale = AutoBind.convert(null, Locale.class);
        Assert.assertEquals(Locale.getDefault(), locale);
    }

    @Test
    public void testStringToLocaleUnchanged() {
        // 非 null 源路径行为不变：zh_CN 正常解析
        Locale locale = AutoBind.convert("zh_CN", Locale.class);
        Assert.assertEquals("zh", locale.getLanguage());
        Assert.assertEquals("CN", locale.getCountry());
    }

    // ==================== primitive 数组转 String ====================

    @Test
    public void testPrimitiveArrayToString() {
        // 此前 primitive 数组强转 Object[] 直接 ClassCastException
        Assert.assertEquals("[1, 2, 3]", AutoBind.convertToString(new int[] {1, 2, 3}));
        Assert.assertEquals("[1, 2]", AutoBind.convertToString(new long[] {1L, 2L}));
        Assert.assertEquals("[true, false]", AutoBind.convertToString(new boolean[] {true, false}));
        Assert.assertEquals("[1.5, 2.5]", AutoBind.convertToString(new double[] {1.5d, 2.5d}));
        Assert.assertEquals("[1.5, 2.5]", AutoBind.convertToString(new float[] {1.5f, 2.5f}));
        Assert.assertEquals("[3, 4]", AutoBind.convertToString(new short[] {3, 4}));
        // byte[]/char[] 走内容解码语义（byte[] 是编码文本、char[] 是字符序列），
        // 由 testByteArrayToString / testCharArrayToString 单独覆盖，不走 Arrays.toString
    }

    @Test
    public void testObjectArrayToStringUnchanged() {
        // 包装类型数组仍走 Object[] 通用路径，行为不变
        Assert.assertEquals("[1, 2]", AutoBind.convertToString(new Integer[] {1, 2}));
        Assert.assertEquals("[[1], [2]]", AutoBind.convertToString(new Integer[][] {{1}, {2}}));
    }

    // ==================== byte[]/char[] 解码 ====================

    @Test
    public void testByteArrayToString() {
        // byte[] 按默认 UTF-8 解码为内容字符串（此前输出 "[B@hash"）
        Assert.assertEquals("hello", AutoBind.convertToString("hello".getBytes(StandardCharsets.UTF_8)));
        Assert.assertEquals("中文内容", AutoBind.convertToString("中文内容".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void testByteArrayToStringWithCharset() {
        // 指定字符集生效：GBK 字节按 UTF-8 解码应为乱码，按 GBK 解码为原文
        try {
            String gbkText = "中文";
            byte[] gbkBytes = gbkText.getBytes("GBK");
            Assert.assertNotEquals(gbkText, AutoBind.convertToString(gbkBytes));
            String restored = AutoBind.convert(gbkBytes, String.class,
                    ResolveConfigs.defaultConfig().withCharset("GBK"));
            Assert.assertEquals(gbkText, restored);
        } catch (java.io.UnsupportedEncodingException e) {
            Assert.fail("GBK charset should be supported");
        }
    }

    @Test
    public void testCharArrayToString() {
        Assert.assertEquals("abc", AutoBind.convertToString(new char[] {'a', 'b', 'c'}));
    }

    // ==================== UUID 空源 ====================

    @Test
    public void testNullSourceToUuid() {
        // 此前返回 randomUUID：非确定性副作用，同源两次转换结果不同
        Assert.assertNull(AutoBind.convert(null, UUID.class));
    }

    @Test
    public void testStringToUuidUnchanged() {
        // 非 null 源路径行为不变
        String uuidStr = "550e8400-e29b-41d4-a716-446655440000";
        Assert.assertEquals(UUID.fromString(uuidStr), AutoBind.convert(uuidStr, UUID.class));
    }
}
