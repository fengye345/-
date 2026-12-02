package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v2")
public class CoreLocationController {
    private final CoreLocationService location;
    private final CoreRepository repo;

    public CoreLocationController(CoreLocationService location, CoreRepository repo) {
        this.location = location;
        this.repo = repo;
    }

    public record PointRequest(@NotBlank String cityAdcode, double latitude, double longitude,
                               @NotNull Double accuracy, Instant capturedAt) {}

    public record ManualRequest(@NotBlank String cityAdcode) {}

    @PostMapping("/locations/points")
    public ApiResponse<Map<String, Object>> point(HttpServletRequest request,
                                                   @RequestBody PointRequest body) {
        return ApiResponse.ok(location.observe((String) request.getAttribute("coreUserId"),
                body.cityAdcode(), body.accuracy(), body.capturedAt()));
    }

    @PostMapping("/locations/manual")
    public ApiResponse<Map<String, Object>> manual(HttpServletRequest request,
                                                    @RequestBody ManualRequest body) {
        return ApiResponse.ok(location.manual((String) request.getAttribute("coreUserId"), body.cityAdcode()));
    }

    @GetMapping("/visits")
    public ApiResponse<List<CoreModels.VisitRow>> visits(HttpServletRequest request) {
        return ApiResponse.ok(location.visits((String) request.getAttribute("coreUserId")));
    }

    @GetMapping("/cities")
    public ApiResponse<List<CoreModels.CityRow>> cities() {
        return ApiResponse.ok(repo.cities());
    }
}
