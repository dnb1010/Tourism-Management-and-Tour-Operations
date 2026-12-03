package TourSystem.Business.Contracts;

import TourSystem.Domain.ModuleA.PaymentTransaction;
import java.math.BigDecimal;
import java.util.List;

public interface IPaymentQueryService {
    BigDecimal getPaidAmount(String bookingId);
    List<PaymentTransaction> getTransactions(PaymentQueryCriteria criteria);
}
