package cn.autobind.api;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.Converter;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;

/**
 * 配置层 with* 语义测试：链式合并、开关幂等、字段注解优先级、自定义转换器。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>with* 链式叠加：scale/roundingMode/dateFormat 多配置共存</li>
 * <li>开关语义：withValidation/withoutValidation 可逆、withFailFast 幂等</li>
 * <li>withCustomConverter(null/Void) 不置入转换器</li>
 * <li>字段注解 scale 优先于全局 scale（同名字段映射）</li>
 * <li>无注解字段走全局配置</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ConfigWithSemanticsTest {

    // ==================== with* 链式叠加 ====================

    @Test
    public void testWithChainAccumulatesConfigs() {
        // 多个 with* 链式调用：各配置独立叠加，互不覆盖
        ResolveConfig config = ResolveConfigs.defaultConfig()
                .withScale(2)
                .withRoundingMode(RoundingMode.HALF_UP)
                .withDateFormat("yyyy-MM-dd");
        Assert.assertEquals(2, config.scale());
        Assert.assertEquals(RoundingMode.HALF_UP, config.roundingMode());
        Assert.assertEquals("yyyy-MM-dd", config.dateFormat());
        // 未设置的配置保持默认
        Assert.assertFalse(config.failFast());
        Assert.assertFalse(config.validationEnable());
    }

    @Test
    public void testWithChainOrderIndependent() {
        // 链式顺序无关：不同顺序设置相同值结果一致
        ResolveConfig a = ResolveConfigs.defaultConfig().withScale(3).withDateFormat("MM-dd");
        ResolveConfig b = ResolveConfigs.defaultConfig().withDateFormat("MM-dd").withScale(3);
        Assert.assertEquals(a.scale(), b.scale());
        Assert.assertEquals(a.dateFormat(), b.dateFormat());
    }

    // ==================== 开关语义 ====================

    @Test
    public void testValidationToggleReversible() {
        // withValidation 开启，withoutValidation 关闭：可逆开关
        ResolveConfig on = ResolveConfigs.defaultConfig().withValidation();
        Assert.assertTrue(on.validationEnable());
        ResolveConfig off = on.withoutValidation();
        Assert.assertFalse(off.validationEnable());
    }

    @Test
    public void testWithFailFastIdempotent() {
        // withFailFast 幂等：多次调用结果一致
        ResolveConfig config = ResolveConfigs.defaultConfig().withFailFast().withFailFast();
        Assert.assertTrue(config.failFast());
    }

    @Test
    public void testDefaultConfigFailFastOff() {
        // defaultConfig 默认 failFast 关闭（safeConvert 返回 Result 不抛异常的基础）
        Assert.assertFalse(ResolveConfigs.defaultConfig().failFast());
    }

    // ==================== withCustomConverter 语义 ====================

    @Test
    public void testWithCustomConverterNullKeepsNull() {
        // withCustomConverter(null)：不置入转换器，customConverter() 返回 null
        ResolveConfig config = ResolveConfigs.defaultConfig()
                .withCustomConverter((Class<? extends Converter<?, ?>>) null);
        Assert.assertNull(config.customConverter());
    }

    @Test
    public void testWithCustomConverterVoidKeepsNull() {
        // withCustomConverter(Void.class)：Void 视为无转换器
        ResolveConfig config = ResolveConfigs.defaultConfig().withCustomConverter(Void.class);
        Assert.assertNull(config.customConverter());
    }

    // ==================== 字段注解优先级（同名字段映射） ====================

    /**
     * 源 bean：amount 字段与目标同名，触发字段级转换。
     * String 源类型：字段注解 scale 在 source 侧渲染阶段应用（String→BigDecimal 转换前）
     */
    public static class AmountSource {
        private String amount;

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }
    }

    /**
     * 目标 bean：amount 带 @AutoBindField(scale=2)，plain 无注解走全局
     */
    public static class AmountTarget {
        @AutoBindField(scale = 2)
        private BigDecimal amount;

        private BigDecimal plain;

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }

        public BigDecimal getPlain() {
            return plain;
        }

        public void setPlain(BigDecimal plain) {
            this.plain = plain;
        }
    }

    @Test
    public void testFieldAnnotationScalePrecedence() {
        // 字段注解 scale=2 生效：String 源 "27.638" → BigDecimal 27.64（source 侧渲染应用注解 scale）
        AmountSource source = new AmountSource();
        source.setAmount("27.638");
        AmountTarget target = AutoBind.convert(source, AmountTarget.class,
                ResolveConfigs.defaultConfig().withScale(5));
        Assert.assertEquals(new BigDecimal("27.64"), target.getAmount());
    }

    @Test
    public void testStringSourceScaleBoundary() {
        // String 源 + 全局 scale=2（无字段注解覆盖时）：source 侧渲染应用全局 scale
        // 用无注解目标字段验证全局 scale 对 String 源的渲染路径
        GlobalScaleSource source = new GlobalScaleSource();
        source.setAmount("27.638");
        GlobalScaleTarget target = AutoBind.convert(source, GlobalScaleTarget.class,
                ResolveConfigs.defaultConfig().withScale(2));
        Assert.assertEquals(new BigDecimal("27.64"), target.getAmount());
    }

    /**
     * 源 bean：String amount（无字段注解，走全局配置渲染）
     */
    public static class GlobalScaleSource {
        private String amount;

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }
    }

    /**
     * 目标 bean：amount 无注解，BigDecimal 类型（全局 scale 渲染生效）
     */
    public static class GlobalScaleTarget {
        private BigDecimal amount;

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    // ==================== withDefaultValue 语义 ====================

    public static class DefaultSource {
        private String code;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }
    }

    public static class DefaultTarget {
        private String code;
        private String fallback;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getFallback() {
            return fallback;
        }

        public void setFallback(String fallback) {
            this.fallback = fallback;
        }
    }

    @Test
    public void testWithDefaultValueAppliesToMissingField() {
        // withDefaultValue：目标缺失字段用默认值兜底
        DefaultSource source = new DefaultSource();
        source.setCode("42");
        DefaultTarget target = AutoBind.convert(source, DefaultTarget.class,
                ResolveConfigs.defaultConfig().withDefaultValue("N/A"));
        Assert.assertEquals("42", target.getCode());
        Assert.assertEquals("N/A", target.getFallback());
    }
}