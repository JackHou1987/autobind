package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.api.pojo.basic.Source;
import cn.autobind.api.pojo.basic.Target;
import cn.autobind.core.config.ResolveConfigs;
import org.junit.Assert;
import org.junit.Test;

import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

/**
 * 日期族转换全量覆盖：
 * util Date、java.time、java.sql、Calendar、Instant 与字符串之间，
 * 默认模式、自定义格式以及 bean 字段级日期转换
 *
 * @author houqq
 * @version 1.0.0
 */
public class DateTypeCoverageTest {

    private static final String DATETIME = "2026-05-15 12:34:56";

    private static Date parse(String pattern, String text) {
        try {
            return new SimpleDateFormat(pattern).parse(text);
        } catch (ParseException e) {
            throw new IllegalStateException(e);
        }
    }

    // ==================== 字符串 ↔ Date ====================

    @Test
    public void testStringToDateDefaultPatterns() {
        Assert.assertEquals(parse("yyyy-MM-dd HH:mm:ss", DATETIME), AutoBind.convertToDate(DATETIME));
        Assert.assertEquals(parse("yyyyMMddHHmmss", "20260515123456"), AutoBind.convertToDate("20260515123456"));
        Assert.assertNull(AutoBind.convertToDate(""));
        Assert.assertNull(AutoBind.convertToDate(null));
    }

    @Test
    public void testDateToStringDefault() {
        Date date = parse("yyyy-MM-dd HH:mm:ss", DATETIME);
        Assert.assertEquals(DATETIME, AutoBind.convertToString(date));
    }

    @Test
    public void testCustomDateFormat() {
        Date date = AutoBind.convert(DATETIME, Date.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        Assert.assertEquals(parse("yyyy-MM-dd", DATETIME), date);
        Assert.assertEquals("2026-05-15",
                AutoBind.convert(date, String.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd")));
    }

    // ==================== Date ↔ java.time / Calendar / Instant ====================

    @Test
    public void testDateToTemporalTypes() {
        Date date = parse("yyyy-MM-dd HH:mm:ss", DATETIME);
        ZoneId zone = ZoneId.systemDefault();
        Assert.assertEquals(date.toInstant().atZone(zone).toLocalDate(), AutoBind.convert(date, LocalDate.class));
        Assert.assertEquals(date.toInstant().atZone(zone).toLocalDateTime(), AutoBind.convert(date, LocalDateTime.class));
        Assert.assertEquals(date.toInstant().atZone(zone).toLocalTime(), AutoBind.convert(date, LocalTime.class));
        Assert.assertEquals(date.toInstant(), AutoBind.convert(date, Instant.class));
        Calendar calendar = AutoBind.convert(date, Calendar.class);
        Assert.assertEquals(date.getTime(), calendar.getTimeInMillis());
    }

    @Test
    public void testTemporalToDateString() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate localDate = LocalDate.of(2026, 5, 15);
        LocalDateTime localDateTime = LocalDateTime.of(2026, 5, 15, 12, 34, 56);
        Assert.assertEquals("2026-05-15", AutoBind.convertToString(localDate));
        Assert.assertEquals(localDateTime.toString(), AutoBind.convertToString(localDateTime));
        Assert.assertEquals("12:34:56", AutoBind.convertToString(LocalTime.of(12, 34, 56)));
        Assert.assertEquals(Date.from(localDate.atStartOfDay(zone).toInstant()), AutoBind.convert(localDate, Date.class));
        Assert.assertEquals(Date.from(localDateTime.atZone(zone).toInstant()), AutoBind.convert(localDateTime, Date.class));
        // LocalTime→Date 的实现依赖当前日期（LocalDate.now()），仅断言非 null
        Assert.assertNotNull(AutoBind.convert(LocalTime.of(12, 34, 56), Date.class));
    }

    @Test
    public void testStringToTemporalTypes() {
        Assert.assertEquals(LocalDate.of(2026, 5, 15), AutoBind.convertToLocalDate(DATETIME));
        Assert.assertEquals(LocalDateTime.of(2026, 5, 15, 12, 34, 56), AutoBind.convertToLocalDateTime(DATETIME));
        Assert.assertEquals(LocalTime.of(12, 34, 56), AutoBind.convertToLocalTime(DATETIME));
    }

    @Test
    public void testPureDateStringToLocalDateIsNull() {
        // 已知限制：内置解析模式均含时间部分（yyyy-MM-dd HH:mm:ss / yyyyMMddHHmmss），纯日期字符串返回 null
        Assert.assertNull(AutoBind.convertToLocalDate("2026-05-15"));
    }

    @Test
    public void testInstantAndCalendarConversions() {
        Date date = parse("yyyy-MM-dd HH:mm:ss", DATETIME);
        Assert.assertEquals(date, AutoBind.convert(date.toInstant(), Date.class));
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        Assert.assertEquals(date, AutoBind.convert(calendar, Date.class));
        Assert.assertEquals(date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
                AutoBind.convert(calendar, LocalDate.class));
    }

    // ==================== java.sql 日期 ====================

    @Test
    public void testSqlDateTypes() {
        Date date = parse("yyyy-MM-dd HH:mm:ss", DATETIME);
        java.sql.Date sqlDate = AutoBind.convert(date, java.sql.Date.class);
        Assert.assertEquals(date.getTime(), sqlDate.getTime());
        Timestamp timestamp = AutoBind.convert(date, Timestamp.class);
        Assert.assertEquals(date.getTime(), timestamp.getTime());
        java.sql.Time sqlTime = AutoBind.convert(date, java.sql.Time.class);
        Assert.assertEquals(date.getTime(), sqlTime.getTime());
        // 字符串 → sql 类型（内部先转 util Date 再包装）
        Assert.assertEquals(date.getTime(), AutoBind.convert(DATETIME, Timestamp.class).getTime());
        // 毫秒数 → sql.Date
        Assert.assertEquals(date.getTime(), AutoBind.convert(date.getTime(), java.sql.Date.class).getTime());
    }

    // ==================== bean 字段级日期转换 ====================

    @Test
    public void testBeanDateFields() {
        Date date = parse("yyyy-MM-dd HH:mm:ss", DATETIME);
        Source source = new Source(1L, "张三", 25);
        source.setBirthday(date);
        source.setUpdateTime(DATETIME);
        source.setCreateDate(DATETIME);
        Target target = AutoBind.convert(source, Target.class);
        Assert.assertNotNull(target);
        // Date → String（默认格式）
        Assert.assertEquals(DATETIME, target.getBirthday());
        // String → Date（内置模式解析）
        Assert.assertEquals(date, target.getUpdateTime());
        // String → LocalDate（整串解析后取日期部分）
        Assert.assertEquals(LocalDate.of(2026, 5, 15), target.getCreateDate());
    }
}