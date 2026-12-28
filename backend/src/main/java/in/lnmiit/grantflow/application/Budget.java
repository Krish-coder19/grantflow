/*
 * ======================================================================
 * FILE: Budget.java
 * Entity: the itemised budget of one application (table "budgets").
 * Composition: Application 1 -- 1 Budget, and Budget 1 -- 1..* BudgetItem
 * (cascade ALL + orphanRemoval: deleting the budget or removing an item deletes the rows).
 * totalAmount is always recalculated from the items (calculateTotal), never typed in.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** A4 class 9 - Budget. Itemised budget of an application, checked against the call ceiling. */
@Entity
@Table(name = "budgets")
@Getter
@Setter
@NoArgsConstructor
public class Budget {

    @Id
    @Column(length = 20)
    private String budgetId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(length = 2000)
    private String justification;

    /** C2: Budget [1] ◆ itemised into [1..*] BudgetItem (composition). */
    @OneToMany(mappedBy = "budget", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemId ASC")
    private List<BudgetItem> items = new ArrayList<>();

    /** + addItem(i : BudgetItem) : void */
    public void addItem(BudgetItem i) {
        i.setBudget(this);
        items.add(i);
        calculateTotal();
    }

    /** + removeItem(i : BudgetItem) : void */
    public void removeItem(BudgetItem i) {
        items.remove(i);
        i.setBudget(null);
        calculateTotal();
    }

    /** + calculateTotal() : Decimal - total recomputed from its BudgetItems. */
    public BigDecimal calculateTotal() {
        totalAmount = items.stream()
                .map(BudgetItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return totalAmount;
    }

    /** + validateAgainstCap(cap : Decimal) : Boolean - total must not exceed call maxGrantAmount. */
    public Boolean validateAgainstCap(BigDecimal cap) {
        return calculateTotal().compareTo(cap) <= 0;
    }
}
