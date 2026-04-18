package cn.autobind.core.exception;


public class AutoBindException extends RuntimeException {

    public AutoBindException(Throwable cause) {
        super(cause);
    }

    public AutoBindException(){
        super();
    }

    public AutoBindException(String message){
        super(message);
    }

    public AutoBindException(String message, Throwable cause){
        super(message, cause);
    }

}
