package com.reparaciones.paginaweb.controllers;

import com.reparaciones.paginaweb.models.EvaluacionModel;
import com.reparaciones.paginaweb.models.OrdenTrabajo;
import com.reparaciones.paginaweb.repositories.EvaluacionRepository;
import com.reparaciones.paginaweb.repositories.OrdenTrabajoRepository;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/evaluaciones")
@CrossOrigin(origins = "*")
public class EvaluacionController {

    private final EvaluacionRepository evaluacionRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;

    public EvaluacionController(EvaluacionRepository evaluacionRepository,
                                 OrdenTrabajoRepository ordenTrabajoRepository) {
        this.evaluacionRepository = evaluacionRepository;
        this.ordenTrabajoRepository = ordenTrabajoRepository;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> crearEvaluacion(@RequestBody Map<String, Object> datos) {
        Integer idOrden;
        Integer idTecnico;
        try {
            idOrden = Integer.valueOf(Objects.toString(datos.get("orden_trabajo_id"), ""));
            idTecnico = Integer.valueOf(Objects.toString(datos.get("tecnico_id"), ""));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La orden y el técnico son obligatorios y deben ser válidos."
            ));
        }

        String detalles = Objects.toString(datos.get("detalles_revision"), "").trim();
        if (idOrden <= 0 || idTecnico <= 0 || detalles.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La orden, el técnico y el diagnóstico técnico son obligatorios."
            ));
        }

        Optional<OrdenTrabajo> ordenEncontrada = ordenTrabajoRepository.findById(idOrden);
        if (ordenEncontrada.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", "No se encontró la orden de trabajo indicada."
            ));
        }

        EvaluacionModel evaluacion = new EvaluacionModel();
        evaluacion.setOrdenTrabajoId(idOrden);
        evaluacion.setTecnicoId(idTecnico);
        evaluacion.setProcesador(Objects.toString(datos.get("procesador"), ""));
        evaluacion.setRam(Objects.toString(datos.get("ram"), ""));
        evaluacion.setAlmacenamiento(Objects.toString(datos.get("almacenamiento"), ""));
        evaluacion.setSistemaOperativo(Objects.toString(datos.get("sistema_operativo"), ""));
        evaluacion.setDetallesRevision(detalles);
        evaluacion.setFechaEvaluacion(LocalDateTime.now());

        EvaluacionModel saved = evaluacionRepository.save(evaluacion);
        OrdenTrabajo orden = ordenEncontrada.get();
        orden.setEstado("EN_PROCESO");
        ordenTrabajoRepository.save(orden);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "mensaje", "Evaluación guardada",
            "id", saved.getId(),
            "estadoOrden", "EN_PROCESO"
        ));
    }

    @GetMapping
    public ResponseEntity<List<EvaluacionModel>> findAll() {
        return ResponseEntity.ok(evaluacionRepository.findAll());
    }

    @GetMapping("/orden/{idOrden}")
    public ResponseEntity<?> findByOrden(@PathVariable Integer idOrden) {
        return ResponseEntity.ok(evaluacionRepository.findByOrdenTrabajoId(idOrden));
    }

    @GetMapping("/tecnico/{idTecnico}")
    public ResponseEntity<?> findByTecnico(@PathVariable Integer idTecnico) {
        return ResponseEntity.ok(evaluacionRepository.findByTecnicoId(idTecnico));
    }
}