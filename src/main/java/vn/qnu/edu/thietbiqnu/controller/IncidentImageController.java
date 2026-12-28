package vn.qnu.edu.thietbiqnu.controller;

import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import vn.qnu.edu.thietbiqnu.service.IncidentImageService;

@RestController
@RequiredArgsConstructor
public class IncidentImageController {

    private final IncidentImageService incidentImageService;

    @GetMapping("/incident-images/{incidentId}/{imageKind}")
    public ResponseEntity<?> getIncidentImage(@PathVariable Integer incidentId,
                                              @PathVariable String imageKind,
                                              Authentication authentication) {
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .collect(Collectors.toSet());
        IncidentImageService.ServedImage image = incidentImageService.getImage(
                incidentId, imageKind, authentication.getName(), authorities);
        return ResponseEntity.ok()
                .contentType(image.mediaType())
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(image.resource());
    }
}
