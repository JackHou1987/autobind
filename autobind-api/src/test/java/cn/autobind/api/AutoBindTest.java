package cn.autobind.api;

import cn.autobind.api.pojo.basic.*;
import cn.autobind.api.pojo.excel.User;
import cn.autobind.core.result.Result;
import cn.autobind.core.TypeReference;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.collections4.map.HashedMap;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;


/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
@RunWith(MockitoJUnitRunner.class)
public class AutoBindTest {

//    @Test
//    public void testBeanToBeanConversion() throws ParseException {
//        Source source = new Source();
//        source.setId(1L);
//        source.setName("张三");
//        source.setAge(25);
//        Date birthday = new Date();
//        source.setBirthday(birthday);
//        source.setUpdateTime("20260117142323");
//        source.setCreateDate("20260117142323");
//        Target target = AutoBind.convert(source, Target.class);
//        Assert.assertNotNull(target);
//        long id = Optional.ofNullable(target.getId()).orElse(0L);
//        Assert.assertEquals(1L, id);
//        Assert.assertEquals("张三", target.getName());
//        int age = Optional.ofNullable(target.getAge()).orElse(0);
//        Assert.assertEquals(25, age);
//        Assert.assertEquals(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(birthday), target.getBirthday());
//        Assert.assertEquals(new SimpleDateFormat("yyyyMMddHHmmss").parse(source.getUpdateTime()), target.getUpdateTime());
//        Assert.assertEquals(LocalDate.parse("20260117142323", DateTimeFormatter.ofPattern("yyyyMMddHHmmss")), target.getCreateDate());
//    }

//    @Test
//    public void testCollectionConversion() {
//        List<Source> sourceList = Arrays.asList(
//                new Source(1L, "张三", 25),
//                new Source(2L, "李四", 30)
//        );
//        // 执行转换
//        List<Target> resultList = AutoBind.convertToList(sourceList, new TypeReference<List<Target>>() {});
//        // 验证结果
//        Assert.assertEquals(2, resultList.size());
//        Assert.assertEquals("张三", resultList.get(0).getName());
//        Assert.assertEquals("李四", resultList.get(1).getName());
//        List<Object> objectList = AutoBind.convertToList(sourceList);
//        Assert.assertTrue(objectList.get(0) instanceof Source);
//        Assert.assertTrue(objectList.get(1) instanceof Source);
//        Source source = (Source) objectList.get(0);
//        Assert.assertEquals("张三", source.getName());
//    }

