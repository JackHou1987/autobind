package cn.autobind.api;

import cn.autobind.api.pojo.annotation.SourceDeepWithAnnotation;
import cn.autobind.api.pojo.annotation.SourceWithAnnotation;
import cn.autobind.api.pojo.annotation.TargetDeepWithAnnotation;
import cn.autobind.api.pojo.annotation.TargetWithAnnotation;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;


/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
@RunWith(MockitoJUnitRunner.class)
public class AutoBindFieldTest {

    @Test
    public void testFieldMapping() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setFirstName("张");
        source.setLastName("三");
        source.setAge(17);
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertEquals("张", result.getFullName());
        Assert.assertEquals(17, result.getUserAge());
        Assert.assertEquals("未成年", result.getAgeGroup());
    }

    @Test
    public void testDeepConversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setFirstName("张");
        source.setLastName("三");
        source.setAge(17);
        SourceDeepWithAnnotation sourceDeepWithAnnotation = new SourceDeepWithAnnotation();
        sourceDeepWithAnnotation.setSource(source);
        source.setSourceDeepWithAnnotation(sourceDeepWithAnnotation);
        TargetDeepWithAnnotation targetDeepWithAnnotation = AutoBind.convert(sourceDeepWithAnnotation, TargetDeepWithAnnotation.class);
        Assert.assertNotNull(targetDeepWithAnnotation);
        Assert.assertEquals("张", targetDeepWithAnnotation.getFullName());
    }

    @Test
    public void testDefaultValueConversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setFirstName("张");
        source.setLastName("三");
        source.setAge(17);
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertEquals("I'm target", result.getDesc());
    }

}
