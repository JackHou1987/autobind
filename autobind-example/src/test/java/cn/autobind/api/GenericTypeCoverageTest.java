package cn.autobind.api;

import cn.autobind.api.pojo.generic.SourceWithGeneric;
import cn.autobind.api.pojo.generic.TargetWithGeneric;
import cn.autobind.core.TypeReference;
import org.junit.Assert;
import org.junit.Test;

import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 泛型转换全量覆盖：
 * 类级泛型 bean 与泛型变量解析、嵌套 TypeReference、泛型容器（Optional/AtomicReference/
 * CompletableFuture/Stream/引用类型）及 bean 泛型容器字段
 *
 * @author houqq
 * @version 1.0.0
 */
public class GenericTypeCoverageTest {

    // ==================== 类级泛型 + 嵌套泛型变量解析 ====================

    @Test
    public void testClassLevelGenericConversion() {
        SourceWithGeneric genericSource = new SourceWithGeneric();
        genericSource.setId(1L);
        genericSource.setName("张三");
        genericSource.setAge(20);
        SourceWithGeneric.SourceWithGenericSub source = new SourceWithGeneric.SourceWithGenericSub();
        source.setDesc("desc");
        source.setName("369");
        source.setArrays(new Integer[] {1, 2, 3});
        SourceWithGeneric.SourceWithGenericSub2 source2 = new SourceWithGeneric.SourceWithGenericSub2();
        source2.setName("sub2");
        source.setObject(source2);
        genericSource.setGeneric(source);

        TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>> target =
                AutoBind.convert(genericSource, new TypeReference<TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>>>() {
                });
        Assert.assertNotNull(target);
        Assert.assertEquals(Long.valueOf(1L), target.getId());
        Assert.assertEquals(Integer.valueOf(20), target.getAge());
        Assert.assertNotNull(target.getGeneric());
        Assert.assertEquals("desc", target.getGeneric().getDesc());
        // E=Integer："369" → 369
        Assert.assertEquals(Integer.valueOf(369), target.getGeneric().getName());
        // D=List<String>：Integer[] → List<String>
        Assert.assertEquals(Arrays.asList("1", "2", "3"), target.getGeneric().getArrays());
        // F=Map<String,Object>：嵌套 bean → map
        Assert.assertEquals("sub2", target.getGeneric().getObject().get("name"));
    }

    @Test
    public void testGenericBeanListConversion() {
        SourceWithGeneric.SourceWithGenericSub sub = new SourceWithGeneric.SourceWithGenericSub();
        sub.setDesc("d");
        sub.setName("42");
        sub.setArrays(new Integer[] {7});
        List<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>> list =
                AutoBind.convert(Collections.singletonList(sub),
                        new TypeReference<List<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>>>() {
                        });
        Assert.assertEquals(1, list.size());
        Assert.assertEquals(Integer.valueOf(42), list.get(0).getName());
        Assert.assertEquals(Arrays.asList("7"), list.get(0).getArrays());
        Assert.assertEquals("d", list.get(0).getDesc());
    }

    // ==================== 嵌套 TypeReference ====================

    @Test
    public void testNestedTypeReferenceConversion() {
        Map<String, List<String>> source = new HashMap<>();
        source.put("nums", Arrays.asList("1", "2"));
        source.put("empty", Collections.emptyList());
        Map<String, List<Integer>> target = AutoBind.convert(source, new TypeReference<Map<String, List<Integer>>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2), target.get("nums"));
        Assert.assertTrue(target.get("empty").isEmpty());
    }

    @Test
    public void testListNestedGenericConversion() {
        List<List<String>> source = Arrays.asList(Arrays.asList("1"), Arrays.asList("2", "3"));
        List<List<Integer>> target = AutoBind.convert(source, new TypeReference<List<List<Integer>>>() {
        });
        Assert.assertEquals(Arrays.asList(1), target.get(0));
        Assert.assertEquals(Arrays.asList(2, 3), target.get(1));
    }

    // ==================== 泛型容器 ====================

    @Test
    public void testOptionalConversion() {
        Optional<Integer> present = AutoBind.convert("123", new TypeReference<Optional<Integer>>() {
        });
        Assert.assertEquals(Optional.of(123), present);
        // null 源 → Optional.empty
        Optional<Integer> empty = AutoBind.convert(null, new TypeReference<Optional<Integer>>() {
        });
        Assert.assertEquals(Optional.empty(), empty);
    }

    @Test
    public void testAtomicReferenceConversion() {
        AtomicReference<Integer> ref = AutoBind.convert("789", new TypeReference<AtomicReference<Integer>>() {
        });
        Assert.assertEquals(Integer.valueOf(789), ref.get());
    }

    @Test
    public void testCompletableFutureConversion() throws Exception {
        CompletableFuture<Integer> future = AutoBind.convert("55", new TypeReference<CompletableFuture<Integer>>() {
        });
        Assert.assertEquals(Integer.valueOf(55), future.get());
    }

    @Test
    public void testStreamConversion() {
        Stream<Integer> stream = AutoBind.convert(Arrays.asList("1", "2"), new TypeReference<Stream<Integer>>() {
        });
        Assert.assertEquals(Arrays.asList(1, 2), stream.collect(Collectors.toList()));
    }

    @Test
    public void testReferenceAndThreadLocalConversion() {
        SoftReference<Integer> soft = AutoBind.convert("11", new TypeReference<SoftReference<Integer>>() {
        });
        Assert.assertEquals(Integer.valueOf(11), soft.get());
        WeakReference<Integer> weak = AutoBind.convert("22", new TypeReference<WeakReference<Integer>>() {
        });
        Assert.assertEquals(Integer.valueOf(22), weak.get());
        ThreadLocal<Integer> threadLocal = AutoBind.convert("33", new TypeReference<ThreadLocal<Integer>>() {
        });
        Assert.assertEquals(Integer.valueOf(33), threadLocal.get());
    }

    // ==================== bean 泛型容器字段 ====================

    @Test
    public void testGenericContainerFields() {
        Map<String, Object> map = new HashMap<>();
        map.put("optField", "42");
        map.put("refField", "hello");
        map.put("listField", Arrays.asList("1", "2"));
        Map<String, Object> inner = new HashMap<>();
        inner.put("k", Arrays.asList("a", "b"));
        map.put("mapField", inner);
        ContainerHolder holder = AutoBind.mapToBean(map, ContainerHolder.class);
        Assert.assertEquals(Optional.of(42), holder.getOptField());
        Assert.assertEquals("hello", holder.getRefField().get());
        Assert.assertEquals(Arrays.asList(1, 2), holder.getListField());
        Assert.assertEquals(Arrays.asList("a", "b"), holder.getMapField().get("k"));
    }

    public static class ContainerHolder {

        private Optional<Integer> optField;

        private AtomicReference<String> refField;

        private List<Integer> listField;

        private Map<String, List<String>> mapField;

        public Optional<Integer> getOptField() {
            return optField;
        }

        public void setOptField(Optional<Integer> optField) {
            this.optField = optField;
        }

        public AtomicReference<String> getRefField() {
            return refField;
        }

        public void setRefField(AtomicReference<String> refField) {
            this.refField = refField;
        }

        public List<Integer> getListField() {
            return listField;
        }

        public void setListField(List<Integer> listField) {
            this.listField = listField;
        }

        public Map<String, List<String>> getMapField() {
            return mapField;
        }

        public void setMapField(Map<String, List<String>> mapField) {
            this.mapField = mapField;
        }
    }
}