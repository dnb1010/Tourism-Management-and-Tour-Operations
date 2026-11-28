package TourSystem.Exceptions;

public class AuthorizationException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public AuthorizationException(String Message){
        super(Message, "UNAUTHORIZED_ACCESS");
    }

    public AuthorizationException(String Message, String ErrorCode){
        super(Message, ErrorCode);
    }
}
