package TourSystem.Exceptions;

public class NotFoundException extends TourSystemException{
    private static final long serialVersionUID = 1L;

    public NotFoundException(String entityname, Object id){
        super(String.format("Không tim thấu %s với ID: %s", entityname, id), "ENTITY_NOT_FOUND");
    }
    
    public NotFoundException(String Message){
        super(Message, "ENTITY_NOT_FOUND");
    }
}
