package cn.autobind.core;

import cn.autobind.api.AutoBind;
import org.junit.Assert;
import org.junit.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;

/**
 * 日期族扩展回归测试：Duration/Period/YearMonth/Year 转换语义 + 时间解析回退修复。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>Duration：ISO-8601 解析（PT1H30M/PT90S 规范化）、秒数源、同类型直传、非法输入 null</li>
 * <li>Period：ISO-8601 解析（P1Y2M3D/P1Y）、同类型直传、非法输入 null</li>
 * <li>YearMonth：ISO 解析、完整日期串回退提取、LocalDate/LocalDateTime 源、同类型直传</li>
 * <li>Year：四位年份直解析、完整日期串回退、LocalDate/LocalDateTime 源、同类型直传</li>
 * <li>时间解析回退修复：纯时间串 "12:34:56" → LocalTime（默认格式下不再返回 null）、
 * 毫秒时间、偏移时间串 "12:34:56+08:00" → OffsetTime、sql.Time 委托修复</li>
 * <li>既有语义保持：完整 datetime → LocalTime/OffsetTime 提取、自定义格式优先、非法输入 null</li>
 * <li>bean 字段级 Duration 转换</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class DateExtendedCoverageTest {

    // ==================== Duration ====================

    @Test
    public void testDurationIsoParse() {
        // ISO-8601 解析
        Duration d = AutoBind.convert("PT1H30M", Duration.class);
        Assert.assertEquals(Duration.ofHours(1).plusMinutes(30), d);
        // 秒规范化显示（PT90S → PT1M30S 等值）
        Duration d2 = AutoBind.convert("PT90S", Duration.class);
        Assert.assertEquals(Duration.ofSeconds(90), d2);
    }

    @Test
    public void testDurationFromSeconds() {
        // Number 源按秒解释
        Duration d = AutoBind.convert(3600L, Duration.class);
        Assert.assertEquals(Duration.ofHours(1), d);
    }

    @Test
    public void testDurationSameTypeAndGarbage() {
        Duration d = AutoBind.convert("PT1H", Duration.class);
        // 同类型直传
        Assert.assertEquals(d, AutoBind.convert(d, Duration.class));
        // 非法输入返回 null（不误伤）
        Assert.assertNull(AutoBind.convert("not-duration", Duration.class));
        Assert.assertNull(AutoBind.convert("", Duration.class));
    }

    // ==================== Period ====================

    @Test
    public void testPeriodIsoParse() {
        Assert.assertEquals(Period.of(1, 2, 3), AutoBind.convert("P1Y2M3D", Period.class));
        Assert.assertEquals(Period.ofYears(1), AutoBind.convert("P1Y", Period.class));
    }

    @Test
    public void testPeriodSameTypeAndGarbage() {
        Period p = AutoBind.convert("P1Y", Period.class);
        Assert.assertEquals(p, AutoBind.convert(p, Period.class));
        Assert.assertNull(AutoBind.convert("garbage", Period.class));
    }

    // ==================== YearMonth ====================

    @Test
    public void testYearMonthParse() {
        // ISO 解析
        Assert.assertEquals(YearMonth.of(2026, 5), AutoBind.convert("2026-05", YearMonth.class));
        // 完整日期串回退提取年月
        Assert.assertEquals(YearMonth.of(2026, 5), AutoBind.convert("2026-05-15 12:34:56", YearMonth.class));
        // LocalDate 源
        Assert.assertEquals(YearMonth.of(2026, 5), AutoBind.convert(LocalDate.of(2026, 5, 15), YearMonth.class));
        // LocalDateTime 源
        Assert.assertEquals(YearMonth.of(2026, 5), AutoBind.convert(LocalDateTime.of(2026, 5, 15, 12, 34, 56), YearMonth.class));
    }

    @Test
    public void testYearMonthSameType() {
        YearMonth ym = YearMonth.of(2026, 5);
        Assert.assertEquals(ym, AutoBind.convert(ym, YearMonth.class));
    }

    // ==================== Year ====================

    @Test
    public void testYearParse() {
        // 四位年份直解析
        Assert.assertEquals(Year.of(2026), AutoBind.convert("2026", Year.class));
        // 完整日期串回退提取年份
        Assert.assertEquals(Year.of(2026), AutoBind.convert("2026-05-15 12:34:56", Year.class));
        // LocalDate 源
        Assert.assertEquals(Year.of(2026), AutoBind.convert(LocalDate.of(2026, 5, 15), Year.class));
        // LocalDateTime 源
        Assert.assertEquals(Year.of(2026), AutoBind.convert(LocalDateTime.of(2026, 5, 15, 12, 34, 56), Year.class));
    }

    @Test
    public void testYearSameTypeAndGarbage() {
        Year y = Year.of(2026);
        Assert.assertEquals(y, AutoBind.convert(y, Year.class));
        Assert.assertNull(AutoBind.convert("garbage", Year.class));
    }

    // ==================== 时间解析回退修复 ====================

    @Test
    public void testPureTimeStringToLocalTime() {
        // 修复点：纯时间串在默认格式（datetime 模式）下不再返回 null
        Assert.assertEquals(java.time.LocalTime.of(12, 34, 56), AutoBind.convertToLocalTime("12:34:56"));
        // 毫秒时间
        Assert.assertEquals(java.time.LocalTime.of(12, 34, 56, 789_000_000), AutoBind.convertToLocalTime("12:34:56.789"));
    }

    @Test
    public void testFullDatetimeToLocalTimePreserved() {
        // 既有语义保持：完整 datetime 提取时间部分
        Assert.assertEquals(java.time.LocalTime.of(12, 34, 56), AutoBind.convertToLocalTime("2026-05-15 12:34:56"));
    }

    @Test
    public void testCustomTimeFormatPriority() {
        // 自定义格式优先于回退模式
        java.time.LocalTime lt = AutoBind.convert("12-34-56", java.time.LocalTime.class,
                cn.autobind.core.config.ResolveConfigs.defaultConfig().withDateFormat("HH-mm-ss"));
        Assert.assertEquals(java.time.LocalTime.of(12, 34, 56), lt);
    }

    @Test
    public void testGarbageTimeReturnsNull() {
        // 非法输入仍返回 null（回退不误伤）
        Assert.assertNull(AutoBind.convertToLocalTime("not-a-time"));
        Assert.assertNull(AutoBind.convertToLocalTime(""));
    }

    @Test
    public void testOffsetTimeStringParse() {
        // 修复点：偏移时间串按 ISO 解析
        java.time.OffsetTime ot = AutoBind.convert("12:34:56+08:00", java.time.OffsetTime.class);
        Assert.assertEquals(java.time.OffsetTime.of(java.time.LocalTime.of(12, 34, 56), java.time.ZoneOffset.ofHours(8)), ot);
        // 既有语义保持：完整 datetime 提取 OffsetTime
        java.time.OffsetTime ot2 = AutoBind.convert("2026-05-15 12:34:56", java.time.OffsetTime.class);
        Assert.assertNotNull(ot2);
        Assert.assertEquals(12, ot2.getHour());
    }

    @Test
    public void testSqlTimePureString() {
        // sql.Time 委托 LocalTime 解析，纯时间串自动修复
        java.sql.Time st = AutoBind.convert("12:34:56", java.sql.Time.class);
        Assert.assertNotNull(st);
        Assert.assertEquals(12, st.getHours());
        Assert.assertEquals(34, st.getMinutes());
        Assert.assertEquals(56, st.getSeconds());
    }

    // ==================== bean 字段级 ====================

    public static class IntervalSource {
        private String interval;

        public String getInterval() {
            return interval;
        }

        public void setInterval(String interval) {
            this.interval = interval;
        }
    }

    public static class IntervalTarget {
        private Duration interval;

        public Duration getInterval() {
            return interval;
        }

        public void setInterval(Duration interval) {
            this.interval = interval;
        }
    }

    @Test
    public void testBeanFieldDuration() {
        // bean 字段级 String → Duration 转换
        IntervalSource source = new IntervalSource();
        source.setInterval("PT1H");
        IntervalTarget target = AutoBind.convert(source, IntervalTarget.class);
        Assert.assertEquals(Duration.ofHours(1), target.getInterval());
    }
}