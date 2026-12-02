package TourSystem.Domain.ModuleA;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.Validators;
import TourSystem.Exceptions.ValidationException;

public class ItineraryDay extends BaseEntity{
    private int DayNo;
    private String Title;
    private String Activities;
    private String Meals;
    private String Accommodation;

    public ItineraryDay(int DayNo, String Title, String Activities, String Meals, String Accommodation) throws ValidationException{
        super();
        if (DayNo < 1) throw new ValidationException("Số ngày phải từ 1 trở lên");
        this.DayNo = DayNo;
        this.Title = Validators.requireText(Title, "Tiêu đề ngày");
        this.Activities = Activities;
        this.Meals = Meals;
        this.Accommodation = Accommodation;
    }
    
    public int getDayNo(){
        return DayNo;
    }

    public String getTitle(){
        return Title;
    }

    public String getActivities(){
        return Activities;
    }

    public String getMeals(){
        return Meals;
    }

    public String getAccommodation(){
        return Accommodation;
    }

    public boolean Validate(){
        return Title != null && !Title.isBlank() && DayNo >= 1 && Activities != null && !Activities.isBlank();
    }
}
