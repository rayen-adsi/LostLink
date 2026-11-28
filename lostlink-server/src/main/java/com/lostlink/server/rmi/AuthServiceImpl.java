package com.lostlink.server.rmi;

import com.lostlink.common.dto.LoginResult;
import com.lostlink.common.dto.UserDTO;
import com.lostlink.common.enums.UserType;
import com.lostlink.common.exception.LostLinkException;
import com.lostlink.common.rmi.AuthService;
import com.lostlink.server.dao.SessionDAO;
import com.lostlink.server.dao.UserDAO;
import com.lostlink.server.model.UserRecord;
import com.lostlink.server.security.PasswordHasher;
import com.lostlink.server.security.SessionManager;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

public class AuthServiceImpl extends UnicastRemoteObject implements AuthService {

    private static final int SESSION_HOURS = 24;
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+ ]{6,20}$");

    private final UserDAO userDAO;
    private final SessionDAO sessionDAO;
    private final SessionManager sessionManager;

    public AuthServiceImpl(UserDAO userDAO, SessionDAO sessionDAO,
                           SessionManager sessionManager) throws RemoteException {
        super();
        this.userDAO = userDAO;
        this.sessionDAO = sessionDAO;
        this.sessionManager = sessionManager;
    }

    @Override
    public UserDTO register(String fullName, String email, String password,
                            UserType userType, String phone) throws RemoteException, LostLinkException {
        String name = fullName == null ? "" : fullName.trim();
        String mail = normalizeEmail(email);
        String cleanPhone = cleanPhone(phone);

        if (name.length() < 2 || name.length() > 100) {
            throw new LostLinkException("Le nom doit contenir entre 2 et 100 caractères.");
        }
        if (!EMAIL.matcher(mail).matches()) {
            throw new LostLinkException("Adresse email invalide.");
        }
        if (password == null || password.length() < 8) {
            throw new LostLinkException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        if (userType == null) {
            throw new LostLinkException("Veuillez choisir votre statut.");
        }

        try {
            if (userDAO.findByEmail(mail).isPresent()) {
                throw new LostLinkException("Cet email est déjà utilisé.");
            }
            long id = userDAO.insert(name, mail, PasswordHasher.hash(password), cleanPhone, userType);
            return userDAO.findById(id).orElseThrow().toDTO();
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public LoginResult login(String email, String password) throws RemoteException, LostLinkException {
        String mail = normalizeEmail(email);
        try {
            Optional<UserRecord> found = userDAO.findByEmail(mail);
            // Same message whether the email or the password is wrong, so we don't reveal which emails exist.
            if (found.isEmpty()
                    || !PasswordHasher.verify(password == null ? "" : password, found.get().passwordHash())) {
                throw new LostLinkException("Email ou mot de passe incorrect.");
            }
            UserRecord user = found.get();
            sessionDAO.deleteExpired();
            String token = UUID.randomUUID().toString();
            sessionDAO.create(token, user.id(), SESSION_HOURS);
            return new LoginResult(token, user.toDTO());
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public void logout(String token) throws RemoteException {
        if (token == null) return;
        try {
            sessionDAO.delete(token);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public UserDTO getProfile(String token) throws RemoteException, LostLinkException {
        long userId = sessionManager.requireUserId(token);
        try {
            return userDAO.findById(userId)
                    .orElseThrow(() -> new LostLinkException("Utilisateur introuvable."))
                    .toDTO();
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public UserDTO updateProfile(String token, String fullName, String phone)
            throws RemoteException, LostLinkException {
        long userId = sessionManager.requireUserId(token);
        String name = fullName == null ? "" : fullName.trim();
        String cleanPhone = cleanPhone(phone);
        if (name.length() < 2 || name.length() > 100) {
            throw new LostLinkException("Le nom doit contenir entre 2 et 100 caractères.");
        }
        try {
            userDAO.updateProfile(userId, name, cleanPhone);
            return userDAO.findById(userId).orElseThrow().toDTO();
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    // ---------- helpers ----------

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static String cleanPhone(String phone) throws LostLinkException {
        if (phone == null || phone.isBlank()) return null;
        String p = phone.trim();
        if (!PHONE.matcher(p).matches()) {
            throw new LostLinkException("Numéro de téléphone invalide.");
        }
        return p;
    }

    private static LostLinkException internal(SQLException e) {
        e.printStackTrace(); // details stay in the server log, the client gets a generic message
        return new LostLinkException("Erreur interne du serveur.");
    }
}