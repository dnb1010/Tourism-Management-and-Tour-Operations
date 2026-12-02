package TourSystem.Domain.ModuleA;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Exceptions.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;


public class BookingPassenger extends BaseEntity{
    private final String FullName;
    private final LocalDateTime DateOfBirth;
    private final String IdentityNo;
    private final PassengerType Type;
    private final String SpecialRequest;

    public BookingPassenger(String FullName, LocalDateTime DateOfBirth, String IdentityNo, PassengerType Type, String SpecialRequest) throws ValidationException{
        super();
        this.FullName = Validators.requireText(FullName, "Họ tên khách booking");
        Validators.requireNotNull(DateOfBirth, "Ngày sinh");
        if (DateOfBirth.isAfter(LocalDateTime.now()))
            throw new ValidationException("Ngày sinh không được ở tương lai");
        this.DateOfBirth = DateOfBirth;
        this.IdentityNo = IdentityNo;
        this.Type = Validators.requireNotNull(Type, "Loại hành khách");
        this.SpecialRequest = SpecialRequest;
    }

    public String getFullName(){
        return FullName;
    }

    public LocalDateTime getDateOfBirth(){
        return DateOfBirth;
    }

    public String getIdentityNo(){
        return IdentityNo;
    }

    public PassengerType getType(){
        return Type;
    }

    public String getSpecialRequest(){
        return SpecialRequest;
    }

    public int GetAge(){
        return Period.between(DateOfBirth.toLocalDate(), LocalDate.now()).getYears();
    }

    public boolean IsChild(){
        return Type == PassengerType.CHILD;
    }
}
