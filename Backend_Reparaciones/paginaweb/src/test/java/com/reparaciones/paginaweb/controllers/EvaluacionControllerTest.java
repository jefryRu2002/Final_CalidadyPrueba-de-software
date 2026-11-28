package com.reparaciones.paginaweb.controllers;

import com.reparaciones.paginaweb.models.EvaluacionModel;
import com.reparaciones.paginaweb.models.OrdenTrabajo;
import com.reparaciones.paginaweb.repositories.EvaluacionRepository;
import com.reparaciones.paginaweb.repositories.OrdenTrabajoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvaluacionControllerTest {

    @Mock
    private EvaluacionRepository evaluacionRepository;

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @InjectMocks
    private EvaluacionController controller;

    @Test
    void crearEvaluacionGuardaDiagnosticoYActualizaOrden() {
        OrdenTrabajo orden = new OrdenTrabajo();
        when(ordenTrabajoRepository.findById(7)).thenReturn(Optional.of(orden));
        when(evaluacionRepository.save(any(EvaluacionModel.class)))
                .thenAnswer(invocation -> {
                    EvaluacionModel evaluacion = invocation.getArgument(0);
                    evaluacion.setId(12);
                    return evaluacion;
                });

        ResponseEntity<?> response = controller.crearEvaluacion(Map.of(
                "orden_trabajo_id", 7,
                "tecnico_id", 4,
                "detalles_revision", "  Requiere cambio de batería  ",
                "procesador", "Intel Core i5",
                "ram", "16GB",
                "almacenamiento", "512GB SSD",
                "sistema_operativo", "Windows 11"
        ));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        ArgumentCaptor<EvaluacionModel> evaluacionCaptor =
                ArgumentCaptor.forClass(EvaluacionModel.class);
        verify(evaluacionRepository).save(evaluacionCaptor.capture());
        assertEquals("Requiere cambio de batería",
                evaluacionCaptor.getValue().getDetallesRevision());
        assertEquals(4, evaluacionCaptor.getValue().getTecnicoId());
        assertEquals("EN_PROCESO", orden.getEstado());
        verify(ordenTrabajoRepository).save(orden);
    }

    @Test
    void crearEvaluacionNoGuardaSiLaOrdenNoExiste() {
        when(ordenTrabajoRepository.findById(7)).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.crearEvaluacion(Map.of(
                "orden_trabajo_id", 7,
                "tecnico_id", 4,
                "detalles_revision", "Diagnóstico"
        ));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(evaluacionRepository, never()).save(any(EvaluacionModel.class));
        verify(ordenTrabajoRepository, never()).save(any(OrdenTrabajo.class));
    }

    @Test
    void crearEvaluacionRechazaDiagnosticoVacio() {
        ResponseEntity<?> response = controller.crearEvaluacion(Map.of(
                "orden_trabajo_id", 7,
                "tecnico_id", 4,
                "detalles_revision", " "
        ));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(ordenTrabajoRepository, never()).findById(7);
        verify(evaluacionRepository, never()).save(any(EvaluacionModel.class));
    }
}
