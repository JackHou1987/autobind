package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.result.Result;
import cn.autobind.core.TypeReference;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.Hashtable;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Properties;
import java.util.Queue;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;

/**
 * assignable 路由回归测试：
 * 未注册的 Collection/Map 子类型经 assignable 回溯命中 CollectionConverter/MapConverter
 * （此前报 converter not found），SPI Converter 的 source 侧 assignable 回溯（声明父类注册、运行时子类命中）
 *
 * @author houqq
 * @version 1.0.0
 */
public class AssignableRoutingTest {

    // ==================== Queue/Deque 族目标类型 ====================

    @Test
    public void testQueueFamilyTargets() {
        // 此前 Deque/Queue/ArrayDeque/PriorityQueue 未注册，转换直接报 converter not found
        Deque<String> deque = AutoBind.convert(Arrays.asList("a", "b"), new TypeReference<Deque<String>>() {
        });
        Assert.assertEquals(Arrays.asList("a", "b"), new ArrayList<>(deque));

        Queue<String> queue = AutoBind.convert(Arrays.asList("a", "b"), new TypeReference<Queue<String>>() {
        });
        Assert.assertEquals(Arrays.asList("a", "b"), new ArrayList<>(queue));

        ArrayDeque<String> arrayDeque = AutoBind.convert(Arrays.asList("a", "b"), new TypeReference<ArrayDeque<String>>() {
        });
        Assert.assertEquals(2, arrayDeque.size());

        PriorityQueue<String> priorityQueue = AutoBind.convert(Arrays.asList("b", "a"), new TypeReference<PriorityQueue<String>>() {
        });
        Assert.assertEquals("a", priorityQueue.peek());

        ConcurrentLinkedQueue<String> concurrentQueue = AutoBind.convert(Arrays.asList("a", "b"),
                new TypeReference<ConcurrentLinkedQueue<String>>() {
                });
        Assert.assertEquals(2, concurrentQueue.size());
    }

    // ==================== 并发/遗留 Map 族目标类型 ====================

    @Test
    public void testConcurrentAndLegacyMapTargets() {
        ConcurrentSkipListMap<String, Integer> skipMap = AutoBind.convert(
                Collections.singletonMap("k", 1), new TypeReference<ConcurrentSkipListMap<String, Integer>>() {
                });
        Assert.assertEquals(Integer.valueOf(1), skipMap.get("k"));

        Hashtable<String, Integer> hashtable = AutoBind.convert(
                Collections.singletonMap("k", 1), new TypeReference<Hashtable<String, Integer>>() {
                });
        Assert.assertEquals(Integer.valueOf(1), hashtable.get("k"));

        WeakHashMap<String, Integer> weakMap = AutoBind.convert(
                Collections.singletonMap("k", 1), new TypeReference<WeakHashMap<String, Integer>>() {
                });
        Assert.assertEquals(Integer.valueOf(1), weakMap.get("k"));

        IdentityHashMap<String, Integer> identityMap = AutoBind.convert(
                Collections.singletonMap("k", 1), new TypeReference<IdentityHashMap<String, Integer>>() {
                });
        Assert.assertEquals(Integer.valueOf(1), identityMap.get("k"));

        Properties properties = AutoBind.convert(
                Collections.singletonMap("k", 1), new TypeReference<Properties>() {
                });
        Assert.assertEquals(1, properties.get("k"));
    }

    // ==================== 自定义子类型 assignable 回溯 ====================

    public static class StringList extends ArrayList<String> {
        private static final long serialVersionUID = 1L;
    }

    @Test
    public void testCustomListSubclassTarget() {
        // 自定义 List 子类未注册具体类，经 assignable 回溯命中 CollectionConverter
        StringList result = AutoBind.convert(Arrays.asList("a", "b"), StringList.class);
        Assert.assertEquals(2, result.size());
        Assert.assertEquals("a", result.get(0));
    }

    @Test
    public void testConcurrentSkipListSetTarget() {
        ConcurrentSkipListSet<String> set = AutoBind.convert(Arrays.asList("b", "a"),
                new TypeReference<ConcurrentSkipListSet<String>>() {
                });
        Assert.assertEquals(Arrays.asList("a", "b"), new ArrayList<>(set));
    }

    // ==================== SPI source 侧 assignable 回溯 ====================

    public static class SpiParent {
    }

    public static class SpiChild extends SpiParent {
    }

    @Test
    public void testSpiSourceAssignable() {
        // 注册父类键 SpiParent → String，运行时子类 SpiChild 命中（此前精确匹配失败）
        AutoBind.registerConverter(SpiParent.class, String.class, source -> "spi-hit");
        Assert.assertEquals("spi-hit", AutoBind.convert(new SpiParent(), String.class));
        Assert.assertEquals("spi-hit", AutoBind.convert(new SpiChild(), String.class));
    }

    @Test
    public void testSpiTargetNotAssignable() {
        // target 侧不回溯（返回类型协变不安全）：目标 SpiChild 不命中 SpiParent 键的转换器
        AutoBind.registerConverter(String.class, SpiParent.class, source -> new SpiParent());
        Result<SpiChild> result = AutoBind.safeConvert("x", SpiChild.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
    }

    @Test
    public void testSpiMostSpecificSourceWins() {
        // 多层级注册：SpiChild/SpiParent 均可命中时取最具体注册键
        AutoBind.registerConverter(SpiParent.class, String.class, source -> "parent-hit");
        AutoBind.registerConverter(SpiChild.class, String.class, source -> "child-hit");
        Assert.assertEquals("child-hit", AutoBind.convert(new SpiChild(), String.class));
    }

    @Test
    public void testSpiRegisterOverridesAssignableCache() {
        // 运行时覆盖注册后 assignable 缓存失效，命中新转换器
        AutoBind.registerConverter(SpiParent.class, String.class, source -> "first");
        Assert.assertEquals("first", AutoBind.convert(new SpiParent(), String.class));
        AutoBind.registerConverter(SpiParent.class, String.class, source -> "second");
        Assert.assertEquals("second", AutoBind.convert(new SpiParent(), String.class));
    }

    // ==================== 原精确路由回归 ====================

    @Test
    public void testExactRoutingUnchanged() {
        // 精确匹配优先：Number→String 内置路径不受 SPI assignable 影响
        Assert.assertEquals("123", AutoBind.convertToString(123));
        List<Object> list = AutoBind.convertToList(Arrays.asList(1, 2));
        Assert.assertEquals(Arrays.asList(1, 2), list);
        // 精确 key 的转换器选择不变：java.sql.Date 命中 SqlDateConverter 而非 Date 的 assignable
        java.sql.Timestamp timestamp = AutoBind.convert("2026-05-15 12:00:00",
                new TypeReference<java.sql.Timestamp>() {
                });
        Assert.assertNotNull(timestamp);
    }
}
