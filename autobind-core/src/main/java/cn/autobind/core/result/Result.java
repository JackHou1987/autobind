/**
 *
 */
package cn.autobind.core.result;

import cn.autobind.core.converter.ResolvableConverter;

/**
 * {@link ResolvableConverter#convert}方法返回结果
 * @author houqq
 * @date: 2025年7月21日
 */
public interface Result<T> {

    boolean success();

    T instance();

    String resultMsg();

    void setResultMsg(String resultMsg);

}
