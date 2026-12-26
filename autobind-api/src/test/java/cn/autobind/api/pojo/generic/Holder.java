package cn.autobind.api.pojo.generic;

/**
 * 泛型容器 bean：验证 TypeReference 泛型实参解析驱动字段转换。
 * <p>独立 public 类（非内嵌）：生成的 DirectMapper 子类跨包实例化不受包访问限制。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class Holder<T> {

    private T value;

    public T getValue() {
        return value;
    }

    public void setValue(T value) {
        this.value = value;
    }
}