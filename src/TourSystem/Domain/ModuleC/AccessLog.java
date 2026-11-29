package TourSystem.Domain.ModuleC;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import TourSystem.Domain.Common.BaseEntity;

public class AccessLog extends BaseEntity{
    private String AccountId;
    private String Action;
    private String Resource;
    private boolean Success;
    private LocalDateTime Timestamp;

    public AccessLog(String AccountId, String Action, String Resource, boolean Success, LocalDateTime Timestamp){
        super();
        this.AccountId = AccountId;
        this.Action = Action;
        this.Resource = Resource;
        this.Success = Success;
        this.Timestamp = Timestamp;
    }

    /*Getter & Setter */
    public String getAccountId(){
        return AccountId;
    }

    public String getAction(){
        return Action;
    }

    public String getResource(){
        return Resource;
    }

    public boolean isSuccess(){
        return Success;
    }

    public LocalDateTime getTimestamp(){
        return Timestamp;
    }

    public String ToLogLine(){
        String time = Timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        return "[" + time + "]" + AccountId + "|" + Action + "|" + Resource + "|" + (Success ? "THÀNH CÔNG" : "THẤT BẠI");
    }
}
