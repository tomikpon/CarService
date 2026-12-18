package carservice.domain.exception;

public class OrderModificationNotAllowedException extends DomainException {

    public OrderModificationNotAllowedException(String message) {
        super(message);
    }
}
        