package TourSystem.Exceptions;

public class InsufficientCapacityException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public InsufficientCapacityException(String Message){
        super(Message, "INSUFFICIENT_CAPACITY");
    }
    public InsufficientCapacityException(String Message, String ErrorCode){
        super(Message, ErrorCode);
    }
}
