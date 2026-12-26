package cn.autobind.core;

import cn.autobind.api.AutoBind;
import org.junit.Assert;
import org.junit.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Future;

/**
 * 接口路由覆盖测试：CharSequence/Future/CompletionStage 接口目标路由语义固化。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>CharSequence 目标：String/Integer/StringBuilder 源 → String（String 实现 CharSequence）</li>
 * <li>Future/CompletionStage 目标：复用 CompletableFuture 构建逻辑（CompletableFuture 实现两者）</li>
 * <li>CompletableFuture 目标：既有语义保持（对照）</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class IfaceRouteCoverageTest {

    // ==================== CharSequence 目标 ====================

    @Test
    public void testCharSequenceFromString() {
        // String 源 → CharSequence：返回 String（String 实现 CharSequence）
        CharSequence cs = AutoBind.convert("hello", CharSequence.class);
        Assert.assertNotNull(cs);
        Assert.assertEquals("hello", cs.toString());
        Assert.assertTrue(cs instanceof String);
    }

    @Test
    public void testCharSequenceFromNumber() {
        // Integer 源 → CharSequence：转 String "123"
        CharSequence cs = AutoBind.convert(123, CharSequence.class);
        Assert.assertNotNull(cs);
        Assert.assertEquals("123", cs.toString());
    }

    @Test
    public void testCharSequenceFromStringBuilder() {
        // StringBuilder 源 → CharSequence：toString 后返回 String
        CharSequence cs = AutoBind.convert(new StringBuilder("sb"), CharSequence.class);
        Assert.assertNotNull(cs);
        Assert.assertEquals("sb", cs.toString());
    }

    // ==================== Future/CompletionStage 目标 ====================

    @Test
    public void testFutureTarget() throws Exception {
        // Future 目标：复用 CompletableFuture 构建（CompletableFuture 实现 Future）
        Future<String> f = AutoBind.convert("done", Future.class);
        Assert.assertNotNull(f);
        Assert.assertTrue(f instanceof CompletableFuture);
        Assert.assertEquals("done", f.get());
    }

    @Test
    public void testCompletionStageTarget() throws Exception {
        // CompletionStage 目标：复用 CompletableFuture 构建（CompletableFuture 实现 CompletionStage）
        CompletionStage<String> cs = AutoBind.convert("done", CompletionStage.class);
        Assert.assertNotNull(cs);
        Assert.assertTrue(cs instanceof CompletableFuture);
        Assert.assertEquals("done", cs.toCompletableFuture().get());
    }

    // ==================== CompletableFuture 目标（对照：既有语义保持）====================

    @Test
    public void testCompletableFutureTargetPreserved() throws Exception {
        // CompletableFuture 目标：既有语义保持
        CompletableFuture<String> cf = AutoBind.convert("done", CompletableFuture.class);
        Assert.assertNotNull(cf);
        Assert.assertEquals("done", cf.get());
    }

    // ==================== bean 字段级接口目标 ====================

    public static class CharSequenceSource {
        private String value;

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    public static class CharSequenceTarget {
        private CharSequence value;

        public CharSequence getValue() {
            return value;
        }

        public void setValue(CharSequence value) {
            this.value = value;
        }
    }

    @Test
    public void testBeanFieldCharSequence() {
        // bean 字段级 String → CharSequence 转换
        CharSequenceSource source = new CharSequenceSource();
        source.setValue("field");
        CharSequenceTarget target = AutoBind.convert(source, CharSequenceTarget.class);
        Assert.assertNotNull(target.getValue());
        Assert.assertEquals("field", target.getValue().toString());
    }
}