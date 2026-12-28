/*
 * ======================================================================
 * FILE: PaymentGateway.java
 * Interface to the institute's finance/ERP payment system (design interface IPayment).
 * FundService only talks to this interface, so the stub can be replaced by a real
 * bank/ERP integration without changing any business logic (Dependency Inversion).
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import java.math.BigDecimal;

/**
 * IPayment - the external Finance/ERP system (A5 §3.2). Payment integration is out of scope (A1), so the only
 * implementation is a stub that returns a transaction reference.
 */
public interface PaymentGateway {

    /** Pays out a tranche and returns the payment's transaction reference. */
    String release(String disbursementId, String applicationId, BigDecimal amount);
}
