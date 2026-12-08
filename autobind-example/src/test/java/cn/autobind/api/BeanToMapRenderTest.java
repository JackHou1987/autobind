package cn.autobind.api;

import cn.autobind.api.AutoBind;
import cn.autobind.core.AutoBindField;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

/**
 * bean→map 路径 source 侧 @AutoBindField 格式化注解渲染的定向测试：
 * 与 beanToBean 中间 map 语义一致——dateFormat/scale/decimalFormat 渲染、
 * 默认格式不渲染（毫秒保留）、fieldName 映射不受影响、无注解 bean 行为零变化。
 *
 * @author houqq
 * @version 1.0.0
 */
public class BeanToMapRenderTest {

    private static Date parseDate(String str) throws Exception {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(str);
    }

    // ==================== 定向用例 ====================

    @Test
    public void testDateFormatRenderInBeanToMap() throws Exception {
        RenderSource source = new RenderSource();
        source.setHoliday(parseDate("2026-05-15 12:34:56"));
        source.setPlain("p");
        Map<String, Object> map = AutoBind.beanToMap(source);
        // 非默认 dateFormat：Date → 格式化字符串（与 beanToBean 中间 map 一致）
        Assert.assertEquals("2026/05/15", map.get("holiday"));
        // 普通字段保持原始值
        Assert.assertEquals("p", map.get("plain"));
    }

    @Test
    public void testScaleAndDecimalFormatRenderInBeanToMap() throws Exception {
        RenderSource source = new RenderSource();
        source.setAmount(new BigDecimal("27.638"));
        source.setRate(1.5d);
        Map<String, Object> map = AutoBind.beanToMap(source);
        Assert.assertEquals(new BigDecimal("27.64"), map.get("amount"));
        Assert.assertEquals("1.500", map.get("rate"));
    }

    @Test
    public void testDefaultDateFormatNotRendered() throws Exception {
        RenderSource source = new RenderSource();
        Date anniversary = parseDate("2026-01-01 10:20:30");
        source.setAnniversary(anniversary);
        Map<String, Object> map = AutoBind.beanToMap(source);
        // 注解 dateFormat 与默认值相同：不渲染，Date 原值（毫秒精度保留）
        Assert.assertEquals(anniversary, map.get("anniversary"));
        Assert.assertTrue(map.get("anniversary") instanceof Date);
    }

    @Test
    public void testFieldNameMappingUnaffected() throws Exception {
        RenderSource source = new RenderSource();
        source.setName("Jack");
        Map<String, Object> map = AutoBind.beanToMap(source);
        // fieldName 映射由 beanToMap 生成代码体现：键为显示名
        Assert.assertEquals("Jack", map.get("nick"));
        Assert.assertNull(map.get("name"));
    }

    @Test
    public void testPlainSourceZeroBehaviorChange() throws Exception {
        PlainSource source = new PlainSource();
        Date holiday = parseDate("2026-05-15 12:34:56");
        source.setHoliday(holiday);
        Map<String, Object> map = AutoBind.beanToMap(source);
        // 无注解 bean：类级缓存零成本跳过，输出原始值
        Assert.assertEquals(holiday, map.get("holiday"));
        Assert.assertTrue(map.get("holiday") instanceof Date);
    }

    @Test
    public void testNullFieldSkipRendering() throws Exception {
        RenderSource source = new RenderSource();
        // holiday 未赋值：null 值跳过渲染，不抛异常
        Map<String, Object> map = AutoBind.beanToMap(source);
        Assert.assertNull(map.get("holiday"));
    }

    @Test
    public void testBeanToBeanConsistency() throws Exception {
        RenderSource source = new RenderSource();
        source.setHoliday(parseDate("2026-05-15 12:34:56"));
        RenderTarget target = AutoBind.convert(source, RenderTarget.class);
        // bean→bean 消费渲染后的值：target String 字段直接收到格式化字符串
        Assert.assertEquals("2026/05/15", target.getHoliday());
    }

    // ==================== 测试 POJO ====================

    public static class RenderSource {

        @AutoBindField(dateFormat = "yyyy/MM/dd")
        private Date holiday;

        @AutoBindField(scale = 2, roundingMode = RoundingMode.HALF_UP)
        private BigDecimal amount;

        @AutoBindField(decimalFormat = "#.000")
        private Double rate;

        @AutoBindField(fieldName = "nick")
        private String name;

        @AutoBindField(dateFormat = "yyyy-MM-dd HH:mm:ss")
        private Date anniversary;

        private String plain;

        public Date getHoliday() { return holiday; }
        public void setHoliday(Date holiday) { this.holiday = holiday; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public Double getRate() { return rate; }
        public void setRate(Double rate) { this.rate = rate; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Date getAnniversary() { return anniversary; }
        public void setAnniversary(Date anniversary) { this.anniversary = anniversary; }
        public String getPlain() { return plain; }
        public void setPlain(String plain) { this.plain = plain; }
    }

    public static class PlainSource {

        private Date holiday;

        public Date getHoliday() { return holiday; }
        public void setHoliday(Date holiday) { this.holiday = holiday; }
    }

    public static class RenderTarget {

        private String holiday;

        public String getHoliday() { return holiday; }
        public void setHoliday(String holiday) { this.holiday = holiday; }
    }
}