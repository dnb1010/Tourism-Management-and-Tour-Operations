package TourSystem.Domain.ModuleC;

import TourSystem.Domain.Common.Person;
import TourSystem.Domain.Enums.ActiveStatus;
import java.time.LocalDateTime;

public class Customer extends Person{
    private String Address;
    private String IdentityNo;
    private ActiveStatus Status;

    public Customer(String FullName, String Phone, String Email, LocalDateTime DateOfBirth,
        String Address, String IdentityNo, ActiveStatus Status
    ){
        super(FullName, Phone, Email, DateOfBirth);
        this.Address = Address;
        this.IdentityNo = IdentityNo;
        this.Status = Status;
    }

    @Override 
    public String GetRoleLabel(){
        return "Khách hàng";
    }

    public void Deactivate(){
        this.Status = ActiveStatus.INACTIVE;
        touch();
    }

    /*Getter & Setter */
    public String getAddress(){
        return Address;
    }
    public void setAddress(String Address){
        this.Address = Address;
        touch();
    }

    public String IdentityNo(){
        return IdentityNo;
    }
    public void setIdentityNo(String IdentityNo){
        this.IdentityNo = IdentityNo;
        touch();
    }

    public ActiveStatus getStatus(){
        return Status;
    }
    public void setStatus(ActiveStatus Status){
        this.Status = Status;
        touch();
    }
}
