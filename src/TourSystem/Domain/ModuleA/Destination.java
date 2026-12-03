package TourSystem.Domain.ModuleA;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.Validators;


public class Destination extends BaseEntity{
    private String Name;
    private final String Country;
    private final String Region;
    private String Description;
    private boolean IsActive;

    public Destination(String Name, String Country, String Region, String Description){
        super();
        this.Name = Validators.requireText(Name, "Tên điểm đến");
        this.Country = Validators.requireText(Country, "Quốc gia");
        this.Region = Region;
        this.Description = Description;
        this.IsActive = true;
    }

    /*Getter & Setter */
    public String getName(){
        return Name;
    }

    public String getCountry(){
        return Country; 
    }

    public String getRegion(){
        return Region;
    }

    public String getDescription(){
        return Description;
    }

    public boolean IsActive(){
        return IsActive;
    }

    public void UpdateInfo(String Name, String Description){
        this.Name = Validators.requireText(Name, "Tên điểm đến");
        this.Description = Description;
        touch();
    }

    public void Deactivate(){
        this.IsActive = false;
        touch();
    }
}
