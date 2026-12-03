package TourSystem.Domain.ModuleC;

import TourSystem.Domain.Common.Person;
import TourSystem.Domain.Enums.ActiveStatus;
import java.time.LocalDateTime;

public class Employee extends Person{
    private String Position;
    private String Department;
    private ActiveStatus Status;

    public Employee(String FullName, String Phone, String Email, LocalDateTime DateOfBirth, 
        String Position, String Department, ActiveStatus Status
    ){
        super(FullName, Phone, Email, DateOfBirth);
        this.Position = Position;
        this.Department = Department;
        this.Status = Status;
    }

    @Override 
    public String GetRoleLabel(){
        return "Nhân viên (" + Position + ")";
    }

    public void Deactivate(){
        this.Status = ActiveStatus.INACTIVE;
        touch();
    }

    /*Getter & Setter */
    public String getPosition(){
        return Position;
    }
    public void setPosition(String Position){
        this.Position = Position;
        touch();
    }

    public String getDepartment(){
        return Department;
    }
    public void setDepartment(String Department){
        this.Department = Department;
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
