package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

/**
 * SPI 可达性修复回归测试：registerConverter 对无内置转换器目标（不可变类）的编程式转换。
 * <p>背景：此前 AutoBind.doConvert 在 getConverter(target)==null 时直接短路返回错误，
 * registerConverter 注册的 SPI 转换器不可达——不可变类（无 setter/无无参构造器）
 * 无法通过编程式转换器转换。修复后 converter==null 时回退 config.customConverter 与 SPI。</p>
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>不可变源 → 不可变目标：编程式注册转换器转换成功（核心修复）</li>
<li>可变源 → 不可变目标：编程式注册转换器转换成功</li>
 * <li>无 SPI 注册 + 无内置转换器：返回错误 Result（failFast 关闭）/ 抛异常（failFast 开启）</li>
 * <li>可变目标经 SPI：既有语义保持（回归保护）</li>
 * <li>config.customConverter 全局自定义转换器：对无内置转换器目标生效</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class SpiReachabilityTest {

    // ==================== 不可变类（final 字段 + 全参构造器 + 仅 getter）====================

    public static final class ImmutableSource {
        private final String name;
        private final int age;

        public ImmutableSource(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() { return name; }
        public int getAge() { return age; }
    }

    public static final class ImmutableTarget {
        private final String name;
        private final int age;

        public ImmutableTarget(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() { return name; }
        public int getAge() { return age; }
    }

    // ==================== 可变类（对照）====================

    public static class MutableSource {
        private String name;
        private int age;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    public static class MutableTarget {
        private String name;
        private int age;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    // ==================== 核心修复：不可变目标编程式转换 ====================

    @Test
    public void testImmutableToImmutableViaRegisterConverter() {
        // 编程式注册（无需注解，适用于源/目标源码均不可改的场景）
        AutoBind.registerConverter(ImmutableSource.class, ImmutableTarget.class,
                new Converter<ImmutableSource, ImmutableTarget>() {
                    @Override
                    public ImmutableTarget convert(ImmutableSource source) {
                        return new ImmutableTarget(source.getName(), source.getAge());
                    }
                });
        ImmutableSource source = new ImmutableSource("i", 30);
        ImmutableTarget target = AutoBind.convert(source, ImmutableTarget.class);
        Assert.assertNotNull(target);
        Assert.assertEquals("i", target.getName());
        Assert.assertEquals(30, target.getAge());
    }

    @Test
    public void testMutableToImmutableViaRegisterConverter() {
        // 可变源 → 不可变目标：同样经 SPI 可达
        AutoBind.registerConverter(MutableSource.class, ImmutableTarget.class,
                new Converter<MutableSource, ImmutableTarget>() {
                    @Override
                    public ImmutableTarget convert(MutableSource source) {
                        return new ImmutableTarget(source.getName(), source.getAge());
                    }
                });
        MutableSource source = new MutableSource();
        source.setName("m");
        source.setAge(25);
        ImmutableTarget target = AutoBind.convert(source, ImmutableTarget.class);
        Assert.assertNotNull(target);
        Assert.assertEquals("m", target.getName());
        Assert.assertEquals(25, target.getAge());
    }

    // ==================== 无 SPI 注册：错误语义保持 ====================

    @Test
    public void testNoSpiReturnsErrorResult() {
        // 无内置转换器 + 无 SPI 注册：failFast 关闭返回错误 Result 不抛异常
        // 用一个未注册转换器且无内置转换器的目标（不可变类，无对应 SPI）
        Result<ImmutableTarget> result = AutoBind.safeConvert(new Object(), ImmutableTarget.class,
                ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
        Assert.assertNull(result.instance());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNoSpiWithFailFastThrows() {
        // failFast 开启：无转换器抛 IllegalArgumentException
        AutoBind.convert(new Object(), ImmutableTarget.class,
                ResolveConfigs.defaultConfig().withFailFast());
    }

    // ==================== 回归保护：可变目标经 SPI 仍正常 ====================

    @Test
    public void testMutableTargetViaSpiPreserved() {
        // 可变目标有内置转换器（JavaBeanConverter），SPI 优先级高于内置 doConvert
        AutoBind.registerConverter(MutableSource.class, MutableTarget.class,
                new Converter<MutableSource, MutableTarget>() {
                    @Override
                    public MutableTarget convert(MutableSource source) {
                        MutableTarget t = new MutableTarget();
                        t.setName(source.getName().toUpperCase());
                        t.setAge(source.getAge());
                        return t;
                    }
                });
        MutableSource source = new MutableSource();
        source.setName("abc");
        source.setAge(20);
        MutableTarget target = AutoBind.convert(source, MutableTarget.class);
        Assert.assertNotNull(target);
        // SPI 转换器生效（name 被转大写，证明走的是 SPI 而非内置 bean 映射）
        Assert.assertEquals("ABC", target.getName());
        Assert.assertEquals(20, target.getAge());
    }

    // ==================== config.customConverter 全局自定义转换器 ====================

    /**
     * 全局自定义转换器：对无内置转换器目标生效（优先级最高）
     */
    public static class GlobalConverter implements Converter<Object, ImmutableTarget> {
        @Override
        public ImmutableTarget convert(Object source) {
            return new ImmutableTarget("global", -1);
        }
    }

    @Test
    public void testGlobalCustomConverterForImmutableTarget() {
        // config.customConverter 对无内置转换器目标生效（此前同样不可达）
        ImmutableTarget target = AutoBind.convert(new Object(), ImmutableTarget.class,
                ResolveConfigs.defaultConfig().withCustomConverter(GlobalConverter.class));
        Assert.assertNotNull(target);
        Assert.assertEquals("global", target.getName());
        Assert.assertEquals(-1, target.getAge());
    }
}