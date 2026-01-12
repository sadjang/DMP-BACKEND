package com.campost.dmp.facturation.controller;



import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.facturation.entity.Envoi;
import com.campost.dmp.facturation.entity.TrackingEvent;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.repository.TrackingEventRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final EnvoiRepository envoiRepo;
    private final TrackingEventRepository trackingRepo;

    /*public TrackingController(EnvoiRepository envoiRepo, TrackingEventRepository trackingRepo) {
        this.envoiRepo = envoiRepo;
        this.trackingRepo = trackingRepo;
    }*/

    public static class TrackingPayload {
        public String numeroEnvoi;
        public String status;
        public String location;
        public String commentaire;
        public Double latitude;
        public Double longitude;
    }

    @PostMapping
    public ResponseEntity<?> addEvent(@RequestBody TrackingPayload payload, HttpServletRequest request) {
        if (payload == null || payload.numeroEnvoi == null || payload.numeroEnvoi.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "NUMERO_ENVOI_REQUIRED"));
        }
        Optional<Envoi> opt = envoiRepo.findAll().stream()
                .filter(e -> payload.numeroEnvoi.equalsIgnoreCase(e.getNumeroEnvoi()))
                .findFirst();
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "ENVOI_NOT_FOUND"));
        }
        Envoi e = opt.get();

        Long userId = null;
        try {
            Object uo = request.getAttribute("auth.user");
            if (uo instanceof Utilisateur u) {
                userId = u.getId();
            }
        } catch (Exception ignored) {}

        TrackingEvent ev = TrackingEvent.builder()
                .envoiId(e.getId())
                .dateEvent(Instant.now())
                .status(payload.status)
                .location(payload.location)
                .commentaire(payload.commentaire)
                .latitude(payload.latitude)
                .longitude(payload.longitude)
                .userId(userId)
                .build();
        trackingRepo.save(ev);
        return ResponseEntity.ok(Map.of("id", ev.getId()));
    }

    @GetMapping("/{numeroEnvoi}")
    public ResponseEntity<?> getTracking(@PathVariable String numeroEnvoi, HttpServletRequest request) {
        Optional<Envoi> opt = envoiRepo.findAll().stream()
                .filter(e -> numeroEnvoi.equalsIgnoreCase(e.getNumeroEnvoi()))
                .findFirst();
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "ENVOI_NOT_FOUND"));
        }
        Envoi e = opt.get();

        List<TrackingEvent> events = trackingRepo.findByEnvoiIdOrderByDateEventAsc(e.getId());
        List<Map<String, Object>> out = new ArrayList<>();
        for (TrackingEvent ev : events) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("dateEvent", ev.getDateEvent());
            m.put("status", ev.getStatus());
            m.put("location", ev.getLocation());
            m.put("commentaire", ev.getCommentaire());
            m.put("latitude", ev.getLatitude());
            m.put("longitude", ev.getLongitude());
            out.add(m);
        }
        return ResponseEntity.ok(out);
    }
}
