package com.lostlink.server.rmi;
import com.lostlink.server.jms.EventPublisher;
import com.lostlink.common.dto.CategoryDTO;
import com.lostlink.common.dto.LocationDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.dto.ReportRequest;
import com.lostlink.common.dto.ReportSearchCriteria;
import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import com.lostlink.common.exception.LostLinkException;
import com.lostlink.common.rmi.ReportService;
import com.lostlink.server.dao.ReferenceDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.security.SessionManager;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class ReportServiceImpl extends UnicastRemoteObject implements ReportService {

    private static final int MAX_IMAGE_BYTES = 2 * 1024 * 1024; // 2 MB

    private final ReportDAO reportDAO;
    private final ReferenceDAO referenceDAO;
    private final SessionManager sessions;
    private final EventPublisher publisher;

    public ReportServiceImpl(ReportDAO reportDAO, ReferenceDAO referenceDAO,
                             SessionManager sessions, EventPublisher publisher) throws RemoteException {
        super();
        this.reportDAO = reportDAO;
        this.referenceDAO = referenceDAO;
        this.sessions = sessions;
        this.publisher = publisher;
    }

    // ---------- public reference data ----------

    @Override
    public List<CategoryDTO> getCategories() throws RemoteException {
        try {
            return referenceDAO.findCategories();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RemoteException("Erreur interne du serveur.");
        }
    }

    @Override
    public List<LocationDTO> getLocations() throws RemoteException {
        try {
            return referenceDAO.findLocations();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RemoteException("Erreur interne du serveur.");
        }
    }

    // ---------- reports ----------

    @Override
    public ReportDTO createReport(String token, ReportRequest request)
            throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            ReportRequest clean = validateAndClean(request, true);
            long id = reportDAO.insert(userId, clean);
            publisher.reportCreated(id);
            return reportDAO.findById(id, userId).orElseThrow();
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public ReportDTO updateReport(String token, long reportId, ReportRequest request)
            throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            ReportDAO.Meta meta = requireOwned(reportId, userId);
            if (meta.status() == ReportStatus.RETURNED) {
                throw new LostLinkException("Une déclaration restituée ne peut plus être modifiée.");
            }
            ReportRequest clean = validateAndClean(request, false);
            reportDAO.update(reportId, clean);
            return reportDAO.findById(reportId, userId).orElseThrow();
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public void deleteReport(String token, long reportId) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            requireOwned(reportId, userId);
            reportDAO.delete(reportId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public ReportDTO getReport(String token, long reportId) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            return reportDAO.findById(reportId, userId)
                    .orElseThrow(() -> new LostLinkException("Déclaration introuvable."));
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public byte[] getReportImage(String token, long reportId) throws RemoteException, LostLinkException {
        sessions.requireUserId(token);
        try {
            return reportDAO.findImage(reportId)
                    .orElseThrow(() -> new LostLinkException("Aucune image pour cette déclaration."));
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public List<ReportDTO> searchReports(String token, ReportSearchCriteria criteria)
            throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        if (criteria != null && criteria.keyword() != null && criteria.keyword().length() > 100) {
            throw new LostLinkException("Mot-clé trop long (100 caractères maximum).");
        }
        try {
            return reportDAO.search(criteria, userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public List<ReportDTO> getMyReports(String token) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            return reportDAO.findByUser(userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public void markAsReturned(String token, long reportId) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            ReportDAO.Meta meta = requireOwned(reportId, userId);
            if (meta.type() != ReportType.FOUND) {
                throw new LostLinkException(
                        "Seule une déclaration d'objet trouvé peut être marquée comme restituée.");
            }
            if (meta.status() == ReportStatus.RETURNED) {
                throw new LostLinkException("Cet objet est déjà marqué comme restitué.");
            }
            reportDAO.updateStatus(reportId, ReportStatus.RETURNED);
            // TODO step 7: publish the ITEM_RETURNED event on JMS here
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    // ---------- helpers ----------

    /** Loads the report info and checks that the caller is its owner. */
    private ReportDAO.Meta requireOwned(long reportId, long userId) throws LostLinkException, SQLException {
        ReportDAO.Meta meta = reportDAO.findMeta(reportId)
                .orElseThrow(() -> new LostLinkException("Déclaration introuvable."));
        if (meta.ownerId() != userId) {
            throw new LostLinkException("Vous ne pouvez modifier que vos propres déclarations.");
        }
        return meta;
    }

    private ReportRequest validateAndClean(ReportRequest r, boolean creating)
            throws LostLinkException, SQLException {
        if (r == null) {
            throw new LostLinkException("Requête invalide.");
        }
        if (creating && r.type() == null) {
            throw new LostLinkException("Choisissez le type de déclaration (perdu ou trouvé).");
        }

        String title = trim(r.title());
        if (title == null || title.length() < 3 || title.length() > 120) {
            throw new LostLinkException("Le titre doit contenir entre 3 et 120 caractères.");
        }
        String description = trim(r.description());
        if (description == null || description.length() < 5 || description.length() > 2000) {
            throw new LostLinkException("La description doit contenir entre 5 et 2000 caractères.");
        }
        String color = trim(r.color());
        if (color != null && color.length() > 40) {
            throw new LostLinkException("La couleur est trop longue (40 caractères maximum).");
        }
        String brand = trim(r.brand());
        if (brand != null && brand.length() > 60) {
            throw new LostLinkException("La marque est trop longue (60 caractères maximum).");
        }
        String privateDetails = trim(r.privateDetails());
        if (privateDetails != null && privateDetails.length() > 1000) {
            throw new LostLinkException("Les détails privés sont trop longs (1000 caractères maximum).");
        }

        if (r.eventDate() == null) {
            throw new LostLinkException("La date est obligatoire.");
        }
        if (r.eventDate().isAfter(LocalDate.now())) {
            throw new LostLinkException("La date ne peut pas être dans le futur.");
        }
        if (!referenceDAO.categoryExists(r.categoryId())) {
            throw new LostLinkException("Catégorie invalide.");
        }
        if (!referenceDAO.locationExists(r.locationId())) {
            throw new LostLinkException("Lieu invalide.");
        }

        byte[] image = r.imageData();
        if (image != null && image.length == 0) {
            image = null;
        }
        if (image != null) {
            if (image.length > MAX_IMAGE_BYTES) {
                throw new LostLinkException("L'image ne doit pas dépasser 2 Mo.");
            }
            if (!isSupportedImage(image)) {
                throw new LostLinkException("Format d'image non supporté (PNG ou JPEG uniquement).");
            }
        }

        return new ReportRequest(r.type(), title, description, r.categoryId(), color, brand,
                r.locationId(), r.eventDate(), privateDetails, image);
    }

    /** Checks the first bytes of the file (PNG or JPEG), not just its name. */
    private static boolean isSupportedImage(byte[] b) {
        boolean png = b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        boolean jpeg = b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8;
        return png || jpeg;
    }

    /** Trims the text; returns null if it is null or blank. */
    private static String trim(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static LostLinkException internal(SQLException e) {
        e.printStackTrace();
        return new LostLinkException("Erreur interne du serveur.");
    }
}