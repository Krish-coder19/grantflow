/*
 * ======================================================================
 * FILE: StubPaymentGateway.java
 * Fake implementation of PaymentGateway used in this project (real payment integration
 * is out of scope). It does not move money; it just returns a made-up reference like
 * "TXN-20261117103000-DIS-0001". @Component makes Spring inject it wherever
 * PaymentGateway is needed.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Stand-in for the institute ERP: "releases" the tranche and returns a fake transaction reference. */
@Component
public class StubPaymentGateway implements PaymentGateway {

    /** Returns a fake transaction reference built from the current time and tranche id. */
    @Override
    public String release(String disbursementId, String applicationId, BigDecimal amount) {
        return "TXN-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + "-" + disbursementId;
    }
}
