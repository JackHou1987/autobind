package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Date;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Converter 层语义覆盖测试：数值/枚举/集合/原子/日期/字符串/Boolean 互转语义固化。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>数值越界：failFast 关闭返回 null（不抛异常），failFast 开启抛 ConvertException</li>
 * <li>枚举：序号/名称/忽略大小写/越界抛异常（与数值越界语义不同）</li>
 * <li>BigDecimal scale 配置生效（withScale）</li>
 * <li>Boolean 族："true"→true、数值非零→true、其他字符串→false</li>
 * <li>Character：字符串取首字符</li>
 * <li>集合目标：TreeSet 去重排序</li>
 * <li>原子类型：String→AtomicInteger</li>
 * <li>日期：紧凑格式/历史日期（year&lt;1970 回退路径）</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ConverterSemanticsTest {

    public enum Level {
        LOW, MID, HIGH
    }

    // ==================== 数值越界语义 ====================

    @Test
    public void testNumericOverflowReturnsNullWithoutFailFast() {
        // failFast 默认关闭：越界返回 null 而非抛异常
        Integer overflow = AutoBind.convert("99999999999", Integer.class);
        Assert.assertNull(overflow);
        Byte byteRange = AutoBind.convert("200", Byte.class);
        Assert.assertNull(byteRange);
    }

    @Test
    public void testNumericOverflowThrowsWithFailFast() {
        // failFast 开启：越界抛 ConvertException
        try {
            AutoBind.convert("99999999999", Integer.class, ResolveConfigs.defaultConfig().withFailFast());
            Assert.fail("expected ConvertException for overflow with failFast");
        } catch (ConvertException e) {
            Assert.assertNotNull(e.getMessage());
        }
    }

    @Test
    public void testNumericParseExactBoundary() {
        // 边界值精确解析
        Assert.assertEquals(Integer.valueOf(2147483647), AutoBind.convert("2147483647", Integer.class));
        Assert.assertEquals(Byte.valueOf((byte) 127), AutoBind.convert("127", Byte.class));
        Assert.assertEquals(Byte.valueOf((byte) -128), AutoBind.convert("-128", Byte.class));
        Assert.assertEquals(Long.valueOf(Long.MAX_VALUE), AutoBind.convert(String.valueOf(Long.MAX_VALUE), Long.class));
    }

    // ==================== BigDecimal scale 语义 ====================

    @Test
    public void testBigDecimalScaleApplied() {
        // withScale(2)：3.14159 → 3.14（HALF_UP 默认舍入）
        BigDecimal scaled = AutoBind.convert("3.14159", BigDecimal.class,
                ResolveConfigs.defaultConfig().withScale(2));
        Assert.assertEquals(new BigDecimal("3.14"), scaled);
    }

    @Test
    public void testBigDecimalScaleWithRoundingMode() {
        // withScale + withRoundingMode：DOWN 舍入
        BigDecimal scaled = AutoBind.convert("3.149", BigDecimal.class,
                ResolveConfigs.defaultConfig().withScale(2).withRoundingMode(RoundingMode.DOWN));
        Assert.assertEquals(new BigDecimal("3.14"), scaled);
    }

    @Test
    public void testBigDecimalNoScaleKeepsPrecision() {
        // 无 scale 配置：保留原始精度
        BigDecimal raw = AutoBind.convert("3.14159", BigDecimal.class);
        Assert.assertEquals(new BigDecimal("3.14159"), raw);
    }

    // ==================== 枚举语义 ====================

    @Test
    public void testEnumByOrdinal() {
        // Number 源按序号定位
        Assert.assertEquals(Level.MID, AutoBind.convertToEnum(1, Level.class));
        Assert.assertEquals(Level.LOW, AutoBind.convertToEnum(0, Level.class));
        Assert.assertEquals(Level.HIGH, AutoBind.convertToEnum(2, Level.class));
    }

    @Test
    public void testEnumByNameIgnoreCase() {
        // 名称精确匹配优先，失败后忽略大小写
        Assert.assertEquals(Level.LOW, AutoBind.convertToEnum("LOW", Level.class));
        Assert.assertEquals(Level.LOW, AutoBind.convertToEnum("low", Level.class));
        Assert.assertEquals(Level.MID, AutoBind.convertToEnum("MiD", Level.class));
    }

    @Test
    public void testEnumOutOfRangeThrows() {
        // 枚举越界抛 ConvertException（与数值越界返回 null 语义不同）
        try {
            AutoBind.convertToEnum(99, Level.class);
            Assert.fail("expected ConvertException for enum ordinal out of range");
        } catch (ConvertException e) {
            Assert.assertNotNull(e.getMessage());
        }
        try {
            AutoBind.convertToEnum("NOT_EXIST", Level.class);
            Assert.fail("expected ConvertException for enum name not found");
        } catch (ConvertException e) {
            Assert.assertNotNull(e.getMessage());
        }
    }

    // ==================== Boolean 族语义 ====================

    @Test
    public void testBooleanFromString() {
        // "true"（忽略大小写）→ true；其他字符串 → false
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert("true", Boolean.class));
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert("TRUE", Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert("false", Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert("YES", Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert("abc", Boolean.class));
    }

    @Test
    public void testBooleanFromNumber() {
        // 数值语义：仅 longValue()==1 → true，其他数值（含 0/负数）→ false
        Assert.assertEquals(Boolean.TRUE, AutoBind.convert(1, Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert(0, Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert(-5, Boolean.class));
        Assert.assertEquals(Boolean.FALSE, AutoBind.convert(2, Boolean.class));
    }

    // ==================== Character 语义 ====================

    @Test
    public void testCharacterFromString() {
        // 字符串取首字符
        Assert.assertEquals(Character.valueOf('A'), AutoBind.convert("A", Character.class));
        Assert.assertEquals(Character.valueOf('A'), AutoBind.convert("AB", Character.class));
    }

    @Test
    public void testCharacterToString() {
        Assert.assertEquals("A", AutoBind.convertToString('A'));
    }

    // ==================== 集合目标语义 ====================

    @Test
    public void testTreeSetTargetDedupAndSort() {
        // TreeSet 目标：去重 + 排序
        TreeSet<Integer> set = AutoBind.convert(new int[]{3, 1, 2, 2, 3}, TreeSet.class);
        Assert.assertEquals(Arrays.asList(1, 2, 3), Arrays.asList(set.toArray()));
    }

    // ==================== 原子类型语义 ====================

    @Test
    public void testAtomicIntegerFromString() {
        AtomicInteger ai = AutoBind.convert("42", AtomicInteger.class);
        Assert.assertNotNull(ai);
        Assert.assertEquals(42, ai.get());
    }

    // ==================== 日期语义 ====================

    @Test
    public void testDateCompactFormat() {
        // 14 位紧凑格式 yyyyMMddHHmmss
        Date date = AutoBind.convertToDate("20260515123456");
        Assert.assertNotNull(date);
        // 验证年份（时区无关断言）
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(date);
        Assert.assertEquals(2026, cal.get(java.util.Calendar.YEAR));
        Assert.assertEquals(5, cal.get(java.util.Calendar.MONTH) + 1);
        Assert.assertEquals(15, cal.get(java.util.Calendar.DAY_OF_MONTH));
    }

    @Test
    public void testDateHistoricalFallback() {
        // year<1970 历史日期：回退 SDF 路径，行为一致
        Date historical = AutoBind.convertToDate("1949-10-01 00:00:00");
        Assert.assertNotNull(historical);
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(historical);
        Assert.assertEquals(1949, cal.get(java.util.Calendar.YEAR));
        Assert.assertEquals(10, cal.get(java.util.Calendar.MONTH) + 1);
    }

    @Test
    public void testLocalDateFromString() {
        // 默认格式 yyyy-MM-dd HH:mm:ss：完整格式解析成功
        LocalDate ld = AutoBind.convertToLocalDate("2026-05-15 00:00:00");
        Assert.assertEquals(LocalDate.of(2026, 5, 15), ld);
        // 纯日期 yyyy-MM-dd 与默认格式不匹配 → null（与 DateTypeCoverageTest 语义一致）
        Assert.assertNull(AutoBind.convertToLocalDate("2026-05-15"));
    }

    // ==================== 字符串族语义 ====================

    @Test
    public void testToStringNullAndEmpty() {
        // null 源 → null（非确定性副作用已修复）；空串 → 空串
        Assert.assertNull(AutoBind.convertToString(null));
        Assert.assertEquals("", AutoBind.convertToString(""));
    }

    @Test
    public void testToStringCollection() {
        // Collection → 逗号连接
        Assert.assertEquals("a,b", AutoBind.convertToString(Arrays.asList("a", "b")));
    }

    // ==================== safeConvert 错误语义 ====================

    @Test
    public void testSafeConvertReturnsErrorResult() {
        // safeConvert 默认 failFast 关闭：越界返回错误 Result 而非抛异常
        Result<Integer> result = AutoBind.safeConvert("99999999999", Integer.class,
                ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
        Assert.assertNull(result.instance());
    }
}