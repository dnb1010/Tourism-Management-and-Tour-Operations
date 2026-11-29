package TourSystem.Domain.Common;

import java.time.LocalDateTime;
import java.util.UUID;

public abstract class BaseEntity {
    private final String Id;
    private final LocalDateTime CreatedAt;
    private LocalDateTime UpDatedAt;

    /*Constructor sẽ tự động khởi tạo Id và dấu thời giạn khi tạo đối tượng mới */
    public BaseEntity(){
        this.Id = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        this.CreatedAt = now;
        this.UpDatedAt = now;
    }

    /*Cập nhật thời gian sửa gần nhất */
    public void touch(){
        this.UpDatedAt = LocalDateTime.now();
    }

    /*Các hàm Getter */
    public String getId(){
        return Id;
    }

    public LocalDateTime getCreatedAt(){
        return CreatedAt;
    }

    public LocalDateTime getUpDateTime(){
        return UpDatedAt;
    } 

}
