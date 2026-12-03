package TourSystem.Business.TourOperations;
import TourSystem.Domain.TourOperations.*;
public final class TransportServiceFactory extends TravelServiceFactory {
    @Override public TravelService createService(ServiceDto d) {
        if (d == null || d.getKind() != ServiceDto.Kind.TRANSPORT) throw new IllegalArgumentException("ServiceDto không phải dịch vụ vận chuyển");
        return new TransportService(d.getName(), d.getPartnerId(), d.getUnitPrice(), d.getDescription(), d.isAvailable(), d.getDetail1(), d.getDetail2(), d.getNumber1());
    }
}
