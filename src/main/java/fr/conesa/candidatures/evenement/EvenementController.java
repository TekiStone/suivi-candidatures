package fr.conesa.candidatures.evenement;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class EvenementController {

    private final EvenementService service;

    public EvenementController(EvenementService service) { this.service = service; }

    @GetMapping("/candidatures/{id}/evenements")
    public List<Evenement> chronologie(@PathVariable Long id) { return service.chronologie(id); }

    @PostMapping("/candidatures/{id}/evenements")
    @ResponseStatus(HttpStatus.CREATED)
    public Evenement ajouter(@PathVariable Long id, @Valid @RequestBody EvenementSaisie saisie) {
        return service.ajouter(id, saisie);
    }

    @PutMapping("/evenements/{id}")
    public Evenement modifier(@PathVariable Long id, @Valid @RequestBody EvenementSaisie saisie) {
        return service.modifier(id, saisie);
    }

    @DeleteMapping("/evenements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.supprimer(id); }
}
