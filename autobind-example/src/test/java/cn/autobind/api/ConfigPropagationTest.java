package cn.autobind.api;

import cn.autobind.api.pojo.basic.SourceDeep;
import cn.autobind.api.pojo.basic.TargetDeep;
import cn.autobind.core.AutoBindField;
import cn.autobind.core.TypeReference;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局配置传导与修复回归验证：
 * 全局 dateFormat/scale/roundingMode/decimalFormat/defaultValue/deepSeek/failFast/customConverter
 * 传导到 bean 字段级转换、source 侧注解渲染、配置间 mapper 缓存隔离
 *
 * @author houqq
 * @version 1.0.0
 */
public class ConfigPropagationTest {

    private static Date parse(String pattern, String text) {
        try {
            return new SimpleDateFormat(pattern).parse(text);
        } catch (ParseException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Date dateWithMillis() {
        Date date = parse("yyyy-MM-dd HH:mm:ss", "2026-05-15 12:34:56");
        return new Date(date.getTime() + 123);
    }

    private static CfgSource fullSource() {
        CfgSource source = new CfgSource();
        source.setBirthday(parse("yyyy-MM-dd HH:mm:ss", "2026-05-15 12:34:56"));
        source.setAmount("27.638");
        source.setCode("42");
        source.setSrcDate(parse("yyyy-MM-dd HH:mm:ss", "2026-05-15 12:34:56"));
        source.setSrcAmount(new BigDecimal("27.638"));
        source.setSrcDecimal(new BigDecimal("36978.69"));
        source.setPlainDecimal(new BigDecimal("36978.69"));
        source.setSrcPlainDate(dateWithMillis());
        source.setMsDate(dateWithMillis());
        source.setFmtDate(parse("yyyy-MM-dd HH:mm:ss", "2026-05-15 12:34:56"));
        return source;
    }

    // ==================== 全局 dateFormat 与注解优先级 ====================

    @Test
    public void testGlobalDateFormatAndAnnotationPrecedence() {
        CfgSource source = fullSource();
        CfgTarget target = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        // 无注解字段：全局 dateFormat 生效
        Assert.assertEquals("2026-05-15", target.getBirthday());
        // target 侧注解（yyyy/MM/dd）优先于全局配置
        Assert.assertEquals("2026/05/15", target.getFmtDate());
    }

    // ==================== 全局 scale / roundingMode ====================

    @Test
    public void testGlobalScaleWithRoundingMode() {
        CfgSource source = fullSource();
        source.setAmount("27.639");
        CfgTarget target = AutoBind.convert(source, CfgTarget.class,
                ResolveConfigs.defaultConfig().withScale(2).withRoundingMode(java.math.RoundingMode.DOWN));
        Assert.assertEquals(new BigDecimal("27.63"), target.getAmount());
    }

    @Test
    public void testGlobalScaleRoundingModeFallback() {
        CfgSource source = fullSource();
        // 仅设置 scale 不设置 roundingMode：回落 HALF_UP（空值防护回归）
        CfgTarget target = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withScale(2));
        Assert.assertEquals(new BigDecimal("27.64"), target.getAmount());
    }

    // ==================== 全局 decimalFormat / defaultValue ====================

    @Test
    public void testGlobalDecimalFormat() {
        CfgSource source = fullSource();
        CfgTarget target = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withDecimalFormat("#,###.00"));
        Assert.assertEquals("36,978.69", target.getPlainDecimal());
    }

