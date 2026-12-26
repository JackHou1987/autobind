package cn.autobind.api;

import cn.autobind.api.pojo.annotation.SourceDeepWithAnnotation;
import cn.autobind.api.pojo.annotation.SourceWithAnnotation;
import cn.autobind.api.pojo.annotation.TargetDeepWithAnnotation;
import cn.autobind.api.pojo.annotation.TargetWithAnnotation;
import cn.autobind.core.config.ResolveConfigs;
import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSONObject;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;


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
        TargetWithAnnotation target = AutoBind.convert(source, TargetWithAnnotation.class);
        System.out.println(JSONObject.toJSONString(target));
        System.out.println(JSONObject.toJSONString(Convert.convert(TargetWithAnnotation.class, source)));
        Assert.assertNotNull(target);
        Assert.assertEquals("张", target.getFullName());
        Assert.assertEquals(17, target.getUserAge());
        Assert.assertEquals("未成年", target.getAgeGroup());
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
        System.out.println(JSONObject.toJSONString(targetDeepWithAnnotation));
        System.out.println(JSONObject.toJSONString(Convert.convert(TargetDeepWithAnnotation.class, sourceDeepWithAnnotation)));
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

    @Test
    public void testDateFormatConversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setDate1(new Date());
        source.setDate2(new Date());
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertEquals(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), result.getDate1());
        Assert.assertEquals(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), result.getDate2());
    }

    @Test
    public void testScaleConversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setDate1(new Date());
        source.setDate2(new Date());
        source.setMoney1("27.638");
        source.setMoney2(BigDecimal.valueOf(27.638));
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertEquals(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), result.getDate1());
        Assert.assertEquals(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), result.getDate2());
        Assert.assertEquals(BigDecimal.valueOf(27.64), result.getMoney1());
        Assert.assertEquals("27.64", result.getMoney2());
    }

    @Test
    public void testDecimalFormatConversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setMoney3(BigDecimal.valueOf(36978.69));
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertEquals("36,978.69", result.getMoney3());
    }

    @Test
    public void testFastConversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setMoney3(BigDecimal.valueOf(36978.69));
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class, ResolveConfigs.defaultConfig());
        Assert.assertNotNull(result);
        Assert.assertEquals("36,978.69", result.getMoney3());
    }

    @Test
    public void testConverterTypeConversion() {
//        SourceWithAnnotation source = new SourceWithAnnotation();
//        source.setHexStr(65536);
//        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
//        Assert.assertNotNull(result);
//        Assert.assertEquals("0x10000", result.getHexStr());
    }

    @Test
    public void testBase64Conversion() {
        SourceWithAnnotation source = new SourceWithAnnotation();
        source.setBase64Str("test");
        TargetWithAnnotation result = AutoBind.convert(source, TargetWithAnnotation.class);
        Assert.assertNotNull(result);
        Assert.assertEquals("dGVzdA==", result.getBase64Str());
    }

}
