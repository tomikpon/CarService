package carservice.domain.exception;

public class DomainMessages {

    public static final String CAR_VIN_BLANK = "Car vin must not be blank";
    public static final String CAR_YEAR_OUT_OF_RANGE = "Car year must be between %d and %d, got %d";
    public static final String CAR_OWNER_REQUIRED = "Car owner must not be null";

    public static final String CLIENT_ID_BLANK = "Client id must not be blank";
    public static final String CLIENT_NAME_BLANK = "Client fullName must not be blank";
    public static final String CLIENT_PHONE_BLANK = "Client phone must not be blank";
    public static final String COMPANY_NAME_BLANK = "Corporate client %s company name must not be blank";
    public static final String DISCOUNT_OUT_OF_RANGE = "%s of client %s must be between 0 and 100 percent";
    public static final String LABOR_DISCOUNT_FIELD = "Labor discount";
    public static final String PARTS_DISCOUNT_FIELD = "Parts discount";

    public static final String MECHANIC_ID_BLANK = "Mechanic id must not be blank";
    public static final String MECHANIC_NAME_BLANK = "Mechanic fullName must not be blank";
    public static final String MECHANIC_SPECIALIZATION_REQUIRED = "Mechanic specialization must not be null";
    public static final String MECHANIC_BUSY = "Mechanic %s is already busy and cannot be assigned to another order";
    public static final String MECHANIC_NOT_BUSY = "Mechanic %s is not busy, nothing to release";

    public static final String TASK_ID_BLANK = "Task id must not be blank";
    public static final String TASK_DESCRIPTION_BLANK = "Task %s description must not be blank";
    public static final String PARTS_COST_NEGATIVE = "Parts cost of task %s must not be negative";
    public static final String LABOR_COST_NEGATIVE = "Labor cost of task %s must not be negative";
    public static final String TASK_SPECIALIZATION_REQUIRED = "Required specialization of task %s must not be null";
    public static final String TASK_ALREADY_COMPLETED = "Task %s is already completed";

    public static final String ORDER_ID_BLANK = "Order id must not be blank";
    public static final String ORDER_CAR_REQUIRED = "Order %s must have a car";
    public static final String ORDER_PRIORITY_REQUIRED = "Order %s must have a priority";
    public static final String TASK_REQUIRED = "Task must not be null";
    public static final String TASK_ALREADY_IN_ORDER = "Task %s is already in order %s";
    public static final String TASK_NOT_IN_ORDER = "Task %s does not belong to order %s";
    public static final String MECHANIC_NOT_COMPATIBLE_WITH_TASK = "The assigned mechanic is not compatible with task %s.";
    public static final String MECHANIC_REQUIRED = "Mechanic must not be null";
    public static final String MECHANIC_NOT_COMPATIBLE = "The mechanic is not compatible with all work in the order.";
    public static final String MECHANIC_ALREADY_ASSIGNED = "The mechanic is already assigned to an order.";
    public static final String EMPTY_ORDER = "An order cannot be approved without service work.";
    public static final String NO_MECHANIC_ASSIGNED = "Cannot start work: no mechanic assigned";
    public static final String ONLY_IN_PROGRESS_CAN_COMPLETE = "Only in-progress orders can be completed.";
    public static final String UNFINISHED_TASKS = "Cannot complete order %s: some tasks are not completed";
    public static final String COMPLETION_DETAILS_REQUIRED = "Final price and completion time of order %s must not be null";
    public static final String CLOSED_ORDER = "A completed or cancelled order cannot be modified.";
    public static final String ACTION_NOT_ALLOWED = "Action '%s' is not allowed in status %s (order %s)";
    public static final String FIELD_BLANK = "%s must not be blank";
    public static final String DIAGNOSIS_NOTES_FIELD = "Diagnosis notes";
    public static final String CANCELLATION_REASON_FIELD = "Cancellation reason";

    public static final String MINIMUM_PRICE_INVALID = "Minimum price must not be null or negative";
    public static final String PRICE_BREAKDOWN_REQUIRED = "Price breakdown parts and labor must not be null";
    public static final String PRICING_RULES_REQUIRED = "Pricing rules must not be null";
    public static final String PRICING_RULES_CONTAIN_NULL = "Pricing rules must not contain null";
    public static final String ORDER_TO_PRICE_REQUIRED = "Order to price must not be null";
    public static final String PRICING_RULE_NO_RESULT = "Pricing rule returned no price for order %s";

    private DomainMessages() {
    }
}
