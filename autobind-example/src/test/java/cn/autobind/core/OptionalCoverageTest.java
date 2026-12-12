package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

import java.util.Optional;

/**
 * Optional 家族转换全量覆盖：
 * TypeReference 元素类型解析、bean 字段级 Optional、Optional 源解包、
 * 裸类型透传与 bean→bean 直接路径下的容器语义
 *
 * @author houqq
 * @version 1.0.0
 */
public class OptionalCoverageTest {

    // ==================== TypeReference 泛型解析 ====================

    @Test
    public void testTypeReferenceElementConversion() {
        Assert.assertEquals(Optional.of(123), AutoBind.convert("123", new TypeReference<Optional<Integer>>() {}));
        Assert.assertEquals(Optional.of(45L), AutoBind.convert("45", new TypeReference<Optional<Long>>() {}));
        Assert.assertEquals(Optional.of(true), AutoBind.convert("true", new TypeReference<Optional<Boolean>>() {}));
        // null 源 → Optional.empty
        Assert.assertEquals(Optional.empty(), AutoBind.convert(null, new TypeReference<Optional<Integer>>() {}));
        // 空字符串源：元素类型感知转换器对空串返回 null → Optional.empty
        Assert.assertEquals(Optional.empty(), AutoBind.convert("", new TypeReference<Optional<Integer>>() {}));
    }

    @Test
    public void testBareOptionalPassthrough() {
        // 裸 Optional.class 无泛型信息：源透传
        Assert.assertEquals(Optional.of("hello"), AutoBind.convert("hello", Optional.class));
        // null 源 → Optional.empty
        Assert.assertEquals(Optional.empty(), AutoBind.convert(null, Optional.class));
        // Optional 源 → 裸 Optional 目标：透传保持容器
        Assert.assertEquals(Optional.of("hello"), AutoBind.convert(Optional.of("hello"), Optional.class));
    }

    // ==================== Optional 源解包 ====================

    @Test
    public void testOptionalSourceUnwrapToScalar() {
        // Optional 源 → 标量目标：解包后转换
        Assert.assertEquals("7", AutoBind.convert(Optional.of("7"), String.class));
        Assert.assertEquals(Integer.valueOf(7), AutoBind.convert(Optional.of(7), Integer.class));
        Assert.assertEquals(Long.valueOf(7L), AutoBind.convert(Optional.of("7"), Long.class));
        // empty 源 → 包装类型目标：null
        Assert.assertNull(AutoBind.convert(Optional.empty(), String.class));
        Assert.assertNull(AutoBind.convert(Optional.empty(), Integer.class));
        // 非 failFast 下 empty 源安全
        Result<String> result = AutoBind.safeConvert(Optional.empty(), String.class, ResolveConfigs.defaultConfig());
        Assert.assertTrue(result.success());
        Assert.assertNull(result.instance());
    }

    @Test
    public void testOptionalSourceToOptionalTarget() {
        // Optional 源 → Optional 目标：解包后按目标元素类型转换，保持容器语义
        Assert.assertEquals(Optional.of(7), AutoBind.convert(Optional.of("7"), new TypeReference<Optional<Integer>>() {}));
        // empty 源 → Optional 目标：Optional.empty
        Assert.assertEquals(Optional.empty(), AutoBind.convert(Optional.empty(), new TypeReference<Optional<Integer>>() {}));
    }

    // ==================== bean 字段级 Optional ====================

    @Test
    public void testBeanFieldOptionalConversion() {
        OptSource source = new OptSource();
        source.setName("abc");
        source.setAge(42);
        OptTarget target = AutoBind.convert(source, OptTarget.class);
        // 字段泛型元素类型解析：String → Optional<String> 透传，Integer → Optional<Integer> 类型感知
        Assert.assertEquals(Optional.of("abc"), target.getName());
        Assert.assertEquals(Optional.of(42), target.getAge());
        // 源字段为 null → Optional.empty
        OptSource nullSource = new OptSource();
        OptTarget nullTarget = AutoBind.convert(nullSource, OptTarget.class);
        Assert.assertEquals(Optional.empty(), nullTarget.getName());
        Assert.assertEquals(Optional.empty(), nullTarget.getAge());
    }

    @Test
    public void testBeanFieldOptionalElementConversion() {
        // Optional<String> 源字段 → Optional<Integer> 目标字段：元素类型转换
        OptStrSource source = new OptStrSource();
        source.setVal(Optional.of("123"));
        OptIntTarget target = AutoBind.convert(source, OptIntTarget.class);
        Assert.assertEquals(Optional.of(123), target.getVal());
        // 元素类型不匹配（"abc" → Integer）：非 failFast 记录错误跳过字段，不崩溃
        OptStrSource badSource = new OptStrSource();
        badSource.setVal(Optional.of("abc"));
        Result<OptIntTarget> result = AutoBind.safeConvert(badSource, OptIntTarget.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
    }

    @Test
    public void testBeanToMapWithOptionalField() {
        // bean → Map：源字段为普通类型，map 值透传原值（Optional 容器在 map 路径不做元素级转换）
        OptSource source = new OptSource();
        source.setName("abc");
        source.setAge(42);
        java.util.Map<String, Object> map = AutoBind.beanToMap(source);
        Assert.assertEquals("abc", map.get("name"));
        Assert.assertEquals(Integer.valueOf(42), map.get("age"));
        // Map → bean：目标 Optional 字段按泛型元素类型还原
        OptTarget target = AutoBind.mapToBean(map, OptTarget.class);
        Assert.assertEquals(Optional.of("abc"), target.getName());
        Assert.assertEquals(Optional.of(42), target.getAge());
    }

    // ==================== 测试 POJO ====================

    public static class OptSource {
        private String name;
        private Integer age;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getAge() {
            return age;
        }

        public void setAge(Integer age) {
            this.age = age;
        }
    }

    public static class OptTarget {
        private Optional<String> name;
        private Optional<Integer> age;

        public Optional<String> getName() {
            return name;
        }

        public void setName(Optional<String> name) {
            this.name = name;
        }

        public Optional<Integer> getAge() {
            return age;
        }

        public void setAge(Optional<Integer> age) {
            this.age = age;
        }
    }

    public static class OptStrSource {
        private Optional<String> val;

        public Optional<String> getVal() {
            return val;
        }

        public void setVal(Optional<String> val) {
            this.val = val;
        }
    }

    public static class OptIntTarget {
        private Optional<Integer> val;

        public Optional<Integer> getVal() {
            return val;
        }

        public void setVal(Optional<Integer> val) {
            this.val = val;
        }
    }
}