package TourSystem.Data;

import TourSystem.Domain.Common.BaseEntity;
import java.util.function.Predicate;
import java.util.List;

public interface IRepository<T extends BaseEntity> {
    void Add(T entity);
    void Update(T entity);
    void Delete(String id);
    T GetById(String id);
    List<T> GetAll();
    List<T> Find(Predicate<T> condition);
}
