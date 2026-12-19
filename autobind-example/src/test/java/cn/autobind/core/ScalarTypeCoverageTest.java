package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 标量与常用类型转换全量覆盖：
 * 数值、字符串族、布尔、枚举、原子类型、UUID/URI/字符集等常规类型、数组与 null 语义
 *
 * @author houqq
 * @version 1.0.0
 */
public class ScalarTypeCoverageTest {

    public enum Status {
        ACTIVE, INACTIVE
    }

    // ==================== 数值 ====================

    @Test
    public void testStringToNumber() {
        Assert.assertEquals(Integer.valueOf(123), AutoBind.convertToInteger("123"));
        Assert.assertEquals(Long.valueOf(456L), AutoBind.convertToLong("456"));
        Assert.assertEquals(Double.valueOf(17.39), AutoBind.convertToDouble("17.39"));
        Assert.assertEquals(Float.valueOf(17.39f), AutoBind.convertToFloat("17.39"));
        Assert.assertEquals(Short.valueOf((short) 12), AutoBind.convertToShort("12"));
        Assert.assertEquals(Byte.valueOf((byte) 8), AutoBind.convertToByte("8"));
        Assert.assertEquals(new BigDecimal("27.638"), AutoBind.convertToBigDecimal("27.638"));
        Assert.assertEquals(new BigInteger("12345678901234567890"), AutoBind.convert("12345678901234567890", BigInteger.class));
    }

    @Test
    public void testNumberToString() {
        Assert.assertEquals("123", AutoBind.convertToString(123));
        Assert.assertEquals("17.39", AutoBind.convertToString(17.39));
        Assert.assertEquals("27.638", AutoBind.convertToString(new BigDecimal("27.638")));
        Assert.assertEquals("123", AutoBind.convert(123, String.class));
    }

    @Test
    public void testNumberCrossConversion() {
        Assert.assertEquals(Long.valueOf(42L), AutoBind.convert(42, Long.class));
        Assert.assertEquals(Integer.valueOf(42), AutoBind.convert(42L, Integer.class));
        Assert.assertEquals(BigInteger.valueOf(42), AutoBind.convert(42, BigInteger.class));
        Assert.assertEquals(BigDecimal.valueOf(27.638), AutoBind.convert(27.638, BigDecimal.class));
        // 全局 scale 作用于 String→BigDecimal，roundingMode 未设置时回落 HALF_UP
        Assert.assertEquals(new BigDecimal("27.64"),
                AutoBind.convert("27.638", BigDecimal.class, ResolveConfigs.defaultConfig().withScale(2)));
        // Number→BigDecimal 走 BigDecimal.valueOf(doubleValue()) 语义
        Assert.assertEquals(BigDecimal.valueOf(0.1), AutoBind.convert(0.1d, BigDecimal.class));
    }

    @Test
    public void testEmptyAndNullNumber() {
        Assert.assertNull(AutoBind.convertToInteger(""));
        Assert.assertNull(AutoBind.convertToInteger(null));
        Assert.assertNull(AutoBind.convertToLong(null));
    }

    // ==================== 字符串族 ====================

    @Test
    public void testStringToCharFamily() {
        char[] chars = AutoBind.convert("abc", char[].class);
        Assert.assertArrayEquals(new char[] {'a', 'b', 'c'}, chars);
        Assert.assertEquals("abc", AutoBind.convert("abc", StringBuilder.class).toString());
        Assert.assertEquals("abc", AutoBind.convert("abc", StringBuffer.class).toString());
        Assert.assertEquals(Character.valueOf('A'), AutoBind.convert("A", Character.class));
        Assert.assertEquals(Character.valueOf('B'), AutoBind.convertToCharacter("B"));
    }

    @Test
    public void testComplexTypesToString() {
        Assert.assertEquals("a,b", AutoBind.convertToString(Arrays.asList("a", "b")));
        Assert.assertEquals("[1, 2]", AutoBind.convertToString(new Integer[] {1, 2}));
        Assert.assertEquals("ACTIVE", AutoBind.convertToString(Status.ACTIVE));
        Date date = AutoBind.convert(DATETIME, Date.class);
        Assert.assertEquals(DATETIME, AutoBind.convertToString(date));
        Assert.assertEquals(LocalDate.of(2026, 5, 15).toString(), AutoBind.convertToString(LocalDate.of(2026, 5, 15)));
    }

    private static final String DATETIME = "2026-05-15 12:34:56";

    // ==================== 布尔 ====================

