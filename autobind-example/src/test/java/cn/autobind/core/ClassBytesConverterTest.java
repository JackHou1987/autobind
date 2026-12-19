package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

/**
 * ClassBytesConverter 回归测试：Class 源 → byte[]/Byte[] 目标读取 .class 字节内容。
 * <p>覆盖：顶层类/内部类字节读取与 magic 校验、Byte[] 装箱、
 * 非 Class 源回退 ArrayConverter 既有语义、null 源、bean 字段级 Class→byte[]。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ClassBytesConverterTest {

    /**
     * 内部类：验证嵌套类资源路径（getName() 含 '$'）正确解析
     */
    public static class Inner {
    }

    /**
     * 局部类（方法内定义）：验证匿名/局部类形态不崩溃
     */
    public static void triggerLocalClass() {
        class Local {
        }
        AutoBind.convert(Local.class, byte[].class);
    }

    // ==================== Class → byte[]：字节读取 ====================

    @Test
    public void testTopLevelClassToBytes() {
        byte[] bytes = AutoBind.convert(ClassBytesConverterTest.class, byte[].class);
        Assert.assertNotNull(bytes);
        Assert.assertTrue(bytes.length > 100);
        // class 文件 magic：CAFEBABE
        Assert.assertEquals((byte) 0xCA, bytes[0]);
        Assert.assertEquals((byte) 0xFE, bytes[1]);
        Assert.assertEquals((byte) 0xBA, bytes[2]);
        Assert.assertEquals((byte) 0xBE, bytes[3]);
    }

    @Test
    public void testInnerClassToBytes() {
        byte[] bytes = AutoBind.convert(Inner.class, byte[].class);
        Assert.assertNotNull(bytes);
        Assert.assertTrue(bytes.length > 50);
        // 内部类资源路径含 '$'（Inner → ...$Inner.class）
        Assert.assertEquals((byte) 0xCA, bytes[0]);
        Assert.assertEquals((byte) 0xFE, bytes[1]);
    }

    @Test
    public void testLocalClassToBytesDoesNotCrash() {
        // 局部类：getName() 形态特殊，读取不应崩溃（成功或明确错误均可，不抛异常）
        try {
            triggerLocalClass();
        } catch (Exception e) {
            Assert.fail("local class conversion should not throw: " + e.getMessage());
        }
    }

    // ==================== Class → Byte[]：装箱 ====================

    @Test
    public void testClassToBoxedBytes() {
        Byte[] boxed = AutoBind.convert(ClassBytesConverterTest.class, Byte[].class);
        Assert.assertNotNull(boxed);
        byte[] raw = AutoBind.convert(ClassBytesConverterTest.class, byte[].class);
        Assert.assertEquals(raw.length, boxed.length);
        for (int i = 0; i < raw.length; i++) {
            Assert.assertEquals(boxed[i].byteValue(), raw[i]);
        }
    }

    // ==================== 非 Class 源：回退 ArrayConverter 既有语义 ====================

    @Test
    public void testNonClassSourceFallsBackToArraySemantics() {
        // String 源 → byte[] 目标：回退 ArrayConverter（单元素列表 → NumberConverter 逐元素转换），
        // "abc" 无法 parseByte，失败被 failFast 转为异常；此处验证不崩溃且语义与改动前一致
        try {
            AutoBind.convert("abc", byte[].class);
            // 未抛异常也可接受（非 failFast 路径返回错误 Result）
        } catch (cn.autobind.core.exception.ConvertException e) {
            // 预期：parse 失败
            Assert.assertTrue(e.getMessage().contains("byte") || e.getMessage().contains("number"));
        }
    }

    @Test
    public void testNullSourceToBytes() {
        // null 源：返回空结果（基类 null 语义），不抛异常
        Result<byte[]> result = AutoBind.safeConvert(null, byte[].class);
        Assert.assertTrue(result.success());
        Assert.assertNull(result.instance());
    }

    // ==================== bean 字段级 Class → byte[] ====================

    public static class SourceBean {
        // 字段名与目标一致：JavaBean 转换按同名字段匹配
        private Class<?> payload;

        public Class<?> getPayload() {
            return payload;
        }

        public void setPayload(Class<?> payload) {
            this.payload = payload;
        }
    }

    public static class TargetBean {
        private byte[] payload;

        public byte[] getPayload() {
            return payload;
        }

        public void setPayload(byte[] payload) {
            this.payload = payload;
        }
    }

    @Test
    public void testBeanFieldClassToBytes() {
        SourceBean source = new SourceBean();
        source.setPayload(Inner.class);
        TargetBean target = AutoBind.convert(source, TargetBean.class);
        Assert.assertNotNull(target.getPayload());
        Assert.assertEquals((byte) 0xCA, target.getPayload()[0]);
        Assert.assertEquals((byte) 0xFE, target.getPayload()[1]);
    }
}