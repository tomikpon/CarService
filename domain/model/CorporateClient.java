package carservice.domain.model;

import carservice.domain.exception.DomainException;

import java.math.BigDecimal;

public class CorporateClient extends Client {

    private static final BigDecimal MAX_PERCENT = new BigDecimal("100");

    private final String companyName;
    private final BigDecimal laborDiscountPercent;
    private final BigDecimal partsDiscountPercent;

    public CorporateClient(String id, String fullName, String phone, String companyName,
                           BigDecimal laborDiscountPercent, BigDecimal partsDiscountPercent) {
        super(id, fullName, phone);
        if (companyName == null || companyName.isBlank()) {
            throw new DomainException("Corporate client " + id + " company name must not be blank");
        }
        requirePercent(laborDiscountPercent, "Labor discount", id);
        requirePercent(partsDiscountPercent, "Parts discount", id);
        this.companyName = companyName;
        this.laborDiscountPercent = laborDiscountPercent;
        this.partsDiscountPercent = partsDiscountPercent;
    }

    public String getCompanyName() {
        return companyName;
    }

    @Override
    public BigDecimal getLaborDiscountPercent() {
        return laborDiscountPercent;
    }

    @Override
    public BigDecimal getPartsDiscountPercent() {
        return partsDiscountPercent;
    }

    private static void requirePercent(BigDecimal value, String field, String id) {
        if (value == null || value.signum() < 0 || value.compareTo(MAX_PERCENT) > 0) {
            throw new DomainException(field + " of client " + id + " must be between 0 and 100 percent");
        }
    }
}
