package tn.iit.stages.service.impl;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.model.AuditEvent;
import tn.iit.stages.repository.AuditEventRepository;
import tn.iit.stages.service.AuditService;

import java.util.List;

@Service
@Transactional
public class AuditServiceImpl implements AuditService {

    private static final int MAX_DESCRIPTION = 500;

    private final AuditEventRepository auditEventRepository;

    public AuditServiceImpl(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Override
    public void enregistrer(String action, String entite, Long entiteId, String description) {
        AuditEvent evenement = new AuditEvent(emailCourant(), action, entite, entiteId,
                tronquer(description));
        auditEventRepository.save(evenement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditEvent> derniers() {
        return auditEventRepository.findTop200ByOrderByHorodatageDesc();
    }

    private String emailCourant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "system";
        }
        return auth.getName();
    }

    private String tronquer(String description) {
        if (description == null) {
            return null;
        }
        return description.length() <= MAX_DESCRIPTION
                ? description : description.substring(0, MAX_DESCRIPTION);
    }
}
