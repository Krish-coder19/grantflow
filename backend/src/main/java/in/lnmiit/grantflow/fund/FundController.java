/*
 * ======================================================================
 * FILE: FundController.java
 * REST endpoints for money: fund pools, allocations, tranche release, utilization and
 * an application's fund status. Role checks (@PreAuthorize FINANCE etc.) are in FundService.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.fund.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** HTTP layer for fund management. */
@RestController
@RequiredArgsConstructor
public class FundController {

    private final FundService service;

    /** GET /api/fund-pools - all pools with total / allocated / available balance. */
    @GetMapping("/api/fund-pools")
    public List<PoolDto> pools() {
        return service.listPools();
    }

    /** POST /api/fund-pools - finance creates a pool. */
    @PostMapping("/api/fund-pools")
    public PoolDto createPool(@Valid @RequestBody PoolRequest req) {
        return service.createPool(req, CurrentUser.get());
    }

    /** PUT /api/fund-pools/{id} - finance edits a pool (total can't drop below allocated). */
    @PutMapping("/api/fund-pools/{id}")
    public PoolDto updatePool(@PathVariable String id, @Valid @RequestBody PoolRequest req) {
        return service.updatePool(id, req, CurrentUser.get());
    }

    /** GET /api/allocations/awaiting - approved applications that still need funds. */
    @GetMapping("/api/allocations/awaiting")
    public List<AwaitingAllocationDto> awaiting() {
        return service.awaitingAllocation();
    }

    /** GET /api/allocations - all allocations. */
    @GetMapping("/api/allocations")
    public List<AllocationDto> allocations() {
        return service.listAllocations();
    }

    /** GET /api/allocations/{id} - one allocation with tranches and utilization. */
    @GetMapping("/api/allocations/{id}")
    public AllocationDto allocation(@PathVariable String id) {
        return service.getAllocation(id);
    }

    /** POST /api/allocations - create/update a PENDING allocation (amount + pool). */
    @PostMapping("/api/allocations")
    public AllocationDto allocate(@Valid @RequestBody AllocationRequest req) {
        return service.allocate(req, CurrentUser.get());
    }

    /** POST /api/allocations/{id}/approve - approve with a tranche schedule. */
    @PostMapping("/api/allocations/{id}/approve")
    public AllocationDto approve(@PathVariable String id, @Valid @RequestBody ApproveAllocationRequest req) {
        return service.approve(id, req, CurrentUser.get());
    }

    /** POST /api/disbursements/{id}/release - pay one scheduled tranche. */
    @PostMapping("/api/disbursements/{id}/release")
    public AllocationDto release(@PathVariable String id) {
        return service.release(id, CurrentUser.get());
    }

    /** POST /api/allocations/{id}/utilizations - record spending. */
    @PostMapping("/api/allocations/{id}/utilizations")
    public AllocationDto utilization(@PathVariable String id, @Valid @RequestBody UtilizationRequest req) {
        return service.recordUtilization(id, req, CurrentUser.get());
    }

    /** FR-030: 204 when no allocation exists yet. */
    @GetMapping("/api/applications/{id}/funds")
    public ResponseEntity<AllocationDto> fundStatus(@PathVariable String id) {
        return service.fundStatus(id, CurrentUser.get()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
