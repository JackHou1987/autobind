package cn.autobind.api;

import cn.autobind.api.pojo.basic.Source;
import cn.autobind.api.pojo.basic.SourceDeep;
import cn.autobind.api.pojo.basic.Target;
import cn.autobind.core.TypeReference;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 集合、数组、Map 与 bean 互转覆盖，以及转换实例隔离性（每次转换返回独立实例）
 *
 * @author houqq
 * @version 1.0.0
 */
public class CollectionMapCoverageTest {

    private static Source source(long id, String name, int age) {
        return new Source(id, name, age);
    }

    // ==================== List ====================

    @Test
    public void testConvertToListWithConversion() {
        List<Source> sourceList = Arrays.asList(source(1L, "张三", 25), source(2L, "李四", 30));
        List<Target> targets = AutoBind.convertToList(sourceList, new TypeReference<List<Target>>() {
        });
        Assert.assertEquals(2, targets.size());
        Assert.assertEquals("张三", targets.get(0).getName());
        Assert.assertEquals(Integer.valueOf(25), targets.get(0).getAge());
        Assert.assertEquals("李四", targets.get(1).getName());
        Assert.assertEquals(Integer.valueOf(30), targets.get(1).getAge());
        // 实例隔离回归：集合元素必须是独立实例，后一元素不得覆盖前一元素
        Assert.assertNotSame(targets.get(0), targets.get(1));
    }

    @Test
    public void testConvertRepeatedReturnsDistinctInstances() {
        Source src = source(1L, "张三", 25);
        Target first = AutoBind.convert(src, Target.class);
        Target second = AutoBind.convert(src, Target.class);
        Assert.assertNotSame(first, second);
        Assert.assertEquals(first.getName(), second.getName());
        Assert.assertEquals(first.getAge(), second.getAge());
    }

    @Test
    public void testElementConversion() {
        List<String> strings = Arrays.asList("1", "2", "3");
        List<Integer> integers = AutoBind.convertToList(strings, new TypeReference<List<Integer>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2, 3), integers);
    }

    @Test
    public void testNestedCollectionConversion() {
        List<List<String>> source = Arrays.asList(Arrays.asList("1", "2"), Arrays.asList("3"));
        List<List<Integer>> target = AutoBind.convert(source, new TypeReference<List<List<Integer>>>() {
        });
        Assert.assertEquals(2, target.size());
        Assert.assertEquals(Arrays.asList(1, 2), target.get(0));
        Assert.assertEquals(Arrays.asList(3), target.get(1));
    }

    @Test
    public void testSetConversion() {
        List<String> strings = Arrays.asList("1", "2");
        Set<Integer> set = AutoBind.convert(strings, new TypeReference<Set<Integer>>() {
        });
        Assert.assertEquals(2, set.size());
        Assert.assertTrue(set.contains(1));
        Assert.assertTrue(set.contains(2));
    }

    @Test
    public void testConvertToListWithoutTypeReference() {
        List<Source> sourceList = Collections.singletonList(source(1L, "张三", 25));
        List<Object> objectList = AutoBind.convertToList(sourceList);
        Assert.assertEquals(1, objectList.size());
        Assert.assertTrue(objectList.get(0) instanceof Source);
        Assert.assertEquals("张三", ((Source) objectList.get(0)).getName());
    }

    // ==================== 数组 ====================

    @Test
    public void testConvertToArrayTyped() {
        Source[] sourceArray = new Source[]{source(1L, "张三", 25), source(2L, "李四", 30)};
        Target[] targetArray = AutoBind.convertToArray(sourceArray, new TypeReference<Target[]>() {
        });
        Assert.assertEquals(2, targetArray.length);
        Assert.assertEquals(Long.valueOf(1L), targetArray[0].getId());
        Assert.assertEquals("李四", targetArray[1].getName());
        Assert.assertNotSame(targetArray[0], targetArray[1]);
    }

    @Test
    public void testWrapperArrayConversion() {
        String[] strings = AutoBind.convertToArray(new Integer[] {1, 2}, new TypeReference<String[]>() {
        });
        Assert.assertArrayEquals(new String[] {"1", "2"}, strings);
        // List → 数组
        Integer[] ints = AutoBind.convertToArray(Arrays.asList("7", "8"), new TypeReference<Integer[]>() {
        });
        Assert.assertArrayEquals(new Integer[] {7, 8}, ints);
    }

    // ==================== Map ↔ Bean ====================

    @Test
    public void testMapToBeanWithMismatchedTypes() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", 1);             // Integer → Long
        map.put("name", "张三");
        map.put("age", "25");       // String → Integer
        Target target = AutoBind.mapToBean(map, Target.class);
        Assert.assertEquals(Long.valueOf(1L), target.getId());
        Assert.assertEquals("张三", target.getName());
        Assert.assertEquals(Integer.valueOf(25), target.getAge());
    }

    @Test
    public void testBeanMapRoundTrip() {
        Source src = source(1L, "张三", 25);
        Map<String, Object> map = AutoBind.beanToMap(src);
        Assert.assertEquals(1L, map.get("id"));
        Assert.assertEquals("张三", map.get("name"));
        Target target = AutoBind.mapToBean(map, Target.class);
        Assert.assertEquals(src.getId(), target.getId());
        Assert.assertEquals(src.getName(), target.getName());
        Assert.assertEquals(src.getAge(), target.getAge());
    }

    @Test
    public void testNestedBeanToMap() {
        SourceDeep deep = new SourceDeep();
        deep.setSource(source(1L, "张三", 25));
        Map<String, Object> innerMap = new HashMap<>();
        innerMap.put("code", "A");
        deep.setMap(innerMap);
        Map<String, Object> map = AutoBind.beanToMap(deep);
        Assert.assertTrue(map.get("source") instanceof Map);
        Assert.assertEquals("张三", ((Map<?, ?>) map.get("source")).get("name"));
        Assert.assertEquals("A", ((Map<?, ?>) map.get("map")).get("code"));
    }

    @Test
    public void testMapToBeanWithoutDeepSeek() {
        Map<String, Object> innerMap = new HashMap<>();
        innerMap.put("name", "张三");
        Map<String, Object> map = new HashMap<>();
        map.put("nested", innerMap);
        Target target = AutoBind.mapToBean(map, Target.class);
        // 未开启 deepSeek：顶层找不到的字段不做嵌套查找
        Assert.assertNull(target.getName());
        Assert.assertNull(target.getId());
        // 源值缺失时 bean 类型字段会得到空实例（既有语义）
        Assert.assertNotNull(target.getSource());
    }
}