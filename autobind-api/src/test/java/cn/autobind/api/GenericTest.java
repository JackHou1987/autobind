package cn.autobind.api;


import cn.autobind.api.pojo.generic.SourceWithGeneric;
import cn.autobind.api.pojo.generic.TargetWithGeneric;
import cn.autobind.core.TypeReference;
import com.alibaba.fastjson.JSONObject;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/02/20
 */
public class GenericTest {

    @Test
    public void testGenericConversion() {
        SourceWithGeneric genericSource = new SourceWithGeneric();
        genericSource.setAge(20);
        SourceWithGeneric.SourceWithGenericSub source = new SourceWithGeneric.SourceWithGenericSub();
        source.setDesc("desc");
        source.setName("369");
        source.setArrays(new Integer[] { 1, 2, 3 });
        SourceWithGeneric.SourceWithGenericSub2 source2 = new SourceWithGeneric.SourceWithGenericSub2();
        source2.setName("sub2");
        source.setObject(source2);
        genericSource.setGeneric(source);
        TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>> target = AutoBind.convert(genericSource, new TypeReference<TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>>>() {});
        Assert.assertNotNull(target);
        Assert.assertNotNull(target.getGeneric());
        Assert.assertEquals("desc", target.getGeneric().getDesc());
        Integer name = target.getGeneric().getName();
        Integer value = 369;
        Assert.assertEquals(value, name);
        Assert.assertEquals("1", target.getGeneric().getArrays().get(0));
        Assert.assertEquals("sub2", target.getGeneric().getObject().get("name"));
        System.out.println(JSONObject.toJSONString(target));
        TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>> fastjsonTarget = JSONObject.parseObject(JSONObject.toJSONString(genericSource), new com.alibaba.fastjson.TypeReference<TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>>>() {});
        Assert.assertNotNull(fastjsonTarget);
        Assert.assertNotNull(fastjsonTarget.getGeneric());
        Assert.assertEquals("desc", fastjsonTarget.getGeneric().getDesc());
        Integer fastjsonName = fastjsonTarget.getGeneric().getName();
        Integer fastjsonValue = 369;
        Assert.assertEquals(fastjsonValue, fastjsonName);
        Assert.assertEquals("1", fastjsonTarget.getGeneric().getArrays().get(0));
        Assert.assertEquals("sub2", fastjsonTarget.getGeneric().getObject().get("name"));
        System.out.println(JSONObject.toJSONString(fastjsonTarget));
    }
}
