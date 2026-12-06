package cn.autobind.api;

import cn.autobind.api.AutoBind;
import cn.autobind.core.utils.CastUtils;
import org.junit.Assert;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;

/**
 * 日期快速 codec 定向测试：
 * <ul>
 * <li>快速路径正确性（19位/14位内置模式）</li>
<li>年份门槛回退（1970 前的儒略历/LMT 分歧时代，与手工 SDF 参照一致）</li>
 * <li>LocalDate 路径年份门槛（year 0 排除）</li>
 * <li>宽松输入与不规则结构回退</li>
 * <li>自定义模式回退</li>
 * <li>格式化路径（含年份门槛）</li>
 * </ul>
 * 等价性断言一律以手工 SimpleDateFormat 为参照；测试 JVM 不变更默认时区，
 * 与 CastUtils 的系统时区语义保持一致。
 *
 * @author houqq
 * @version 1.0.0
 */
public class DateCodecTest {

    private static final String P19 = "yyyy-MM-dd HH:mm:ss";
    private static final String P14 = "yyyyMMddHHmmss";

    private static Date refDate(String str, String pattern) throws Exception {
        return new SimpleDateFormat(pattern).parse(str);
    }

    private static Date refOrNull(String str, String pattern) {
        try {
            return new SimpleDateFormat(pattern).parse(str);
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 快速路径正确性 ====================

    @Test
    public void testFastPath19Digit() throws Exception {
        String str = "2026-05-15 12:34:56";
        Date ref = refDate(str, P19);
        Assert.assertEquals(ref, CastUtils.parseDateTime(str));
        Assert.assertEquals(ref, CastUtils.parseDateTime(str, P19));
        Assert.assertEquals(ref, AutoBind.convert(str, Date.class));
        Assert.assertEquals(ref.toInstant(), AutoBind.convert(str, Instant.class));
        Assert.assertEquals(LocalDate.of(2026, 5, 15), CastUtils.parseLocalDate(str));
        Assert.assertEquals(LocalDateTime.of(2026, 5, 15, 12, 34, 56), CastUtils.parseLocalDateTime(str));
        Assert.assertEquals(LocalTime.of(12, 34, 56), CastUtils.parseLocalTime(str));
        Assert.assertEquals(str, CastUtils.toString(ref));
        Assert.assertEquals(str, CastUtils.formatDate(ref, P19));
        Assert.assertEquals("20260515123456", CastUtils.formatDate(ref, P14));
    }

    @Test
    public void testFastPath14Digit() throws Exception {
        String str = "20260515123456";
        Date ref = refDate(str, P14);
        Assert.assertEquals(ref, CastUtils.parseDateTime(str));
        Assert.assertEquals(ref, CastUtils.parseDateTime(str, P14));
        Assert.assertEquals(ref, AutoBind.convert(str, Date.class));
        Assert.assertEquals(LocalDate.of(2026, 5, 15), CastUtils.parseLocalDate(str));
        Assert.assertEquals("2026-05-15 12:34:56", CastUtils.toString(ref));
        Assert.assertEquals(str, CastUtils.formatDate(ref, P14));
    }

    // ==================== 年份门槛回退 ====================

    @Test
    public void testMillisYearThresholdFallback() throws Exception {
        // 1970 前（含儒略历分歧时代与 LMT 时代）：快速路径回退，结果与手工 SDF（遗留实现）一致
        String[] historical = {"1969-12-31 23:59:59", "1949-10-01 00:00:00", "1800-06-15 12:34:56", "1500-06-15 12:34:56", "0001-01-01 00:00:00"};
        for (String str : historical) {
            Date ref = refDate(str, P19);
            Assert.assertNotNull("参照解析失败: " + str, ref);
            Assert.assertEquals("回退不一致: " + str, ref, CastUtils.parseDateTime(str));
            Assert.assertEquals("回退不一致(显式模式): " + str, ref, CastUtils.parseDateTime(str, P19));
        }
    }

    @Test
    public void testLocalDateYearThreshold() {
        // LocalDate 路径：year ≥ 1 快速命中（遗留 DateTimeFormatter 同为 proleptic 格里高利，与快速路径一致）
        Assert.assertEquals(LocalDate.of(1, 1, 1), CastUtils.parseLocalDate("0001-01-01 00:00:00"));
        Assert.assertEquals(LocalDate.of(1500, 6, 15), CastUtils.parseLocalDate("1500-06-15 12:34:56"));
        Assert.assertEquals(LocalDate.of(1949, 10, 1), CastUtils.parseLocalDate("1949-10-01 00:00:00"));
        // year 0：原实现 year-of-era ≥ 1 失败 → 快速路径同样回退 → null
        Assert.assertNull(CastUtils.parseLocalDate("0000-01-01 00:00:00"));
    }

    // ==================== 宽松输入/不规则结构回退 ====================

    @Test
    public void testLenientInputFallback() {
        // 非补零等不规则输入：快速路径结构不匹配 → SDF lenient 解析，与手工 SDF 一致
        String[] loose = {"2026-5-5 12:34:56", "2026-05-15 1:2:3", "2026-5-15 12:34:56"};
        for (String str : loose) {
            Assert.assertEquals("宽松输入不一致: " + str, refOrNull(str, P19), CastUtils.parseDateTime(str));
        }
        // 纯日期字符串：millis 路径返回 null（既有限制，快速路径不改变行为）
        Assert.assertNull(CastUtils.parseDateTime("2026-05-15"));
        Assert.assertNull(CastUtils.parseLocalDate("2026-05-15"));
    }

    // ==================== 自定义模式回退 ====================

    @Test
    public void testCustomPatternFallback() throws Exception {
        String str = "2026/05/15";
        Date ref = refDate(str, "yyyy/MM/dd");
        Assert.assertEquals(ref, CastUtils.parseDateTime(str, "yyyy/MM/dd"));
        Assert.assertEquals("2026/05/15", CastUtils.formatDate(ref, "yyyy/MM/dd"));
        // 内置模式显式格式：快速命中，与默认路径一致
        Assert.assertEquals(refDate("2026-05-15 12:34:56", P19),
                CastUtils.parseDateTime("2026-05-15 12:34:56", P19));
    }

    // ==================== 格式化路径年份门槛 ====================

    @Test
    public void testFormatYearThresholdFallback() throws Exception {
        // 1970 前的 Date：格式化快速路径回退，与手工 SDF 一致
        Date old = refDate("1949-10-01 00:00:00", P19);
        Assert.assertEquals(new SimpleDateFormat(P19).format(old), CastUtils.toString(old));
        Assert.assertEquals(new SimpleDateFormat(P14).format(old), CastUtils.formatDate(old, P14));
        // 1970 后：快速命中，与手工 SDF 一致
        Date modern = refDate("2026-05-15 12:34:56", P19);
        Assert.assertEquals(new SimpleDateFormat(P19).format(modern), CastUtils.toString(modern));
        Assert.assertEquals(new SimpleDateFormat(P14).format(modern), CastUtils.formatDate(modern, P14));
    }
}