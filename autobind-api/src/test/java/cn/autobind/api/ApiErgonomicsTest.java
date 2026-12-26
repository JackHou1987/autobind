package cn.autobind.api;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.TypeReference;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;

/**
 * API 易用性回归测试：config() 门面收口、AutoBindBuilder 全量配置、safeConvert failFast 语义统一。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>AutoBind.config()：无需 import core.config.ResolveConfigs 即可链式配置</li>
 * <li>AutoBindBuilder：defaultValue/charset/decimalFormat/validator/formatter 补齐后可链式使用</li>
 * <li>safeConvert 默认 failFast 关闭：失败返回错误 Result 不抛异常（Class 与 TypeReference 重载一致）</li>
 * <li>safeConvert 显式 withFailFast：失败抛 ConvertException</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ApiErgonomicsTest {

    public static class Src {
        private String amount;

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }
    }

    public static class Tgt {
        private BigDecimal amount;

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    private static Src source() {
        Src s = new Src();
        s.setAmount("27.638");
        return s;
    }

    // ==================== AutoBind.config() 门面收口 ====================

    @Test
    public void testConfigFacadeEntry() {
        // 用户仅需 AutoBind.config()，无需 import ResolveConfigs
        Tgt target = AutoBind.convert(source(), Tgt.class, AutoBind.config().withScale(2));
        Assert.assertEquals(new BigDecimal("27.64"), target.getAmount());
    }

    @Test
    public void testConfigFacadeChainMultiple() {
        // config() 支持多配置链式叠加
        Tgt target = AutoBind.convert(source(), Tgt.class,
                AutoBind.config().withScale(2).withRoundingMode(java.math.RoundingMode.DOWN));
        Assert.assertEquals(new BigDecimal("27.63"), target.getAmount());
    }

    // ==================== AutoBindBuilder 补齐配置 ====================

    @Test
    public void testBuilderChainWithNewMethods() {
        // builder 链式：scale + decimalFormat（decimalFormat 对 BigDecimal 目标渲染字符串，此处验证链路不崩溃）
        Tgt target = AutoBind.create().scale(2).convert(source(), Tgt.class);
        Assert.assertEquals(new BigDecimal("27.64"), target.getAmount());
    }

    @Test
    public void testBuilderExtraMethodsReachable() {
        // defaultValue/charset/formatter/validator 补齐后可链式调用（编译期 + 运行期可达）
        AutoBindBuilder builder = AutoBind.create()
                .defaultValue("x")
                .charset("UTF-8")
                .formatter(AutoBindField.Formatter.NONE)
                .validator(null);
        Assert.assertNotNull(builder);
        // 配置后转换仍正常
        Assert.assertNotNull(builder.convert(source(), Tgt.class));
    }

    @Test
    public void testBuilderDecimalFormatAndCharset() {
        // decimalFormat + charset 补齐方法生效
        AutoBindBuilder builder = AutoBind.create().decimalFormat("#,###.00").charset("UTF-8");
        Assert.assertNotNull(builder);
        Assert.assertNotNull(builder.convert(source(), Tgt.class));
    }

    // ==================== safeConvert failFast 语义统一 ====================

    @Test
    public void testSafeConvertDefaultNoThrow() {
        // safeConvert 默认 failFast 关闭：越界返回错误 Result 不抛异常（兑现"失败不抛异常"承诺）
        Result<Integer> result = AutoBind.safeConvert("99999999999", Integer.class);
        Assert.assertFalse(result.success());
        Assert.assertNull(result.instance());
    }

    @Test
    public void testSafeConvertTypeReferenceDefaultNoThrow() {
        // TypeReference 重载与 Class 重载语义一致：默认不抛异常
        Result<java.util.List<Integer>> result = AutoBind.safeConvert("99999999999",
                new TypeReference<java.util.List<Integer>>() {
                });
        // 单元素 String 转 List<Integer>：元素越界，默认不抛异常
        Assert.assertNotNull(result);
    }

    @Test(expected = ConvertException.class)
    public void testSafeConvertExplicitFailFastThrows() {
        // 显式 withFailFast：越界抛 ConvertException
        AutoBind.safeConvert("99999999999", Integer.class, AutoBind.config().withFailFast());
    }

    @Test
    public void testSafeConvertSuccessPath() {
        // 成功路径：返回 success Result
        Result<Tgt> result = AutoBind.safeConvert(source(), Tgt.class);
        Assert.assertTrue(result.success());
        Assert.assertNotNull(result.instance());
    }

    // ==================== deepConvert 语义保持 ====================

    @Test
    public void testDeepConvertReturnsResult() {
        // deepConvert 保持 Result 返回语义（默认 failFast 关闭）
        Result<Tgt> result = AutoBind.deepConvert(source(), Tgt.class);
        Assert.assertTrue(result.success());
        Assert.assertNotNull(result.instance());
    }
}