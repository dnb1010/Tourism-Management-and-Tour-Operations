package TourSystem.Business.ModuleB;

import TourSystem.Domain.TourOperations.ServiceDto;
import TourSystem.Domain.TourOperations.TravelService;

public abstract class TravelServiceFactory {
    public abstract TravelService createService(ServiceDto dto);
}
