package TourSystem.Domain.Common;

import java.time.LocalDateTime;

public abstract class Person extends BaseEntity
{
    private String FullName;
    private String Phone;
    private String  Email;
    private LocalDateTime DateOfBirth;

    public Person(String FullName, String Phone, String Email, LocalDateTime DateOfBirth){
        super();
        this.FullName = FullName;
        this.Phone = Phone;
        this.Email = Email;
        this.DateOfBirth = DateOfBirth;
    }

    /*Getter & Setter*/
    public String getFullName(){
        return FullName;
    }
    public void setFullName(String FullName){
        this.FullName = FullName;
        touch();
    }

    public String getPhone() {
        return Phone;
    }
    public void setPhone(String Phone){
        this.Phone = Phone;
        touch();
    }

    public String getEmail(){
        return Email;
    }
    public void setEmail(String Email){
        this.Email = Email;
        touch();
    }

    public LocalDateTime getDateOfBirth(){
        return DateOfBirth;
    }
    public void setDateOfBirth(LocalDateTime DateOfBirth){
        this.DateOfBirth = DateOfBirth;
        touch();
    }

    public abstract String GetRoleLabel();

    public String GetDisplayName(){
        return FullName + " (" + GetRoleLabel() + ")"; 
    }
}
