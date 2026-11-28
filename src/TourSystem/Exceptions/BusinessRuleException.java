package TourSystem.Exceptions;

public class BusinessRuleException extends TourSystemException {
    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String Message) {
        super(Message, "BUSINESS_RULE_VIOLATION");
    }

    public BusinessRuleException(String Message, String ErrorCode) {
        super(Message, ErrorCode);
    }
}
