package carservice.exception;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ApiMessages {

    public static final String BLANK = "must not be blank";
    public static final String REQUIRED = "is required";
    public static final String TOO_LONG = "must be at most {max} characters long";
    public static final String NEGATIVE = "must be zero or positive";
    public static final String TOO_MANY_DIGITS = "must have at most {integer} integer and {fraction} fraction digits";
    public static final String PERCENT_OUT_OF_RANGE = "must be between 0 and 100";
    public static final String TASKS_REQUIRED = "must contain at least one task";

    public static final String INVALID_REQUEST_TITLE = "Invalid request";
    public static final String NOT_FOUND_TITLE = "Resource not found";
    public static final String CONFLICT_TITLE = "Business rule violated";
    public static final String INTERNAL_ERROR_TITLE = "Internal server error";

    public static final String VALIDATION_DETAIL = "One or more request fields are invalid";
    public static final String UNREADABLE_BODY_DETAIL = "The request body is missing, malformed or contains an unsupported value";
    public static final String DATA_CONFLICT_DETAIL = "The request conflicts with the stored data";
    public static final String INTERNAL_ERROR_DETAIL = "An unexpected error occurred";

    public static final String ERRORS_PROPERTY = "errors";
    public static final String UNEXPECTED_ERROR_LOG = "Unexpected error while handling an API request";
}
