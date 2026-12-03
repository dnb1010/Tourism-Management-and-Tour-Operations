package TourSystem.Exceptions;

public class PaymentException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public PaymentException(String Message){
        super(Message, "PAYMENT_FAILED");
    }

    public PaymentException(String Message, String ErrorCode){
        super(Message, ErrorCode);
    }
}
