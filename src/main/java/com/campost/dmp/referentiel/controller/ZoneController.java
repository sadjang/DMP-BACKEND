package com.campost.dmp.referentiel.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Zone;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ArrondissementRepository;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.RegionRepository;
import com.campost.dmp.referentiel.repository.SubdivisionRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.campost.dmp.referentiel.service.WorldImportService;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/zones")
@RequiredArgsConstructor
public class ZoneController {

	private final ZoneRepository repo;
	private final PaysRepository paysRepo;
	private final WorldImportService importService;
	private final SubdivisionRepository subdivRepo;

	/*public ZoneController(ZoneRepository repo, PaysRepository paysRepo, WorldImportService importService,
			SubdivisionRepository subdivRepo) {
		this.repo = repo;
		this.paysRepo = paysRepo;
		this.importService = importService;
		this.subdivRepo = subdivRepo;
	}*/

	static class PaysView {
		public Long id;
		public String code;
		public String nom;
	}

	static class ZoneView {
		// public Long id; public String code; public String libelle; public
		// Zone.ZoneType type; public List<PaysView> pays;
		public Long id;
		public String code;
		public String libelle;
		public List<PaysView> pays;

	}

	static class ZoneLight {
		public Long id;
		public String code;
		public String libelle;
	}

	private ZoneView toView(Zone z) {
		ZoneView v = new ZoneView();
		// v.id = z.getId(); v.code = z.getCode(); v.libelle = z.getLibelle(); v.type =
		// z.getType();
		v.id = z.getId();
		v.code = z.getCode();
		v.libelle = z.getLibelle();
		v.pays = z.getPays().stream().map(p -> {
			PaysView pv = new PaysView();
			pv.id = p.getId();
			pv.code = p.getCode();
			pv.nom = p.getNom();
			return pv;
		}).collect(Collectors.toList());
		return v;
	}

	private ZoneLight toLight(Zone z) {
		ZoneLight l = new ZoneLight();
		l.id = z.getId();
		l.code = z.getCode();
		l.libelle = z.getLibelle();
		return l;
	}

	@GetMapping
	public List<ZoneView> list(@RequestParam(name = "q", required = false) String q) {
		//@RequestParam(name = "type", required = false) Zone.ZoneType type) {
		List<Zone> zones;
		if (q != null && !q.isBlank())
			zones = repo.findByLibelleContainingIgnoreCaseOrCodeContainingIgnoreCase(q, q);
		/*else if (type != null)
			zones = repo.findByType(type);*/
		else
			zones = repo.findAll();
		return zones.stream().map(this::toView).collect(Collectors.toList());
	}

	@GetMapping("/light")
	public List<ZoneLight> listLight(@RequestParam(name = "q", required = false) String q) {
			//@RequestParam(name = "type", required = false) Zone.ZoneType type) {
		List<Zone> zones;
		if (q != null && !q.isBlank())
			zones = repo.findByLibelleContainingIgnoreCaseOrCodeContainingIgnoreCase(q, q);
		/*else if (type != null)
			zones = repo.findByType(type);*/
		else
			zones = repo.findAll();
		return zones.stream().map(this::toLight).collect(Collectors.toList());
	}

	@GetMapping("/{id}")
	public ResponseEntity<ZoneView> get(@PathVariable Long id) {
		return repo.findById(id).map(z -> ResponseEntity.ok(toView(z)))
				.orElseGet(() -> ResponseEntity.status(404).<ZoneView>build());
	}

	@PostMapping
	public ResponseEntity<ZoneView> create(@Valid @RequestBody Zone payload) {
		if (payload.getId() != null)
			return ResponseEntity.status(400).<ZoneView>build();
		if (payload.getPays() != null && !payload.getPays().isEmpty()) {
			Set<Long> ids = payload.getPays().stream().map(Pays::getId).collect(Collectors.toSet());
			// Un pays ne peut appartenir qu'à une seule zone: vérification de conflit
			List<Zone> conflicts = repo.findByPays_IdIn(ids.stream().collect(Collectors.toList()));
			if (!conflicts.isEmpty()) {
				// Lister les codes des pays en conflit pour message clair
				Set<Long> conflictIds = conflicts.stream().flatMap(z -> z.getPays().stream().map(Pays::getId))
						.filter(ids::contains).collect(Collectors.toSet());
				String conflictCodes = conflictIds.stream()
						.map(pid -> paysRepo.findById(pid).map(Pays::getCode).orElse("#" + pid))
						.collect(Collectors.joining(", "));
				return ResponseEntity.status(409).<ZoneView>build(); 
			}
			payload.setPays(ids.stream().map(id -> paysRepo.findById(id).orElse(null)).filter(p -> p != null)
					.collect(Collectors.toSet()));
		}
		Zone saved = repo.save(payload);
		// Background import of subdivisions for this zone's countries if missing
		new Thread(() -> {
			try {
				saved.getPays().forEach(p -> {
					try {
						if (subdivRepo.countByPays_Id(p.getId()) == 0) {
							importService.importGeoNamesSubdivisionsForIso2(p.getCode());
						}
					} catch (Exception ignored) {
					}
				});
			} catch (Exception ignored) {
			}
		}, "gn-import-zone-create").start();
		return ResponseEntity.created(URI.create("/api/zones/" + saved.getId())).body(toView(saved));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ZoneView> update(@PathVariable Long id, @Valid @RequestBody Zone payload) {
		return repo.findById(id).map(existing -> {
			existing.setCode(payload.getCode());
			existing.setLibelle(payload.getLibelle());
			//existing.setType(payload.getType());
			if (payload.getPays() != null) {
				Set<Long> ids = payload.getPays().stream().map(Pays::getId).collect(Collectors.toSet());
				// Vérifier que les pays ne sont pas déjà dans une autre zone (autre que la zone
				// en cours)
				List<Zone> conflicts = repo.findByPays_IdIn(ids.stream().collect(Collectors.toList()));
				boolean hasOther = conflicts.stream().anyMatch(z -> !z.getId().equals(existing.getId()));
				if (hasOther) {
					Set<Long> conflictIds = conflicts.stream().filter(z -> !z.getId().equals(existing.getId()))
							.flatMap(z -> z.getPays().stream().map(Pays::getId)).filter(ids::contains)
							.collect(Collectors.toSet());
					String conflictCodes = conflictIds.stream()
							.map(pid -> paysRepo.findById(pid).map(Pays::getCode).orElse("#" + pid))
							.collect(Collectors.joining(", "));
					return ResponseEntity.status(409).<ZoneView>build();
				}
				existing.getPays().clear();
				existing.getPays().addAll(ids.stream().map(pid -> paysRepo.findById(pid).orElse(null))
						.filter(p -> p != null).collect(Collectors.toSet()));
			}
			Zone updated = repo.save(existing);
			// Background import of subdivisions for this zone's countries if missing
			new Thread(() -> {
				try {
					updated.getPays().forEach(p -> {
						try {
							if (subdivRepo.countByPays_Id(p.getId()) == 0) {
								importService.importGeoNamesSubdivisionsForIso2(p.getCode());
							}
						} catch (Exception ignored) {
						}
					});
				} catch (Exception ignored) {
				}
			}, "gn-import-zone-update").start();
			return ResponseEntity.ok(toView(updated));
		}).orElseGet(() -> ResponseEntity.status(404).<ZoneView>build());
	}

	/*@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		if (repo.existsById(id)) {
			repo.deleteById(id);
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.<Void>notFound().build();
	}*/
}
