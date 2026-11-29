package TourSystem.Exceptions;

public class ScheduleConflictException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public ScheduleConflictException(String Message){
        super(Message, "SCHEDULE_CONFLICT");
    }

    public ScheduleConflictException(String Message, String ErrorCode){
        super(Message, ErrorCode);
    }
}
