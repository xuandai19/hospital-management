package vn.hospital.billing;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.common.web.CallerContext;
import vn.hospital.common.web.Headers;
import vn.hospital.common.web.PageResponse;

@RestController
@RequestMapping("/api/billings")
public class BillingController {
    private final InvoiceService service;

    public BillingController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<InvoiceView> list(@RequestParam(required = false) Long patientId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(CallerContext.scopePatientId(patientId), page, size);
    }

    @GetMapping("/{id}")
    public InvoiceView get(@PathVariable long id) {
        InvoiceView view = service.get(id);
        CallerContext.requirePatientAccess(view.patientId());
        return view;
    }

    @PostMapping("/{id}/pay")
    public InvoiceView pay(@PathVariable long id,
            @RequestHeader(value = Headers.IDEMPOTENCY_KEY, required = false) String key) {
        CallerContext.requirePatientAccess(service.get(id).patientId());
        return service.pay(id, key);
    }
}
