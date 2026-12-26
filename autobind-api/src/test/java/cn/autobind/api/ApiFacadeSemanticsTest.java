package cn.autobind.api;

import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * API 层门面方法测试：batch 批量、when 条件、convertAsync 异步、create 流式构建器、
 * safeConvert/deepConvert 语义、convertToXxx 便捷方法。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>batch：一次源转多目标，结果按 key 聚合</li>
 * <li>when：条件成立/不成立分别走 from/otherwise</li>
 * <li>convertAsync：异步转换返回 CompletableFuture</li>
 * <li>create()：流式构建器配置后转换</li>
 * <li>safeConvert：失败返回 Result 不抛异常（failFast 关闭）</li>
 * <li>convertToLong/Integer/Double 等便捷方法默认 failFast</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ApiFacadeSemanticsTest {

    public static class Src {
        private String name;
        private int age;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }
    }

    public static class TgtA {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public static class TgtB {
        private Integer age;

        public Integer getAge() {
            return age;
        }

        public void setAge(Integer age) {
            this.age = age;
        }
    }

    private static Src source() {
        Src src = new Src();
        src.setName("x");
        src.setAge(25);
        return src;
    }

    // ==================== batch 批量转换 ====================

    @Test
    public void testBatchMultipleTargets() {
        // 一次源转多目标：结果按 resultKey 聚合
        Result<Map<String, Object>> batch = AutoBind.batch().from(source())
                .to("a", TgtA.class).to("b", TgtB.class).execute();
        Assert.assertTrue(batch.success());
        Map<String, Object> results = batch.instance();
        Assert.assertEquals(2, results.size());
        Assert.assertEquals("x", ((TgtA) results.get("a")).getName());
        Assert.assertEquals(Integer.valueOf(25), ((TgtB) results.get("b")).getAge());
    }

    @Test
    public void testBatchSingleTarget() {
        // 单目标批量：聚合 Map 单键
        Result<Map<String, Object>> batch = AutoBind.batch().from(source()).to("only", TgtA.class).execute();
        Assert.assertTrue(batch.success());
        Assert.assertEquals(1, batch.instance().size());
        Assert.assertNotNull(batch.instance().get("only"));
    }

    // ==================== when 条件转换 ====================

    @Test
    public void testWhenConditionTrueUsesFrom() {
        // 条件成立：走 from 源
        Result<TgtA> result = AutoBind.when(true).from(source()).to(TgtA.class).otherwise(source(), TgtA.class);
        Assert.assertTrue(result.success());
        Assert.assertEquals("x", result.instance().getName());
    }

    @Test
    public void testWhenConditionFalseUsesOtherwise() {
        // 条件不成立：走 otherwise 源
        Src alt = new Src();
        alt.setName("alt");
        alt.setAge(30);
        Result<TgtA> result = AutoBind.when(false).from(source()).to(TgtA.class).otherwise(alt, TgtA.class);
        Assert.assertTrue(result.success());
        Assert.assertEquals("alt", result.instance().getName());
    }

    // ==================== convertAsync 异步转换 ====================

    @Test
    public void testConvertAsync() throws Exception {
        // 异步转换：返回 Result<CompletableFuture<T>>
        Result<CompletableFuture<TgtA>> async = AutoBind.convertAsync(source(), TgtA.class);
        Assert.assertTrue(async.success());
        TgtA value = async.instance().get();
        Assert.assertNotNull(value);
        Assert.assertEquals("x", value.getName());
    }

    // ==================== create() 流式构建器 ====================

    @Test
    public void testCreateBuilderConvert() {
        // 流式构建器：配置后转换
        TgtA built = AutoBind.create().convert(source(), TgtA.class);
        Assert.assertNotNull(built);
        Assert.assertEquals("x", built.getName());
    }

    @Test
    public void testCreateBuilderConfigFluent() {
        // 流式配置链：dateFormat/scale/deepSeek 可链式设置
        AutoBindBuilder builder = AutoBind.create()
                .dateFormat("yyyy-MM-dd")
                .scale(2)
                .deepSeek(true);
        Assert.assertNotNull(builder);
        TgtA built = builder.convert(source(), TgtA.class);
        Assert.assertNotNull(built);
    }

    @Test
    public void testCreateBuilderFailFast() {
        // failFast(true)：转换失败抛异常
        AutoBindBuilder builder = AutoBind.create();
        builder.failFast(true);
        // 有效转换仍正常
        Assert.assertNotNull(builder.convert(source(), TgtA.class));
    }

    // ==================== safeConvert 语义 ====================

    @Test
    public void testSafeConvertSuccess() {
        // safeConvert 成功路径：返回 success Result
        Result<TgtA> result = AutoBind.safeConvert(source(), TgtA.class);
        Assert.assertTrue(result.success());
        Assert.assertEquals("x", result.instance().getName());
    }

    @Test
    public void testSafeConvertNullSource() {
        // safeConvert null 源：JavaBeanConverter 对 null 源实例化空目标（不抛异常）
        Result<TgtA> result = AutoBind.safeConvert(null, TgtA.class);
        Assert.assertTrue(result.success());
        // bean 目标：null 源返回新建空实例（字段为默认值）
        Assert.assertNotNull(result.instance());
        Assert.assertNull(result.instance().getName());
    }

    // ==================== convertToXxx 便捷方法 ====================

    @Test
    public void testConvertToPrimitiveConvenience() {
        // 便捷方法默认 failFast：有效输入正常转换
        Assert.assertEquals(Long.valueOf(42L), AutoBind.convertToLong("42"));
        Assert.assertEquals(Integer.valueOf(42), AutoBind.convertToInteger("42"));
        Assert.assertEquals(Double.valueOf(17.39), AutoBind.convertToDouble("17.39"));
        Assert.assertEquals(Float.valueOf(17.39f), AutoBind.convertToFloat("17.39"));
    }

    @Test(expected = cn.autobind.core.exception.ConvertException.class)
    public void testConvertToLongInvalidThrows() {
        // 便捷方法默认 failFast：无效输入抛 ConvertException
        AutoBind.convertToLong("not-a-number");
    }

    // ==================== convertToList / convertToArray ====================

    @Test
    public void testConvertToListConvenience() {
        // convertToList：无泛型信息时元素为 Object
        java.util.List<Object> list = AutoBind.convertToList(new int[]{1, 2, 3});
        Assert.assertNotNull(list);
        Assert.assertEquals(3, list.size());
    }

    @Test
    public void testConvertToArrayConvenience() {
        // convertToArray：数组源转 Object[]
        Object[] array = AutoBind.convertToArray(new java.util.ArrayList<>(java.util.Arrays.asList("a", "b")));
        Assert.assertNotNull(array);
        Assert.assertEquals(2, array.length);
    }
}