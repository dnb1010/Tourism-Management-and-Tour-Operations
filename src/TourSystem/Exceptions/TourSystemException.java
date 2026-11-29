package TourSystem.Exceptions;

public class TourSystemException extends RuntimeException{
    private static final long serialVersionUID = 1L;
    private final String ErrorCode;
    
    public TourSystemException(String Message, String ErrorCode){
        super(Message);
        this.ErrorCode = ErrorCode;
    }

    public TourSystemException(String Message, String ErrorCode, Throwable cause){
        super(Message, cause);
        this.ErrorCode = ErrorCode;
    }

    public String getErrorCode(){
        return ErrorCode;
    }
}
