package cn.autobind.core.exception;

/**
 * 类型转换异常
 *
 * @author houqq
 * @date 2026年01月09日
 */
public class ConvertException extends AutoBindException {

    public ConvertException(){
        super();
    }

    public ConvertException(String message){
        super(message);
    }

    public ConvertException(String message, Throwable cause){
        super(message, cause);
    }
}
