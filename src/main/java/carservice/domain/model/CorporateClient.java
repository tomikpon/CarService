package carservice.domain.model;

import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("CORPORATE")
public class CorporateClient extends Client {

    private static final BigDecimal MAX_PERCENT = new BigDecimal("100");

    @Column(name = "company_name")
    private String companyName;

    @Column(name = "labor_discount_percent", precision = 5, scale = 2)
    private BigDecimal laborDiscountPercent;

    @Column(name = "parts_discount_percent", precision = 5, scale = 2)
    private BigDecimal partsDiscountPercent;

    protected CorporateClient() {
    }

    public CorporateClient(String id, String fullName, String phone, String companyName,
                           BigDecimal laborDiscountPercent, BigDecimal partsDiscountPercent) {
        super(id, fullName, phone);
        if (companyName == null || companyName.isBlank()) {
            throw new InvalidArgumentException(String.format(DomainMessages.COMPANY_NAME_BLANK, id));
        }
        requirePercent(laborDiscountPercent, DomainMessages.LABOR_DISCOUNT_FIELD, id);
        requirePercent(partsDiscountPercent, DomainMessages.PARTS_DISCOUNT_FIELD, id);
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
            throw new InvalidArgumentException(String.format(DomainMessages.DISCOUNT_OUT_OF_RANGE, field, id));
        }
    }
}
