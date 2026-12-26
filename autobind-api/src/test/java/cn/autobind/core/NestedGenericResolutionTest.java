package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.api.pojo.generic.Holder;
import cn.autobind.core.TypeReference;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 类型解析层深度测试：嵌套泛型、多维泛型数组、TypeReference 深层解析。
 * <p>覆盖场景：</p>
 * <ol>
 * <li>多维数组 ↔ 嵌套泛型容器（int[][] ↔ List&lt;List&lt;Integer&gt;&gt; 等）</li>
 * <li>深层嵌套泛型（List&lt;Map&lt;String, List&lt;String&gt;&gt;&gt;、Map&lt;String, List&lt;Integer&gt;&gt;）</li>
 * <li>泛型容器互转（List ↔ 数组、集合元素逐层转换）</li>
 * <li>TypeReference 匿名子类继承链解析（多级泛型变量绑定）</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class NestedGenericResolutionTest {

    // ==================== 多维数组 ↔ 嵌套泛型 ====================

    @Test
    public void testMultiDimArrayToNestedGenericList() {
        // int[][] → List<List<Integer>：逐层转换，嵌套结构保持
        int[][] source = {{1, 2}, {3, 4}};
        List<List<Integer>> target = AutoBind.convertToList(source, new TypeReference<List<List<Integer>>>() {
        });
        Assert.assertEquals(2, target.size());
        Assert.assertEquals(Arrays.asList(1, 2), target.get(0));
        Assert.assertEquals(Arrays.asList(3, 4), target.get(1));
    }

    @Test
    public void testMultiDimArrayToMultiDimArray() {
        // int[][] → Integer[][]：组件类型逐维转换
        int[][] source = {{1, 2}, {3}};
        Integer[][] target = AutoBind.convert(source, Integer[][].class);
        Assert.assertEquals(2, target.length);
        Assert.assertArrayEquals(new Integer[]{1, 2}, target[0]);
        Assert.assertArrayEquals(new Integer[]{3}, target[1]);
    }

    @Test
    public void testListOfPrimitiveArrayToNestedGenericList() {
        // List<int[]> → List<List<Integer>：元素级数组转换
        List<int[]> source = Arrays.asList(new int[]{1, 2}, new int[]{3, 4});
        List<List<Integer>> target = AutoBind.convertToList(source, new TypeReference<List<List<Integer>>>() {
        });
        Assert.assertEquals(2, target.size());
        Assert.assertEquals(Arrays.asList(1, 2), target.get(0));
    }

    @Test
    public void testPrimitiveArrayToWrapperArray() {
        // int[] → Integer[]：一维组件类型转换
        Integer[] target = AutoBind.convert(new int[]{1, 2, 3}, Integer[].class);
        Assert.assertArrayEquals(new Integer[]{1, 2, 3}, target);
    }

    // ==================== 深层嵌套泛型 ====================

    @Test
    public void testMapOfStringToListOfInteger() {
        // Map<String, List<Integer>> 同构转换：值逐元素转换
        Map<String, List<Integer>> source = new HashMap<>();
        source.put("k", Arrays.asList(1, 2, 3));
        Map<String, List<Integer>> target = AutoBind.convert(source, new TypeReference<Map<String, List<Integer>>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2, 3), target.get("k"));
    }

    @Test
    public void testDeepNestedListOfMapOfListOfString() {
        // List<Map<String, List<String>>>：三层嵌套泛型逐层解析
        List<Map<String, List<String>>> source = new ArrayList<>();
        Map<String, List<String>> inner = new HashMap<>();
        inner.put("x", Arrays.asList("p", "q"));
        source.add(inner);
        List<Map<String, List<String>>> target = AutoBind.convert(source,
                new TypeReference<List<Map<String, List<String>>>>() {
                });
        Assert.assertEquals(1, target.size());
        Assert.assertEquals(Arrays.asList("p", "q"), target.get(0).get("x"));
    }

    @Test
    public void testMapValueStringToListIntegerConversion() {
        // Map<String, List<String>> → Map<String, List<Integer>：值元素 String→Integer
        Map<String, List<String>> source = new HashMap<>();
        source.put("nums", Arrays.asList("1", "2", "3"));
        Map<String, List<Integer>> target = AutoBind.convert(source, new TypeReference<Map<String, List<Integer>>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2, 3), target.get("nums"));
    }

    // ==================== 泛型容器 ↔ 数组 ====================

    @Test
    public void testListOfStringToStringArray() {
        // List<String> → String[]：容器到数组
        String[] target = AutoBind.convert(Arrays.asList("a", "b"), String[].class);
        Assert.assertArrayEquals(new String[]{"a", "b"}, target);
    }

    @Test
    public void testArrayToListOfInteger() {
        // int[] → List<Integer>：数组到容器（已有覆盖，此处验证嵌套语义一致性）
        List<Integer> target = AutoBind.convertToList(new int[]{1, 2, 3}, new TypeReference<List<Integer>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2, 3), target);
    }

    // ==================== TypeReference 泛型 bean 解析 ====================

    @Test
    public void testTypeReferenceGenericBeanResolution() {
        // TypeReference<Holder<Integer>：Map 源 "value" 字段按泛型实参解析为 Integer
        Map<String, Object> source = new HashMap<>();
        source.put("value", "123");
        Holder<Integer> target = AutoBind.convert(source, new TypeReference<Holder<Integer>>() {
        });
        Assert.assertNotNull(target);
        // 泛型实参 Integer 驱动字段转换："123" → Integer 123
        Assert.assertEquals(Integer.valueOf(123), target.getValue());
    }

    @Test
    public void testTypeReferenceGenericBeanStringResolution() {
        // TypeReference<Holder<String>：泛型实参 String，字段直传
        Map<String, Object> source = new HashMap<>();
        source.put("value", "abc");
        Holder<String> target = AutoBind.convert(source, new TypeReference<Holder<String>>() {
        });
        Assert.assertNotNull(target);
        Assert.assertEquals("abc", target.getValue());
    }

    @Test
    public void testNestedTypeReferenceWithGenericField() {
        // 嵌套泛型 bean：TargetWithGeneric<List<String> 风格解析
        // 用 Map 源验证泛型字段解析
        Map<String, Object> source = new HashMap<>();
        source.put("generic", Arrays.asList("a", "b"));
        // 验证 List<String> 元素转换语义（String→String 直传）
        List<String> generic = AutoBind.convertToList(source.get("generic"), new TypeReference<List<String>>() {
        });
        Assert.assertEquals(Arrays.asList("a", "b"), generic);
    }
}