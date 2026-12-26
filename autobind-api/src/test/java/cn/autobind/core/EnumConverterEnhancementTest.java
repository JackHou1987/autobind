package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.exception.ConvertException;
import org.junit.Assert;
import org.junit.Test;

/**
 * EnumConverter 语义增强回归测试：序号转换、忽略大小写匹配、defaultValue 兜底
 *
 * @author houqq
 * @version 1.0.0
 */
public class EnumConverterEnhancementTest {

    public enum Status {
        ACTIVE, INACTIVE
    }

    // ==================== 序号转换 ====================

    @Test
    public void testNumberToEnumByOrdinal() {
        // README 宣称的"按序号"能力此前未实现，Number 源直接报错
        Assert.assertEquals(Status.ACTIVE, AutoBind.convert(0, Status.class));
        Assert.assertEquals(Status.INACTIVE, AutoBind.convert(1, Status.class));
        Assert.assertEquals(Status.ACTIVE, AutoBind.convert(0L, Status.class));
        Assert.assertEquals(Status.INACTIVE, AutoBind.convert(1L, Status.class));
        // convertToEnum 带 failFast 语义
        Assert.assertEquals(Status.INACTIVE, AutoBind.convertToEnum(1, Status.class));
    }

    @Test(expected = ConvertException.class)
    public void testOrdinalOutOfRangeFails() {
        AutoBind.convertToEnum(2, Status.class);
    }

    @Test(expected = ConvertException.class)
    public void testNegativeOrdinalFails() {
        AutoBind.convertToEnum(-1, Status.class);
    }

    // ==================== 大小写兜底 ====================

    @Test
    public void testCaseInsensitiveMatch() {
        Assert.assertEquals(Status.ACTIVE, AutoBind.convert("active", Status.class));
        Assert.assertEquals(Status.INACTIVE, AutoBind.convert("inActive", Status.class));
    }

    @Test
    public void testExactMatchStillWins() {
        // 精确匹配优先级最高，行为与原实现一致
        Assert.assertEquals(Status.ACTIVE, AutoBind.convert("ACTIVE", Status.class));
        Assert.assertEquals(Status.INACTIVE, AutoBind.convertToEnum("INACTIVE", Status.class));
    }

    // ==================== defaultValue 兜底 ====================

    @Test
    public void testDefaultValueFallbackByName() {
        // 无匹配名称时用 defaultValue 兜底（按名称定位）
        Status status = AutoBind.convert("UNKNOWN", Status.class,
                ResolveConfigs.defaultConfig().withDefaultValue("INACTIVE"));
        Assert.assertEquals(Status.INACTIVE, status);
    }

    @Test
    public void testDefaultValueFallbackByOrdinal() {
        // defaultValue 为数字时按序号定位
        Status status = AutoBind.convert("UNKNOWN", Status.class,
                ResolveConfigs.defaultConfig().withDefaultValue("0"));
        Assert.assertEquals(Status.ACTIVE, status);
    }

    @Test
    public void testNullSourceWithDefaultValue() {
        // null 源走 defaultValue（上层入口原有语义回归验证）
        Status status = AutoBind.convert(null, Status.class,
                ResolveConfigs.defaultConfig().withDefaultValue("ACTIVE"));
        Assert.assertEquals(Status.ACTIVE, status);
    }

    @Test
    public void testNoMatchNoDefaultFails() {
        // 无匹配且无 defaultValue 时保持失败语义
        cn.autobind.core.result.Result<Status> result =
                AutoBind.safeConvert("UNKNOWN", Status.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
    }

    // ==================== 名称匹配原有行为回归 ====================

    @Test
    public void testNameMatchUnchanged() {
        Assert.assertEquals(Status.ACTIVE, AutoBind.convertToEnum("ACTIVE", Status.class));
        Assert.assertEquals("ACTIVE", AutoBind.convertToString(Status.ACTIVE));
    }
}
