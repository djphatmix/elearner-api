package ls.co.elearner.request.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.request.dto.RejectRequest;
import ls.co.elearner.request.dto.RequestResponse;
import ls.co.elearner.request.service.RequestService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
public class RequestController {

    private final RequestService requestService;

    public RequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping("/pending")
    public Page<RequestResponse> listPending(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return requestService.listPending(AuthContext.get(), page, size);
    }

    @GetMapping("/{requestId}")
    public RequestResponse get(@PathVariable Long requestId) {
        return requestService.get(AuthContext.get(), requestId);
    }

    @PostMapping("/{requestId}/complete")
    public RequestResponse complete(@PathVariable Long requestId) {
        return requestService.complete(AuthContext.get(), requestId);
    }

    @PostMapping("/{requestId}/reject")
    @ResponseStatus(HttpStatus.OK)
    public RequestResponse reject(@PathVariable Long requestId, @Valid @RequestBody RejectRequest rejectRequest) {
        return requestService.reject(AuthContext.get(), requestId, rejectRequest.reason());
    }
}