    @Test
    public void testBooleanConversion() {
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert("1", Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert("0", Boolean.class));
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert("true", Boolean.class));
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert("TRUE", Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert("xyz", Boolean.class));
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert(1, Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert(0, Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert(2, Boolean.class));
    }

    // ==================== 枚举 ====================

    @Test
    public void testEnumConversion() {
        Assert.assertSame(Status.ACTIVE, AutoBind.convertToEnum("ACTIVE", Status.class));
        Assert.assertSame(Status.INACTIVE, AutoBind.convert(Status.INACTIVE.name(), Status.class));
        Assert.assertEquals("ACTIVE", AutoBind.convert(Status.ACTIVE, String.class));
        // 不存在的枚举名：安全模式返回失败 Result
        Result<Status> result = AutoBind.safeConvert("UNKNOWN", Status.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
        // failFast 模式抛 ConvertException
        try {
            AutoBind.convertToEnum("UNKNOWN", Status.class);
            Assert.fail("should throw ConvertException");
        } catch (ConvertException expected) {
            // 预期内
        }
        // 非枚举目标类直接返回 null
        Assert.assertNull(AutoBind.convertToEnum("x", String.class));
    }

    // ==================== 原子类型 ====================

    @Test
    public void testAtomicConversion() {
        AtomicInteger atomicInteger = AutoBind.convert("123", AtomicInteger.class);
        Assert.assertEquals(123, atomicInteger.get());
        AtomicLong atomicLong = AutoBind.convert("456", AtomicLong.class);
        Assert.assertEquals(456L, atomicLong.get());
        Assert.assertTrue(AutoBind.convert("true", AtomicBoolean.class).get());
        Assert.assertTrue(AutoBind.convert(1, AtomicBoolean.class).get());
        Assert.assertFalse(AutoBind.convert(0, AtomicBoolean.class).get());
    }

    // ==================== 常规类型 ====================

    @Test
    public void testUuidUriCharsetLocale() {
        String uuidStr = "550e8400-e29b-41d4-a716-446655440000";
        UUID uuid = AutoBind.convert(uuidStr, UUID.class);
        Assert.assertEquals(UUID.fromString(uuidStr), uuid);
        Assert.assertEquals(uuidStr, AutoBind.convertToString(uuid));
        Assert.assertEquals(java.net.URI.create("https://example.com/path"), AutoBind.convert("https://example.com/path", java.net.URI.class));
        Assert.assertEquals(StandardCharsets.UTF_8, AutoBind.convert("UTF-8", Charset.class));
        Locale locale = AutoBind.convert("zh_CN", Locale.class);
        Assert.assertEquals("zh", locale.getLanguage());
        Assert.assertEquals("CN", locale.getCountry());
    }

    @Test
    public void testZoneTimeZoneClassPathBuffer() {
        Assert.assertEquals(ZoneId.of("Asia/Shanghai"), AutoBind.convert("Asia/Shanghai", ZoneId.class));
        Assert.assertEquals(TimeZone.getTimeZone("Asia/Shanghai"), AutoBind.convert("Asia/Shanghai", TimeZone.class));
        Assert.assertEquals(String.class, AutoBind.convert("java.lang.String", Class.class));
        Assert.assertEquals(Paths.get("a/b/c"), AutoBind.convert("a/b/c", Path.class));
        ByteBuffer buffer = AutoBind.convert(new byte[] {1, 2, 3}, ByteBuffer.class);
        Assert.assertEquals(3, buffer.remaining());
        Assert.assertEquals(1, buffer.array()[0]);
    }

    // ==================== 数组 ====================

    @Test
    public void testArrayConversion() {
        String[] strings = AutoBind.convertToArray(new Integer[] {1, 2}, new TypeReference<String[]>() {
        });
        Assert.assertArrayEquals(new String[] {"1", "2"}, strings);
        List<Integer> integers = AutoBind.convertToList(new int[] {1, 2, 3}, new TypeReference<List<Integer>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2, 3), integers);
        // 无数组泛型信息时元素透传
        Object[] objects = AutoBind.convertToArray(new Integer[] {1, 2});
        Assert.assertEquals(2, objects.length);
        Assert.assertEquals(Integer.valueOf(1), objects[0]);
    }

    // ==================== null 语义 ====================

    @Test
    public void testNullSourceSemantics() {
        Assert.assertNull(AutoBind.convert(null, Date.class));
        Result<Date> result = AutoBind.safeConvert(null, Date.class, ResolveConfigs.defaultConfig());
        Assert.assertTrue(result.success());
        Assert.assertNull(result.instance());
    }
}