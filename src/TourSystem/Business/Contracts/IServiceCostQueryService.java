package TourSystem.Business.Contracts;

import TourSystem.Domain.TourOperations.ServiceCostEntry;
import java.util.List;

public interface IServiceCostQueryService {
    List<ServiceCostEntry> getCostEntries(String departureId);
}
