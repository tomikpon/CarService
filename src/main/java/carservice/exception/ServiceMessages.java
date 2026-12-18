package carservice.exception;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ServiceMessages {

    public static final String IDENTIFIER_REQUIRED = "A service identifier must not be blank";
    public static final String CLIENT_ALREADY_REGISTERED = "Client %s is already registered";
    public static final String CLIENT_NOT_FOUND = "Client %s not found";
    public static final String DUPLICATE_VIN = "A car with VIN '%s' is already registered.";
    public static final String CAR_NOT_FOUND = "Car with VIN %s not found";
    public static final String MECHANIC_ALREADY_REGISTERED = "Mechanic %s is already registered";
    public static final String MECHANIC_NOT_FOUND = "Mechanic %s not found";
    public static final String ORDER_ALREADY_EXISTS = "Order %s already exists";
    public static final String ORDER_NOT_FOUND = "Order %s not found";
    public static final String TASK_IN_ANOTHER_ORDER = "Task %s already belongs to another order";
    public static final String EMPTY_TASK_BATCH = "Task batch for order %s must not be empty";
}