    @Test
    public void testGlobalDefaultValue() {
        CfgSource source = fullSource();
        source.setBadCode("7");
        // 源中无 desc 值：全局 defaultValue 兜底
        CfgTarget target = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withDefaultValue("N/A"));
        Assert.assertEquals("N/A", target.getDesc());
    }

    // ==================== source 侧注解渲染 ====================

    @Test
    public void testSourceSideAnnotationRendering() {
        CfgSource source = fullSource();
        CfgTarget target = AutoBind.convert(source, CfgTarget.class);
        // source 侧 dateFormat 注解：Date → "yyyy/MM/dd" 字符串
        Assert.assertEquals("2026/05/15", target.getSrcDate());
        // source 侧 scale 注解：BigDecimal 27.638 → 27.64 → String
        Assert.assertEquals("27.64", target.getSrcAmount());
        // source 侧 decimalFormat 注解：BigDecimal → 格式化字符串
        Assert.assertEquals("36,978.69", target.getSrcDecimal());
    }

    @Test
    public void testSourceSidePlainAnnotationKeepsMillis() {
        CfgSource source = fullSource();
        Date millisDate = dateWithMillis();
        source.setSrcPlainDate(millisDate);
        source.setMsDate(millisDate);
        CfgTarget target = AutoBind.convert(source, CfgTarget.class);
        // 裸 @AutoBindField（dateFormat 为默认值）不触发渲染，Date→Date 直传保留毫秒
        Assert.assertEquals(millisDate.getTime(), target.getSrcPlainDate().getTime());
        // 无注解字段同样保留毫秒
        Assert.assertEquals(millisDate.getTime(), target.getMsDate().getTime());
    }

    // ==================== failFast 传导 ====================

    @Test
    public void testFailFastPropagation() {
        CfgSource source = fullSource();
        source.setBadCode("abc");
        // 安全模式：返回失败 Result，错误信息携带字段名
        Result<CfgTarget> result = AutoBind.safeConvert(source, CfgTarget.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
        Assert.assertTrue(result.resultMsg().contains("badCode"));
        // failFast：抛出 ConvertException
        try {
            AutoBind.safeConvert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withFailFast());
            Assert.fail("should throw ConvertException");
        } catch (ConvertException expected) {
            // 预期内
        }
        // 普通 convert：静默返回部分绑定结果，失败字段为 null
        CfgTarget partial = AutoBind.convert(source, CfgTarget.class);
        Assert.assertNotNull(partial);
        Assert.assertEquals(Integer.valueOf(42), partial.getCode());
        Assert.assertNull(partial.getBadCode());
    }

    // ==================== 配置间 mapper 缓存隔离（配置指纹回归） ====================

    @Test
    public void testConfigCacheIsolation() {
        CfgSource source = fullSource();
        CfgTarget first = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy/MM/dd"));
        Assert.assertEquals("2026/05/15", first.getBirthday());
        // 不同配置值：不得复用前一配置的 mapper
        CfgTarget second = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy_MM_dd"));
        Assert.assertEquals("2026_05_15", second.getBirthday());
        // 交替使用：各自配置始终生效
        CfgTarget third = AutoBind.convert(source, CfgTarget.class, ResolveConfigs.defaultConfig().withDateFormat("yyyy/MM/dd"));
        Assert.assertEquals("2026/05/15", third.getBirthday());
    }

    // ==================== deepSeek 传导 ====================

    @Test
    public void testDeepSeekPropagation() {
        Map<String, Object> childMap = new HashMap<>();
        childMap.put("mapKey", "mapKey");
        Map<String, Object> nestedMap = new HashMap<>();
        nestedMap.put("key", childMap);
        Map<String, Object> objectMap = new HashMap<>();
        objectMap.put("mapKey", "objectKey");
        SourceDeep deep = new SourceDeep();
        cn.autobind.api.pojo.basic.Source inner = new cn.autobind.api.pojo.basic.Source(1L, "张三", 25);
        inner.setMapKey("sourceKey");
        deep.setSource(inner);
        deep.setMap(nestedMap);
        deep.setObject(objectMap);
        // 开启 deepSeek：顶层缺失的字段向嵌套结构查找
        TargetDeep withDeepSeek = AutoBind.convert(deep, TargetDeep.class, ResolveConfigs.defaultConfig().withDeepSeek());
        Assert.assertNotNull(withDeepSeek);
        Assert.assertEquals(Integer.valueOf(25), withDeepSeek.getAge());
        Assert.assertEquals("张三", withDeepSeek.getName());
        // 未开启 deepSeek：不做嵌套查找
        TargetDeep withoutDeepSeek = AutoBind.convert(deep, TargetDeep.class, ResolveConfigs.defaultConfig());
        Assert.assertNull(withoutDeepSeek.getAge());
        Assert.assertNull(withoutDeepSeek.getName());
    }

    // ==================== customConverter ====================

    @Test
    public void testCustomConverterTopLevel() {
        String result = AutoBind.convert("abc", String.class, ResolveConfigs.defaultConfig().withCustomConverter(Upper.class));
        Assert.assertEquals("ABC", result);
    }

    public static class Upper implements Converter<String, String> {

        @Override
        public String convert(String source) {
            return source.toUpperCase();
        }
    }

    // ==================== 测试 POJO ====================

    public static class CfgSource {

        private Date birthday;

        private String amount;

        private String code;

        private String badCode;

        @AutoBindField(dateFormat = "yyyy/MM/dd")
        private Date srcDate;

        @AutoBindField(scale = 2)
        private BigDecimal srcAmount;

        @AutoBindField(decimalFormat = "#,###.00")
        private BigDecimal srcDecimal;

        private BigDecimal plainDecimal;

        @AutoBindField
        private Date srcPlainDate;

        private Date msDate;

        private Date fmtDate;

        public Date getBirthday() {
            return birthday;
        }

        public void setBirthday(Date birthday) {
            this.birthday = birthday;
        }

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getBadCode() {
            return badCode;
        }

        public void setBadCode(String badCode) {
            this.badCode = badCode;
        }

        public Date getSrcDate() {
            return srcDate;
        }

        public void setSrcDate(Date srcDate) {
            this.srcDate = srcDate;
        }

        public BigDecimal getSrcAmount() {
            return srcAmount;
        }

        public void setSrcAmount(BigDecimal srcAmount) {
            this.srcAmount = srcAmount;
        }

        public BigDecimal getSrcDecimal() {
            return srcDecimal;
        }

        public void setSrcDecimal(BigDecimal srcDecimal) {
            this.srcDecimal = srcDecimal;
        }

        public BigDecimal getPlainDecimal() {
            return plainDecimal;
        }

        public void setPlainDecimal(BigDecimal plainDecimal) {
            this.plainDecimal = plainDecimal;
        }

        public Date getSrcPlainDate() {
            return srcPlainDate;
        }

        public void setSrcPlainDate(Date srcPlainDate) {
            this.srcPlainDate = srcPlainDate;
        }

        public Date getMsDate() {
            return msDate;
        }

        public void setMsDate(Date msDate) {
            this.msDate = msDate;
        }

        public Date getFmtDate() {
            return fmtDate;
        }

        public void setFmtDate(Date fmtDate) {
            this.fmtDate = fmtDate;
        }
    }

    public static class CfgTarget {

        private String birthday;

        private BigDecimal amount;

        private Integer code;

        private Integer badCode;

        private String srcDate;

        private String srcAmount;

        private String srcDecimal;

        private String plainDecimal;

        private Date srcPlainDate;

        private Date msDate;

        @AutoBindField(dateFormat = "yyyy/MM/dd")
        private String fmtDate;

        private String desc;

        private String name;

        public String getBirthday() {
            return birthday;
        }

        public void setBirthday(String birthday) {
            this.birthday = birthday;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }

        public Integer getCode() {
            return code;
        }

        public void setCode(Integer code) {
            this.code = code;
        }

        public Integer getBadCode() {
            return badCode;
        }

        public void setBadCode(Integer badCode) {
            this.badCode = badCode;
        }

        public String getSrcDate() {
            return srcDate;
        }

        public void setSrcDate(String srcDate) {
            this.srcDate = srcDate;
        }

        public String getSrcAmount() {
            return srcAmount;
        }

        public void setSrcAmount(String srcAmount) {
            this.srcAmount = srcAmount;
        }

        public String getSrcDecimal() {
            return srcDecimal;
        }

        public void setSrcDecimal(String srcDecimal) {
            this.srcDecimal = srcDecimal;
        }

        public String getPlainDecimal() {
            return plainDecimal;
        }

        public void setPlainDecimal(String plainDecimal) {
            this.plainDecimal = plainDecimal;
        }

        public Date getSrcPlainDate() {
            return srcPlainDate;
        }

        public void setSrcPlainDate(Date srcPlainDate) {
            this.srcPlainDate = srcPlainDate;
        }

        public Date getMsDate() {
            return msDate;
        }

        public void setMsDate(Date msDate) {
            this.msDate = msDate;
        }

        public String getFmtDate() {
            return fmtDate;
        }

        public void setFmtDate(String fmtDate) {
            this.fmtDate = fmtDate;
        }

        public String getDesc() {
            return desc;
        }

        public void setDesc(String desc) {
            this.desc = desc;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}