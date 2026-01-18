package cn.autobind.api;

import cn.autobind.api.pojo.annotation.SourceWithAnnotation;
import cn.autobind.api.pojo.annotation.TargetWithAnnotation;
import cn.autobind.api.pojo.basic.Source;
import cn.autobind.api.pojo.basic.Target;
import cn.autobind.core.Result;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Optional;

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
        Result<TargetWithAnnotation> result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertNotNull(result.instance());
        Assert.assertEquals("张", result.instance().getFullName());
        Assert.assertEquals(20, result.instance().getUserAge());
        Assert.assertEquals("未成年", result.instance().getAgeGroup());
    }

}
