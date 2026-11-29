package TourSystem.Exceptions;

public class InvalidStateTransitionException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public InvalidStateTransitionException(String Message){
        super(Message, "INVALID_STATE_TRANSITION");
    }

    public InvalidStateTransitionException(String Message, String ErrorCode){
        super(Message, ErrorCode);
    }
}
