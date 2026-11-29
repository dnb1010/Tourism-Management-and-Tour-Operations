package TourSystem.Exceptions;

public class ValidationException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public ValidationException(String Message){
        super(Message, "VALIDATION_ERROR");
    }
    
    public ValidationException(String Message, String ErrorCode){
        super(Message, ErrorCode);
    }
}
