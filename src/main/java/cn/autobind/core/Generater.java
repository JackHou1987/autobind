/**
 *
 */
package cn.autobind.core;


import cn.autobind.core.generater.Generaters;

/**
 * 本地代码生成接口，通过javaassit字节码工具直接生成本地代码避免反射，提升性能
 * @author houqq
 * @see Generaters
 */
public interface Generater<T> {

    T generate();

}