    @Test
    public void testBeanToMapConversion() {
        Source source = new Source(1L, "张三", 25);
        Map<String, Object> map = AutoBind.beanToMap(source);
        Assert.assertNotNull(map);
        Assert.assertEquals(1L, map.get("id"));
        Assert.assertEquals("张三", map.get("name"));
        Assert.assertEquals(25, map.get("age"));
    }

//    @Test
//    public void testArrayConversion() {
//        Source[] sourceArray = new Source[] {new Source(1L, "张三", 25), new Source(2L, "李四", 30)};
//        Target[] targetArray = AutoBind.convertToArray(sourceArray, new TypeReference<Target[]>() {});
//        Assert.assertNotNull(targetArray);
//        Assert.assertEquals(2, targetArray.length);
//        long id = Optional.ofNullable(targetArray[0].getId()).orElse(0L);
//        Assert.assertEquals(1L, id);
//        Assert.assertEquals("李四", targetArray[1].getName());
//        int age = Optional.ofNullable(targetArray[1].getAge()).orElse(0);
//        Assert.assertEquals(30, age);
//    }

//    @Test
//    public void testMapToBeanConversion() {
//        Map<String, Object> sourceMap = new HashedMap<>();
//        sourceMap.put("id", 1L);
//        sourceMap.put("name", "张三");
//        sourceMap.put("age", 25);
//        Target target = AutoBind.mapToBean(sourceMap, Target.class);
//        Assert.assertNotNull(target);
//        long id = Optional.ofNullable(target.getId()).orElse(0L);
//        Assert.assertEquals(1L, id);
//        Assert.assertEquals("张三", target.getName());
//        int age = Optional.ofNullable(target.getAge()).orElse(0);
//        Assert.assertEquals(25, age);
//    }

//    @Test
//    public void testDateConversion() throws ParseException {
//        String dateStr = "2026-01-17 11:15:26";
//        Date result = AutoBind.convertToDate(dateStr);
//        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//        Assert.assertEquals(result, sdf.parse("2026-01-17 11:15:26"));
//    }

//    @Test
//    public void testLocalDateConversion() {
//        String dateStr = "2026-01-17 11:15:26";
//        LocalDate result = AutoBind.convertToLocalDate(dateStr);
//        LocalDate localDate = LocalDate.parse("2026-01-17 11:15:26", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
//        Assert.assertEquals(result, localDate);
//    }

//    @Test
//    public void testLocalTimeConversion() {
//        String dateStr = "2026-01-17 11:15:26";
//        LocalTime result = AutoBind.convertToLocalTime(dateStr);
//        LocalTime localDate = LocalTime.parse("2026-01-17 11:15:26", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
//        Assert.assertEquals(result, localDate);
//    }

//    @Test
//    public void testNumberConversion() {
//        String numberStr = "17.39";
//        Double result = AutoBind.convertToDouble(numberStr);
//        Assert.assertEquals(result, (Double) Double.parseDouble("17.39"));
//        BigDecimal resultDouble = AutoBind.convertToBigDecimal(result);
//        Assert.assertEquals(new BigDecimal(numberStr), resultDouble);
//        short shortNum = 100;
//        Integer intNum = AutoBind.convertToInteger(shortNum);
//        Assert.assertEquals(Integer.valueOf(shortNum), intNum);
//    }

//    @Test
//    public void testStringConversion() {
//        Date date = new Date();
//        String result = AutoBind.convertToString(date);
//        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//        Assert.assertEquals(result, sdf.format(date));
//    }

//    @Test
//    public void testEnumConversion() {
//        String enumStr = "TARGET2";
//        TargetEnum result = AutoBind.convertToEnum(enumStr, TargetEnum.class);
//        Assert.assertSame(TargetEnum.TARGET2, result);
//        TargetEnum targetEnumResult = AutoBind.convertToEnum(SourceEnum.TARGET3, TargetEnum.class);
//        Assert.assertSame(TargetEnum.TARGET3, targetEnumResult);
//    }

//    @Test
//    public void testConditionConversion() {
//        Source source1 = new Source(1L, "张三", 25);
//        Source source2 = new Source(2L, "李四", 30);
//        Result<Target> result = AutoBind.when(source1.getAge() > 30).from(source1).to(Target.class).otherwise(source2, Target.class);
//        Assert.assertNotNull(result);
//        Assert.assertNotNull(result.instance());
//        int age = Optional.ofNullable(result.instance().getAge()).orElse(0);
//        Assert.assertEquals(30, age);
//        Assert.assertEquals("李四", result.instance().getName());
//    }

//    @Test
//    public void testDeepConversion() {
//        Source source = new Source(1L, "张三", 25);
//        source.setMapKey("sourceKey");
//        SourceDeep deep = new SourceDeep();
//        deep.setSource(source);
//        Map<String, Object> map = new HashMap<>();
//        Map<String, Object> childMap = new HashMap<>();
//        childMap.put("mapKey", "mapKey");
//        map.put("key", childMap);
//        deep.setMap(map);
//        Map<String, Object> objectMap = new HashMap<>();
//        objectMap.put("mapKey", "objectKey");
//        deep.setObject(objectMap);
////        source.setDeep(deep);
//        System.out.println(JSONObject.toJSONString(source));
//        Result<TargetDeep> targetDeepResult = AutoBind.deepConvert(deep, TargetDeep.class);
//        Assert.assertNotNull(targetDeepResult);
//        Assert.assertNotNull(targetDeepResult.instance());
//        int age = Optional.ofNullable(targetDeepResult.instance().getAge()).orElse(0);
//        Assert.assertEquals(25, age);
//        Assert.assertEquals("张三", targetDeepResult.instance().getName());
//        Assert.assertEquals("sourceKey", targetDeepResult.instance().getMapKey());
//    }

//    @Test
//    public void testDeepConversion4FastMode() {
//        Source source = new Source(1L, "张三", 25);
//        source.setMapKey("sourceKey");
//        SourceDeep deep = new SourceDeep();
//        deep.setSource(source);
//        Map<String, Object> map = new HashMap<>();
//        Map<String, Object> childMap = new HashMap<>();
//        childMap.put("mapKey", "mapKey");
//        map.put("key", childMap);
//        deep.setMap(map);
//        Map<String, Object> objectMap = new HashMap<>();
//        objectMap.put("mapKey", "objectKey");
//        deep.setObject(objectMap);
////        source.setDeep(deep);
//        System.out.println(JSONObject.toJSONString(source));
//        Result<TargetDeep> targetDeepResult = AutoBind.deepConvert(deep, TargetDeep.class);
//        Assert.assertNotNull(targetDeepResult);
//        Assert.assertNotNull(targetDeepResult.instance());
//        int age = Optional.ofNullable(targetDeepResult.instance().getAge()).orElse(0);
//        Assert.assertEquals(25, age);
//        Assert.assertEquals("张三", targetDeepResult.instance().getName());
//        Assert.assertEquals("sourceKey", targetDeepResult.instance().getMapKey());
//    }

//    @Test
//    public void testExcelConversion() {
//        List<User> users = AutoBind.excelConvert("C:\\Users\\jackhou1987\\Desktop\\test.xlsx", new TypeReference<List<User>>() {});
//        Assert.assertEquals(2, users.size());
//    }

}

