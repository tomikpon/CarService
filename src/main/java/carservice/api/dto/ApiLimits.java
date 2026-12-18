package carservice.api.dto;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ApiLimits {

    public static final int ID_LENGTH = 64;
    public static final int NAME_LENGTH = 255;
    public static final int PHONE_LENGTH = 32;
    public static final int CAR_TEXT_LENGTH = 100;
    public static final int DESCRIPTION_LENGTH = 255;
    public static final int NOTE_LENGTH = 500;
    public static final int MONEY_INTEGER_DIGITS = 10;
    public static final int PERCENT_INTEGER_DIGITS = 3;
    public static final int FRACTION_DIGITS = 2;
    public static final String MIN_PERCENT = "0";
    public static final String MAX_PERCENT = "100";
}
