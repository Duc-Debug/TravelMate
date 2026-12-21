package vn.travelmate.adapter.in.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Health health() {
        return new Health("up");
    }

    public record Health(String status) {}
}
