package TourSystem.Domain.ModuleA;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.TourStatus;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.NotFoundException;
import TourSystem.Exceptions.ValidationException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Tour extends BaseEntity{
    private final String TourCode;
    private String Name;
    private String Description;
    private final int DurationDays;
    private BigDecimal BasePrice;
    private int MaxCapacity;
    private TourStatus Status;
    private final List<String> DestinationIds = new ArrayList<>();
    private final List<ItineraryDay> Itinerary = new ArrayList<>();

    public Tour(String TourCode, String Name, String Description, int DurationDays, BigDecimal BasePrice, int MaxCapacity){
        super();
        this.TourCode = Validators.requireText(TourCode, "Mã tour");
        this.Name = Validators.requireText(Name, "Tên tour");
        this.Description = Description;
        this.DurationDays = Validators.requirePositive(DurationDays, "Số ngày của tour");
        this.BasePrice = Validators.requirePositive(BasePrice, "Giá tour");
        this.MaxCapacity = Validators.requirePositive(MaxCapacity, "Sức chứa tối đa");
        this.Status = TourStatus.ACTIVE;
    }

    /*Getter & Setter */
    public String getTourCode(){
        return TourCode;
    }

    public String getName(){
        return Name;
    }

    public String getDescription(){
        return Description;
    }

    public int getDurationDays(){
        return DurationDays;
    }

    public BigDecimal getBasePrice(){
        return BasePrice;
    }

    public int getMaxCapacity(){
        return MaxCapacity;
    }

    public TourStatus getStatus(){
        return Status;
    }

    public List<String> getDestinationIds(){
        return List.copyOf(DestinationIds);
    }

    public List<ItineraryDay> getItinerary(){
        return List.copyOf(Itinerary);
    }

    public void UpdateInfo(String Name, String Description){
        this.Name = Validators.requireText(Name, "Tên tour");
        this.Description = Description;
        touch();
    }
    /*Điểm đến */
    public void AddDestination(String DestinationId){
        Validators.requireText(DestinationId, "Mã điểm đến");
        if (DestinationIds.contains(DestinationId)) throw new BusinessRuleException("Điểm đến đã có trong tour");
        DestinationIds.add(DestinationId);
        touch();
    }

    public void removeDestination(String DestinationId){
        if (!DestinationIds.remove(DestinationId)) throw new NotFoundException("Tour không có điểm đến: " + DestinationId);
        touch();
    }

    /*Lịch trình */
    public void AddItineraryDay(ItineraryDay day){
        CheckDay(day);
        if (FindDay(day.getDayNo()) != null)
            throw new BusinessRuleException("Ngày " + day.getDayNo() + " đã có lịch trình");
        Itinerary.add(day);
        Itinerary.sort(Comparator.comparingInt(ItineraryDay::getDayNo));
        touch();
    };

    /*Thay lịch trình của ngày có cùng số ngày */
    public void updateItineraryDay(ItineraryDay day) {
        CheckDay(day);
        ItineraryDay old = FindDay(day.getDayNo());
        if (old == null) throw new NotFoundException("Chưa có lịch trình ngày " + day.getDayNo());
        Itinerary.set(Itinerary.indexOf(old), day);
        touch();
    }
    private void CheckDay(ItineraryDay day) {
        Validators.requireNotNull(day, "Lịch trình ngày");
        if (!day.Validate()) throw new ValidationException("Lịch trình ngày chưa đầy đủ thông tin");
        if (day.getDayNo() > DurationDays)
            throw new ValidationException("Ngày " + day.getDayNo() + " vượt quá thời lượng tour (" + DurationDays + " ngày)");
    }

    private ItineraryDay FindDay(int dayNo) {
        for (ItineraryDay d : Itinerary) if (d.getDayNo() == dayNo) return d;
        return null;
    }
    public void Discontinue(){
        if (Status == TourStatus.DISCONTINUED){
            throw new BusinessRuleException("Tour đã ngừng kinh doanh");
        }
        Status = TourStatus.DISCONTINUED;
        touch();
    }

    public boolean IsBookable(){
        return Status == TourStatus.ACTIVE;
    };
}