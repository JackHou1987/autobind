package cn.autobind.api;

import cn.autobind.api.AutoBind;
import cn.autobind.core.AutoBindField;
import cn.autobind.core.config.ResolveConfigs;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

/**
 * source 侧格式化属性渲染的定向测试（bean→map 与 bean→bean）：
 * <ul>
 * <li>注解渲染：dateFormat/scale/decimalFormat（与 beanToBean 中间 map 语义一致）</li>
 * <li>合并渲染：无注解字段使用全局配置格式化值（对齐 mapToBean 的合并行为）</li>
 * <li>注解屏蔽全局（merge 为无条件覆盖）</li>
 * <li>默认格式不渲染（毫秒保留）</li>
 * <li>beanToBean 中间 map 仅按注解渲染：全局格式化由目标侧类型感知转换处理——
 *     Date 目标直传不丢毫秒、String 目标正确收到全局格式</li>
 * </ul>
 *
 * @author houqq
 * @version 1.0.0
 */
public class BeanToMapRenderTest {

    private static Date parseDate(String str) throws Exception {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(str);
    }

    // ==================== 注解渲染 ====================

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

    // ==================== 合并渲染：全局配置对无注解字段生效 ====================

    @Test
    public void testGlobalDateFormatRendersPlainFieldInBeanToMap() throws Exception {
        PlainSource source = new PlainSource();
        source.setHoliday(parseDate("2026-05-15 12:34:56"));
        Map<String, Object> map = AutoBind.beanToMap(source, ResolveConfigs.defaultConfig().withDateFormat("yyyy/MM/dd"));
        // 无注解字段：全局 dateFormat 生效（对齐 mapToBean 的合并行为）
        Assert.assertEquals("2026/05/15", map.get("holiday"));
    }

    @Test
    public void testGlobalScaleRendersPlainFieldInBeanToMap() {
        PlainNumberSource source = new PlainNumberSource();
        source.setAmount(new BigDecimal("27.638"));
        Map<String, Object> map = AutoBind.beanToMap(source, ResolveConfigs.defaultConfig().withScale(2));
        Assert.assertEquals(new BigDecimal("27.64"), map.get("amount"));
    }

    @Test
    public void testGlobalRoundingModeFlowsToPlainField() {
        PlainNumberSource source = new PlainNumberSource();
        source.setAmount(new BigDecimal("27.635"));
        Map<String, Object> map = AutoBind.beanToMap(source,
                ResolveConfigs.defaultConfig().withScale(2).withRoundingMode(RoundingMode.FLOOR));
        // 全局 roundingMode 生效：FLOOR 截断为 27.63（HALF_UP 应为 27.64）
        Assert.assertEquals(new BigDecimal("27.63"), map.get("amount"));
    }

    @Test
    public void testGlobalDecimalFormatRendersPlainField() {
        PlainNumberSource source = new PlainNumberSource();
        source.setRate(1.5d);
        Map<String, Object> map = AutoBind.beanToMap(source, ResolveConfigs.defaultConfig().withDecimalFormat("#.000"));
        Assert.assertEquals("1.500", map.get("rate"));
    }

    @Test
    public void testGlobalDefaultDateFormatNotRendered() throws Exception {
        PlainSource source = new PlainSource();
        Date holiday = parseDate("2026-05-15 12:34:56");
        source.setHoliday(holiday);
        Map<String, Object> map = AutoBind.beanToMap(source, ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd HH:mm:ss"));
        // 全局 dateFormat 等于默认值：不构成格式化属性，不触发渲染
        Assert.assertEquals(holiday, map.get("holiday"));
    }

    @Test
    public void testAnnotationShadowsGlobalInBeanToMap() throws Exception {
        RenderSource source = new RenderSource();
        source.setHoliday(parseDate("2026-05-15 12:34:56"));
        Map<String, Object> map = AutoBind.beanToMap(source, ResolveConfigs.defaultConfig().withDateFormat("dd/MM/yyyy"));
        // 合并为无条件覆盖：有注解字段用注解值，全局被屏蔽
        Assert.assertEquals("2026/05/15", map.get("holiday"));
    }

    // ==================== beanToBean：仅注解渲染 + 目标侧类型感知处理全局 ====================

    @Test
    public void testBeanToBeanDateTargetMillisPreservedWithGlobalFormat() {
        MillSource source = new MillSource();
        Date event = new Date();
        source.setEvent(event);
        MillTarget target = AutoBind.convert(source, MillTarget.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy/MM/dd"));
        // beanToBean 中间 map 仅按注解渲染：Date 目标直传，毫秒精度不被字符串往返丢失
        Assert.assertEquals(event, target.getEvent());
        Assert.assertEquals(event.getTime(), target.getEvent().getTime());
    }

    @Test
    public void testBeanToBeanStringTargetGetsGlobalFormat() throws Exception {
        MillSource source = new MillSource();
        source.setEvent(parseDate("2026-05-15 12:34:56"));
        StringEventTarget target = AutoBind.convert(source, StringEventTarget.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy/MM/dd"));
        // 全局格式由目标侧类型感知转换处理：String 目标正确收到全局格式
        Assert.assertEquals("2026/05/15", target.getEvent());
    }

    @Test
    public void testBeanToBeanAnnotationRenderUnaffectedByGlobal() throws Exception {
        RenderSource source = new RenderSource();
        source.setHoliday(parseDate("2026-05-15 12:34:56"));
        RenderTarget target = AutoBind.convert(source, RenderTarget.class, ResolveConfigs.defaultConfig().withDateFormat("dd/MM/yyyy"));
        // 有注解字段：source 侧渲染用注解值（合并即无条件覆盖），与 bean→map 一致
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

    public static class PlainNumberSource {

        private BigDecimal amount;

        private Double rate;

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public Double getRate() { return rate; }
        public void setRate(Double rate) { this.rate = rate; }
    }

    public static class MillSource {

        private Date event;

        public Date getEvent() { return event; }
        public void setEvent(Date event) { this.event = event; }
    }

    public static class MillTarget {

        private Date event;

        public Date getEvent() { return event; }
        public void setEvent(Date event) { this.event = event; }
    }

    public static class StringEventTarget {

        private String event;

        public String getEvent() { return event; }
        public void setEvent(String event) { this.event = event; }
    }

    public static class RenderTarget {

        private String holiday;

        public String getHoliday() { return holiday; }
        public void setHoliday(String holiday) { this.holiday = holiday; }
    }
}