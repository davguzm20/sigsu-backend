package com.sigsu.backend.calificaciones.services;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.dtos.CerrarRevisionRequest;
import com.sigsu.backend.calificaciones.dtos.RevisionResponse;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.calificaciones.repositories.RevisionRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RevisionService {

    private static final int HORAS_REVISION = 16;
    private static final String REVISION_NOT_FOUND = "Revisión no encontrada";
    private static final String ALREADY_CLOSED = "La revisión ya está cerrada";

    private final RevisionRepository revisionRepository;
    private final SlaService slaService;
    private final Clock clock;

    public RevisionService(RevisionRepository revisionRepository, SlaService slaService, Clock clock) {
        this.revisionRepository = revisionRepository;
        this.slaService = slaService;
        this.clock = clock;
    }

    @Transactional
    public RevisionEntity registrarPorNotaBaja(SolicitudEntity solicitud, Integer nota) {
        LocalDateTime venceEn = slaService.sumarHorasHabiles(LocalDateTime.now(clock), HORAS_REVISION,
                solicitud.getPolitica(), slaService.feriadosDe(solicitud.getCalendarioVersion()));

        RevisionEntity revision = revisionRepository
                .findFirstBySolicitudIdAndCerradaEnIsNullOrderByIdDesc(solicitud.getId())
                .orElseGet(RevisionEntity::new);

        if (revision.getId() == null) {
            revision.setSolicitud(solicitud);
        }
        revision.setCausa("Calificación baja de la atención (nota " + nota + ")");
        revision.setVenceEn(venceEn);

        return revisionRepository.save(revision);
    }

    @Transactional(readOnly = true)
    public List<RevisionResponse> listarAbiertas() {
        return revisionRepository.findByCerradaEnIsNullOrderByVenceEnAsc().stream()
                .map(RevisionResponse::from)
                .toList();
    }

    @Transactional
    public RevisionResponse cerrar(Integer id, CerrarRevisionRequest request, UsuarioEntity supervisor) {
        RevisionEntity revision = revisionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(REVISION_NOT_FOUND));

        if (revision.getCerradaEn() != null) {
            throw new BusinessRuleException(ALREADY_CLOSED);
        }

        revision.setCausa(request.getCausa());
        revision.setAccion(request.getAccion());
        revision.setCerradaEn(Tiempo.ahoraUtc());
        revision.setSupervisor(supervisor);

        return RevisionResponse.from(revision);
    }
}
